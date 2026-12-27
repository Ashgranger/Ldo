const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(userId, now) {
  return {
    userId,
    nickname: "PeakPlayer",
    avatarId: 2,
    accentFrameId: 0,
    coins: 500,
    xp: 250,
    level: 2,
    dailyStreak: 3,
    totalDailyClaims: 3,
    totalWins: 4,
    totalMatches: 6,
    totalCaptures: 9,
    totalSixes: 18,
    createdAt: now,
    updatedAt: now,
  };
}

function validMatchPayload(userId, now) {
  return {
    userId,
    winnerName: "PeakPlayer",
    winnerColor: "RED",
    mode: "COMPUTER",
    totalTurns: 42,
    durationSeconds: 315,
    coinsAwarded: 120,
    xpAwarded: 150,
    humanWon: true,
    createdAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write profiles or matches", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set(validMatchPayload(ALICE_UID, past))
  );
});

test("Owner can create, read, and partially update their profile; invalid writes fail", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).get());

  // Valid partial update (preserves createdAt and userId)
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).update({
      nickname: "PeakChamp",
      coins: 600,
      xp: 350,
      level: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra ghost field (Shadow Update Test)
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      coins: 700,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject oversized nickname
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      nickname: "A".repeat(40),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' written into map on create
  await assertFails(
    db.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, created),
      id: BOB_UID,
    })
  );
});

test("Cross-user access to profiles and matches is strictly denied", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, past));
    await adminDb.collection("users").doc(BOB_UID).collection("matches").doc("m_bob").set(validMatchPayload(BOB_UID, past));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ nickname: "Hacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("matches").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("matches").doc("m_bob").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("matches").doc("m_bob").delete());
});

test("Owner can create, list, and delete immutable match records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_01").set(validMatchPayload(ALICE_UID, now))
  );

  // Empty & populated subcollection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );

  // Matches are immutable — update must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_01").update({
      coinsAwarded: 99999,
    })
  );

  // Invalid enum value fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_02").set({
      ...validMatchPayload(ALICE_UID, now),
      winnerColor: "PURPLE",
    })
  );

  // Owner can delete their own match record
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_01").delete()
  );
});
