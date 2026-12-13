const crypto = require("node:crypto");
const {
  BackendError,
  isValidId,
  isPlainObject,
  assertCallableAuth,
} = require("./errors");

/**
 * Serviço autoritativo de pedidos (createOrder).
 *
 * Garantias:
 * 1. Cliente NÃO pode criar pedidos diretamente no Firestore (`allow create: if false`).
 * 2. Preços unitários, subtotal, descontos (PERCENTAGE_DISCOUNT, SPECIAL_OFFER, COMBO),
 *    taxa de entrega e total são calculados e validados exclusivamente no servidor.
 * 3. Promoções sem regra financeira válida, fora da validade/condição mínima ou de
 *    modalidade não implementada são bloqueadas no checkout.
 * 4. Duplicidade de pedidos é bloqueada via chave de idempotência transacional
 *    cujo hash inclui todos os campos relevantes (`customerUid`, `restaurantId`,
 *    `items`, `promotionId`, `deliveryAddressId` e `notes`).
 */

const ORDERS_COLLECTION = "orders";
const IDEMPOTENCY_COLLECTION = "order_idempotency";
const USERS_COLLECTION = "users";
const RESTAURANTS_COLLECTION = "restaurants";
const PRODUCTS_COLLECTION = "products";
const PROMOTIONS_COLLECTION = "promotions";
const AUDIT_COLLECTION = "audit_logs";

const ALLOWED_CLIENT_ORDER_KEYS = new Set([
  "restaurantId",
  "items",
  "idempotencyKey",
  "promotionId",
  "deliveryAddressId",
  "notes",
]);

const FORBIDDEN_TAMPER_KEYS = new Set([
  "customerId",
  "subtotalCents",
  "deliveryFeeCents",
  "discountCents",
  "totalCents",
  "unitPriceCents",
  "priceCents",
  "status",
  "driverId",
  "restaurantOwnerId",
  "restaurantStaffUids",
  "createdAt",
  "updatedAt",
]);

function normalizeAndValidateOrderPayload(payload) {
  if (!isPlainObject(payload)) {
    throw new BackendError("invalid-argument", "Payload do pedido deve ser um objeto.");
  }

  for (const key of Object.keys(payload)) {
    if (FORBIDDEN_TAMPER_KEYS.has(key)) {
      throw new BackendError(
        "permission-denied",
        `Campo protegido não pode ser informado pelo cliente: ${key}`
      );
    }
    if (!ALLOWED_CLIENT_ORDER_KEYS.has(key)) {
      throw new BackendError("invalid-argument", `Campo desconhecido no pedido: ${key}`);
    }
  }

  const { restaurantId, items, idempotencyKey, promotionId, deliveryAddressId, notes } = payload;

  if (!isValidId(restaurantId)) {
    throw new BackendError("invalid-argument", "restaurantId inválido.");
  }
  if (
    typeof idempotencyKey !== "string" ||
    idempotencyKey.length < 8 ||
    idempotencyKey.length > 128 ||
    !/^[a-zA-Z0-9_\-]+$/.test(idempotencyKey)
  ) {
    throw new BackendError(
      "invalid-argument",
      "idempotencyKey obrigatório (8..128 caracteres alfanuméricos, '_' ou '-')."
    );
  }
  if (promotionId !== undefined && promotionId !== null && !isValidId(promotionId)) {
    throw new BackendError("invalid-argument", "promotionId inválido.");
  }
  if (
    deliveryAddressId !== undefined &&
    deliveryAddressId !== null &&
    !isValidId(deliveryAddressId)
  ) {
    throw new BackendError("invalid-argument", "deliveryAddressId inválido.");
  }
  if (notes !== undefined && notes !== null && (typeof notes !== "string" || notes.length > 300)) {
    throw new BackendError("invalid-argument", "Observação do pedido inválida.");
  }

  if (!Array.isArray(items) || items.length < 1 || items.length > 50) {
    throw new BackendError("invalid-argument", "items deve conter entre 1 e 50 itens.");
  }

  const aggregated = new Map();
  for (let i = 0; i < items.length; i += 1) {
    const item = items[i];
    if (!isPlainObject(item)) {
      throw new BackendError("invalid-argument", `Item na posição ${i} é inválido.`);
    }
    for (const itemKey of Object.keys(item)) {
      if (itemKey !== "productId" && itemKey !== "quantity") {
        throw new BackendError(
          "permission-denied",
          `Campo não permitido no item do pedido: ${itemKey}`
        );
      }
    }
    if (!isValidId(item.productId)) {
      throw new BackendError("invalid-argument", `productId inválido no índice ${i}.`);
    }
    if (!Number.isInteger(item.quantity) || item.quantity < 1 || item.quantity > 99) {
      throw new BackendError(
        "invalid-argument",
        `Quantidade inválida para ${item.productId} (esperado inteiro entre 1 e 99).`
      );
    }
    const prevQty = aggregated.get(item.productId) || 0;
    const nextQty = prevQty + item.quantity;
    if (nextQty > 99) {
      throw new BackendError(
        "invalid-argument",
        `Quantidade consolidada excede 99 unidades para ${item.productId}.`
      );
    }
    aggregated.set(item.productId, nextQty);
  }

  const normalizedItems = Array.from(aggregated.entries())
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([productId, quantity]) => ({ productId, quantity }));

  return {
    restaurantId,
    items: normalizedItems,
    idempotencyKey,
    promotionId: promotionId || null,
    deliveryAddressId: deliveryAddressId || null,
    notes: typeof notes === "string" ? notes.trim() : "",
  };
}

