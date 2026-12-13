const crypto = require("node:crypto");
const {
  BackendError,
  isValidId,
  isPlainObject,
  assertCallableAuth,
  generateAuditLogId,
} = require("./errors");

/**
 * Módulo transacional de governança administrativa para Cloud Functions (Admin SDK)
 * e execução verificada no Firestore Emulator.
 *
 * Garantias:
 * 1. Autenticação obrigatória via request.auth (nunca confia em actorUid enviado no payload).
 * 2. Exige email_verified == true e registro ativo com level=='master' e rank==0.
 * 3. Valida estritamente todos os campos da hierarquia administrativa.
 * 4. Bloqueia remoção, desativação ou rebaixamento do último ADM Master ativo,
 *    inclusive em chamadas concorrentes, via bloqueio otimista em /system_governance/admin_masters.
 * 5. Registra todas as alterações de forma imutável em /audit_logs dentro da mesma transação.
 * 6. Inicialização do primeiro ADM Master protegida por trava única atômica (one-time bootstrap).
 */

const GOVERNANCE_COLLECTION = "system_governance";
const GOVERNANCE_DOC_ID = "admin_masters";
const BOOTSTRAP_LOCK_DOC_ID = "master_bootstrap_lock";
const ADMINS_COLLECTION = "administrators";
const AUDIT_COLLECTION = "audit_logs";

const ALLOWED_ADMIN_MUTATION_KEYS = new Set([
  "email",
  "displayName",
  "level",
  "rank",
  "roleLabel",
  "isActive",
  "permissions",
]);

class GovernanceError extends BackendError {}

function isMasterActive(adminData) {
  return Boolean(
    adminData &&
      adminData.isActive === true &&
      adminData.level === "master" &&
      adminData.rank === 0
  );
}

function isMasterRecord(adminData) {
  return Boolean(
    adminData &&
      (adminData.level === "master" || adminData.rank === 0)
  );
}

function validatePermissionList(permissions) {
  if (!Array.isArray(permissions) || permissions.length > 15) {
    throw new GovernanceError(
      "invalid-argument",
      "permissions deve ser uma lista com no máximo 15 permissões individuais."
    );
  }
  for (let i = 0; i < permissions.length; i += 1) {
    const p = permissions[i];
    if (
      typeof p !== "string" ||
      p.length < 3 ||
      p.length > 60 ||
      !/^[a-z0-9_]+\.[a-z0-9_]+$/.test(p)
    ) {
      throw new GovernanceError(
        "invalid-argument",
        `Permissão inválida no índice ${i}: ${String(p)}`
      );
    }
  }
  return [...new Set(permissions)];
}

function validateAndSanitizeAdminPayload(nextData, existingTarget) {
  if (!isPlainObject(nextData) || Object.keys(nextData).length === 0) {
    throw new GovernanceError("invalid-argument", "nextData deve ser um objeto não vazio.");
  }

  for (const key of Object.keys(nextData)) {
    if (!ALLOWED_ADMIN_MUTATION_KEYS.has(key)) {
      throw new GovernanceError(
        "invalid-argument",
        `Campo não permitido na mutação administrativa: ${key}`
      );
    }
  }

  const merged = {
    ...(existingTarget || {}),
    ...nextData,
  };

  if (typeof merged.email !== "string" || merged.email.length < 3 || merged.email.length > 254) {
    throw new GovernanceError("invalid-argument", "email administrativo inválido.");
  }
  if (
    typeof merged.displayName !== "string" ||
    merged.displayName.length < 2 ||
    merged.displayName.length > 120
  ) {
    throw new GovernanceError("invalid-argument", "displayName administrativo inválido.");
  }
  if (
    typeof merged.level !== "string" ||
    merged.level.length < 2 ||
    merged.level.length > 50 ||
    !/^[a-z][a-z0-9_\-]*$/.test(merged.level)
  ) {
    throw new GovernanceError("invalid-argument", "level administrativo inválido.");
  }
  if (!Number.isInteger(merged.rank)) {
    throw new GovernanceError("invalid-argument", "rank deve ser um inteiro.");
  }
  if (merged.level === "master" && merged.rank !== 0) {
    throw new GovernanceError("invalid-argument", "Nível master exige rank == 0.");
  }
  if (merged.level !== "master" && (merged.rank < 1 || merged.rank > 1000)) {
    throw new GovernanceError(
      "invalid-argument",
      "Níveis subordinados exigem rank inteiro entre 1 e 1000."
    );
  }
  if (
    merged.roleLabel !== undefined &&
    (typeof merged.roleLabel !== "string" ||
      merged.roleLabel.length < 2 ||
      merged.roleLabel.length > 80)
  ) {
    throw new GovernanceError("invalid-argument", "roleLabel inválido.");
  }
  if (typeof merged.isActive !== "boolean") {
    throw new GovernanceError("invalid-argument", "isActive deve ser booleano.");
  }

  merged.permissions = validatePermissionList(merged.permissions ?? []);
  return merged;
}

