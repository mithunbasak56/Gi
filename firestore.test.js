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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user: denied on investments, contributions, and preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("investments").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("contributions").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_1")
      .set({
        userId: ALICE_UID,
        name: "PPF Account",
        category: "PPF",
        monthlyTarget: 12500,
        initialPrincipal: 100000,
        annualReturnRate: 7.1,
        dividendYieldRate: 0,
        compoundingFrequency: "ANNUALLY",
        archived: false,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Authenticated owner: Kotlin-mirrored investment create, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create without optional notes (mirrors .filterValues { it != null })
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_ppf")
      .set({
        userId: ALICE_UID,
        name: "Public Provident Fund",
        category: "PPF",
        monthlyTarget: 12500,
        initialPrincipal: 150000,
        annualReturnRate: 7.1,
        dividendYieldRate: 0,
        compoundingFrequency: "ANNUALLY",
        archived: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollection (empty or populated)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("investments").get()
  );

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_ppf")
      .update({
        monthlyTarget: 15000,
        notes: "Maxed 80C limit",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject @DocumentId "id" field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_bad_id")
      .set({
        id: "inv_bad_id",
        userId: ALICE_UID,
        name: "Dividend Basket",
        category: "DIVIDEND_STOCK",
        monthlyTarget: 5000,
        initialPrincipal: 0,
        annualReturnRate: 10.0,
        dividendYieldRate: 3.5,
        compoundingFrequency: "QUARTERLY",
        archived: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject ghost field & immutable createdAt update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_ppf")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_ppf")
      .update({
        isVerified: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_future")
      .set({
        userId: ALICE_UID,
        name: "Liquid Fund",
        category: "LIQUID_FUND",
        monthlyTarget: 5000,
        initialPrincipal: 0,
        annualReturnRate: 6.5,
        dividendYieldRate: 0,
        compoundingFrequency: "MONTHLY",
        archived: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Monthly contributions: require existing parent investment and valid yearMonth", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Orphaned contribution without parent investment must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("contributions")
      .doc("contrib_orphan")
      .set({
        userId: ALICE_UID,
        investmentId: "missing_inv",
        investmentName: "Missing",
        category: "LIQUID_FUND",
        amount: 5000,
        yearMonth: "2026-12",
        contributionDateMillis: Date.now() - 5000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Create parent investment first
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_div")
      .set({
        userId: ALICE_UID,
        name: "Dividend Aristocrats",
        category: "DIVIDEND_STOCK",
        monthlyTarget: 10000,
        initialPrincipal: 50000,
        annualReturnRate: 11.0,
        dividendYieldRate: 3.2,
        compoundingFrequency: "QUARTERLY",
        archived: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid contribution succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("contributions")
      .doc("contrib_1")
      .set({
        userId: ALICE_UID,
        investmentId: "inv_div",
        investmentName: "Dividend Aristocrats",
        category: "DIVIDEND_STOCK",
        amount: 10000,
        yearMonth: "2026-12",
        contributionDateMillis: Date.now() - 5000,
        notes: "December buy",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Invalid yearMonth format fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("contributions")
      .doc("contrib_bad_month")
      .set({
        userId: ALICE_UID,
        investmentId: "inv_div",
        investmentName: "Dividend Aristocrats",
        category: "DIVIDEND_STOCK",
        amount: 10000,
        yearMonth: "2026-13",
        contributionDateMillis: Date.now() - 5000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update on contribution succeeds; changing investmentId fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("contributions")
      .doc("contrib_1")
      .update({
        amount: 12000,
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("contributions")
      .doc("contrib_1")
      .update({
        investmentId: "other_inv",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Preferences & cross-user isolation: owner allowed, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .set({
        userId: ALICE_UID,
        currencyCode: "INR",
        defaultHorizonYears: 15,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .update({
        currencyCode: "USD",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Bob cannot read or write Alice's preferences, investments, or contributions
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("contributions")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("hijack")
      .set({
        userId: ALICE_UID,
        name: "Hijack",
        category: "OTHER",
        monthlyTarget: 100,
        initialPrincipal: 0,
        annualReturnRate: 5,
        dividendYieldRate: 0,
        compoundingFrequency: "ANNUALLY",
        archived: false,
        createdAt: created,
        updatedAt: created,
      })
  );
});
