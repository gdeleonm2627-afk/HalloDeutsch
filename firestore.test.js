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

test("Unauthenticated user cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lessonProgress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vocabMastery").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      preferredLevel: "EASY",
      xp: 0,
      streakDays: 0,
      dailyGoalWords: 10,
      wordsPracticedToday: 0,
      lastPracticeDate: "",
      completedLessonsCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile: owner create, partial update, and security guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Gabriel",
      preferredLevel: "EASY",
      xp: 0,
      streakDays: 1,
      dailyGoalWords: 10,
      wordsPracticedToday: 0,
      lastPracticeDate: "2026-12-18",
      completedLessonsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update succeeds while preserving createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      preferredLevel: "MEDIUM",
      completedLessonsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      xp: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject listing root /users collection
  await assertFails(aliceDb.collection("users").get());
});

test("LessonProgress: create, list, partial update, and @DocumentId exclusion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Empty list query succeeds on user-scoped subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessonProgress").get()
  );

  // Create without 'id' field (matches @DocumentId Kotlin model)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessonProgress")
      .doc("easy_greetings")
      .set({
        userId: ALICE_UID,
        lessonTitle: "Saludos y Cortesía",
        level: "EASY",
        bestScore: 85,
        attempts: 1,
        completed: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Update score & attempts
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessonProgress")
      .doc("easy_greetings")
      .update({
        bestScore: 100,
        attempts: 2,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject payload containing @DocumentId 'id'
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessonProgress")
      .doc("easy_food")
      .set({
        id: "easy_food",
        userId: ALICE_UID,
        lessonTitle: "Comida",
        level: "EASY",
        bestScore: 90,
        attempts: 1,
        completed: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject invalid level enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessonProgress")
      .doc("invalid_level")
      .set({
        userId: ALICE_UID,
        lessonTitle: "Invalid",
        level: "EXPERT",
        bestScore: 90,
        attempts: 1,
        completed: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lessonProgress").get()
  );
});

test("VocabMastery: create, list, update favorite/mastery, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabMastery")
      .doc("easy_kaffee")
      .set({
        userId: ALICE_UID,
        german: "Kaffee",
        article: "der",
        spanish: "Café",
        level: "EASY",
        mastery: 3,
        correctCount: 3,
        practiceCount: 4,
        favorite: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocabMastery").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabMastery")
      .doc("easy_kaffee")
      .update({
        mastery: 4,
        correctCount: 4,
        practiceCount: 5,
        favorite: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Out-of-bounds mastery (> 5) rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabMastery")
      .doc("easy_kaffee")
      .update({
        mastery: 9,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Cross-user access rejected
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabMastery")
      .doc("easy_kaffee")
      .get()
  );
});