/**
 * Inicialização única (one-time bootstrap) do primeiro ADM Master.
 * Verifica dentro da própria transação:
 * 1. Trava permanente /system_governance/admin_masters e /system_governance/master_bootstrap_lock.
 * 2. Ausência de qualquer registro Master preexistente (level=='master' ou rank==0,
 *    ativo ou inativo) em /administrators — sem depender do CLI.
 */
async function bootstrapFirstAdmMaster(
  db,
  { uid, email, displayName, roleLabel = "ADM Master", now = new Date() }
) {
  if (!isValidId(uid)) {
    throw new GovernanceError("invalid-argument", "UID inválido para o primeiro ADM Master.");
  }
  if (typeof email !== "string" || email.length < 3 || email.length > 254) {
    throw new GovernanceError("invalid-argument", "E-mail inválido para o primeiro ADM Master.");
  }
  if (typeof displayName !== "string" || displayName.length < 2 || displayName.length > 120) {
    throw new GovernanceError("invalid-argument", "Nome inválido para o primeiro ADM Master.");
  }

  const governanceRef = db.collection(GOVERNANCE_COLLECTION).doc(GOVERNANCE_DOC_ID);
  const lockRef = db.collection(GOVERNANCE_COLLECTION).doc(BOOTSTRAP_LOCK_DOC_ID);
  const masterRef = db.collection(ADMINS_COLLECTION).doc(uid);
  const auditRef = db.collection(AUDIT_COLLECTION).doc(`audit_bootstrap_master_${uid}`);

  const masterByLevelQuery = db
    .collection(ADMINS_COLLECTION)
    .where("level", "==", "master")
    .limit(5);
  const masterByRankQuery = db
    .collection(ADMINS_COLLECTION)
    .where("rank", "==", 0)
    .limit(5);

  // Coleta prévia para SDK Web/Emulator (que não aceita Query direto em tx.get);
  // cada documento encontrado é travado e revalidado via tx.get(docRef) dentro da transação.
  const [preLevelSnap, preRankSnap] = await Promise.all([
    masterByLevelQuery.get(),
    masterByRankQuery.get(),
  ]);
  const candidateIds = [
    ...new Set([
      ...preLevelSnap.docs.map((d) => d.id),
      ...preRankSnap.docs.map((d) => d.id),
    ]),
  ];

  return db.runTransaction(async (tx) => {
    const reads = [
      tx.get(governanceRef),
      tx.get(lockRef),
      tx.get(masterRef),
      ...candidateIds.map((id) => tx.get(db.collection(ADMINS_COLLECTION).doc(id))),
    ];

    // No Admin SDK oficial (produção), consulta transacional direta nas queries de Master
    const supportsTxQuery = typeof tx.getAll === "function";
    if (supportsTxQuery) {
      reads.push(tx.get(masterByLevelQuery), tx.get(masterByRankQuery));
    }

    const snaps = await Promise.all(reads);
    const govSnap = snaps[0];
    const lockSnap = snaps[1];
    const targetSnap = snaps[2];
    const candidateSnaps = snaps.slice(3, 3 + candidateIds.length);
    const txQuerySnaps = supportsTxQuery ? snaps.slice(3 + candidateIds.length) : [];

    if (govSnap.exists || lockSnap.exists) {
      throw new GovernanceError(
        "already-exists",
        "Bootstrap já concluído. Não é permitido reinicializar o primeiro ADM Master."
      );
    }

    if (targetSnap.exists) {
      throw new GovernanceError(
        "already-exists",
        "Já existe um documento administrativo para este UID."
      );
    }

    for (const cSnap of candidateSnaps) {
      if (cSnap.exists && isMasterRecord(cSnap.data())) {
        throw new GovernanceError(
          "already-exists",
          "Já existe um administrador Master (ativo ou preexistente) cadastrado no sistema."
        );
      }
    }

    for (const qSnap of txQuerySnaps) {
      if (!qSnap.empty) {
        throw new GovernanceError(
          "already-exists",
          "Já existe um administrador Master (ativo ou preexistente) cadastrado no sistema."
        );
      }
    }

    const masterDoc = {
      uid,
      email: email.trim().toLowerCase(),
      displayName: displayName.trim(),
      level: "master",
      rank: 0,
      roleLabel,
      isActive: true,
      permissions: ["system.all"],
      createdAt: now,
      updatedAt: now,
    };

    tx.set(masterRef, masterDoc);
    tx.set(governanceRef, {
      activeMasterUids: [uid],
      version: 1,
      initialized: true,
      bootstrappedByUid: uid,
      lastActorUid: uid,
      createdAt: now,
      updatedAt: now,
    });
    tx.set(lockRef, {
      initialized: true,
      firstMasterUid: uid,
      createdAt: now,
    });
    tx.set(auditRef, {
      actorUid: uid,
      action: "BOOTSTRAP_FIRST_ADM_MASTER",
      targetCollection: ADMINS_COLLECTION,
      targetId: uid,
      governanceVersion: 1,
      activeMasterCount: 1,
      createdAt: now,
    });

    return {
      masterUid: uid,
      governanceVersion: 1,
      activeMasterUids: [uid],
    };
  });
}

