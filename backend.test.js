const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

const { BackendError } = require("./backend/errors");
const {
  bootstrapFirstAdmMaster,
  bootstrapFirstAdmMasterFromCallable,
  updateAdminHierarchyTransaction,
  removeAdminTransaction,
} = require("./backend/adminGovernance");
const { setRestaurantPublicStatus } = require("./backend/restaurantSync");
const { createOrder } = require("./backend/ordersService");
const {
  assignDeliveryDriver,
  syncDeliveryToOrder,
} = require("./backend/deliveriesService");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const MASTER_1 = "adm_master_001";
const MASTER_2 = "adm_master_002";
const OPS_ADMIN = "adm_ops_no_dispatch";
const AUDIT_ADMIN = "adm_auditor_001";
const CLIENT_A = "client_a_001";
const DRIVER_1 = "driver_1_001";
const OWNER_1 = "owner_rest_001";

const MASTER_1_AUTH = {
  uid: MASTER_1,
  token: { email: "master1@tazzifood.com", email_verified: true },
};
const MASTER_2_AUTH = {
  uid: MASTER_2,
  token: { email: "master2@tazzifood.com", email_verified: true },
};
const OPS_ADMIN_AUTH = {
  uid: OPS_ADMIN,
  token: { email: "ops@tazzifood.com", email_verified: true },
};
const CLIENT_A_AUTH = {
  uid: CLIENT_A,
  token: { email: "clienta@example.com", email_verified: true },
};
const DRIVER_1_AUTH = {
  uid: DRIVER_1,
  token: { email: "driver1@tazzifood.com", email_verified: true },
};
const OWNER_1_AUTH = {
  uid: OWNER_1,
  token: { email: "owner1@tazzifood.com", email_verified: true },
};

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedCoreFixtures({ includeSecondMaster = false } = {}) {
  const created = pastDate(60000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    await bootstrapFirstAdmMaster(db, {
      uid: MASTER_1,
      email: "master1@tazzifood.com",
      displayName: "Master Principal",
      now: created,
    });

    if (includeSecondMaster) {
      await updateAdminHierarchyTransaction(db, {
        auth: MASTER_1_AUTH,
        targetAdminId: MASTER_2,
        nextData: {
          email: "master2@tazzifood.com",
          displayName: "Master Secundário",
          level: "master",
          rank: 0,
          roleLabel: "Co-Master",
          isActive: true,
          permissions: ["system.all"],
        },
        now: created,
        auditLogId: "audit_seed_master_2",
      });
    }

    await updateAdminHierarchyTransaction(db, {
      auth: MASTER_1_AUTH,
      targetAdminId: OPS_ADMIN,
      nextData: {
        email: "ops@tazzifood.com",
        displayName: "Operador Somente Leitura",
        level: "support_tier_1",
        rank: 5,
        roleLabel: "Suporte Nível 1",
        isActive: true,
        permissions: ["orders.read", "restaurants.read"],
      },
      now: created,
      auditLogId: "audit_seed_ops",
    });

    await updateAdminHierarchyTransaction(db, {
      auth: MASTER_1_AUTH,
      targetAdminId: AUDIT_ADMIN,
      nextData: {
        email: "auditor@tazzifood.com",
        displayName: "Auditor Interno",
        level: "compliance",
        rank: 3,
        roleLabel: "Compliance",
        isActive: true,
        permissions: ["audit.read", "orders.read"],
      },
      now: created,
      auditLogId: "audit_seed_auditor",
    });

    await db.collection("users").doc(CLIENT_A).set({
      uid: CLIENT_A,
      displayName: "Cliente A",
      email: "clienta@example.com",
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("users").doc(CLIENT_A).collection("addresses").doc("addr_home").set({
      street: "Rua Augusta, 500",
      complement: "Bloco B",
      neighborhood: "Consolação",
      city: "São Paulo",
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("users").doc(DRIVER_1).set({
      uid: DRIVER_1,
      displayName: "Entregador 1",
      email: "driver1@tazzifood.com",
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("restaurants").doc("rest_1").set({
      name: "Bistrô Tazzi",
      ownerId: OWNER_1,
      staffUids: [],
      categoryKey: "CONTEMPORARY",
      isActive: true,
      isApproved: true,
      isOpenNow: true,
      deliveryFeeCents: 800,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("products").doc("prod_a").set({
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_1,
      restaurantStaffUids: [],
      restaurantIsActive: true,
      restaurantIsApproved: true,
      name: "Risoto Especial",
      priceCents: 4990,
      isActive: true,
      isAvailable: true,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("products").doc("prod_b").set({
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_1,
      restaurantStaffUids: [],
      restaurantIsActive: true,
      restaurantIsApproved: true,
      name: "Tiramisu",
      priceCents: 1500,
      isActive: true,
      isAvailable: true,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("promotions").doc("promo_20").set({
      title: "20% OFF Bistrô",
      description: "Desconto válido no Bistrô Tazzi",
      promotionType: "PERCENTAGE_DISCOUNT",
      discountPercent: 20,
      isSponsored: false,
      isActive: true,
      displayOrder: 1,
      targetRestaurantId: "rest_1",
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });
  });
}

test("B1. Safe first ADM Master bootstrap: enforces auth, secret, and permanent one-time lock", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const expectedSecret = "super_strong_bootstrap_secret_2026";
    const expectedEmail = "founder@tazzifood.com";

    // Chamada sem autenticação -> BLOQUEADA
    await assert.rejects(
      () =>
        bootstrapFirstAdmMasterFromCallable(db, {
          auth: null,
          bootstrapSecret: expectedSecret,
          expectedSecret,
          expectedEmail,
        }),
      (err) => err instanceof BackendError && err.code === "unauthenticated"
    );

    // E-mail não verificado -> BLOQUEADO
    await assert.rejects(
      () =>
        bootstrapFirstAdmMasterFromCallable(db, {
          auth: { uid: MASTER_1, token: { email: expectedEmail, email_verified: false } },
          bootstrapSecret: expectedSecret,
          expectedSecret,
          expectedEmail,
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );

    // Segredo inválido -> BLOQUEADO
    await assert.rejects(
      () =>
        bootstrapFirstAdmMasterFromCallable(db, {
          auth: { uid: MASTER_1, token: { email: expectedEmail, email_verified: true } },
          bootstrapSecret: "wrong_secret",
          expectedSecret,
          expectedEmail,
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );

    // Primeira execução legítima -> SUCESSO
    const res = await bootstrapFirstAdmMasterFromCallable(db, {
      auth: { uid: MASTER_1, token: { email: expectedEmail, email_verified: true } },
      bootstrapSecret: expectedSecret,
      expectedSecret,
      expectedEmail,
      displayName: "Fundador Master",
    });
    assert.deepEqual(res.activeMasterUids, [MASTER_1]);
    assert.equal(res.governanceVersion, 1);

    // Segunda tentativa de bootstrap (mesmo com segredo válido) -> TRAVADA PERMANENTEMENTE
    await assert.rejects(
      () =>
        bootstrapFirstAdmMasterFromCallable(db, {
          auth: { uid: MASTER_2, token: { email: expectedEmail, email_verified: true } },
          bootstrapSecret: expectedSecret,
          expectedSecret,
          expectedEmail,
        }),
      (err) => err instanceof BackendError && err.code === "already-exists"
    );

    const auditSnap = await db.collection("audit_logs").doc(`audit_bootstrap_master_${MASTER_1}`).get();
    assert.equal(auditSnap.exists, true);
    assert.equal(auditSnap.data().action, "BOOTSTRAP_FIRST_ADM_MASTER");
  });
});

test("B1b. Bootstrap blocks when any pre-existing active or inactive Master exists without governance doc", async () => {
  const created = pastDate(30000);

  // Caso 1: Existe Master ativo em /administrators SEM /system_governance/admin_masters
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("administrators").doc("legacy_master_active").set({
      uid: "legacy_master_active",
      email: "legacymaster@tazzifood.com",
      displayName: "Legacy Master",
      level: "master",
      rank: 0,
      isActive: true,
      permissions: ["system.all"],
      createdAt: created,
      updatedAt: created,
    });

    await assert.rejects(
      () =>
        bootstrapFirstAdmMaster(db, {
          uid: MASTER_1,
          email: "newmaster@tazzifood.com",
          displayName: "Novo Master",
        }),
      (err) => err instanceof BackendError && err.code === "already-exists"
    );
  });

  await testEnv.clearFirestore();

  // Caso 2: Existe registro Master INATIVO ou rank 0 preexistente em /administrators
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("administrators").doc("legacy_master_inactive").set({
      uid: "legacy_master_inactive",
      email: "inactivemaster@tazzifood.com",
      displayName: "Master Desativado",
      level: "master",
      rank: 0,
      isActive: false,
      permissions: ["system.all"],
      createdAt: created,
      updatedAt: created,
    });

    await assert.rejects(
      () =>
        bootstrapFirstAdmMaster(db, {
          uid: MASTER_1,
          email: "newmaster@tazzifood.com",
          displayName: "Novo Master",
        }),
      (err) => err instanceof BackendError && err.code === "already-exists"
    );
  });
});

test("B2. Backend authorization: blocks unauthenticated calls and admins without required permissions", async () => {
  await seedCoreFixtures();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    // 1. Chamadas sem autenticação -> BLOQUEADAS (unauthenticated)
    for (const unauth of [null, undefined, {}, { uid: "" }]) {
      await assert.rejects(
        () =>
          updateAdminHierarchyTransaction(db, {
            auth: unauth,
            targetAdminId: "new_admin",
            nextData: { level: "ops", rank: 1 },
          }),
        (err) => err instanceof BackendError && err.code === "unauthenticated"
      );
      await assert.rejects(
        () =>
          removeAdminTransaction(db, {
            auth: unauth,
            targetAdminId: OPS_ADMIN,
          }),
        (err) => err instanceof BackendError && err.code === "unauthenticated"
      );
      await assert.rejects(
        () =>
          setRestaurantPublicStatus(db, {
            auth: unauth,
            restaurantId: "rest_1",
            isActive: false,
            isApproved: true,
          }),
        (err) => err instanceof BackendError && err.code === "unauthenticated"
      );
      await assert.rejects(
        () =>
          createOrder(db, {
            auth: unauth,
            payload: {
              restaurantId: "rest_1",
              items: [{ productId: "prod_a", quantity: 1 }],
              idempotencyKey: "idem_unauth_1234",
            },
          }),
        (err) => err instanceof BackendError && err.code === "unauthenticated"
      );
      await assert.rejects(
        () =>
          assignDeliveryDriver(db, {
            auth: unauth,
            orderId: "ord_1",
            driverUid: DRIVER_1,
          }),
        (err) => err instanceof BackendError && err.code === "unauthenticated"
      );
    }

    // 2. Administrador subordinado SEM permissão -> BLOQUEADO (permission-denied)
    await assert.rejects(
      () =>
        updateAdminHierarchyTransaction(db, {
          auth: OPS_ADMIN_AUTH,
          targetAdminId: OPS_ADMIN,
          nextData: { level: "master", rank: 0 },
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );

    await assert.rejects(
      () =>
        removeAdminTransaction(db, {
          auth: OPS_ADMIN_AUTH,
          targetAdminId: AUDIT_ADMIN,
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );

    await assert.rejects(
      () =>
        setRestaurantPublicStatus(db, {
          auth: OPS_ADMIN_AUTH,
          restaurantId: "rest_1",
          isActive: false,
          isApproved: false,
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );

    await assert.rejects(
      () =>
        assignDeliveryDriver(db, {
          auth: OPS_ADMIN_AUTH,
          orderId: "ord_1",
          driverUid: DRIVER_1,
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );

    // 3. Dono de restaurante / cliente / entregador tentando funções admin -> BLOQUEADOS
    for (const nonAdminAuth of [OWNER_1_AUTH, CLIENT_A_AUTH, DRIVER_1_AUTH]) {
      await assert.rejects(
        () =>
          setRestaurantPublicStatus(db, {
            auth: nonAdminAuth,
            restaurantId: "rest_1",
            isActive: false,
            isApproved: true,
          }),
        (err) => err instanceof BackendError && err.code === "permission-denied"
      );
      await assert.rejects(
        () =>
          assignDeliveryDriver(db, {
            auth: nonAdminAuth,
            orderId: "ord_1",
            driverUid: DRIVER_1,
          }),
        (err) => err instanceof BackendError && err.code === "permission-denied"
      );
    }

    // 4. Master com e-mail não verificado -> BLOQUEADO
    await assert.rejects(
      () =>
        updateAdminHierarchyTransaction(db, {
          auth: { uid: MASTER_1, token: { email_verified: false } },
          targetAdminId: OPS_ADMIN,
          nextData: { rank: 4 },
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );
  });
});

test("B3. Concurrent ADM Master management & last Master protection", async () => {
  await seedCoreFixtures({ includeSecondMaster: true });

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    // Tentativa concorrente de remoção mútua entre os 2 únicos Masters
    const results = await Promise.allSettled([
      removeAdminTransaction(db, {
        auth: MASTER_1_AUTH,
        targetAdminId: MASTER_2,
        auditLogId: "audit_conc_m1",
      }),
      removeAdminTransaction(db, {
        auth: MASTER_2_AUTH,
        targetAdminId: MASTER_1,
        auditLogId: "audit_conc_m2",
      }),
    ]);

    const succeeded = results.filter((r) => r.status === "fulfilled");
    const rejected = results.filter((r) => r.status === "rejected");
    assert.equal(succeeded.length, 1);
    assert.equal(rejected.length, 1);

    const govSnap = await db.collection("system_governance").doc("admin_masters").get();
    assert.equal(govSnap.data().activeMasterUids.length, 1);
    const survivorUid = govSnap.data().activeMasterUids[0];
    const survivorAuth = survivorUid === MASTER_1 ? MASTER_1_AUTH : MASTER_2_AUTH;

    // Tentativa de remover/desativar/rebaixar o único sobrevivente -> BLOQUEADA
    await assert.rejects(
      () =>
        removeAdminTransaction(db, {
          auth: survivorAuth,
          targetAdminId: survivorUid,
        }),
      (err) => err instanceof BackendError && err.code === "failed-precondition"
    );
    await assert.rejects(
      () =>
        updateAdminHierarchyTransaction(db, {
          auth: survivorAuth,
          targetAdminId: survivorUid,
          nextData: { isActive: false },
        }),
      (err) => err instanceof BackendError && err.code === "failed-precondition"
    );
    await assert.rejects(
      () =>
        updateAdminHierarchyTransaction(db, {
          auth: survivorAuth,
          targetAdminId: survivorUid,
          nextData: { level: "operations", rank: 1 },
        }),
      (err) => err instanceof BackendError && err.code === "failed-precondition"
    );
  });
});

test("B4. Restaurant with >500 products (550 items): synchronous blocking & client-bypass lock", async () => {
  await seedCoreFixtures();
  const created = pastDate(60000);
  const TOTAL_PRODUCTS = 550;

  // 1. Bloqueio no Firestore Rules contra alteração direta de isActive/isApproved via Client SDK
  const masterClientDb = testEnv.authenticatedContext(MASTER_1, { email_verified: true }).firestore();
  await assertFails(
    masterClientDb.collection("restaurants").doc("rest_1").update({
      isActive: false,
      updatedAt: pastDate(500),
    })
  );

  // 2. Popula 550 produtos (> 500 limite de um único WriteBatch) para rest_mega
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("restaurants").doc("rest_mega").set({
      name: "Mega Mercado 550",
      ownerId: OWNER_1,
      staffUids: [],
      categoryKey: "HEALTHY",
      isActive: true,
      isApproved: true,
      isOpenNow: true,
      deliveryFeeCents: 600,
      createdAt: created,
      updatedAt: created,
    });

    // Grava em 2 lotes de seed (300 + 250)
    for (let start = 1; start <= TOTAL_PRODUCTS; start += 300) {
      const batch = db.batch();
      const end = Math.min(TOTAL_PRODUCTS, start + 299);
      for (let i = start; i <= end; i += 1) {
        const docId = `mega_prod_${String(i).padStart(4, "0")}`;
        batch.set(db.collection("products").doc(docId), {
          restaurantId: "rest_mega",
          restaurantOwnerId: OWNER_1,
          restaurantStaffUids: [],
          restaurantIsActive: true,
          restaurantIsApproved: true,
          name: `Produto ${i}`,
          priceCents: 1000 + i,
          isActive: true,
          isAvailable: true,
          createdAt: created,
          updatedAt: created,
        });
      }
      await batch.commit();
    }
  });

  // Confirma visibilidade pública antes da desativação
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const visibleBefore = await assertSucceeds(
    unauthDb
      .collection("products")
      .where("restaurantId", "==", "rest_mega")
      .where("isActive", "==", true)
      .where("isAvailable", "==", true)
      .where("restaurantIsActive", "==", true)
      .where("restaurantIsApproved", "==", true)
      .get()
  );
  assert.equal(visibleBefore.size, TOTAL_PRODUCTS);

  // 3. Desativa restaurante sincronamente e VALIDA BLOQUEIO DURANTE A EXECUÇÃO DOS LOTES
  let phase0ChecksRan = false;
  let midBatchChecksRan = false;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const syncResult = await setRestaurantPublicStatus(db, {
      auth: MASTER_1_AUTH,
      restaurantId: "rest_mega",
      isActive: false,
      isApproved: true,
      reason: "Suspensão administrativa",
      auditLogId: "audit_mega_deactivate",
      onAfterPhase0Lock: async () => {
        // ANTES do Lote 1 iniciar: TODOS os 550 produtos ainda têm restaurantIsActive: true no banco,
        // mas a trava de Fase 0 já deve bloquear listagem global, listagem por loja, get e createOrder!
        await assertFails(
          unauthDb
            .collection("products")
            .where("isActive", "==", true)
            .where("isAvailable", "==", true)
            .where("restaurantIsActive", "==", true)
            .where("restaurantIsApproved", "==", true)
            .get()
        );
        await assertFails(
          unauthDb
            .collection("products")
            .where("restaurantId", "==", "rest_mega")
            .where("isActive", "==", true)
            .where("isAvailable", "==", true)
            .where("restaurantIsActive", "==", true)
            .where("restaurantIsApproved", "==", true)
            .get()
        );
        await assertFails(unauthDb.collection("products").doc("mega_prod_0550").get());

        // Loja saudável rest_1 continua acessível por consulta específica durante a trava
        const healthyScoped = await assertSucceeds(
          unauthDb
            .collection("products")
            .where("restaurantId", "==", "rest_1")
            .where("isActive", "==", true)
            .where("isAvailable", "==", true)
            .where("restaurantIsActive", "==", true)
            .where("restaurantIsApproved", "==", true)
            .get()
        );
        assert.equal(healthyScoped.size, 2);

        await assert.rejects(
          () =>
            createOrder(db, {
              auth: CLIENT_A_AUTH,
              payload: {
                restaurantId: "rest_mega",
                items: [{ productId: "mega_prod_0550", quantity: 1 }],
                idempotencyKey: "idem_mega_mid_phase0",
              },
            }),
          (err) => err instanceof BackendError && err.code === "failed-precondition"
        );
        phase0ChecksRan = true;
      },
      onBatchCommitted: async ({ batchIndex }) => {
        if (batchIndex === 1) {
          // ENTRE Lote 1 (450 itens) e Lote 2 (100 itens): mega_prod_0550 ainda NÃO foi alterado!
          const staleDoc = await db.collection("products").doc("mega_prod_0550").get();
          assert.equal(staleDoc.data().restaurantIsActive, true);

          // Mesmo assim, consultas públicas globais, por loja e diretas continuam 100% bloqueadas
          await assertFails(
            unauthDb
              .collection("products")
              .where("isActive", "==", true)
              .where("isAvailable", "==", true)
              .where("restaurantIsActive", "==", true)
              .where("restaurantIsApproved", "==", true)
              .get()
          );
          await assertFails(
            unauthDb
              .collection("products")
              .where("restaurantId", "==", "rest_mega")
              .where("isActive", "==", true)
              .where("isAvailable", "==", true)
              .where("restaurantIsActive", "==", true)
              .where("restaurantIsApproved", "==", true)
              .get()
          );
          await assertFails(unauthDb.collection("products").doc("mega_prod_0550").get());
          midBatchChecksRan = true;
        }
      },
    });

    assert.equal(phase0ChecksRan, true);
    assert.equal(midBatchChecksRan, true);
    assert.equal(syncResult.syncedProductCount, TOTAL_PRODUCTS);
    assert.ok(syncResult.batchCount >= 2);

    // Verifica que rest_mega foi fechado, trava global liberada e audit_log gravado
    const restSnap = await db.collection("restaurants").doc("rest_mega").get();
    assert.equal(restSnap.data().isActive, false);
    assert.equal(restSnap.data().isOpenNow, false);

    const visSnap = await db.collection("system_catalog").doc("visibility").get();
    assert.equal(visSnap.data().activeDeactivationCount, 0);

    const auditSnap = await db.collection("audit_logs").doc("audit_mega_deactivate").get();
    assert.equal(auditSnap.exists, true);
    assert.equal(auditSnap.data().syncedProductCount, TOTAL_PRODUCTS);

    // Tentativa de pedido imediata em produto #550 após conclusão -> BLOQUEADA
    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          payload: {
            restaurantId: "rest_mega",
            items: [{ productId: "mega_prod_0550", quantity: 1 }],
            idempotencyKey: "idem_mega_blocked_1",
          },
        }),
      (err) => err instanceof BackendError && err.code === "failed-precondition"
    );
  });

  // 4. Após conclusão: trava global reabre para lojas ativas e 0 itens de rest_mega ficam expostos
  await assertFails(unauthDb.collection("products").doc("mega_prod_0001").get());
  await assertFails(unauthDb.collection("products").doc("mega_prod_0550").get());

  const visibleAfterScoped = await assertSucceeds(
    unauthDb
      .collection("products")
      .where("restaurantId", "==", "rest_mega")
      .where("isActive", "==", true)
      .where("isAvailable", "==", true)
      .where("restaurantIsActive", "==", true)
      .where("restaurantIsApproved", "==", true)
      .get()
  );
  assert.equal(visibleAfterScoped.size, 0);

  const visibleGlobalAfter = await assertSucceeds(
    unauthDb
      .collection("products")
      .where("isActive", "==", true)
      .where("isAvailable", "==", true)
      .where("restaurantIsActive", "==", true)
      .where("restaurantIsApproved", "==", true)
      .get()
  );
  assert.equal(
    visibleGlobalAfter.docs.some((d) => d.data().restaurantId === "rest_mega"),
    false
  );
  assert.equal(visibleGlobalAfter.size, 2);
});

test("B5. createOrder: server-only pricing/discounts/fees, tamper blocking, direct-create denial, and idempotency", async () => {
  await seedCoreFixtures();

  // 1. Cliente NÃO pode criar pedido diretamente no Firestore
  const clientDb = testEnv.authenticatedContext(CLIENT_A).firestore();
  const now = pastDate(500);
  await assertFails(
    clientDb.collection("orders").doc("order_direct_bypass").set({
      customerId: CLIENT_A,
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_1,
      restaurantStaffUids: [],
      status: "pending_confirmation",
      subtotalCents: 1,
      deliveryFeeCents: 0,
      discountCents: 0,
      totalCents: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    // 2. Tentativa de adulterar preço/desconto/taxa/total/status no payload -> REJEITADA
    for (const tamperPatch of [
      { totalCents: 1 },
      { subtotalCents: 10 },
      { deliveryFeeCents: 0 },
      { discountCents: 99999 },
      { status: "delivered" },
      { customerId: "other_user" },
    ]) {
      await assert.rejects(
        () =>
          createOrder(db, {
            auth: CLIENT_A_AUTH,
            payload: {
              restaurantId: "rest_1",
              items: [{ productId: "prod_a", quantity: 1 }],
              idempotencyKey: "idem_tamper_0001",
              ...tamperPatch,
            },
          }),
        (err) => err instanceof BackendError && err.code === "permission-denied"
      );
    }

    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          payload: {
            restaurantId: "rest_1",
            items: [{ productId: "prod_a", quantity: 1, unitPriceCents: 1 }],
            idempotencyKey: "idem_tamper_item_001",
          },
        }),
      (err) => err instanceof BackendError && err.code === "permission-denied"
    );

    // 3. Criação legítima com cálculo exclusivamente no servidor
    // 2x prod_a (4990) + 1x prod_b (1500) = 11480 subtotal
    // promo_20 (20%): floor(11480 * 20 / 100) = 2296 discount
    // deliveryFeeCents (rest_1): 800
    // totalCents = 11480 - 2296 + 800 = 9984
    const createdOrder = await createOrder(db, {
      auth: CLIENT_A_AUTH,
      orderId: "ord_server_001",
      payload: {
        restaurantId: "rest_1",
        items: [
          { productId: "prod_a", quantity: 1 },
          { productId: "prod_b", quantity: 1 },
          { productId: "prod_a", quantity: 1 },
        ],
        promotionId: "promo_20",
        deliveryAddressId: "addr_home",
        idempotencyKey: "idem_valid_order_001",
        notes: "Sem cebola",
      },
    });

    assert.equal(createdOrder.deduplicated, false);
    assert.equal(createdOrder.subtotalCents, 11480);
    assert.equal(createdOrder.discountCents, 2296);
    assert.equal(createdOrder.deliveryFeeCents, 800);
    assert.equal(createdOrder.totalCents, 9984);

    // 4. Duplicidade: retry com mesma idempotencyKey e MESMO payload (incluindo notes) -> deduplicado
    const retryOrder = await createOrder(db, {
      auth: CLIENT_A_AUTH,
      orderId: "ord_should_not_exist",
      payload: {
        restaurantId: "rest_1",
        items: [
          { productId: "prod_a", quantity: 2 },
          { productId: "prod_b", quantity: 1 },
        ],
        promotionId: "promo_20",
        deliveryAddressId: "addr_home",
        idempotencyKey: "idem_valid_order_001",
        notes: "Sem cebola",
      },
    });
    assert.equal(retryOrder.deduplicated, true);
    assert.equal(retryOrder.orderId, "ord_server_001");
    assert.equal(retryOrder.totalCents, 9984);

    // Reutilização da mesma idempotencyKey com observações (notes) diferentes -> BLOQUEADA
    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          orderId: "ord_conflict_notes_1",
          payload: {
            restaurantId: "rest_1",
            items: [
              { productId: "prod_a", quantity: 2 },
              { productId: "prod_b", quantity: 1 },
            ],
            promotionId: "promo_20",
            deliveryAddressId: "addr_home",
            idempotencyKey: "idem_valid_order_001",
            notes: "Com cebola extra",
          },
        }),
      (err) => err instanceof BackendError && err.code === "already-exists"
    );

    // Reutilização da mesma idempotencyKey omitindo notes quando original tinha notes -> BLOQUEADA
    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          orderId: "ord_conflict_notes_2",
          payload: {
            restaurantId: "rest_1",
            items: [
              { productId: "prod_a", quantity: 2 },
              { productId: "prod_b", quantity: 1 },
            ],
            promotionId: "promo_20",
            deliveryAddressId: "addr_home",
            idempotencyKey: "idem_valid_order_001",
          },
        }),
      (err) => err instanceof BackendError && err.code === "already-exists"
    );

    // Reutilização da mesma idempotencyKey alterando deliveryAddressId ou promotionId -> BLOQUEADA
    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          orderId: "ord_conflict_promo",
          payload: {
            restaurantId: "rest_1",
            items: [
              { productId: "prod_a", quantity: 2 },
              { productId: "prod_b", quantity: 1 },
            ],
            deliveryAddressId: "addr_home",
            idempotencyKey: "idem_valid_order_001",
            notes: "Sem cebola",
          },
        }),
      (err) => err instanceof BackendError && err.code === "already-exists"
    );

    // Reutilização da mesma idempotencyKey com itens diferentes -> BLOQUEADA
    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          orderId: "ord_conflict_001",
          payload: {
            restaurantId: "rest_1",
            items: [{ productId: "prod_b", quantity: 1 }],
            idempotencyKey: "idem_valid_order_001",
          },
        }),
      (err) => err instanceof BackendError && err.code === "already-exists"
    );

    // Disparo simultâneo concorrente com mesma idempotencyKey -> apenas 1 pedido criado
    const concurrentCalls = await Promise.all([
      createOrder(db, {
        auth: CLIENT_A_AUTH,
        orderId: "ord_conc_a",
        payload: {
          restaurantId: "rest_1",
          items: [{ productId: "prod_b", quantity: 2 }],
          idempotencyKey: "idem_concurrent_999",
        },
      }),
      createOrder(db, {
        auth: CLIENT_A_AUTH,
        orderId: "ord_conc_b",
        payload: {
          restaurantId: "rest_1",
          items: [{ productId: "prod_b", quantity: 2 }],
          idempotencyKey: "idem_concurrent_999",
        },
      }),
    ]);
    const uniqueOrderIds = new Set(concurrentCalls.map((c) => c.orderId));
    assert.equal(uniqueOrderIds.size, 1);

    // Total de pedidos criados para CLIENT_A deve ser exatamente 2
    const allOrdersSnap = await db.collection("orders").where("customerId", "==", CLIENT_A).get();
    assert.equal(allOrdersSnap.size, 2);

    const orderAudit = await db.collection("audit_logs").doc("audit_order_create_ord_server_001").get();
    assert.equal(orderAudit.exists, true);
    assert.equal(orderAudit.data().totalCents, 9984);
  });
});

