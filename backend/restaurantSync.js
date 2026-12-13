const {
  BackendError,
  isValidId,
  assertCallableAuth,
  assertAdminPermission,
  generateAuditLogId,
} = require("./errors");

/**
 * Sincronização síncrona e bloqueio imediato de catálogo (/restaurants <-> /products).
 *
 * Garantia de bloqueio imediato durante execução (mesmo com >500 produtos):
 * - Na desativação ou reprovação (`isActive === false || isApproved === false`), a Fase 0
 *   executa uma transação atômica ANTES de iniciar os lotes de produtos:
 *   1. Atualiza /restaurants/{id} para isActive/isApproved/isOpenNow=false.
 *   2. Incrementa `activeDeactivationCount` em /system_catalog/visibility.
 * - Com isso, no exato instante da Fase 0 (0ms, independente de 500 ou 50.000 produtos):
 *   - Consultas por restaurante (`where("restaurantId", "==", id)`) e leituras `get` em
 *     /products são bloqueadas ao vivo por `isRestaurantPubliclyVisible(restaurantId)`.
 *   - Listagens globais de /products são bloqueadas imediatamente por `isCatalogGlobalListOpen()`
 *     até que 100% dos lotes de 450 produtos concluam e liberem o contador.
 *   - `createOrder` recusa pedidos imediatamente pela leitura do restaurante.
 */

const RESTAURANTS_COLLECTION = "restaurants";
const PRODUCTS_COLLECTION = "products";
const AUDIT_COLLECTION = "audit_logs";
const CATALOG_LOCK_COLLECTION = "system_catalog";
const CATALOG_LOCK_DOC_ID = "visibility";
const BATCH_CHUNK_SIZE = 450;

async function propagateProductFlagsInBatches(
  db,
  { restaurantId, isActive, isApproved, now, onBatchCommitted = null }
) {
  let lastDoc = null;
  let totalSynced = 0;
  let batchCount = 0;

  while (true) {
    let query = db
      .collection(PRODUCTS_COLLECTION)
      .where("restaurantId", "==", restaurantId)
      .orderBy("__name__")
      .limit(BATCH_CHUNK_SIZE);

    if (lastDoc) {
      query = query.startAfter(lastDoc);
    }

    const snap = await query.get();
    if (snap.empty) {
      break;
    }

    const batch = db.batch();
    for (const docSnap of snap.docs) {
      batch.update(docSnap.ref, {
        restaurantIsActive: isActive,
        restaurantIsApproved: isApproved,
        updatedAt: now,
      });
      totalSynced += 1;
    }

    await batch.commit();
    batchCount += 1;
    lastDoc = snap.docs[snap.docs.length - 1];

    if (typeof onBatchCommitted === "function") {
      await onBatchCommitted({
        batchIndex: batchCount,
        batchSize: snap.docs.length,
        totalSynced,
      });
    }

    if (snap.docs.length < BATCH_CHUNK_SIZE) {
      break;
    }
  }

  return { totalSynced, batchCount };
}

/**
 * Altera status público (`isActive` / `isApproved`) de um restaurante com bloqueio
 * imediato do catálogo na desativação/reprovação e sincronização em lotes de até 450 itens.
 */