/**
 * Variante protegida por segredo de servidor (para ambientes sem acesso direto ao shell),
 * exigindo Firebase Auth com e-mail verificado correspondente a expectedEmail e token em timingSafeEqual.
 */
async function bootstrapFirstAdmMasterFromCallable(
  db,
  { auth, bootstrapSecret, expectedSecret, expectedEmail, displayName, now = new Date() }
) {
  const uid = assertCallableAuth(auth, { requireVerifiedEmail: true });

  if (
    typeof expectedSecret !== "string" ||
    expectedSecret.length < 16 ||
    typeof expectedEmail !== "string" ||
    expectedEmail.length < 3
  ) {
    throw new GovernanceError(
      "failed-precondition",
      "Bootstrap via callable desabilitado por ausência de configuração segura no servidor."
    );
  }

  const callerEmail = String(auth.token?.email || "").trim().toLowerCase();
  if (callerEmail !== expectedEmail.trim().toLowerCase()) {
    throw new GovernanceError(
      "permission-denied",
      "E-mail autenticado não autorizado para inicialização do primeiro ADM Master."
    );
  }

  const providedBuf = Buffer.from(String(bootstrapSecret || ""), "utf8");
  const expectedBuf = Buffer.from(expectedSecret, "utf8");
  if (
    providedBuf.length !== expectedBuf.length ||
    !crypto.timingSafeEqual(providedBuf, expectedBuf)
  ) {
    throw new GovernanceError("permission-denied", "Segredo de bootstrap inválido.");
  }

  return bootstrapFirstAdmMaster(db, {
    uid,
    email: callerEmail,
    displayName: displayName || auth.token?.name || "ADM Master",
    now,
  });
}

