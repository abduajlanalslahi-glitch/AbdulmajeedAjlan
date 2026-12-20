const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "bdalmjydjlan6@gmail.com";
const ADMIN_UID = "admin_uid_001";
const EMP_UID = "emp_uid_001";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const past = () => new Date(Date.now() - 1000);
const adminCtx = () =>
  testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });

const seedEmployee = async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("employees").doc(EMP_UID).set({
      assignedBy: ADMIN_UID,
      createdAt: past(),
    });
  });
};

test("Unauthenticated guests can browse products and categories, cannot write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("categories").doc("phones").set({
      name: "الهواتف الذكية",
      nameEn: "Smartphones",
      icon: "phone",
      sortOrder: 1,
    });
    await ctx.firestore().collection("products").doc("prod_1").set({
      name: "iPhone 16 Pro Max",
      description: "هاتف رائد بشاشة ProMotion",
      price: 5299,
      stock: 8,
      category: "phones",
      images: ["local:img_hero_flagship"],
      featured: true,
      specs: { storage: "256GB" },
      createdAt: past(),
      updatedAt: past(),
    });
  });

  const guestDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(guestDb.collection("categories").get());
  await assertSucceeds(guestDb.collection("products").get());
  await assertSucceeds(guestDb.collection("products").doc("prod_1").get());
  await assertFails(
    guestDb.collection("products").doc("prod_hack").set({
      name: "Hack",
      description: "Blocked write",
      price: 10,
      stock: 1,
      category: "phones",
      images: ["local:img_hero_flagship"],
      featured: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(guestDb.collection("users").get());
  await assertFails(guestDb.collection("orders").get());
  await assertFails(guestDb.collection("messages").get());
});

test("Email spoofing attack without email_verified is blocked", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("categories").doc("hack").set({
      name: "Fake",
      nameEn: "Fake",
      icon: "phone",
      sortOrder: 9,
    })
  );
  await assertFails(spoofDb.collection("users").get());
});

test("Users PII isolation and anti-role-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = past();

  // Customer can create own profile as customer
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "سارة أحمد",
      email: "sara@example.com",
      phone: "0551234567",
      role: "customer",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot self-assign admin role
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "مهاجم",
      email: "bob@example.com",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot read another user's profile or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Customer cannot escalate own role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: past(),
    })
  );

  // Customer can update own name/phone
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "سارة محمد",
      updatedAt: past(),
    })
  );

  // Admin can list users and update roles
  await assertSucceeds(adminCtx().firestore().collection("users").get());
  await assertSucceeds(
    adminCtx().firestore().collection("users").doc(ALICE_UID).update({
      role: "employee",
      updatedAt: past(),
    })
  );
});

test("Products RBAC: Employee can add/edit but NOT delete; Admin can delete", async () => {
  await seedEmployee();
  const empDb = testEnv.authenticatedContext(EMP_UID).firestore();
  const adminDb = adminCtx().firestore();
  const now = past();

  await assertSucceeds(
    empDb.collection("products").doc("p_emp_1").set({
      name: "شاحن GaN 65W",
      description: "شاحن سريع أصلي بضمان أبو درغام",
      price: 189,
      stock: 25,
      category: "accessories",
      images: ["local:img_product_accessories"],
      featured: false,
      specs: { power: "65W" },
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    empDb.collection("products").doc("p_bad_id").set({
      id: "p_bad_id",
      name: "Bad",
      description: "Should fail",
      price: 100,
      stock: 2,
      category: "phones",
      images: ["local:img_hero_flagship"],
      featured: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Employee can edit
  await assertSucceeds(
    empDb.collection("products").doc("p_emp_1").update({
      price: 175,
      updatedAt: past(),
    })
  );

  // Employee CANNOT delete
  await assertFails(empDb.collection("products").doc("p_emp_1").delete());

  // Admin CAN delete
  await assertSucceeds(adminDb.collection("products").doc("p_emp_1").delete());
});

test("Messages thread isolation & role replies", async () => {
  await seedEmployee();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const empDb = testEnv.authenticatedContext(EMP_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("messages").doc("m_1").set({
      userId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "سارة",
      content: "هل يتوفر iPhone 16 Pro Max؟",
      read: false,
      timestamp: past(),
    })
  );

  // Alice can query her own thread
  await assertSucceeds(
    aliceDb.collection("messages").where("userId", "==", ALICE_UID).get()
  );

  // Bob cannot read Alice's message or unfiltered list
  await assertFails(bobDb.collection("messages").doc("m_1").get());
  await assertFails(bobDb.collection("messages").get());

  // Employee can read & reply to Alice's thread
  await assertSucceeds(empDb.collection("messages").get());
  await assertSucceeds(
    empDb.collection("messages").doc("m_2").set({
      userId: ALICE_UID,
      senderId: EMP_UID,
      senderName: "دعم أبو درغام",
      content: "نعم متوفر في الفرع الرئيسي",
      read: false,
      timestamp: past(),
    })
  );
});

test("Orders & ServiceRequests ownership + terminal status protection", async () => {
  await seedEmployee();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const empDb = testEnv.authenticatedContext(EMP_UID).firestore();
  const adminDb = adminCtx().firestore();
  const now = past();

  await assertSucceeds(
    aliceDb.collection("serviceRequests").doc("sr_1").set({
      userId: ALICE_UID,
      customerName: "سارة",
      phone: "0551234567",
      deviceModel: "iPhone 15 Pro",
      type: "maintenance",
      description: "تبديل شاشة أصلية",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's request
  await assertFails(bobDb.collection("serviceRequests").doc("sr_1").get());

  // Alice can query own requests
  await assertSucceeds(
    aliceDb.collection("serviceRequests").where("userId", "==", ALICE_UID).get()
  );

  // Employee can move to completed
  await assertSucceeds(
    empDb.collection("serviceRequests").doc("sr_1").update({
      status: "completed",
      updatedAt: past(),
    })
  );

  // Employee cannot modify terminal status
  await assertFails(
    empDb.collection("serviceRequests").doc("sr_1").update({
      status: "pending",
      updatedAt: past(),
    })
  );

  // Admin can reopen if needed
  await assertSucceeds(
    adminDb.collection("serviceRequests").doc("sr_1").update({
      status: "in_progress",
      updatedAt: past(),
    })
  );
});

test("Favorites strictly private per user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("favorites").doc(ALICE_UID).set({
      userId: ALICE_UID,
      productIds: ["prod_1", "prod_2"],
      updatedAt: past(),
    })
  );
  await assertFails(bobDb.collection("favorites").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("favorites").doc(ALICE_UID).update({
      productIds: [],
      updatedAt: past(),
    })
  );
});

test("Future timestamp injection is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const future = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("favorites").doc(ALICE_UID).set({
      userId: ALICE_UID,
      productIds: ["prod_1"],
      updatedAt: future,
    })
  );
});
