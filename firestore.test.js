const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_01";
const BOB_UID = "bob_admin_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validStudentPayload(userId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    fullName: "أحمد كريم العامري",
    studentCode: "IIPG-2026-001",
    degreeProgram: "MASTER",
    department: "AI",
    enrollmentYear: 2026,
    studentStatus: "ACTIVE",
    email: "ahmed@example.edu",
    phone: "07701234567",
    thesisTitle: "تحسين نماذج التعلم العميق للغة العربية",
    supervisor: "أ.د. سرمد حسن",
    createdAt: now,
    updatedAt: now,
  };
}

function validLecturePayload(userId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    courseTitle: "تعلم الآلة المتقدم",
    courseCode: "AI-502",
    professorName: "أ.د. نادية محمد",
    department: "AI",
    degreeProgram: "MASTER",
    dayOfWeek: "SUN",
    startTime: "09:00",
    endTime: "11:00",
    hallName: "القاعة الكبرى 1",
    semester: "الفصل الأول",
    creditHours: 3,
    notes: "محاضرة نظرية وتطبيق عملي",
    createdAt: now,
    updatedAt: now,
  };
}

function validResultPayload(userId, studentId, lectureId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    studentId,
    studentName: "أحمد كريم العامري",
    studentCode: "IIPG-2026-001",
    lectureId,
    courseTitle: "تعلم الآلة المتقدم",
    courseCode: "AI-502",
    semester: "الفصل الأول",
    creditHours: 3,
    courseworkScore: 42.5,
    finalExamScore: 44.0,
    totalScore: 86.5,
    gradeLabel: "VERY_GOOD",
    passed: true,
    attempt: "FIRST",
    remarks: "أداء بحثي متميز",
    createdAt: now,
    updatedAt: now,
  };
}

function validAttendancePayload(userId, studentId, lectureId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    lectureId,
    studentId,
    studentName: "أحمد كريم العامري",
    sessionDate: "2026-10-12",
    status: "PRESENT",
    note: "مشاركة فعالة",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/students`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/lectures`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/results`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/attendance`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/students`).doc("stu_1").set(validStudentPayload(ALICE_UID))
  );
});

test("Owner can CRUD students, cross-user access is denied, and schema bounds are enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const stuRef = aliceDb.collection(`users/${ALICE_UID}/students`).doc("stu_1");

  // Valid create (no @DocumentId `id` key)
  await assertSucceeds(stuRef.set(validStudentPayload(ALICE_UID)));

  // List & get succeed for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/students`).get());
  await assertSucceeds(stuRef.get());

  // Cross-user read/write/list denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/students`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/students`).doc("stu_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/students`).doc("stu_1").update({ fullName: "مخترق" }));
  await assertFails(bobDb.collection(`users/${ALICE_UID}/students`).doc("stu_1").delete());

  // Reject ghost field & explicit @DocumentId id field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/students`).doc("stu_2").set({
      ...validStudentPayload(ALICE_UID),
      id: "stu_2",
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/students`).doc("stu_3").set({
      ...validStudentPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/students`).doc("stu_4").set(
      validStudentPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Valid partial update preserving immutable userId & createdAt
  await assertSucceeds(
    stuRef.update({
      studentStatus: "RESEARCH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt or userId
  await assertFails(
    stuRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    stuRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds for owner
  await assertSucceeds(stuRef.delete());
});

test("Owner can CRUD lectures and invalid department/hours are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const lecRef = aliceDb.collection(`users/${ALICE_UID}/lectures`).doc("lec_1");

  await assertSucceeds(lecRef.set(validLecturePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/lectures`).get());

  // Invalid department
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/lectures`).doc("lec_bad_dept").set({
      ...validLecturePayload(ALICE_UID),
      department: "UNKNOWN",
    })
  );

  // Out-of-bounds creditHours
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/lectures`).doc("lec_bad_hours").set({
      ...validLecturePayload(ALICE_UID),
      creditHours: 25,
    })
  );

  // Valid partial update
  await assertSucceeds(
    lecRef.update({
      hallName: "مختبر الذكاء الاصطناعي",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Academic results and attendance enforce parent existence and score bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Creating result without existing student & lecture must fail
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/results`).doc("res_orphan")
      .set(validResultPayload(ALICE_UID, "missing_stu", "missing_lec"))
  );

  // Seed parent student & lecture
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/students`).doc("stu_1").set(validStudentPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/lectures`).doc("lec_1").set(validLecturePayload(ALICE_UID))
  );

  // Valid result create & partial update (whole numbers and floats both allowed via `is number`)
  const resRef = aliceDb.collection(`users/${ALICE_UID}/results`).doc("res_1");
  await assertSucceeds(resRef.set(validResultPayload(ALICE_UID, "stu_1", "lec_1")));
  await assertSucceeds(
    resRef.update({
      courseworkScore: 45,
      finalExamScore: 46,
      totalScore: 91,
      gradeLabel: "EXCELLENT",
      passed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject score > 50 or > 100
  await assertFails(
    resRef.update({
      courseworkScore: 60,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject changing studentId on update
  await assertFails(
    resRef.update({
      studentId: "other_stu",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user result read denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/results`).doc("res_1").get());

  // Attendance valid create & update
  const attRef = aliceDb.collection(`users/${ALICE_UID}/attendance`).doc("lec_1_stu_1_2026-10-12");
  await assertSucceeds(attRef.set(validAttendancePayload(ALICE_UID, "stu_1", "lec_1")));
  await assertSucceeds(
    attRef.update({
      status: "EXCUSED",
      note: "إجازة رسمية",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Attendance invalid status rejected
  await assertFails(
    attRef.update({
      status: "SKIPPED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered lecture attendance query matches repository
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/attendance`).where("lectureId", "==", "lec_1").get()
  );
});
