/**
 * Erros padronizados e validadores de autenticação/autorização para o backend TAZZI FOOD.
 * Compatível com Firebase Cloud Functions v2 (HttpsError codes) e testes no Emulator.
 */

class BackendError extends Error {
  constructor(code, message, details = undefined) {
    super(message);
    this.name = "BackendError";
    this.code = code;
    if (details !== undefined) {
      this.details = details;
    }
  }
}

function isValidId(value) {
  return (
    typeof value === "string" &&
    value.length >= 1 &&
    value.length <= 128 &&
    /^[a-zA-Z0-9_\-]+$/.test(value)
  );
}

function isPlainObject(value) {
  return Boolean(value) && typeof value === "object" && !Array.isArray(value);
}

/**
 * Garante que a chamada foi autenticada pelo Firebase Auth (contexto request.auth).
 * Nunca aceita UID enviado no payload pelo cliente.
 */
function assertCallableAuth(auth, { requireVerifiedEmail = false } = {}) {
  if (!auth || typeof auth.uid !== "string" || !isValidId(auth.uid)) {
    throw new BackendError(
      "unauthenticated",
      "Autenticação Firebase obrigatória para executar esta operação."
    );
  }
  if (requireVerifiedEmail && auth.token?.email_verified !== true) {
    throw new BackendError(
      "permission-denied",
      "Conta com e-mail verificado é obrigatória para operações administrativas."
    );
  }
  return auth.uid;
}

/**
 * Verifica no Firestore (dentro de transação) se o usuário autenticado é um
 * administrador ativo e possui a permissão exigida (ou ADM Master rank 0).
 */
async function assertAdminPermissionInTx(tx, db, actorUid, requiredPermission = null) {
  const adminRef = db.collection("administrators").doc(actorUid);
  const adminSnap = await tx.get(adminRef);

  if (!adminSnap.exists) {
    throw new BackendError(
      "permission-denied",
      "Usuário autenticado não possui registro administrativo."
    );
  }

  const adminData = adminSnap.data();
  if (!adminData || adminData.isActive !== true) {
    throw new BackendError(
      "permission-denied",
      "Conta administrativa inativa."
    );
  }

  const isMaster = adminData.level === "master" && adminData.rank === 0;
  if (requiredPermission === "MASTER_ONLY") {
    if (!isMaster) {
      throw new BackendError(
        "permission-denied",
        "Apenas um ADM Master ativo pode executar esta operação."
      );
    }
    return { adminData, isMaster: true };
  }

  if (requiredPermission) {
    const perms = Array.isArray(adminData.permissions) ? adminData.permissions : [];
    if (!isMaster && !perms.includes(requiredPermission)) {
      throw new BackendError(
        "permission-denied",
        `Administrador não possui a permissão obrigatória: ${requiredPermission}.`
      );
    }
  }

  return { adminData, isMaster };
}

/**
 * Verifica fora de transação (para operações multi-lote, como sincronização >500 docs)
 * se o usuário autenticado é um administrador ativo com a permissão exigida.
 */
async function assertAdminPermission(db, actorUid, requiredPermission = null) {
  const adminSnap = await db.collection("administrators").doc(actorUid).get();
  if (!adminSnap.exists) {
    throw new BackendError(
      "permission-denied",
      "Usuário autenticado não possui registro administrativo."
    );
  }

  const adminData = adminSnap.data();
  if (!adminData || adminData.isActive !== true) {
    throw new BackendError(
      "permission-denied",
      "Conta administrativa inativa."
    );
  }

  const isMaster = adminData.level === "master" && adminData.rank === 0;
  if (requiredPermission === "MASTER_ONLY" && !isMaster) {
    throw new BackendError(
      "permission-denied",
      "Apenas um ADM Master ativo pode executar esta operação."
    );
  }

  if (requiredPermission && requiredPermission !== "MASTER_ONLY") {
    const perms = Array.isArray(adminData.permissions) ? adminData.permissions : [];
    if (!isMaster && !perms.includes(requiredPermission)) {
      throw new BackendError(
        "permission-denied",
        `Administrador não possui a permissão obrigatória: ${requiredPermission}.`
      );
    }
  }

  return { adminData, isMaster };
}

function generateAuditLogId(prefix = "audit") {
  const rand = Math.random().toString(36).slice(2, 10);
  return `${prefix}_${Date.now()}_${rand}`;
}

module.exports = {
  BackendError,
  isValidId,
  isPlainObject,
  assertCallableAuth,
  assertAdminPermissionInTx,
  assertAdminPermission,
  generateAuditLogId,
};
