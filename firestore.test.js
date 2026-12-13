const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  GovernanceError,
  updateAdminHierarchyTransaction,
  removeAdminTransaction,
} = require("./backend/adminGovernance");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const CLIENT_A = "client_a_001";
const CLIENT_B = "client_b_002";
const GOOGLE_NEW_USER = "google_new_003";
const EMAIL_NEW_USER = "email_new_004";
const OWNER_R1 = "owner_r1_001";
const STAFF_R1 = "staff_r1_002";
const OWNER_R2 = "owner_r2_003";
const DRIVER_1 = "driver_1_001";
const DRIVER_2 = "driver_2_002";
const ADM_MASTER = "adm_master_001";
const ADM_MASTER_2 = "adm_master_002";
const ADM_CUSTOM = "adm_regional_002";
const ROGUE_UID = "rogue_user_999";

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

async function seedBaseFixtures({ includeSecondMaster = false, includeStaleDisabledProduct = true } = {}) {
  const created = pastDate(60000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    await db.collection("administrators").doc(ADM_MASTER).set({
      uid: ADM_MASTER,
      email: "master@tazzifood.com",
      displayName: "Master Admin",
      level: "master",
      rank: 0,
      roleLabel: "ADM Master",
      isActive: true,
      permissions: ["system.all"],
      createdAt: created,
      updatedAt: created,
    });

    const masterList = [ADM_MASTER];
    if (includeSecondMaster) {
      await db.collection("administrators").doc(ADM_MASTER_2).set({
        uid: ADM_MASTER_2,
        email: "master2@tazzifood.com",
        displayName: "Master Admin 2",
        level: "master",
        rank: 0,
        roleLabel: "ADM Master Co-Admin",
        isActive: true,
        permissions: ["system.all"],
        createdAt: created,
        updatedAt: created,
      });
      masterList.push(ADM_MASTER_2);
    }

    await db.collection("system_governance").doc("admin_masters").set({
      activeMasterUids: masterList,
      version: 1,
      updatedAt: created,
    });

    await db.collection("administrators").doc(ADM_CUSTOM).set({
      uid: ADM_CUSTOM,
      email: "regional@tazzifood.com",
      displayName: "Supervisor Regional",
      level: "regional_supervisor",
      rank: 2,
      roleLabel: "Supervisor Sul",
      isActive: true,
      permissions: ["orders.read", "deliveries.read"],
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("users").doc(CLIENT_A).set({
      uid: CLIENT_A,
      displayName: "Cliente A",
      email: "clienta@example.com",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(CLIENT_A).collection("addresses").doc("addr_1").set({
      street: "Av. Paulista, 1000",
      complement: "Apto 42",
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("users").doc(CLIENT_B).set({
      uid: CLIENT_B,
      displayName: "Cliente B",
      email: "clientb@example.com",
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("restaurants").doc("rest_1").set({
      name: "Cozinha Autoral",
      ownerId: OWNER_R1,
      staffUids: [STAFF_R1],
      categoryKey: "CONTEMPORARY",
      isActive: true,
      isApproved: true,
      isOpenNow: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("restaurants").doc("rest_1").collection("private").doc("payout").set({
      bankCode: "001",
    });

    await db.collection("restaurants").doc("rest_2_inactive").set({
      name: "Fornaria Pendente",
      ownerId: OWNER_R2,
      staffUids: [],
      categoryKey: "ITALIAN",
      isActive: false,
      isApproved: true,
      isOpenNow: false,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("restaurants").doc("rest_3_active").set({
      name: "Brasa e Cortes",
      ownerId: OWNER_R2,
      staffUids: [],
      categoryKey: "GRILL",
      isActive: true,
      isApproved: true,
      isOpenNow: true,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("products").doc("prod_public").set({
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_R1,
      restaurantStaffUids: [STAFF_R1],
      restaurantIsActive: true,
      restaurantIsApproved: true,
      name: "Prato Autoral",
      priceCents: 4990,
      isActive: true,
      isAvailable: true,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("products").doc("prod_unavailable").set({
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_R1,
      restaurantStaffUids: [STAFF_R1],
      restaurantIsActive: true,
      restaurantIsApproved: true,
      name: "Prato Esgotado",
      priceCents: 3500,
      isActive: true,
      isAvailable: false,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("products").doc("prod_unapproved_rest").set({
      restaurantId: "rest_2_inactive",
      restaurantOwnerId: OWNER_R2,
      restaurantStaffUids: [],
      restaurantIsActive: false,
      restaurantIsApproved: true,
      name: "Item Restaurante Desativado",
      priceCents: 2990,
      isActive: true,
      isAvailable: true,
      createdAt: created,
      updatedAt: created,
    });

    if (includeStaleDisabledProduct) {
      await db.collection("products").doc("prod_stale_flag").set({
        restaurantId: "rest_2_inactive",
        restaurantOwnerId: OWNER_R2,
        restaurantStaffUids: [],
        restaurantIsActive: true,
        restaurantIsApproved: true,
        name: "Item Flag Desatualizada",
        priceCents: 2990,
        isActive: true,
        isAvailable: true,
        createdAt: created,
        updatedAt: created,
      });
    }

    await db.collection("categories").doc("cat_contemporary").set({
      key: "CONTEMPORARY",
      name: "Contemporânea",
      displayOrder: 1,
      isActive: true,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("promotions").doc("promo_active").set({
      title: "Combo Especial",
      description: "Oferta válida hoje",
      promotionType: "COMBO",
      isSponsored: false,
      isActive: true,
      displayOrder: 1,
      managedByAdminId: ADM_MASTER,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("orders").doc("order_1").set({
      customerId: CLIENT_A,
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_R1,
      restaurantStaffUids: [STAFF_R1],
      driverId: DRIVER_1,
      status: "pending_confirmation",
      subtotalCents: 4990,
      deliveryFeeCents: 800,
      discountCents: 0,
      totalCents: 5790,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("orders").doc("order_2_other").set({
      customerId: CLIENT_B,
      restaurantId: "rest_3_active",
      restaurantOwnerId: OWNER_R2,
      restaurantStaffUids: [],
      driverId: DRIVER_2,
      status: "accepted",
      subtotalCents: 6500,
      deliveryFeeCents: 500,
      discountCents: 0,
      totalCents: 7000,
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("deliveries").doc("deliv_1").set({
      orderId: "order_1",
      customerId: CLIENT_A,
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_R1,
      restaurantStaffUids: [STAFF_R1],
      driverId: DRIVER_1,
      status: "assigned",
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("deliveries").doc("deliv_2").set({
      orderId: "order_2_other",
      customerId: CLIENT_B,
      restaurantId: "rest_3_active",
      restaurantOwnerId: OWNER_R2,
      restaurantStaffUids: [],
      driverId: DRIVER_2,
      status: "in_transit",
      createdAt: created,
      updatedAt: created,
    });

    await db.collection("audit_logs").doc("log_1").set({
      actorUid: ADM_MASTER,
      action: "CREATE_RESTAURANT",
      createdAt: created,
    });
  });
}

test("1. Unauthenticated user cannot access private data or system governance", async () => {
  await seedBaseFixtures();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("users").doc(CLIENT_A).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(CLIENT_A).collection("addresses").get());
  await assertFails(unauthDb.collection("orders").doc("order_1").get());
  await assertFails(unauthDb.collection("deliveries").doc("deliv_1").get());
  await assertFails(unauthDb.collection("administrators").doc(ADM_MASTER).get());
  await assertFails(unauthDb.collection("system_governance").doc("admin_masters").get());
  await assertFails(unauthDb.collection("audit_logs").doc("log_1").get());
  await assertFails(unauthDb.collection("restaurants").doc("rest_1").collection("private").doc("payout").get());
  await assertFails(unauthDb.collection("restaurants").doc("rest_2_inactive").get());

  await assertSucceeds(unauthDb.collection("restaurants").doc("rest_1").get());
  await assertSucceeds(unauthDb.collection("products").doc("prod_public").get());
  await assertSucceeds(unauthDb.collection("categories").doc("cat_contemporary").get());
  await assertSucceeds(unauthDb.collection("promotions").doc("promo_active").get());
});

test("2. Disabled restaurant with active product & global product queries", async () => {
  // Parte A: Restaurante desativado com produto ainda com flags ativas (janela antes da trigger)
  await seedBaseFixtures({ includeStaleDisabledProduct: true });
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const clientDb = testEnv.authenticatedContext(CLIENT_A).firestore();

  // Leitura direta do produto órfão de restaurante desativado -> BLOQUEADA ao vivo pelo get() em /restaurants/{id}
  await assertFails(unauthDb.collection("products").doc("prod_stale_flag").get());
  await assertFails(clientDb.collection("products").doc("prod_stale_flag").get());

  // Listagem aberta sem filtros de segurança -> BLOQUEADA
  await assertFails(unauthDb.collection("products").get());
  await assertFails(
    unauthDb.collection("products")
      .where("isActive", "==", true)
      .where("isAvailable", "==", true)
      .get()
  );

  // Parte B: Sincronização do backend quando o restaurante é desativado (propaga restaurantIsActive=false)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("products").doc("prod_stale_flag").update({
      restaurantIsActive: false,
    });
  });

  // Consulta global filtrada retorna apenas produtos ativos/disponíveis de restaurantes ativos e aprovados
  const snap = await assertSucceeds(
    unauthDb.collection("products")
      .where("isActive", "==", true)
      .where("isAvailable", "==", true)
      .where("restaurantIsActive", "==", true)
      .where("restaurantIsApproved", "==", true)
      .get()
  );
  assert.equal(snap.docs.length, 1);
  assert.equal(snap.docs[0].id, "prod_public");
});

test("3. Client isolation: client cannot access another client's profile, addresses, orders, or deliveries", async () => {
  await seedBaseFixtures();
  const clientADb = testEnv.authenticatedContext(CLIENT_A).firestore();

  await assertSucceeds(clientADb.collection("users").doc(CLIENT_A).get());
  await assertSucceeds(clientADb.collection("users").doc(CLIENT_A).collection("addresses").get());
  await assertSucceeds(clientADb.collection("orders").where("customerId", "==", CLIENT_A).get());
  await assertSucceeds(clientADb.collection("deliveries").where("customerId", "==", CLIENT_A).get());

  await assertFails(clientADb.collection("users").doc(CLIENT_B).get());
  await assertFails(clientADb.collection("users").get());
  await assertFails(clientADb.collection("users").doc(CLIENT_B).collection("addresses").get());
  await assertFails(clientADb.collection("orders").doc("order_2_other").get());
  await assertFails(clientADb.collection("orders").where("customerId", "==", CLIENT_B).get());
  await assertFails(clientADb.collection("deliveries").doc("deliv_2").get());
});

test("4. First Google Sign-In & Email/Password profile creation and updates preserve createdAt", async () => {
  await seedBaseFixtures();
  const googleDb = testEnv.authenticatedContext(GOOGLE_NEW_USER).firestore();
  const emailDb = testEnv.authenticatedContext(EMAIL_NEW_USER).firestore();
  const t1 = pastDate(10000);
  const t2 = pastDate(2000);

  // Primeiro login Google: verifica existência (get) -> não existe -> cria com createdAt e updatedAt
  const googleRef = googleDb.collection("users").doc(GOOGLE_NEW_USER);
  const firstSnap = await assertSucceeds(googleRef.get());
  assert.equal(firstSnap.exists, false);

  await assertSucceeds(
    googleRef.set({
      uid: GOOGLE_NEW_USER,
      displayName: "Cliente Google",
      email: "googleuser@gmail.com",
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Segundo login Google: doc existe -> SetOptions.merge() apenas com displayName, email, updatedAt
  const secondSnap = await assertSucceeds(googleRef.get());
  assert.equal(secondSnap.exists, true);
  await assertSucceeds(
    googleRef.set(
      {
        uid: GOOGLE_NEW_USER,
        displayName: "Cliente Google Atualizado",
        email: "googleuser@gmail.com",
        updatedAt: t2,
      },
      { merge: true }
    )
  );

  // Cadastro por e-mail e senha + login subsequente
  const emailRef = emailDb.collection("users").doc(EMAIL_NEW_USER);
  await assertSucceeds(
    emailRef.set({
      uid: EMAIL_NEW_USER,
      displayName: "Cliente Email",
      email: "emailuser@example.com",
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    emailRef.set(
      {
        uid: EMAIL_NEW_USER,
        displayName: "Cliente Email",
        email: "emailuser@example.com",
        updatedAt: t2,
      },
      { merge: true }
    )
  );

  // Tentativa de alterar createdAt no perfil -> BLOQUEADA
  await assertFails(
    googleRef.set(
      {
        uid: GOOGLE_NEW_USER,
        displayName: "Cliente Google",
        createdAt: t2,
        updatedAt: t2,
      },
      { merge: true }
    )
  );
});

test("5. Restaurant isolation & staff UID list validation across all elements", async () => {
  await seedBaseFixtures();
  const ownerR1Db = testEnv.authenticatedContext(OWNER_R1).firestore();
  const masterDb = testEnv.authenticatedContext(ADM_MASTER, { email_verified: true }).firestore();
  const now = pastDate(500);

  await assertSucceeds(ownerR1Db.collection("restaurants").doc("rest_1").get());
  await assertFails(ownerR1Db.collection("restaurants").doc("rest_2_inactive").get());
  await assertFails(ownerR1Db.collection("restaurants").doc("rest_3_active").collection("private").doc("payout").get());
  await assertFails(ownerR1Db.collection("orders").doc("order_2_other").get());

  // Operador tentando injetar UID arbitrário em restaurantStaffUids -> BLOQUEADO
  await assertFails(
    ownerR1Db.collection("products").doc("prod_injected").set({
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_R1,
      restaurantStaffUids: [STAFF_R1, ROGUE_UID],
      restaurantIsActive: true,
      restaurantIsApproved: true,
      name: "Prato Novo",
      priceCents: 2500,
      isActive: true,
      isAvailable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Operador tentando alterar staffUids no próprio restaurante -> BLOQUEADO
  await assertFails(
    ownerR1Db.collection("restaurants").doc("rest_1").update({
      staffUids: [STAFF_R1, ROGUE_UID],
      updatedAt: now,
    })
  );

  // ADM Master com UID inválido no índice 2 de staffUids -> BLOQUEADO
  await assertFails(
    masterDb.collection("restaurants").doc("rest_1").update({
      staffUids: [STAFF_R1, "valid_uid_2", "invalid uid!"],
      updatedAt: now,
    })
  );

  // ADM Master com lista completa de 10 UIDs válidos -> PERMITIDO
  await assertSucceeds(
    masterDb.collection("restaurants").doc("rest_1").update({
      staffUids: [
        STAFF_R1, "s2", "s3", "s4", "s5",
        "s6", "s7", "s8", "s9", "s10",
      ],
      updatedAt: now,
    })
  );
});

test("6. Driver isolation: driver cannot modify order status or financial values directly", async () => {
  await seedBaseFixtures();
  const driver1Db = testEnv.authenticatedContext(DRIVER_1).firestore();
  const now = pastDate(500);

  // Entregador lê apenas entrega atribuída e atualiza etapa válida da rota em deliveries
  await assertSucceeds(driver1Db.collection("deliveries").doc("deliv_1").get());
  await assertFails(driver1Db.collection("deliveries").doc("deliv_2").get());
  await assertSucceeds(
    driver1Db.collection("deliveries").doc("deliv_1").update({
      status: "arrived_at_restaurant",
      driverLat: -23.5505,
      driverLng: -46.6333,
      updatedAt: now,
    })
  );

  // Entregador tentando pular etapa diretamente para delivered -> BLOQUEADO
  await assertFails(
    driver1Db.collection("deliveries").doc("deliv_1").update({
      status: "delivered",
      updatedAt: now,
    })
  );

  // Entregador tentando alterar status do pedido em orders -> BLOQUEADO (sincronização exclusiva do backend)
  await assertFails(
    driver1Db.collection("orders").doc("order_1").update({
      status: "out_for_delivery",
      updatedAt: now,
    })
  );
  await assertFails(
    driver1Db.collection("orders").doc("order_1").update({
      status: "delivered",
      updatedAt: now,
    })
  );

  // Entregador tentando modificar valores financeiros do pedido -> BLOQUEADO
  await assertFails(
    driver1Db.collection("orders").doc("order_1").update({
      deliveryFeeCents: 9900,
      totalCents: 14890,
      updatedAt: now,
    })
  );

  // Entregador tentando injetar campo financeiro em deliveries -> BLOQUEADO
  await assertFails(
    driver1Db.collection("deliveries").doc("deliv_1").update({
      driverPayoutCents: 99999,
      updatedAt: now,
    })
  );
});

test("7. Configurable admin permissions (15 items) & client-side Master lock", async () => {
  await seedBaseFixtures();
  const masterDb = testEnv.authenticatedContext(ADM_MASTER, { email_verified: true }).firestore();
  const customAdminDb = testEnv.authenticatedContext(ADM_CUSTOM, { email_verified: true }).firestore();
  const rogueDb = testEnv.authenticatedContext(ROGUE_UID, { email_verified: true }).firestore();
  const now = pastDate(500);

  // Usuário comum tentando se promover -> BLOQUEADO
  await assertFails(
    rogueDb.collection("users").doc(ROGUE_UID).set({
      uid: ROGUE_UID,
      displayName: "Rogue",
      level: "master",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    rogueDb.collection("administrators").doc(ROGUE_UID).set({
      uid: ROGUE_UID,
      email: "rogue@example.com",
      displayName: "Rogue",
      level: "master",
      rank: 0,
      isActive: true,
      permissions: ["system.all"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin subordinado tentando se promover -> BLOQUEADO
  await assertFails(
    customAdminDb.collection("administrators").doc(ADM_CUSTOM).update({
      level: "master",
      rank: 0,
      updatedAt: now,
    })
  );

  // Criação e atualização de nível configurável com 15 permissões individuais sem estourar limites do Firestore
  const fifteenPerms = [
    "orders.read", "orders.write", "deliveries.read", "deliveries.write",
    "restaurants.read", "restaurants.write", "catalog.read", "catalog.write",
    "promotions.read", "promotions.write", "users.read", "audit.read",
    "admins.read", "finance.read", "support.write",
  ];
  await assertSucceeds(
    masterDb.collection("administrators").doc("adm_custom_15").set({
      uid: "adm_custom_15",
      email: "ops15@tazzifood.com",
      displayName: "Operador Configurável",
      level: "custom_ops_tier_3",
      rank: 3,
      roleLabel: "Operações Avançadas",
      isActive: true,
      permissions: fifteenPerms,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    masterDb.collection("administrators").doc("adm_custom_15").update({
      level: "custom_ops_tier_4",
      rank: 4,
      permissions: [...fifteenPerms.slice(0, 14), "analytics.read"],
      updatedAt: now,
    })
  );

  // Cliente SDK não pode desativar, rebaixar ou remover conta Master diretamente (exige transação do backend)
  await assertFails(
    masterDb.collection("administrators").doc(ADM_MASTER).update({
      isActive: false,
      updatedAt: now,
    })
  );
  await assertFails(masterDb.collection("administrators").doc(ADM_MASTER).delete());
});

test("8. Backend transaction: blocks removing, deactivating, or demoting the last ADM Master", async () => {
  await seedBaseFixtures({ includeSecondMaster: false });

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    const masterAuth = { uid: ADM_MASTER, token: { email_verified: true } };

    // Tentativa de remover o último ADM Master
    await assert.rejects(
      () => removeAdminTransaction(db, {
        auth: masterAuth,
        targetAdminId: ADM_MASTER,
      }),
      (err) => err instanceof GovernanceError && err.code === "failed-precondition"
    );

    // Tentativa de desativar o último ADM Master
    await assert.rejects(
      () => updateAdminHierarchyTransaction(db, {
        auth: masterAuth,
        targetAdminId: ADM_MASTER,
        nextData: { isActive: false },
      }),
      (err) => err instanceof GovernanceError && err.code === "failed-precondition"
    );

    // Tentativa de rebaixar o último ADM Master
    await assert.rejects(
      () => updateAdminHierarchyTransaction(db, {
        auth: masterAuth,
        targetAdminId: ADM_MASTER,
        nextData: { level: "operations", rank: 1 },
      }),
      (err) => err instanceof GovernanceError && err.code === "failed-precondition"
    );

    // Confirma que o último ADM Master segue intacto e ativo
    const snap = await db.collection("administrators").doc(ADM_MASTER).get();
    assert.equal(snap.data().isActive, true);
    assert.equal(snap.data().level, "master");
    assert.equal(snap.data().rank, 0);
  });
});

test("9. Backend transaction: two ADM Masters executing concurrent hierarchy mutations preserve at least 1 Master", async () => {
  await seedBaseFixtures({ includeSecondMaster: true });

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const master1Auth = { uid: ADM_MASTER, token: { email_verified: true } };
    const master2Auth = { uid: ADM_MASTER_2, token: { email_verified: true } };

    // Cenário A: Dois Masters tentando remover um ao outro SIMULTANEAMENTE
    const removalResults = await Promise.allSettled([
      removeAdminTransaction(db, {
        auth: master1Auth,
        targetAdminId: ADM_MASTER_2,
        auditLogId: "audit_concurrent_del_1",
      }),
      removeAdminTransaction(db, {
        auth: master2Auth,
        targetAdminId: ADM_MASTER,
        auditLogId: "audit_concurrent_del_2",
      }),
    ]);

    const fulfilled = removalResults.filter((r) => r.status === "fulfilled");
    const rejected = removalResults.filter((r) => r.status === "rejected");
    assert.equal(fulfilled.length, 1);
    assert.equal(rejected.length, 1);

    const govSnapAfterDelete = await db.collection("system_governance").doc("admin_masters").get();
    assert.equal(govSnapAfterDelete.data().activeMasterUids.length, 1);
    const survivorUid = govSnapAfterDelete.data().activeMasterUids[0];
    const survivorDoc = await db.collection("administrators").doc(survivorUid).get();
    assert.equal(survivorDoc.exists, true);
    assert.equal(survivorDoc.data().isActive, true);
    assert.equal(survivorDoc.data().level, "master");

    // Cenário B: Recria segundo Master e executa duas alterações simultâneas de hierarquia no subordinado ADM_CUSTOM
    await updateAdminHierarchyTransaction(db, {
      auth: { uid: survivorUid, token: { email_verified: true } },
      targetAdminId: survivorUid === ADM_MASTER ? ADM_MASTER_2 : ADM_MASTER,
      nextData: {
        email: "restored_master@tazzifood.com",
        displayName: "Master 2",
        level: "master",
        rank: 0,
        isActive: true,
        permissions: ["system.all"],
      },
      auditLogId: "audit_restore_master",
    });

    const versionBefore = (await db.collection("system_governance").doc("admin_masters").get()).data().version;

    const concurrentHierarchyEdits = await Promise.all([
      updateAdminHierarchyTransaction(db, {
        auth: master1Auth,
        targetAdminId: ADM_CUSTOM,
        nextData: { level: "regional_ops", rank: 2, permissions: ["orders.read", "orders.write"] },
        auditLogId: "audit_concurrent_hier_1",
      }),
      updateAdminHierarchyTransaction(db, {
        auth: master2Auth,
        targetAdminId: ADM_CUSTOM,
        nextData: { level: "regional_director", rank: 1, permissions: ["orders.read", "deliveries.read", "restaurants.read"] },
        auditLogId: "audit_concurrent_hier_2",
      }),
    ]);

    assert.equal(concurrentHierarchyEdits.length, 2);
    const govSnapAfterEdits = await db.collection("system_governance").doc("admin_masters").get();
    assert.equal(govSnapAfterEdits.data().version, versionBefore + 2);
    assert.equal(govSnapAfterEdits.data().activeMasterUids.length, 2);
  });
});

test("10. Price & status tampering blocked for clients and restaurant operators", async () => {
  await seedBaseFixtures();
  const clientADb = testEnv.authenticatedContext(CLIENT_A).firestore();
  const ownerR1Db = testEnv.authenticatedContext(OWNER_R1).firestore();
  const now = pastDate(500);

  await assertFails(
    clientADb.collection("orders").doc("order_fake").set({
      customerId: CLIENT_A,
      restaurantId: "rest_1",
      restaurantOwnerId: OWNER_R1,
      restaurantStaffUids: [STAFF_R1],
      status: "pending_confirmation",
      subtotalCents: 1,
      deliveryFeeCents: 0,
      discountCents: 0,
      totalCents: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    clientADb.collection("orders").doc("order_1").update({
      totalCents: 100,
      updatedAt: now,
    })
  );

  await assertFails(
    ownerR1Db.collection("orders").doc("order_1").update({
      subtotalCents: 9990,
      totalCents: 10790,
      updatedAt: now,
    })
  );

  await assertFails(
    ownerR1Db.collection("orders").doc("order_1").update({
      status: "ready_for_pickup",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerR1Db.collection("orders").doc("order_1").update({
      status: "accepted",
      restaurantNotes: "Preparo iniciado",
      updatedAt: now,
    })
  );
});
