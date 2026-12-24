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

function validAccountPayload(userId, now = new Date(Date.now() - 1000)) {
  return {
    userId,
    name: "High-Yield Savings",
    institution: "Ally Bank",
    accountType: "HIGH_YIELD_SAVINGS",
    balance: 15000.5,
    apyRate: 4.35,
    interestDirection: "EARNING",
    compoundingFrequency: "DAILY",
    colorTheme: "EMERALD",
    lastFour: "4821",
    notes: "Emergency fund",
    createdAt: now,
    updatedAt: now,
  };
}

function validCardPayload(userId, linkedAccountId = "", now = new Date(Date.now() - 1000)) {
  return {
    userId,
    nickname: "Sapphire Rewards",
    issuer: "Chase",
    cardType: "CREDIT",
    network: "VISA",
    lastFour: "9012",
    linkedAccountId,
    balance: 1240.75,
    creditLimit: 10000.0,
    aprRate: 21.99,
    interestDirection: "PAYING",
    statementCloseDay: 18,
    dueDay: 12,
    autopayEnabled: true,
    colorTheme: "OBSIDIAN",
    notes: "Daily driver",
    createdAt: now,
    updatedAt: now,
  };
}

function validEventPayload(userId, targetType, targetId, targetName, now = new Date(Date.now() - 1000)) {
  return {
    userId,
    title: targetType === "ACCOUNT" ? "Monthly Interest Earned" : "APR Finance Charge",
    amount: targetType === "ACCOUNT" ? 54.2 : 22.8,
    direction: targetType === "ACCOUNT" ? "EARNING" : "PAYING",
    targetType,
    targetId,
    targetName,
    rateApplied: targetType === "ACCOUNT" ? 4.35 : 21.99,
    eventDateMillis: Date.now() - 5000,
    notes: "",
    createdAt: now,
    updatedAt: now,
  };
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any CardLedger subcollection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/accounts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/cards`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/interest_events`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").set(validAccountPayload(ALICE_UID))
  );
});

test("Owner can create, update, list, and delete bank accounts; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty list allowed for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/accounts`).get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").set(validAccountPayload(ALICE_UID, created))
  );

  // Cross-user read/write/delete denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/accounts`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").delete());

  // Valid partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").update({
      balance: 16000.0,
      apyRate: 4.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId id field / immutable createdAt mutation / future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_2").set({
      ...validAccountPayload(ALICE_UID, created),
      id: "acc_2",
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_3").set({
      ...validAccountPayload(ALICE_UID, new Date(Date.now() + 60000)),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_4").set({
      ...validAccountPayload(ALICE_UID, created),
      lastFour: "1234567890123456", // Full account digits must be rejected
    })
  );
});

test("Cards validate linked account existence and support unlinking on batch delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Linking to non-existent account fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cards`).doc("card_bad").set(validCardPayload(ALICE_UID, "missing_acc", created))
  );

  // Unlinked card succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cards`).doc("card_unlinked").set(validCardPayload(ALICE_UID, "", created))
  );

  // Create account then linked card succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").set(validAccountPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cards`).doc("card_1").set(validCardPayload(ALICE_UID, "acc_1", created))
  );

  // Unlinking card and deleting account in batch succeeds (mirrors deleteAccountAndUnlinkCards)
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection(`users/${ALICE_UID}/cards`).doc("card_1"), {
    linkedAccountId: "",
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.delete(aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1"));
  await assertSucceeds(batch.commit());
});

test("Interest events enforce target existence, positive amount, and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Fails when target account does not exist
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/interest_events`).doc("ev_bad").set(
      validEventPayload(ALICE_UID, "ACCOUNT", "no_such_acc", "Ghost Account", created)
    )
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_1").set(validAccountPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cards`).doc("card_1").set(validCardPayload(ALICE_UID, "acc_1", created))
  );

  // Valid earning event on account
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/interest_events`).doc("ev_1").set(
      validEventPayload(ALICE_UID, "ACCOUNT", "acc_1", "High-Yield Savings", created)
    )
  );

  // Valid paying event on card
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/interest_events`).doc("ev_2").set(
      validEventPayload(ALICE_UID, "CARD", "card_1", "Sapphire Rewards", created)
    )
  );

  // Zero or negative amount rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/interest_events`).doc("ev_zero").set({
      ...validEventPayload(ALICE_UID, "CARD", "card_1", "Sapphire Rewards", created),
      amount: 0,
    })
  );

  // Cross-user cannot read or delete Alice's interest events
  await assertFails(bobDb.collection(`users/${ALICE_UID}/interest_events`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/interest_events`).doc("ev_1").delete());
});