function computeCanonicalOrderHash({
  customerUid,
  restaurantId,
  items,
  promotionId,
  deliveryAddressId,
  notes,
}) {
  return crypto
    .createHash("sha256")
    .update(
      JSON.stringify({
        customerUid,
        restaurantId,
        items,
        promotionId: promotionId || null,
        deliveryAddressId: deliveryAddressId || null,
        notes: typeof notes === "string" ? notes : "",
      })
    )
    .digest("hex");
}

function toEpochMs(value) {
  if (!value) return null;
  if (value instanceof Date) return value.getTime();
  if (typeof value.toMillis === "function") return value.toMillis();
  if (typeof value.seconds === "number") return value.seconds * 1000;
  if (typeof value === "number" && Number.isFinite(value)) return value;
  return null;
}

/**
 * Avalia e calcula o desconto autoritativo da promoção no servidor.
 * Bloqueia qualquer promoção sem regras financeiras válidas, fora das condições
 * de elegibilidade/validade ou de modalidade não implementada.
 */
function evaluatePromotionDiscount({
  promo,
  restaurantId,
  itemsSnapshot,
  subtotalCents,
  referenceTimeMs = Date.now(),
}) {
  if (!promo || promo.isActive !== true) {
    throw new BackendError("failed-precondition", "Promoção expirada ou inativa.");
  }

  const startsAtMs = toEpochMs(promo.startsAt);
  const endsAtMs = toEpochMs(promo.endsAt);
  if (startsAtMs !== null && referenceTimeMs < startsAtMs) {
    throw new BackendError("failed-precondition", "Promoção ainda não iniciou sua vigência.");
  }
  if (endsAtMs !== null && referenceTimeMs > endsAtMs) {
    throw new BackendError("failed-precondition", "Promoção fora do período de validade.");
  }

  if (promo.targetRestaurantId && promo.targetRestaurantId !== restaurantId) {
    throw new BackendError(
      "failed-precondition",
      "Promoção não é válida para este restaurante."
    );
  }

  if (promo.minSubtotalCents !== undefined) {
    if (!Number.isInteger(promo.minSubtotalCents) || promo.minSubtotalCents < 0) {
      throw new BackendError(
        "failed-precondition",
        "Promoção com regra financeira inválida (minSubtotalCents)."
      );
    }
    if (subtotalCents < promo.minSubtotalCents) {
      throw new BackendError(
        "failed-precondition",
        "Pedido não atinge o valor mínimo exigido pela promoção."
      );
    }
  }

  if (
    promo.maxDiscountCents !== undefined &&
    (!Number.isInteger(promo.maxDiscountCents) || promo.maxDiscountCents < 1)
  ) {
    throw new BackendError(
      "failed-precondition",
      "Promoção com limite financeiro inválido (maxDiscountCents)."
    );
  }

  const itemById = new Map(itemsSnapshot.map((it) => [it.productId, it]));
  let discountCents = 0;

  switch (promo.promotionType) {
    case "PERCENTAGE_DISCOUNT": {
      if (
        !Number.isInteger(promo.discountPercent) ||
        promo.discountPercent < 1 ||
        promo.discountPercent > 95
      ) {
        throw new BackendError(
          "failed-precondition",
          "Promoção PERCENTAGE_DISCOUNT sem percentual válido (1..95%)."
        );
      }

      let eligibleBaseCents = subtotalCents;
      if (promo.targetProductId) {
        const matched = itemById.get(promo.targetProductId);
        if (!matched) {
          throw new BackendError(
            "failed-precondition",
            "Promoção exige o produto alvo elegível no carrinho."
          );
        }
        if (
          promo.minProductQuantity !== undefined &&
          (!Number.isInteger(promo.minProductQuantity) ||
            matched.quantity < promo.minProductQuantity)
        ) {
          throw new BackendError(
            "failed-precondition",
            "Quantidade do produto elegível abaixo do mínimo da promoção."
          );
        }
        eligibleBaseCents = matched.lineTotalCents;
      }

      discountCents = Math.floor((eligibleBaseCents * promo.discountPercent) / 100);
      break;
    }

    case "SPECIAL_OFFER": {
      if (!isValidId(promo.targetRestaurantId) || promo.targetRestaurantId !== restaurantId) {
        throw new BackendError(
          "failed-precondition",
          "Promoção SPECIAL_OFFER exige vínculo válido com o restaurante."
        );
      }
      if (!isValidId(promo.targetProductId)) {
        throw new BackendError(
          "failed-precondition",
          "Promoção SPECIAL_OFFER sem produto elegível definido."
        );
      }
      if (
        !Number.isInteger(promo.specialOfferPriceCents) ||
        promo.specialOfferPriceCents < 1 ||
        promo.specialOfferPriceCents > 10000000
      ) {
        throw new BackendError(
          "failed-precondition",
          "Promoção SPECIAL_OFFER sem regra financeira válida (specialOfferPriceCents)."
        );
      }

      const matched = itemById.get(promo.targetProductId);
      if (!matched) {
        throw new BackendError(
          "failed-precondition",
          "Carrinho não contém o produto elegível da SPECIAL_OFFER."
        );
      }

      if (promo.specialOfferPriceCents >= matched.unitPriceCents) {
        throw new BackendError(
          "failed-precondition",
          "Preço da SPECIAL_OFFER não gera desconto válido sobre o preço oficial."
        );
      }

      let maxUnits = matched.quantity;
      if (promo.maxPromotionalUnits !== undefined) {
        if (
          !Number.isInteger(promo.maxPromotionalUnits) ||
          promo.maxPromotionalUnits < 1 ||
          promo.maxPromotionalUnits > 99
        ) {
          throw new BackendError(
            "failed-precondition",
            "Limite maxPromotionalUnits inválido na SPECIAL_OFFER."
          );
        }
        maxUnits = Math.min(matched.quantity, promo.maxPromotionalUnits);
      }

      const unitSavingCents = matched.unitPriceCents - promo.specialOfferPriceCents;
      discountCents = unitSavingCents * maxUnits;
      break;
    }

    case "COMBO": {
      if (!isValidId(promo.targetRestaurantId) || promo.targetRestaurantId !== restaurantId) {
        throw new BackendError(
          "failed-precondition",
          "Promoção COMBO exige vínculo válido com o restaurante."
        );
      }
      if (
        !Array.isArray(promo.comboItems) ||
        promo.comboItems.length < 1 ||
        promo.comboItems.length > 20 ||
        !Number.isInteger(promo.comboPriceCents) ||
        promo.comboPriceCents < 1 ||
        promo.comboPriceCents > 10000000
      ) {
        throw new BackendError(
          "failed-precondition",
          "Promoção COMBO sem regra financeira válida (comboItems e comboPriceCents obrigatórios)."
        );
      }

      const seenProducts = new Set();
      let regularComboUnitCostCents = 0;
      let maxComboSetsInCart = Infinity;

      for (const comboItem of promo.comboItems) {
        if (
          !isPlainObject(comboItem) ||
          !isValidId(comboItem.productId) ||
          !Number.isInteger(comboItem.requiredQuantity) ||
          comboItem.requiredQuantity < 1 ||
          comboItem.requiredQuantity > 20
        ) {
          throw new BackendError(
            "failed-precondition",
            "Definição de item inválida na promoção COMBO."
          );
        }
        if (seenProducts.has(comboItem.productId)) {
          throw new BackendError(
            "failed-precondition",
            "Promoção COMBO possui produto duplicado na composição."
          );
        }
        seenProducts.add(comboItem.productId);

        const cartItem = itemById.get(comboItem.productId);
        if (!cartItem || cartItem.quantity < comboItem.requiredQuantity) {
          throw new BackendError(
            "failed-precondition",
            "Carrinho não atende aos produtos e quantidades obrigatórias do COMBO."
          );
        }

        regularComboUnitCostCents += cartItem.unitPriceCents * comboItem.requiredQuantity;
        const possibleSets = Math.floor(cartItem.quantity / comboItem.requiredQuantity);
        if (possibleSets < maxComboSetsInCart) {
          maxComboSetsInCart = possibleSets;
        }
      }

      if (promo.comboPriceCents >= regularComboUnitCostCents) {
        throw new BackendError(
          "failed-precondition",
          "Preço do COMBO não oferece desconto válido sobre os itens individuais."
        );
      }

      let eligibleComboSets = maxComboSetsInCart;
      if (promo.maxCombosPerOrder !== undefined) {
        if (
          !Number.isInteger(promo.maxCombosPerOrder) ||
          promo.maxCombosPerOrder < 1 ||
          promo.maxCombosPerOrder > 10
        ) {
          throw new BackendError(
            "failed-precondition",
            "Limite maxCombosPerOrder inválido na promoção COMBO."
          );
        }
        eligibleComboSets = Math.min(maxComboSetsInCart, promo.maxCombosPerOrder);
      }

      const comboUnitDiscountCents = regularComboUnitCostCents - promo.comboPriceCents;
      discountCents = comboUnitDiscountCents * eligibleComboSets;
      break;
    }

    default:
      throw new BackendError(
        "failed-precondition",
        `Modalidade de promoção não suportada ou bloqueada no checkout: ${String(
          promo.promotionType
        )}`
      );
  }

  if (promo.maxDiscountCents !== undefined) {
    discountCents = Math.min(discountCents, promo.maxDiscountCents);
  }
  discountCents = Math.min(discountCents, subtotalCents);

  if (!Number.isInteger(discountCents) || discountCents < 1) {
    throw new BackendError(
      "failed-precondition",
      "Promoção não resultou em desconto válido aplicável ao pedido."
    );
  }

  return discountCents;
}

