#!/usr/bin/env node
/**
 * Procedimento CLI seguro (offline / Admin SDK via IAM) para inicialização do
 * primeiro ADM Master do TAZZI FOOD.
 *
 * Requisitos:
 * - Credenciais administrativas GCP (GOOGLE_APPLICATION_CREDENTIALS ou ADC com IAM).
 * - O usuário já deve existir no Firebase Authentication com emailVerified === true.
 * - Executa apenas uma única vez: após criar /system_governance/admin_masters,
 *   novas execuções são bloqueadas atomicamente pela transação.
 *
 * Uso:
 *   TAZZI_MASTER_UID="<uid_real_firebase_auth>" \
 *   TAZZI_MASTER_NAME="Nome do Responsável" \
 *   node backend/bootstrapMasterCli.js
 */

const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");
const { bootstrapFirstAdmMaster } = require("./adminGovernance");

async function main() {
  const uid = process.env.TAZZI_MASTER_UID;
  const customName = process.env.TAZZI_MASTER_NAME;
  const projectId = process.env.GOOGLE_CLOUD_PROJECT || "tazzi-food";

  if (!uid) {
    console.error("Erro: defina TAZZI_MASTER_UID com o UID do Firebase Authentication.");
    process.exit(1);
  }

  initializeApp({
    credential: applicationDefault(),
    projectId,
  });

  const authClient = getAuth();
  const db = getFirestore();

  // Confirma existência e e-mail verificado diretamente no Firebase Authentication
  const userRecord = await authClient.getUser(uid);
  if (!userRecord.email || userRecord.emailVerified !== true) {
    console.error(
      "Erro: o usuário alvo precisa possuir um e-mail verificado no Firebase Authentication."
    );
    process.exit(1);
  }

  // Verificação prévia de segurança: não deve existir nenhum ADM Master prévio
  const existingMasterSnap = await db
    .collection("administrators")
    .where("level", "==", "master")
    .limit(1)
    .get();
  if (!existingMasterSnap.empty) {
    console.error("Erro: já existe pelo menos um ADM Master cadastrado.");
    process.exit(1);
  }

  const result = await bootstrapFirstAdmMaster(db, {
    uid: userRecord.uid,
    email: userRecord.email,
    displayName: customName || userRecord.displayName || "ADM Master",
  });

  console.log("Primeiro ADM Master inicializado com sucesso:", JSON.stringify(result));
}

if (require.main === module) {
  main().catch((err) => {
    console.error("Falha na inicialização do primeiro ADM Master:", err.message || err);
    process.exit(1);
  });
}
