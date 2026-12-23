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

test("Unauthenticated users cannot read or write profiles or stock", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("stock").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      businessType: "dealer",
      businessName: "Unauthorized",
      ownerName: "Hacker",
      defaultCurrencyCode: "BDT",
      dailyClosingTime: "21:00",
      language: "en",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create & update profile with valid ISO 4217 currency and shop subtype", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      businessType: "shop",
      shopSubtype: "pharmacy",
      businessName: "Care Pharmacy",
      ownerName: "Alice",
      defaultCurrencyCode: "BDT",
      dailyClosingTime: "21:00",
      language: "bn",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      businessName: "Care Plus Pharmacy",
      defaultCurrencyCode: "USD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid currency code and ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultCurrencyCode: "bdt",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      businessName: "Tampered Time",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stock").doc("stk_1").set({
      userId: ALICE_UID,
      entryId: "stk_1",
      profileType: "dealer",
      productName: "Miniket Rice",
      unitType: "Sack",
      quantity: 20,
      unitSize: 50,
      unitSizeUnit: "kg",
      currencyCode: "BDT",
      buyPrice: 3400,
      sellPrice: 3700,
      date: "2026-12-23",
      status: "active",
      notes: "Lot A",
      clientUpdatedAt: 1700000000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("stock").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stock").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stock").doc("stk_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stock").doc("stk_1").delete());
});

test("Expense & exchangeRate validation rules accept valid payloads and block invalid writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      userId: ALICE_UID,
      entryId: "exp_1",
      profileType: "online_seller",
      category: "courier",
      description: "Steadfast delivery",
      amount: 520,
      currencyCode: "BDT",
      date: "2026-12-23",
      clientUpdatedAt: 1700000000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exchangeRates").doc("USD").set({
      userId: ALICE_UID,
      currencyCode: "USD",
      rateToBase: 120.5,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("exchangeRates").doc("EUR").set({
      userId: ALICE_UID,
      currencyCode: "EUR",
      rateToBase: -5,
      updatedAt: ts,
    })
  );
});