/**
 * Atualiza ou cria um administrador de forma transacional.
 * Exige contexto autenticado de um ADM Master ativo com e-mail verificado.
 * Bloqueia remoção/desativação/rebaixamento do último ADM Master ativo.
 */
async function updateAdminHierarchyTransaction(
  db,
  {
    auth,
    targetAdminId,
    nextData,
    now = new Date(),
    auditLogId = generateAuditLogId("audit_admin_upd"),
  }
) {
  const actorUid = assertCallableAuth(auth, { requireVerifiedEmail: true });
  if (!isValidId(targetAdminId)) {
    throw new GovernanceError("invalid-argument", "targetAdminId inválido.");
  }
  if (!isValidId(auditLogId)) {
    throw new GovernanceError("invalid-argument", "auditLogId inválido.");
  }

  const governanceRef = db.collection(GOVERNANCE_COLLECTION).doc(GOVERNANCE_DOC_ID);
  const actorRef = db.collection(ADMINS_COLLECTION).doc(actorUid);
  const targetRef = db.collection(ADMINS_COLLECTION).doc(targetAdminId);
  const auditRef = db.collection(AUDIT_COLLECTION).doc(auditLogId);

  return db.runTransaction(async (tx) => {
    const [govSnap, actorSnap, targetSnap] = await Promise.all([
      tx.get(governanceRef),
      tx.get(actorRef),
      tx.get(targetRef),
    ]);

    if (!actorSnap.exists || !isMasterActive(actorSnap.data())) {
      throw new GovernanceError(
        "permission-denied",
        "Apenas um ADM Master ativo pode alterar a hierarquia administrativa."
      );
    }

    if (!govSnap.exists) {
      throw new GovernanceError(
        "failed-precondition",
        "Registro de governança (/system_governance/admin_masters) não inicializado."
      );
    }

    const govData = govSnap.data();
    const currentMasters = Array.isArray(govData.activeMasterUids)
      ? [...new Set(govData.activeMasterUids)]
      : [];

    if (!currentMasters.includes(actorUid)) {
      throw new GovernanceError(
        "permission-denied",
        "ADM Master solicitante não consta como ativo na governança do sistema."
      );
    }

    const existingTarget = targetSnap.exists ? targetSnap.data() : null;
    const validatedMerged = validateAndSanitizeAdminPayload(nextData, existingTarget);

    const mergedTarget = {
      ...validatedMerged,
      uid: targetAdminId,
      createdAt: existingTarget?.createdAt || now,
      updatedAt: now,
    };

    const willTargetBeActiveMaster = isMasterActive(mergedTarget);
    const nextMasters = willTargetBeActiveMaster
      ? [...new Set([...currentMasters, targetAdminId])]
      : currentMasters.filter((uid) => uid !== targetAdminId);

    if (nextMasters.length < 1) {
      throw new GovernanceError(
        "failed-precondition",
        "Não é permitido desativar ou rebaixar o último ADM Master ativo."
      );
    }

    const nextVersion = (typeof govData.version === "number" ? govData.version : 0) + 1;

    tx.set(targetRef, mergedTarget);
    tx.set(governanceRef, {
      ...govData,
      activeMasterUids: nextMasters,
      version: nextVersion,
      lastActorUid: actorUid,
      updatedAt: now,
    });
    tx.set(auditRef, {
      actorUid,
      action: existingTarget ? "UPDATE_ADMIN_HIERARCHY" : "CREATE_ADMIN_HIERARCHY",
      targetCollection: ADMINS_COLLECTION,
      targetId: targetAdminId,
      previousLevel: existingTarget?.level || null,
      previousRank: existingTarget?.rank ?? null,
      previousActive: existingTarget?.isActive ?? null,
      newLevel: mergedTarget.level,
      newRank: mergedTarget.rank,
      newActive: mergedTarget.isActive,
      governanceVersion: nextVersion,
      activeMasterCount: nextMasters.length,
      createdAt: now,
    });

    return {
      targetId: targetAdminId,
      governanceVersion: nextVersion,
      activeMasterUids: nextMasters,
    };
  });
}

