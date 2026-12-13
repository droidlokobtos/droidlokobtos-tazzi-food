const {
  BackendError,
  isValidId,
  assertCallableAuth,
  assertAdminPermissionInTx,
  generateAuditLogId,
} = require("./errors");

/**
 * Serviço de despacho e sincronização de entregas (/deliveries <-> /orders).
 *
 * Garantias:
 * 1. Entregadores NÃO podem criar entregas (`allow create: if false`) nem escrever em /orders.
 * 2. Apenas administrador autorizado (`deliveries.write` ou ADM Master) pode atribuir
 *    entregador via `assignDeliveryDriver`.
 * 3. `syncDeliveryToOrder` propaga exclusivamente o status operacional válido de /deliveries
 *    para /orders de forma idempotente, sem jamais alterar valores financeiros.
 * 4. Toda atribuição e sincronização gera evento em /orders/{id}/events e registro
 *    imutável em /audit_logs.
 */

const ORDERS_COLLECTION = "orders";
const DELIVERIES_COLLECTION = "deliveries";
const USERS_COLLECTION = "users";
const AUDIT_COLLECTION = "audit_logs";

const DISPATCHABLE_ORDER_STATUSES = new Set([
  "accepted",
  "preparing",
  "ready_for_pickup",
]);

const TERMINAL_ORDER_STATUSES = new Set([
  "delivered",
  "cancelled_by_customer",
  "rejected_by_restaurant",
  "cancelled_by_admin",
]);

/**
 * Atribui um entregador a um pedido confirmado e cria o documento de entrega
 * correspondente em /deliveries/deliv_{orderId}.
 */
async function assignDeliveryDriver(
  db,
  {
    auth,
    orderId,
    driverUid,
    now = new Date(),
    auditLogId = generateAuditLogId("audit_assign_driver"),
  }
) {
  const actorUid = assertCallableAuth(auth, { requireVerifiedEmail: true });

  if (!isValidId(orderId)) {
    throw new BackendError("invalid-argument", "orderId inválido.");
  }
  if (!isValidId(driverUid)) {
    throw new BackendError("invalid-argument", "driverUid inválido.");
  }
  if (!isValidId(auditLogId)) {
    throw new BackendError("invalid-argument", "auditLogId inválido.");
  }

  const deliveryId = `deliv_${orderId}`;
  const orderRef = db.collection(ORDERS_COLLECTION).doc(orderId);
  const driverUserRef = db.collection(USERS_COLLECTION).doc(driverUid);
  const deliveryRef = db.collection(DELIVERIES_COLLECTION).doc(deliveryId);
  const eventRef = orderRef.collection("events").doc(`evt_assign_${driverUid}_${Date.now()}`);
  const auditRef = db.collection(AUDIT_COLLECTION).doc(auditLogId);

  return db.runTransaction(async (tx) => {
    await assertAdminPermissionInTx(tx, db, actorUid, "deliveries.write");

    const [orderSnap, driverUserSnap, deliverySnap] = await Promise.all([
      tx.get(orderRef),
      tx.get(driverUserRef),
      tx.get(deliveryRef),
    ]);

    if (!orderSnap.exists) {
      throw new BackendError("not-found", "Pedido não encontrado para atribuição.");
    }
    if (!driverUserSnap.exists) {
      throw new BackendError("not-found", "Cadastro do entregador não encontrado em /users.");
    }

    const orderData = orderSnap.data();
    if (driverUid === orderData.customerId) {
      throw new BackendError(
        "failed-precondition",
        "O cliente do pedido não pode ser atribuído como próprio entregador."
      );
    }

    if (!DISPATCHABLE_ORDER_STATUSES.has(orderData.status)) {
      throw new BackendError(
        "failed-precondition",
        `Pedido no status '${orderData.status}' não pode ser atribuído a entregador.`
      );
    }

    if (deliverySnap.exists && deliverySnap.data().status !== "assigned") {
      throw new BackendError(
        "failed-precondition",
        `Entrega já está em andamento (${deliverySnap.data().status}).`
      );
    }

    const previousDriverId = orderData.driverId || null;

    tx.update(orderRef, {
      driverId: driverUid,
      updatedAt: now,
    });

    const deliveryPayload = {
      orderId,
      customerId: orderData.customerId,
      restaurantId: orderData.restaurantId,
      restaurantOwnerId: orderData.restaurantOwnerId,
      restaurantStaffUids: Array.isArray(orderData.restaurantStaffUids)
        ? orderData.restaurantStaffUids
        : [],
      driverId: driverUid,
      status: "assigned",
      createdAt: deliverySnap.exists ? deliverySnap.data().createdAt : now,
      updatedAt: now,
    };

    tx.set(deliveryRef, deliveryPayload);

    tx.set(eventRef, {
      type: "DRIVER_ASSIGNED",
      actorUid,
      driverId: driverUid,
      previousDriverId,
      createdAt: now,
    });

    tx.set(auditRef, {
      actorUid,
      action: "ASSIGN_DELIVERY_DRIVER",
      targetCollection: DELIVERIES_COLLECTION,
      targetId: deliveryId,
      orderId,
      driverId: driverUid,
      previousDriverId,
      createdAt: now,
    });

    return {
      deliveryId,
      orderId,
      driverId: driverUid,
      status: "assigned",
    };
  });
}