test("B6. Deliveries: backend assignment, driver isolation on orders, syncDeliveryToOrder & immutable audit logs", async () => {
  await seedCoreFixtures();

  const ownerClientDb = testEnv.authenticatedContext(OWNER_1).firestore();
  const driverClientDb = testEnv.authenticatedContext(DRIVER_1).firestore();
  const masterClientDb = testEnv.authenticatedContext(MASTER_1, { email_verified: true }).firestore();
  const opsClientDb = testEnv.authenticatedContext(OPS_ADMIN, { email_verified: true }).firestore();
  const auditClientDb = testEnv.authenticatedContext(AUDIT_ADMIN, { email_verified: true }).firestore();

  // 1. Cria pedido no servidor e restaurante aceita até ready_for_pickup
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await createOrder(db, {
      auth: CLIENT_A_AUTH,
      orderId: "ord_deliv_1",
      payload: {
        restaurantId: "rest_1",
        items: [{ productId: "prod_a", quantity: 1 }],
        idempotencyKey: "idem_deliv_flow_1",
      },
    });
  });

  await assertSucceeds(
    ownerClientDb.collection("orders").doc("ord_deliv_1").update({
      status: "accepted",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    ownerClientDb.collection("orders").doc("ord_deliv_1").update({
      status: "preparing",
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    ownerClientDb.collection("orders").doc("ord_deliv_1").update({
      status: "ready_for_pickup",
      updatedAt: pastDate(200),
    })
  );

  // 2. Atribuição de entregador pelo backend
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const assigned = await assignDeliveryDriver(db, {
      auth: MASTER_1_AUTH,
      orderId: "ord_deliv_1",
      driverUid: DRIVER_1,
      auditLogId: "audit_assign_1",
    });
    assert.equal(assigned.deliveryId, "deliv_ord_deliv_1");
    assert.equal(assigned.driverId, DRIVER_1);
  });

  // 3. Entregador NÃO pode alterar status nem valores financeiros diretamente em /orders
  await assertFails(
    driverClientDb.collection("orders").doc("ord_deliv_1").update({
      status: "out_for_delivery",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    driverClientDb.collection("orders").doc("ord_deliv_1").update({
      deliveryFeeCents: 9000,
      totalCents: 13990,
      updatedAt: pastDate(100),
    })
  );

  // 4. Entregador avança etapas em /deliveries -> sincronização ocorre exclusivamente no backend
  await assertSucceeds(
    driverClientDb.collection("deliveries").doc("deliv_ord_deliv_1").update({
      status: "arrived_at_restaurant",
      updatedAt: pastDate(90),
    })
  );
  await assertSucceeds(
    driverClientDb.collection("deliveries").doc("deliv_ord_deliv_1").update({
      status: "picked_up",
      updatedAt: pastDate(80),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const sync1 = await syncDeliveryToOrder(db, {
      deliveryId: "deliv_ord_deliv_1",
      triggerEventId: "trg_picked_up_1",
    });
    assert.equal(sync1.synced, true);
    assert.equal(sync1.orderStatus, "out_for_delivery");

    // Reexecução idempotente do mesmo evento não duplica efeito
    const syncReplay = await syncDeliveryToOrder(db, {
      deliveryId: "deliv_ord_deliv_1",
      triggerEventId: "trg_picked_up_1",
    });
    assert.equal(syncReplay.synced, false);
    assert.equal(syncReplay.reason, "already-processed");
  });

  await assertSucceeds(
    driverClientDb.collection("deliveries").doc("deliv_ord_deliv_1").update({
      status: "in_transit",
      driverLat: -23.56,
      driverLng: -46.65,
      updatedAt: pastDate(70),
    })
  );
  await assertSucceeds(
    driverClientDb.collection("deliveries").doc("deliv_ord_deliv_1").update({
      status: "delivered",
      deliveredAt: pastDate(60),
      updatedAt: pastDate(50),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const sync2 = await syncDeliveryToOrder(db, {
      deliveryId: "deliv_ord_deliv_1",
      triggerEventId: "trg_delivered_2",
    });
    assert.equal(sync2.synced, true);
    assert.equal(sync2.orderStatus, "delivered");

    // Confirma integridade financeira absoluta do pedido após todo o ciclo de entrega
    const finalOrder = (await db.collection("orders").doc("ord_deliv_1").get()).data();
    assert.equal(finalOrder.status, "delivered");
    assert.equal(finalOrder.subtotalCents, 4990);
    assert.equal(finalOrder.deliveryFeeCents, 800);
    assert.equal(finalOrder.discountCents, 0);
    assert.equal(finalOrder.totalCents, 5790);
  });

  // 5. Imutabilidade e controle de acesso de audit_logs
  await assertFails(opsClientDb.collection("audit_logs").doc("audit_assign_1").get());
  await assertSucceeds(auditClientDb.collection("audit_logs").doc("audit_assign_1").get());
  await assertSucceeds(masterClientDb.collection("audit_logs").doc("audit_sync_trg_delivered_2").get());

  // Nem o ADM Master consegue forjar, editar ou apagar audit_logs pelo Client SDK
  await assertFails(
    masterClientDb.collection("audit_logs").doc("audit_forged").set({
      actorUid: MASTER_1,
      action: "FORGED",
      createdAt: pastDate(50),
    })
  );
  await assertFails(
    masterClientDb.collection("audit_logs").doc("audit_assign_1").update({
      action: "TAMPERED",
    })
  );
  await assertFails(masterClientDb.collection("audit_logs").doc("audit_assign_1").delete());
});

test("B7. Promotions: SPECIAL_OFFER, COMBO, limits/conditions, and blocking invalid or unsupported types", async () => {
  await seedCoreFixtures();
  const created = pastDate(60000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    // 1. SPECIAL_OFFER válida: prod_a (4990) por 3490, máximo 1 unidade promocional por pedido
    await db.collection("promotions").doc("promo_special_ok").set({
      title: "Oferta Especial Risoto",
      description: "Primeira unidade por R$ 34,90",
      promotionType: "SPECIAL_OFFER",
      specialOfferPriceCents: 3490,
      maxPromotionalUnits: 1,
      targetRestaurantId: "rest_1",
      targetProductId: "prod_a",
      isSponsored: true,
      isActive: true,
      displayOrder: 2,
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });

    // 2. COMBO válido: 1x prod_a (4990) + 1x prod_b (1500) = 6490 regular -> 5200 no combo (desconto 1290)
    await db.collection("promotions").doc("promo_combo_ok").set({
      title: "Combo Jantar Completo",
      description: "Risoto + Tiramisu por R$ 52,00",
      promotionType: "COMBO",
      comboItems: [
        { productId: "prod_a", requiredQuantity: 1 },
        { productId: "prod_b", requiredQuantity: 1 },
      ],
      comboPriceCents: 5200,
      maxCombosPerOrder: 1,
      targetRestaurantId: "rest_1",
      isSponsored: false,
      isActive: true,
      displayOrder: 3,
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });

    // 3. PERCENTAGE_DISCOUNT com mínimo e teto de desconto (minSubtotalCents: 8000, maxDiscountCents: 1000)
    await db.collection("promotions").doc("promo_capped").set({
      title: "20% limitado a R$ 10",
      description: "Pedidos acima de R$ 80 ganham 20% até R$ 10",
      promotionType: "PERCENTAGE_DISCOUNT",
      discountPercent: 20,
      minSubtotalCents: 8000,
      maxDiscountCents: 1000,
      targetRestaurantId: "rest_1",
      isSponsored: false,
      isActive: true,
      displayOrder: 4,
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });

    // 4. Promoções inválidas / sem regra financeira / expiradas / modalidade não implementada
    await db.collection("promotions").doc("promo_special_missing_rule").set({
      title: "Oferta Sem Preço Numérico",
      description: "Apenas texto de exibição",
      promotionType: "SPECIAL_OFFER",
      displayPrice: "R$ 10,00",
      targetRestaurantId: "rest_1",
      targetProductId: "prod_a",
      isSponsored: false,
      isActive: true,
      displayOrder: 5,
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("promotions").doc("promo_combo_missing_rule").set({
      title: "Combo Sem Composição",
      description: "Falta comboItems/comboPriceCents",
      promotionType: "COMBO",
      targetRestaurantId: "rest_1",
      isSponsored: false,
      isActive: true,
      displayOrder: 6,
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("promotions").doc("promo_expired").set({
      title: "Promo Expirada",
      description: "Fora da validade",
      promotionType: "PERCENTAGE_DISCOUNT",
      discountPercent: 15,
      targetRestaurantId: "rest_1",
      endsAt: pastDate(10000),
      isSponsored: false,
      isActive: true,
      displayOrder: 7,
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("promotions").doc("promo_unimplemented").set({
      title: "Modalidade Futura",
      description: "Cashback ainda não implementado",
      promotionType: "CASHBACK_BETA",
      isSponsored: false,
      isActive: true,
      displayOrder: 8,
      managedByAdminId: MASTER_1,
      createdAt: created,
      updatedAt: created,
    });

    // Teste A: SPECIAL_OFFER com 2x prod_a (limitado a 1 unidade promocional):
    // subtotal = 9980, desconto = 4990 - 3490 = 1500, frete = 800 => total = 9280
    const resSpecial = await createOrder(db, {
      auth: CLIENT_A_AUTH,
      orderId: "ord_promo_special",
      payload: {
        restaurantId: "rest_1",
        items: [{ productId: "prod_a", quantity: 2 }],
        promotionId: "promo_special_ok",
        idempotencyKey: "idem_promo_special_1",
      },
    });
    assert.equal(resSpecial.subtotalCents, 9980);
    assert.equal(resSpecial.discountCents, 1500);
    assert.equal(resSpecial.totalCents, 9280);

    // Teste B: COMBO com 1x prod_a + 1x prod_b:
    // subtotal = 6490, desconto = 6490 - 5200 = 1290, frete = 800 => total = 6000
    const resCombo = await createOrder(db, {
      auth: CLIENT_A_AUTH,
      orderId: "ord_promo_combo",
      payload: {
        restaurantId: "rest_1",
        items: [
          { productId: "prod_a", quantity: 1 },
          { productId: "prod_b", quantity: 1 },
        ],
        promotionId: "promo_combo_ok",
        idempotencyKey: "idem_promo_combo_1",
      },
    });
    assert.equal(resCombo.subtotalCents, 6490);
    assert.equal(resCombo.discountCents, 1290);
    assert.equal(resCombo.totalCents, 6000);

    // Teste C: COMBO sem um dos itens obrigatórios -> BLOQUEADO
    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          orderId: "ord_combo_incomplete",
          payload: {
            restaurantId: "rest_1",
            items: [{ productId: "prod_a", quantity: 2 }],
            promotionId: "promo_combo_ok",
            idempotencyKey: "idem_promo_combo_fail_1",
          },
        }),
      (err) => err instanceof BackendError && err.code === "failed-precondition"
    );

    // Teste D: Limite mínimo não atingido (subtotal 4990 < 8000) -> BLOQUEADO
    await assert.rejects(
      () =>
        createOrder(db, {
          auth: CLIENT_A_AUTH,
          orderId: "ord_min_fail",
          payload: {
            restaurantId: "rest_1",
            items: [{ productId: "prod_a", quantity: 1 }],
            promotionId: "promo_capped",
            idempotencyKey: "idem_promo_min_fail_1",
          },
        }),
      (err) => err instanceof BackendError && err.code === "failed-precondition"
    );

    // Teste E: Limite máximo de desconto aplicado (20% de 9980 = 1996, limitado a maxDiscountCents = 1000)
    const resCapped = await createOrder(db, {
      auth: CLIENT_A_AUTH,
      orderId: "ord_promo_capped_ok",
      payload: {
        restaurantId: "rest_1",
        items: [{ productId: "prod_a", quantity: 2 }],
        promotionId: "promo_capped",
        idempotencyKey: "idem_promo_capped_ok_1",
      },
    });
    assert.equal(resCapped.subtotalCents, 9980);
    assert.equal(resCapped.discountCents, 1000);
    assert.equal(resCapped.totalCents, 9780);

    // Teste F: Bloqueio de SPECIAL_OFFER/COMBO sem regra financeira, expirada ou modalidade não implementada
    for (const badPromoId of [
      "promo_special_missing_rule",
      "promo_combo_missing_rule",
      "promo_expired",
      "promo_unimplemented",
    ]) {
      await assert.rejects(
        () =>
          createOrder(db, {
            auth: CLIENT_A_AUTH,
            orderId: `ord_bad_${badPromoId}`,
            payload: {
              restaurantId: "rest_1",
              items: [
                { productId: "prod_a", quantity: 1 },
                { productId: "prod_b", quantity: 1 },
              ],
              promotionId: badPromoId,
              idempotencyKey: `idem_bad_${badPromoId}`,
            },
          }),
        (err) => err instanceof BackendError && err.code === "failed-precondition"
      );
    }
  });
});
