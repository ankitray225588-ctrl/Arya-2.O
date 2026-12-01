const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A = "student_a_101";
const STUDENT_B = "student_b_202";
const ADMIN_UID = "admin_ankit_001";
const ADMIN_EMAIL = "ankitray225588@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).get());
  await assertFails(
    unauthDb.collection("subjects").where("published", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("study_notes").where("published", "==", true).get()
  );
});

test("Student can create own profile with student/free defaults, but cannot self-assign admin or premium", async () => {
  const studentDb = testEnv
    .authenticatedContext(STUDENT_A, {
      email: "student.a@example.com",
      email_verified: true,
    })
    .firestore();

  const now = pastTime();
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      displayName: "Aarav Kumar",
      email: "student.a@example.com",
      selectedClass: 10,
      selectedBoard: "CBSE",
      preferredLanguage: "English",
      role: "student",
      subscriptionTier: "free",
      dailyGoalMinutes: 30,
      todayStudiedMinutes: 0,
      streakDays: 1,
      totalXp: 0,
      leaderboardOptIn: false,
      earnedBadges: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update of allowed fields succeeds
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A).update({
      selectedClass: 11,
      selectedBoard: "Bihar Board",
      preferredLanguage: "Hindi",
      updatedAt: pastTime(500),
    })
  );

  // Cannot escalate role or subscriptionTier
  await assertFails(
    studentDb.collection("users").doc(STUDENT_A).update({
      role: "admin",
      updatedAt: pastTime(200),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_A).update({
      subscriptionTier: "premium",
      updatedAt: pastTime(200),
    })
  );

  // Cannot create profile with admin role directly
  const studentBDb = testEnv
    .authenticatedContext(STUDENT_B, {
      email: "student.b@example.com",
      email_verified: true,
    })
    .firestore();
  await assertFails(
    studentBDb.collection("users").doc(STUDENT_B).set({
      userId: STUDENT_B,
      displayName: "Hacker",
      email: "student.b@example.com",
      selectedClass: 12,
      selectedBoard: "CBSE",
      preferredLanguage: "English",
      role: "admin",
      subscriptionTier: "free",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Student cannot read another student's PII profile or list all users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = pastTime();
    await db.collection("users").doc(STUDENT_B).set({
      userId: STUDENT_B,
      displayName: "Priya Sharma",
      email: "priya.private@example.com",
      selectedClass: 9,
      selectedBoard: "CBSE",
      preferredLanguage: "English",
      role: "student",
      subscriptionTier: "free",
      createdAt: now,
      updatedAt: now,
    });
  });

  const studentADb = testEnv.authenticatedContext(STUDENT_A).firestore();
  await assertFails(studentADb.collection("users").doc(STUDENT_B).get());
  await assertFails(studentADb.collection("users").get());
});

test("Test attempts are immutable by students (scores cannot be modified or deleted)", async () => {
  const studentADb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const attemptRef = studentADb
    .collection("users")
    .doc(STUDENT_A)
    .collection("test_attempts")
    .doc("attempt_1");

  await assertSucceeds(
    attemptRef.set({
      userId: STUDENT_A,
      testId: "test_math_10",
      testTitle: "Quadratic Equations Mock Test",
      subjectId: "subj_math_10",
      subjectName: "Mathematics",
      classNumber: 10,
      board: "CBSE",
      totalQuestions: 5,
      correctCount: 4,
      wrongCount: 1,
      unansweredCount: 0,
      percentage: 80.0,
      timeTakenSeconds: 180,
      selectedAnswers: [0, 1, 2, 0, 3],
      createdAt: pastTime(),
    })
  );

  // Student cannot tamper with score
  await assertFails(
    attemptRef.update({
      correctCount: 5,
      wrongCount: 0,
      percentage: 100.0,
    })
  );
  await assertFails(attemptRef.delete());

  // Cross-user read/write blocked
  const studentBDb = testEnv.authenticatedContext(STUDENT_B).firestore();
  await assertFails(
    studentBDb
      .collection("users")
      .doc(STUDENT_A)
      .collection("test_attempts")
      .get()
  );
});

test("Email spoofing attack without email_verified=true is rejected for Admin operations", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  const now = pastTime();
  await assertFails(
    spoofedAdminDb.collection("subjects").doc("subj_1").set({
      classNumber: 10,
      board: "CBSE",
      name: "Mathematics",
      nameHindi: "गणित",
      description: "Sample mathematics subject",
      iconKey: "math",
      popular: true,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified Admin can publish curriculum, manage student tiers, and students can read published catalog", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const now = pastTime();
  await assertSucceeds(
    adminDb.collection("subjects").doc("subj_10_math").set({
      classNumber: 10,
      board: "CBSE",
      name: "Mathematics",
      nameHindi: "गणित",
      description: "Core algebra, geometry, and trigonometry sample lessons.",
      iconKey: "math",
      popular: true,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("study_notes").doc("note_10_math_1").set({
      subjectId: "subj_10_math",
      chapterId: "chap_10_math_1",
      subjectName: "Mathematics",
      chapterTitle: "Real Numbers",
      classNumber: 10,
      board: "CBSE",
      language: "English",
      title: "Euclid Division & Fundamental Theorem Notes",
      summary: "Concise original sample notes covering prime factorization and HCF/LCM.",
      keyPoints: ["Every composite number can be expressed as a product of primes."],
      shortAnswers: ["Q: Find HCF of 12 and 18. A: 6."],
      longAnswers: ["Prove root 2 is irrational using contradiction."],
      importantQuestions: ["Explain Fundamental Theorem of Arithmetic."],
      premium: false,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const studentDb = testEnv.authenticatedContext(STUDENT_A).firestore();

  // Filtered published query succeeds
  await assertSucceeds(
    studentDb.collection("subjects").where("published", "==", true).get()
  );
  await assertSucceeds(
    studentDb.collection("study_notes").where("published", "==", true).get()
  );

  // Unfiltered query fails for student
  await assertFails(studentDb.collection("subjects").get());

  // Student cannot write curriculum
  await assertFails(
    studentDb.collection("subjects").doc("hacked_subj").set({
      classNumber: 10,
      board: "CBSE",
      name: "Hacked",
      nameHindi: "हैक्ड",
      description: "Unauthorized",
      iconKey: "math",
      popular: false,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Leaderboard enforces optIn=true filter on list queries", async () => {
  const studentADb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const now = pastTime();

  await assertSucceeds(
    studentADb.collection("leaderboard").doc(STUDENT_A).set({
      userId: STUDENT_A,
      displayAlias: "Aarav K.",
      selectedClass: 10,
      selectedBoard: "CBSE",
      averageScore: 88.5,
      testsCompleted: 4,
      totalXp: 420,
      optIn: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    studentADb.collection("leaderboard").where("optIn", "==", true).get()
  );
  await assertFails(studentADb.collection("leaderboard").get());
});
