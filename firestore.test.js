const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("cities").get());
  await assertFails(unauthDb.collection("app_config").doc("market").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("calculations").get());
});

test("User profile: owner create, partial update, cross-user & ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredCity: "Chennai",
      preferredLanguage: "en",
      darkThemeEnabled: true,
      favoritePurity: "22K",
      calculationCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ta",
      calculationCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (e.g. role escalation)
  await assertFails(
    aliceDb.collection("users").doc("alice_ghost").set({
      userId: "alice_ghost",
      displayName: "Ghost",
      preferredCity: "Chennai",
      preferredLanguage: "en",
      darkThemeEnabled: true,
      favoritePurity: "22K",
      calculationCount: 0,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read/update fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
});

test("Saved calculations: owner CRUD succeeds, @DocumentId 'id' and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const calcRef = aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1");
  await assertSucceeds(
    calcRef.set({
      userId: ALICE_UID,
      title: "22K Necklace",
      metalType: "GOLD",
      purity: "22K",
      weightGrams: 16.5,
      ratePerGram: 7400.0,
      makingChargeType: "PERCENTAGE",
      makingChargeInput: 12.0,
      makingChargeAmount: 14652.0,
      wastagePercentage: 2.0,
      wastageAmount: 2442.0,
      stoneCharges: 1500.0,
      gstPercentage: 3.0,
      gstAmount: 4220.82,
      metalValue: 122100.0,
      subtotal: 140694.0,
      finalPrice: 144914.82,
      shopName: "Sri Gold House",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").get()
  );

  await assertSucceeds(
    calcRef.update({
      title: "22K Bridal Necklace",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    calcRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_2").set({
      id: "calc_2",
      userId: ALICE_UID,
      title: "Bad Calc",
      metalType: "GOLD",
      purity: "22K",
      weightGrams: 10.0,
      ratePerGram: 7400.0,
      makingChargeType: "PERCENTAGE",
      makingChargeInput: 10.0,
      makingChargeAmount: 7400.0,
      wastagePercentage: 1.0,
      wastageAmount: 740.0,
      stoneCharges: 0.0,
      gstPercentage: 3.0,
      gstAmount: 2464.2,
      metalValue: 74000.0,
      subtotal: 82140.0,
      finalPrice: 84604.2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calculations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").delete());
});

test("Quotations & Price Alerts: owner CRUD succeeds, cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotations").doc("q1").set({
      userId: ALICE_UID,
      shopName: "Shop A",
      itemName: "Bangle",
      purity: "22K",
      weightGrams: 12.0,
      ratePerGram: 7350.0,
      makingChargeType: "PERCENTAGE",
      makingChargeInput: 10.0,
      makingChargeAmount: 8820.0,
      wastagePercentage: 2.0,
      wastageAmount: 1764.0,
      stoneCharges: 0.0,
      gstPercentage: 3.0,
      gstAmount: 2963.52,
      finalPrice: 101747.52,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("a1").set({
      userId: ALICE_UID,
      metalType: "GOLD",
      purity: "22K",
      city: "Chennai",
      targetRatePerGram: 7200.0,
      direction: "BELOW",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quotations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("alerts").get());
});

test("Admin security: verified admin can write market config & cities; spoofed unverified email & regular users denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: "yuva78774@gmail.com",
    email_verified: false,
  }).firestore();

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "yuva78774@gmail.com",
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2000);
  const marketPayload = {
    defaultGstPercent: 3.0,
    defaultMakingPercent: 12.0,
    defaultWastagePercent: 2.0,
    spotApiEnabled: true,
    spotApiProvider: "Gold-API + Frankfurter FX",
    importDutyFactor: 1.06,
    adminOverrideActive: false,
    overrideGold24kPerGram: 0.0,
    overrideGold22kPerGram: 0.0,
    overrideGold18kPerGram: 0.0,
    overrideSilverPerGram: 0.0,
    rateSourceNote: "Live Spot + Indian Bullion Factor",
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  // Non-admin & unverified spoof fail
  await assertFails(aliceDb.collection("app_config").doc("market").set(marketPayload));
  await assertFails(spoofedAdminDb.collection("app_config").doc("market").set(marketPayload));
  await assertFails(aliceDb.collection("cities").doc("chennai").set({
    name: "Chennai",
    state: "Tamil Nadu",
    premiumPerGram24k: 45.0,
    silverPremiumPerGram: 2.0,
    active: true,
    updatedAt: now,
  }));

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("app_config").doc("market").set(marketPayload));
  await assertSucceeds(adminDb.collection("cities").doc("chennai").set({
    name: "Chennai",
    state: "Tamil Nadu",
    premiumPerGram24k: 45.0,
    silverPremiumPerGram: 2.0,
    active: true,
    updatedAt: now,
  }));

  // Signed-in regular user can read market config & cities
  await assertSucceeds(aliceDb.collection("app_config").doc("market").get());
  await assertSucceeds(aliceDb.collection("cities").get());
  // Regular user cannot list all users; admin can
  await assertFails(aliceDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").get());
});
