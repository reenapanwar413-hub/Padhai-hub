const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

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

const pastDate = (msAgo = 2000) => new Date(Date.now() - msAgo);

function validProfile(uid) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    displayName: "Aarav Sharma",
    email: "aarav@example.com",
    studentClass: "Class 12",
    board: "CBSE",
    stream: "Science (PCM)",
    preferredLanguage: "English",
    dailyGoalMinutes: 180,
    currentStreakDays: 3,
    longestStreakDays: 7,
    totalFocusMinutes: 450,
    lastStudyDate: "2026-12-13",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("focus_sessions").get()
  );
});

test("StudentProfile: owner create, partial update, streak update succeed; ghost field & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read & write denied (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(1000),
    })
  );

  // Action 1: Preference update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      studentClass: "Class 11",
      preferredLanguage: "Hindi",
      dailyGoalMinutes: 240,
      updatedAt: pastDate(1000),
    })
  );

  // Action 2: Streak update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentStreakDays: 4,
      longestStreakDays: 7,
      totalFocusMinutes: 500,
      lastStudyDate: "2026-12-13",
      updatedAt: pastDate(500),
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 120,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("FocusSession: owner create & list succeed; update denied; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        subject: "Physics",
        mode: "POMODORO_25",
        durationMinutes: 25,
        breakMinutes: 5,
        completed: true,
        distractionFree: true,
        dateKey: "2026-12-13",
        createdAt: pastDate(2000),
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focus_sessions").get()
  );

  // Sessions are immutable logs
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("sess_1")
      .update({ durationMinutes: 99 })
  );

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("focus_sessions").get()
  );
});

test("StudyTask: owner create, toggle, edit, delete succeed; extra id key fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        title: "Solve NCERT Ex 7.2",
        subject: "Mathematics",
        taskType: "HOMEWORK",
        priority: "HIGH",
        dueDate: "2026-12-15",
        reminderTime: "18:00",
        completed: false,
        notes: "Focus on integration by substitution",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject extra @DocumentId 'id' field in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_2")
      .set({
        id: "task_2",
        userId: ALICE_UID,
        title: "Invalid ID field",
        subject: "Mathematics",
        taskType: "TASK",
        priority: "LOW",
        dueDate: "",
        reminderTime: "",
        completed: false,
        notes: "",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Toggle completed succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .update({
        completed: true,
        updatedAt: pastDate(1000),
      })
  );

  // Delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .delete()
  );
});

test("Exams, Timetable, Chapters, Notes, QuizAttempts, AppGoals CRUD parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(4000);

  // Exam
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exams")
      .doc("exam_1")
      .set({
        userId: ALICE_UID,
        title: "CBSE Board Physics",
        subject: "Physics",
        examDateMillis: Date.now() + 86400000 * 30,
        syllabusNotes: "Chapters 1 to 14",
        targetScore: 95,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Timetable slot
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("timetable")
      .doc("slot_1")
      .set({
        userId: ALICE_UID,
        dayOfWeek: 1,
        startTime: "06:30",
        endTime: "07:30",
        subject: "Chemistry",
        topic: "Electrochemistry",
        reminderEnabled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Chapter progress
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chapters")
      .doc("ch_1")
      .set({
        userId: ALICE_UID,
        subject: "Physics",
        chapterTitle: "Electrostatics",
        studentClass: "Class 12",
        board: "CBSE",
        progressPercent: 40,
        revisionCount: 1,
        nextRevisionDate: "2026-12-20",
        status: "IN_PROGRESS",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chapters")
      .doc("ch_1")
      .update({
        progressPercent: 100,
        revisionCount: 2,
        nextRevisionDate: "2026-12-25",
        status: "REVISED",
        updatedAt: pastDate(1000),
      })
  );

  // Study note
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("note_1")
      .set({
        userId: ALICE_UID,
        title: "Gauss Law Summary",
        subject: "Physics",
        chapter: "Electrostatics",
        content: "Total electric flux through a closed surface equals Q/epsilon_0.",
        source: "AI_NOTES",
        pinned: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Quiz attempt
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quiz_attempts")
      .doc("quiz_1")
      .set({
        userId: ALICE_UID,
        subject: "Chemistry",
        topic: "Solutions",
        studentClass: "Class 12",
        score: 4,
        totalQuestions: 5,
        language: "English",
        createdAt: ts,
      })
  );

  // App usage goal
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("app_goals")
      .doc("goal_1")
      .set({
        userId: ALICE_UID,
        appName: "Instagram",
        packageName: "com.instagram.android",
        dailyLimitMinutes: 30,
        distractionAlertEnabled: true,
        category: "SOCIAL",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user isolation checks
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chapters").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("app_goals").get()
  );
});

test("FocusSchedule & extended FocusSession modes: owner CRUD succeeds; cross-user & invalid types fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(4000);

  // Extended FocusSession modes (ULTRADIAN_90 and FLOW_STOPWATCH)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_sessions")
      .doc("sess_flow")
      .set({
        userId: ALICE_UID,
        subject: "Mathematics",
        mode: "FLOW_STOPWATCH",
        durationMinutes: 42,
        breakMinutes: 0,
        completed: true,
        distractionFree: true,
        dateKey: "2026-12-13",
        createdAt: ts,
      })
  );

  // FocusSchedule create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_schedules")
      .doc("sched_1")
      .set({
        userId: ALICE_UID,
        title: "Morning Board Revision",
        scheduleType: "STUDY_BLOCK",
        startTime: "06:00",
        endTime: "08:00",
        daysMask: "1,2,3,4,5,6",
        blockedCategories: "SOCIAL,VIDEO,GAMING",
        strictMode: true,
        enabled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Toggle enabled succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_schedules")
      .doc("sched_1")
      .update({
        enabled: false,
        updatedAt: pastDate(1000),
      })
  );

  // Invalid scheduleType fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_schedules")
      .doc("sched_bad")
      .set({
        userId: ALICE_UID,
        title: "Bad Type",
        scheduleType: "INVALID_TYPE",
        startTime: "06:00",
        endTime: "08:00",
        daysMask: "1,2,3",
        blockedCategories: "SOCIAL",
        strictMode: false,
        enabled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("focus_schedules").get()
  );

  // Delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focus_schedules")
      .doc("sched_1")
      .delete()
  );
});