/**
 * Cria um pedido no servidor com cálculo financeiro autoritativo, validação de
 * disponibilidade de restaurante/produtos, prevenção de duplicidade e auditoria.
 */
async function createOrder(
  db,
  {
    auth,
    payload,
    now = new Date(),
    referenceTimeMs = Date.now(),
    orderId = `ord_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`,
  }
) {
  const customerUid = assertCallableAuth(auth, { requireVerifiedEmail: false });
  if (!isValidId(orderId)) {
    throw new BackendError("invalid-argument", "orderId gerado inválido.");
  }

  const normalized = normalizeAndValidateOrderPayload(payload);
  const requestHash = computeCanonicalOrderHash({
    customerUid,
    restaurantId: normalized.restaurantId,
    items: normalized.items,
    promotionId: normalized.promotionId,
    deliveryAddressId: normalized.deliveryAddressId,
    notes: normalized.notes,
  });

  const idemDocId = `${customerUid}__${normalized.idempotencyKey}`;
  const idemRef = db.collection(IDEMPOTENCY_COLLECTION).doc(idemDocId);
  const userRef = db.collection(USERS_COLLECTION).doc(customerUid);
  const restaurantRef = db.collection(RESTAURANTS_COLLECTION).doc(normalized.restaurantId);
  const addressRef = normalized.deliveryAddressId
    ? userRef.collection("addresses").doc(normalized.deliveryAddressId)
    : null;
  const promoRef = normalized.promotionId
    ? db.collection(PROMOTIONS_COLLECTION).doc(normalized.promotionId)
    : null;
  const productRefs = normalized.items.map((it) =>
    db.collection(PRODUCTS_COLLECTION).doc(it.productId)
  );

  return db.runTransaction(async (tx) => {
    const [idemSnap, userSnap, restSnap, addrSnap, promoSnap, ...productSnaps] =
      await Promise.all([
        tx.get(idemRef),
        tx.get(userRef),
        tx.get(restaurantRef),
        addressRef ? tx.get(addressRef) : Promise.resolve(null),
        promoRef ? tx.get(promoRef) : Promise.resolve(null),
        ...productRefs.map((ref) => tx.get(ref)),
      ]);

    if (idemSnap.exists) {
      const existingIdem = idemSnap.data();
      if (existingIdem.requestHash !== requestHash) {
        throw new BackendError(
          "already-exists",
          "idempotencyKey já utilizada para um pedido com dados ou observações diferentes."
        );
      }
      return {
        orderId: existingIdem.orderId,
        deduplicated: true,
        subtotalCents: existingIdem.subtotalCents,
        deliveryFeeCents: existingIdem.deliveryFeeCents,
        discountCents: existingIdem.discountCents,
        totalCents: existingIdem.totalCents,
      };
    }

    if (!userSnap.exists) {
      throw new BackendError(
        "failed-precondition",
        "Perfil de cliente não encontrado em /users."
      );
    }

    let addressSnapshot = null;
    if (addressRef) {
      if (!addrSnap || !addrSnap.exists) {
        throw new BackendError(
          "not-found",
          "Endereço de entrega não encontrado para este cliente."
        );
      }
      const a = addrSnap.data();
      addressSnapshot = {
        addressId: normalized.deliveryAddressId,
        street: a.street,
        complement: a.complement || "",
        neighborhood: a.neighborhood || "",
        city: a.city || "",
      };
    }

    if (!restSnap.exists) {
      throw new BackendError("not-found", "Restaurante não encontrado.");
    }
    const restData = restSnap.data();
    if (restData.isActive !== true || restData.isApproved !== true) {
      throw new BackendError(
        "failed-precondition",
        "Restaurante indisponível ou não aprovado para pedidos."
      );
    }
    if (restData.isOpenNow !== true) {
      throw new BackendError("failed-precondition", "Restaurante fechado no momento.");
    }

    let subtotalCents = 0;
    const itemsSnapshot = [];

    for (let i = 0; i < normalized.items.length; i += 1) {
      const reqItem = normalized.items[i];
      const pSnap = productSnaps[i];
      if (!pSnap.exists) {
        throw new BackendError("not-found", `Produto não encontrado: ${reqItem.productId}`);
      }
      const pData = pSnap.data();

      if (pData.restaurantId !== normalized.restaurantId) {
        throw new BackendError(
          "invalid-argument",
          `Produto ${reqItem.productId} não pertence ao restaurante informado.`
        );
      }
      if (
        pData.isActive !== true ||
        pData.isAvailable !== true ||
        pData.restaurantIsActive !== true ||
        pData.restaurantIsApproved !== true
      ) {
        throw new BackendError(
          "failed-precondition",
          `Produto indisponível para compra: ${pData.name || reqItem.productId}`
        );
      }
      if (!Number.isInteger(pData.priceCents) || pData.priceCents < 1 || pData.priceCents > 10000000) {
        throw new BackendError(
          "failed-precondition",
          `Preço oficial inválido para produto: ${reqItem.productId}`
        );
      }

      const lineTotalCents = pData.priceCents * reqItem.quantity;
      subtotalCents += lineTotalCents;
      itemsSnapshot.push({
        productId: reqItem.productId,
        name: pData.name,
        unitPriceCents: pData.priceCents,
        quantity: reqItem.quantity,
        lineTotalCents,
      });
    }

    let discountCents = 0;
    if (promoRef) {
      if (!promoSnap || !promoSnap.exists) {
        throw new BackendError("not-found", "Promoção informada não encontrada.");
      }
      discountCents = evaluatePromotionDiscount({
        promo: promoSnap.data(),
        restaurantId: normalized.restaurantId,
        itemsSnapshot,
        subtotalCents,
        referenceTimeMs: now instanceof Date ? now.getTime() : referenceTimeMs,
      });
    }

    const deliveryFeeCents =
      Number.isInteger(restData.deliveryFeeCents) && restData.deliveryFeeCents >= 0
        ? restData.deliveryFeeCents
        : 0;
    const totalCents = Math.max(0, subtotalCents - discountCents) + deliveryFeeCents;

    const orderRef = db.collection(ORDERS_COLLECTION).doc(orderId);
    const eventRef = orderRef.collection("events").doc("evt_created");
    const auditRef = db.collection(AUDIT_COLLECTION).doc(`audit_order_create_${orderId}`);

    const orderDoc = {
      customerId: customerUid,
      restaurantId: normalized.restaurantId,
      restaurantOwnerId: restData.ownerId,
      restaurantStaffUids: Array.isArray(restData.staffUids) ? restData.staffUids : [],
      status: "pending_confirmation",
      items: itemsSnapshot,
      ...(addressSnapshot ? { deliveryAddress: addressSnapshot } : {}),
      ...(normalized.promotionId ? { promotionId: normalized.promotionId } : {}),
      ...(normalized.notes ? { customerNotes: normalized.notes } : {}),
      subtotalCents,
      deliveryFeeCents,
      discountCents,
      totalCents,
      idempotencyKey: normalized.idempotencyKey,
      createdAt: now,
      updatedAt: now,
    };

    tx.set(idemRef, {
      orderId,
      customerId: customerUid,
      requestHash,
      subtotalCents,
      deliveryFeeCents,
      discountCents,
      totalCents,
      createdAt: now,
    });
    tx.set(orderRef, orderDoc);
    tx.set(eventRef, {
      type: "ORDER_CREATED",
      actorUid: customerUid,
      status: "pending_confirmation",
      subtotalCents,
      deliveryFeeCents,
      discountCents,
      totalCents,
      createdAt: now,
    });
    tx.set(auditRef, {
      actorUid: customerUid,
      action: "CREATE_ORDER",
      targetCollection: ORDERS_COLLECTION,
      targetId: orderId,
      restaurantId: normalized.restaurantId,
      subtotalCents,
      deliveryFeeCents,
      discountCents,
      totalCents,
      idempotencyKey: normalized.idempotencyKey,
      createdAt: now,
    });

    return {
      orderId,
      deduplicated: false,
      subtotalCents,
      deliveryFeeCents,
      discountCents,
      totalCents,
    };
  });
}

module.exports = {
  createOrder,
  computeCanonicalOrderHash,
  evaluatePromotionDiscount,
};