async function setRestaurantPublicStatus(
  db,
  {
    auth,
    restaurantId,
    isActive,
    isApproved,
    reason = "",
    now = new Date(),
    auditLogId = generateAuditLogId("audit_rest_status"),
    onAfterPhase0Lock = null,
    onBatchCommitted = null,
  }
) {
  const actorUid = assertCallableAuth(auth, { requireVerifiedEmail: true });

  if (!isValidId(restaurantId)) {
    throw new BackendError("invalid-argument", "restaurantId inválido.");
  }
  if (typeof isActive !== "boolean" || typeof isApproved !== "boolean") {
    throw new BackendError(
      "invalid-argument",
      "isActive e isApproved devem ser booleanos explícitos."
    );
  }
  if (typeof reason !== "string" || reason.length > 300) {
    throw new BackendError("invalid-argument", "reason inválido.");
  }
  if (!isValidId(auditLogId)) {
    throw new BackendError("invalid-argument", "auditLogId inválido.");
  }

  await assertAdminPermission(db, actorUid, "restaurants.write");

  const restaurantRef = db.collection(RESTAURANTS_COLLECTION).doc(restaurantId);
  const visibilityRef = db.collection(CATALOG_LOCK_COLLECTION).doc(CATALOG_LOCK_DOC_ID);
  const auditRef = db.collection(AUDIT_COLLECTION).doc(auditLogId);
  const isDeactivatingOrUnapproving = isActive === false || isApproved === false;

  if (isDeactivatingOrUnapproving) {
    // FASE 0 (atômica antes dos lotes): trava /restaurants/{id} e /system_catalog/visibility
    const prevSnapshot = await db.runTransaction(async (tx) => {
      const [restSnap, visSnap] = await Promise.all([
        tx.get(restaurantRef),
        tx.get(visibilityRef),
      ]);
      if (!restSnap.exists) {
        throw new BackendError("not-found", "Restaurante não encontrado.");
      }

      const prev = restSnap.data();
      const visData = visSnap.exists ? visSnap.data() : { activeDeactivationCount: 0, lockedRestaurantIds: [] };
      const nextCount =
        (Number.isInteger(visData.activeDeactivationCount) ? visData.activeDeactivationCount : 0) + 1;
      const prevLocked = Array.isArray(visData.lockedRestaurantIds) ? visData.lockedRestaurantIds : [];
      const nextLocked = [...new Set([...prevLocked, restaurantId])];

      tx.update(restaurantRef, {
        isActive,
        isApproved,
        isOpenNow: false,
        updatedAt: now,
      });
      tx.set(visibilityRef, {
        activeDeactivationCount: nextCount,
        lockedRestaurantIds: nextLocked,
        updatedAt: now,
      });

      return {
        previousIsActive: prev.isActive,
        previousIsApproved: prev.isApproved,
      };
    });

    if (typeof onAfterPhase0Lock === "function") {
      await onAfterPhase0Lock({ restaurantId, isActive, isApproved });
    }

    // FASES 1..N: propaga em lotes <= 450 (suporta >500 produtos sem estourar WriteBatch)
    const { totalSynced, batchCount } = await propagateProductFlagsInBatches(db, {
      restaurantId,
      isActive,
      isApproved,
      now,
      onBatchCommitted,
    });

    // FASE FINAL: libera trava global somente após 100% dos produtos sincronizados + auditoria
    await db.runTransaction(async (tx) => {
      const visSnap = await tx.get(visibilityRef);
      const visData = visSnap.exists ? visSnap.data() : { activeDeactivationCount: 1, lockedRestaurantIds: [] };
      const currentCount = Number.isInteger(visData.activeDeactivationCount)
        ? visData.activeDeactivationCount
        : 1;
      const nextCount = Math.max(0, currentCount - 1);
      const prevLocked = Array.isArray(visData.lockedRestaurantIds) ? visData.lockedRestaurantIds : [];
      const nextLocked = prevLocked.filter((id) => id !== restaurantId);

      tx.set(visibilityRef, {
        activeDeactivationCount: nextCount,
        lockedRestaurantIds: nextLocked,
        updatedAt: now,
      });
      tx.set(auditRef, {
        actorUid,
        action: "SET_RESTAURANT_PUBLIC_STATUS",
        targetCollection: RESTAURANTS_COLLECTION,
        targetId: restaurantId,
        previousIsActive: prevSnapshot.previousIsActive,
        previousIsApproved: prevSnapshot.previousIsApproved,
        newIsActive: isActive,
        newIsApproved: isApproved,
        reason,
        syncedProductCount: totalSynced,
        batchCount,
        createdAt: now,
      });
    });

    return {
      restaurantId,
      isActive,
      isApproved,
      syncedProductCount: totalSynced,
      batchCount,
      auditLogId,
    };
  }

  // Reativação / aprovação: primeiro sincroniza produtos, depois libera o restaurante atomicamente
  const initialSnap = await restaurantRef.get();
  if (!initialSnap.exists) {
    throw new BackendError("not-found", "Restaurante não encontrado.");
  }

  const { totalSynced, batchCount } = await propagateProductFlagsInBatches(db, {
    restaurantId,
    isActive,
    isApproved,
    now,
    onBatchCommitted,
  });

  await db.runTransaction(async (tx) => {
    const restSnap = await tx.get(restaurantRef);
    if (!restSnap.exists) {
      throw new BackendError("not-found", "Restaurante não encontrado.");
    }
    const prev = restSnap.data();

    tx.update(restaurantRef, {
      isActive,
      isApproved,
      updatedAt: now,
    });
    tx.set(auditRef, {
      actorUid,
      action: "SET_RESTAURANT_PUBLIC_STATUS",
      targetCollection: RESTAURANTS_COLLECTION,
      targetId: restaurantId,
      previousIsActive: prev.isActive,
      previousIsApproved: prev.isApproved,
      newIsActive: isActive,
      newIsApproved: isApproved,
      reason,
      syncedProductCount: totalSynced,
      batchCount,
      createdAt: now,
    });
  });

  return {
    restaurantId,
    isActive,
    isApproved,
    syncedProductCount: totalSynced,
    batchCount,
    auditLogId,
  };
}

