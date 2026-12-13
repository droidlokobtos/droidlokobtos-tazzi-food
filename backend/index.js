/**
 * Pontos de entrada Firebase Cloud Functions v2 (southamerica-east1) para o TAZZI FOOD.
 *
 * Todos os callables vinculam `request.auth` diretamente aos serviços de domínio,
 * garantindo que nenhuma chamada não autenticada ou não autorizada execute mutações.
 *
 * NOTA: A implantação em produção de Cloud Functions v2 exige plano Blaze no projeto
 * tazzi-food. Este arquivo define a camada oficial de produção sem habilitar faturamento.
 */

const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { initializeApp, getApps } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

const { BackendError } = require("./errors");
const {
  bootstrapFirstAdmMasterFromCallable,
  updateAdminHierarchyTransaction,
  removeAdminTransaction,
} = require("./adminGovernance");
const {
  setRestaurantPublicStatus,
  reconcileRestaurantProductsFallback,
} = require("./restaurantSync");
const { createOrder } = require("./ordersService");
const {
  assignDeliveryDriver,
  syncDeliveryToOrder,
} = require("./deliveriesService");

const REGION = "southamerica-east1";

if (getApps().length === 0) {
  initializeApp();
}

function getDb() {
  return getFirestore();
}

function mapToHttpsError(err) {
  if (err instanceof HttpsError) {
    return err;
  }
  if (err instanceof BackendError) {
    return new HttpsError(err.code, err.message, err.details);
  }
  console.error("Erro interno inesperado no backend TAZZI FOOD:", err);
  return new HttpsError("internal", "Erro interno ao processar operação no servidor.");
}

exports.bootstrapFirstAdmMaster = onCall({ region: REGION }, async (request) => {
  try {
    return await bootstrapFirstAdmMasterFromCallable(getDb(), {
      auth: request.auth,
      bootstrapSecret: request.data?.bootstrapSecret,
      expectedSecret: process.env.TAZZI_BOOTSTRAP_SECRET,
      expectedEmail: process.env.TAZZI_BOOTSTRAP_MASTER_EMAIL,
      displayName: request.data?.displayName,
      now: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    throw mapToHttpsError(err);
  }
});

exports.updateAdminHierarchy = onCall({ region: REGION }, async (request) => {
  try {
    return await updateAdminHierarchyTransaction(getDb(), {
      auth: request.auth,
      targetAdminId: request.data?.targetAdminId,
      nextData: request.data?.nextData,
      now: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    throw mapToHttpsError(err);
  }
});

exports.removeAdmin = onCall({ region: REGION }, async (request) => {
  try {
    return await removeAdminTransaction(getDb(), {
      auth: request.auth,
      targetAdminId: request.data?.targetAdminId,
      now: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    throw mapToHttpsError(err);
  }
});

exports.setRestaurantPublicStatus = onCall({ region: REGION }, async (request) => {
  try {
    return await setRestaurantPublicStatus(getDb(), {
      auth: request.auth,
      restaurantId: request.data?.restaurantId,
      isActive: request.data?.isActive,
      isApproved: request.data?.isApproved,
      reason: request.data?.reason || "",
      now: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    throw mapToHttpsError(err);
  }
});

exports.createOrder = onCall({ region: REGION }, async (request) => {
  try {
    return await createOrder(getDb(), {
      auth: request.auth,
      payload: request.data,
      now: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    throw mapToHttpsError(err);
  }
});

exports.assignDeliveryDriver = onCall({ region: REGION }, async (request) => {
  try {
    return await assignDeliveryDriver(getDb(), {
      auth: request.auth,
      orderId: request.data?.orderId,
      driverUid: request.data?.driverUid,
      now: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    throw mapToHttpsError(err);
  }
});

exports.onDeliveryUpdatedSync = onDocumentUpdated(
  { document: "deliveries/{deliveryId}", region: REGION },
  async (event) => {
    const afterSnap = event.data?.after;
    if (!afterSnap?.exists) {
      return null;
    }
    return syncDeliveryToOrder(getDb(), {
      deliveryId: event.params.deliveryId,
      triggerEventId: event.id,
      now: FieldValue.serverTimestamp(),
    });
  }
);

exports.onRestaurantUpdatedReconcile = onDocumentUpdated(
  { document: "restaurants/{restaurantId}", region: REGION },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after) {
      return null;
    }
    if (
      before.isActive === after.isActive &&
      before.isApproved === after.isApproved &&
      before.ownerId === after.ownerId
    ) {
      return null;
    }
    return reconcileRestaurantProductsFallback(getDb(), {
      restaurantId: event.params.restaurantId,
      afterData: after,
      triggerEventId: event.id,
      now: FieldValue.serverTimestamp(),
    });
  }
);