/**
 * Sincronização exclusiva de backend: reflete transições válidas de /deliveries/{deliveryId}
 * para /orders/{orderId}, preservando todos os campos financeiros intactos.
 */
async function syncDeliveryToOrder(
  db,
  {
    deliveryId,
    triggerEventId = `evt_${Date.now()}`,
    now = new Date(),
  }
) {
  if (!isValidId(deliveryId)) {
    throw new BackendError("invalid-argument", "deliveryId inválido.");
  }

  const deliveryRef = db.collection(DELIVERIES_COLLECTION).doc(deliveryId);

  return db.runTransaction(async (tx) => {
    const deliverySnap = await tx.get(deliveryRef);
    if (!deliverySnap.exists) {
      throw new BackendError("not-found", "Documento de entrega não encontrado.");
    }

    const deliveryData = deliverySnap.data();
    if (!isValidId(deliveryData.orderId)) {
      throw new BackendError("failed-precondition", "Entrega sem orderId válido.");
    }

    const orderRef = db.collection(ORDERS_COLLECTION).doc(deliveryData.orderId);
    const syncEventRef = orderRef.collection("events").doc(`sync_${triggerEventId}`);
    const auditRef = db.collection(AUDIT_COLLECTION).doc(`audit_sync_${triggerEventId}`);

    const [orderSnap, syncEventSnap] = await Promise.all([
      tx.get(orderRef),
      tx.get(syncEventRef),
    ]);

    if (syncEventSnap.exists) {
      return { synced: false, reason: "already-processed" };
    }

    if (!orderSnap.exists) {
      throw new BackendError("not-found", "Pedido associado à entrega não encontrado.");
    }

    const orderData = orderSnap.data();
    if (orderData.driverId !== deliveryData.driverId) {
      throw new BackendError(
        "permission-denied",
        "Divergência de driverId entre /deliveries e /orders."
      );
    }

    if (TERMINAL_ORDER_STATUSES.has(orderData.status)) {
      return { synced: false, reason: "terminal-order-status", orderStatus: orderData.status };
    }

    let nextOrderStatus = orderData.status;
    let shouldUpdateOrder = false;
    const orderPatch = { updatedAt: now };

    if (
      (deliveryData.status === "picked_up" || deliveryData.status === "in_transit") &&
      (orderData.status === "accepted" ||
        orderData.status === "preparing" ||
        orderData.status === "ready_for_pickup")
    ) {
      nextOrderStatus = "out_for_delivery";
      orderPatch.status = nextOrderStatus;
      shouldUpdateOrder = true;
    } else if (
      deliveryData.status === "delivered" &&
      (orderData.status === "out_for_delivery" || orderData.status === "ready_for_pickup")
    ) {
      nextOrderStatus = "delivered";
      orderPatch.status = nextOrderStatus;
      orderPatch.deliveredAt = deliveryData.deliveredAt || now;
      shouldUpdateOrder = true;
    } else if (deliveryData.status === "delivery_issue") {
      shouldUpdateOrder = false;
    }

    if (shouldUpdateOrder) {
      tx.update(orderRef, orderPatch);
    }

    tx.set(syncEventRef, {
      type: "DELIVERY_STATUS_SYNCED",
      actorUid: "system_delivery_sync",
      deliveryId,
      deliveryStatus: deliveryData.status,
      previousOrderStatus: orderData.status,
      newOrderStatus: nextOrderStatus,
      createdAt: now,
    });

    tx.set(auditRef, {
      actorUid: deliveryData.driverId,
      action: "SYNC_DELIVERY_TO_ORDER",
      targetCollection: ORDERS_COLLECTION,
      targetId: deliveryData.orderId,
      deliveryId,
      deliveryStatus: deliveryData.status,
      previousOrderStatus: orderData.status,
      newOrderStatus: nextOrderStatus,
      createdAt: now,
    });

    return {
      synced: true,
      orderId: deliveryData.orderId,
      deliveryStatus: deliveryData.status,
      orderStatus: nextOrderStatus,
    };
  });
}

module.exports = {
  assignDeliveryDriver,
  syncDeliveryToOrder,
};