/**
 * Reconciliação defensiva (fallback para alterações administrativas diretas fora de callable).
 */
async function reconcileRestaurantProductsFallback(
  db,
  { restaurantId, afterData, triggerEventId, now = new Date() }
) {
  if (!isValidId(restaurantId) || !afterData) {
    return { reconciled: false, reason: "invalid-input" };
  }

  let lastDoc = null;
  let updatedCount = 0;

  while (true) {
    let query = db
      .collection(PRODUCTS_COLLECTION)
      .where("restaurantId", "==", restaurantId)
      .orderBy("__name__")
      .limit(BATCH_CHUNK_SIZE);

    if (lastDoc) {
      query = query.startAfter(lastDoc);
    }

    const snap = await query.get();
    if (snap.empty) {
      break;
    }

    const batch = db.batch();
    let dirtyInBatch = 0;

    for (const docSnap of snap.docs) {
      const p = docSnap.data();
      if (
        p.restaurantIsActive !== afterData.isActive ||
        p.restaurantIsApproved !== afterData.isApproved ||
        p.restaurantOwnerId !== afterData.ownerId
      ) {
        batch.update(docSnap.ref, {
          restaurantIsActive: afterData.isActive,
          restaurantIsApproved: afterData.isApproved,
          restaurantOwnerId: afterData.ownerId,
          restaurantStaffUids: Array.isArray(afterData.staffUids) ? afterData.staffUids : [],
          updatedAt: now,
        });
        dirtyInBatch += 1;
        updatedCount += 1;
      }
    }

    if (dirtyInBatch > 0) {
      await batch.commit();
    }

    if (snap.docs.length < BATCH_CHUNK_SIZE) {
      break;
    }
    lastDoc = snap.docs[snap.docs.length - 1];
  }

  if (updatedCount > 0 && triggerEventId) {
    await db
      .collection(AUDIT_COLLECTION)
      .doc(`audit_reconcile_${triggerEventId}`)
      .set({
        actorUid: "system_reconciler",
        action: "RECONCILE_RESTAURANT_PRODUCTS",
        targetCollection: RESTAURANTS_COLLECTION,
        targetId: restaurantId,
        reconciledCount: updatedCount,
        createdAt: now,
      });
  }

  return { reconciled: true, updatedCount };
}

module.exports = {
  BATCH_CHUNK_SIZE,
  setRestaurantPublicStatus,
  reconcileRestaurantProductsFallback,
};