/**
 * Remove um administrador de forma transacional.
 * Exige contexto autenticado de um ADM Master ativo com e-mail verificado.
 * Bloqueia a remoção do último ADM Master ativo, inclusive em chamadas concorrentes.
 */
async function removeAdminTransaction(
  db,
  {
    auth,
    targetAdminId,
    now = new Date(),
    auditLogId = generateAuditLogId("audit_admin_del"),
  }
) {
  const actorUid = assertCallableAuth(auth, { requireVerifiedEmail: true });
  if (!isValidId(targetAdminId)) {
    throw new GovernanceError("invalid-argument", "targetAdminId inválido.");
  }
  if (!isValidId(auditLogId)) {
    throw new GovernanceError("invalid-argument", "auditLogId inválido.");
  }

  const governanceRef = db.collection(GOVERNANCE_COLLECTION).doc(GOVERNANCE_DOC_ID);
  const actorRef = db.collection(ADMINS_COLLECTION).doc(actorUid);
  const targetRef = db.collection(ADMINS_COLLECTION).doc(targetAdminId);
  const auditRef = db.collection(AUDIT_COLLECTION).doc(auditLogId);

  return db.runTransaction(async (tx) => {
    const [govSnap, actorSnap, targetSnap] = await Promise.all([
      tx.get(governanceRef),
      tx.get(actorRef),
      tx.get(targetRef),
    ]);

    if (!actorSnap.exists || !isMasterActive(actorSnap.data())) {
      throw new GovernanceError(
        "permission-denied",
        "Apenas um ADM Master ativo pode remover administradores."
      );
    }

    if (!govSnap.exists) {
      throw new GovernanceError(
        "failed-precondition",
        "Registro de governança (/system_governance/admin_masters) não inicializado."
      );
    }

    const govData = govSnap.data();
    const currentMasters = Array.isArray(govData.activeMasterUids)
      ? [...new Set(govData.activeMasterUids)]
      : [];

    if (!currentMasters.includes(actorUid)) {
      throw new GovernanceError(
        "permission-denied",
        "ADM Master solicitante não consta como ativo na governança do sistema."
      );
    }

    if (!targetSnap.exists) {
      throw new GovernanceError("not-found", "Administrador alvo não encontrado.");
    }

    const existingTarget = targetSnap.data();
    const nextMasters = currentMasters.filter((uid) => uid !== targetAdminId);
    if (nextMasters.length < 1) {
      throw new GovernanceError(
        "failed-precondition",
        "Não é permitido remover o último ADM Master ativo."
      );
    }

    const nextVersion = (typeof govData.version === "number" ? govData.version : 0) + 1;

    tx.delete(targetRef);
    tx.set(governanceRef, {
      ...govData,
      activeMasterUids: nextMasters,
      version: nextVersion,
      lastActorUid: actorUid,
      updatedAt: now,
    });
    tx.set(auditRef, {
      actorUid,
      action: "DELETE_ADMIN",
      targetCollection: ADMINS_COLLECTION,
      targetId: targetAdminId,
      deletedLevel: existingTarget.level,
      deletedRank: existingTarget.rank,
      governanceVersion: nextVersion,
      activeMasterCount: nextMasters.length,
      createdAt: now,
    });

    return {
      deletedId: targetAdminId,
      governanceVersion: nextVersion,
      activeMasterUids: nextMasters,
    };
  });
}

module.exports = {
  GovernanceError,
  isMasterActive,
  bootstrapFirstAdmMaster,
  bootstrapFirstAdmMasterFromCallable,
  updateAdminHierarchyTransaction,
  removeAdminTransaction,
};
