package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class InstituteRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- Real-time Observation Streams (first-party Query.snapshots() with ESTIMATE timestamps) ---

    fun observeStudents(userId: String): Flow<List<Student>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/students"
        emitAll(
            userDoc(uid).collection("students")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreException()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLectures(userId: String): Flow<List<Lecture>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/lectures"
        emitAll(
            userDoc(uid).collection("lectures")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Lecture::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<Lecture>({ it.weekDayEnum.sortOrder }, { it.startTime })
                        )
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreException()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeResults(userId: String): Flow<List<AcademicResult>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/results"
        emitAll(
            userDoc(uid).collection("results")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AcademicResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreException()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAttendanceForLecture(userId: String, lectureId: String): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/attendance"
        emitAll(
            userDoc(uid).collection("attendance")
                .whereEqualTo("lectureId", lectureId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sessionDate }
                }
                .catch { error ->
                    val firestoreError = error.unwrapFirestoreException()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Students CRUD ---

    suspend fun saveStudent(userId: String, student: Student): Result<String> {
        val isCreate = student.id.isBlank()
        var docPath = "users/$userId/students"
        return try {
            val uid = requireUserId(userId)
            val fullName = student.fullName.trim()
            val studentCode = student.studentCode.trim()
            require(fullName.length in 2..100) { "Full name must be between 2 and 100 chars." }
            require(studentCode.length in 2..30) { "Student code must be between 2 and 30 chars." }
            require(student.enrollmentYear in 2000L..2100L) { "Enrollment year must be between 2000 and 2100." }

            val colRef = userDoc(uid).collection("students")
            val docRef = if (isCreate) colRef.document() else colRef.document(student.id)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "fullName" to fullName,
                "studentCode" to studentCode,
                "degreeProgram" to DegreeProgram.fromCode(student.degreeProgram).name,
                "department" to Department.fromCode(student.department).name,
                "enrollmentYear" to student.enrollmentYear,
                "studentStatus" to StudentStatus.fromCode(student.studentStatus).name,
                "email" to student.email?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "phone" to student.phone?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                "thesisTitle" to student.thesisTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "supervisor" to student.supervisor?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (isCreate) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                val cleanPayload = payload.filterValues { it != null }.mapValues { it.value!! }
                docRef.set(cleanPayload).await()
            } else {
                // On update, delete cleared optional fields via FieldValue.delete() so stale values don't linger
                val updatePayload = mutableMapOf<String, Any>()
                payload.forEach { (key, value) ->
                    updatePayload[key] = value ?: FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(userId: String, studentId: String): Result<Unit> {
        val docPath = "users/$userId/students/$studentId"
        return try {
            val uid = requireUserId(userId)
            require(studentId.isNotBlank()) { "Student ID must not be blank." }
            userDoc(uid).collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Lectures CRUD ---

    suspend fun saveLecture(userId: String, lecture: Lecture): Result<String> {
        val isCreate = lecture.id.isBlank()
        var docPath = "users/$userId/lectures"
        return try {
            val uid = requireUserId(userId)
            val courseTitle = lecture.courseTitle.trim()
            val courseCode = lecture.courseCode.trim()
            val professorName = lecture.professorName.trim()
            val hallName = lecture.hallName.trim()
            val semester = lecture.semester.trim()
            val startTime = lecture.startTime.trim()
            val endTime = lecture.endTime.trim()

            require(courseTitle.length in 2..120) { "Course title must be 2..120 chars." }
            require(courseCode.length in 2..20) { "Course code must be 2..20 chars." }
            require(professorName.length in 2..100) { "Professor name must be 2..100 chars." }
            require(hallName.length in 1..60) { "Hall name must be 1..60 chars." }
            require(semester.length in 1..40) { "Semester must be 1..40 chars." }
            require(startTime.length in 3..10) { "Start time must be 3..10 chars." }
            require(endTime.length in 3..10) { "End time must be 3..10 chars." }
            require(lecture.creditHours in 1L..12L) { "Credit hours must be 1..12." }

            val colRef = userDoc(uid).collection("lectures")
            val docRef = if (isCreate) colRef.document() else colRef.document(lecture.id)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "courseTitle" to courseTitle,
                "courseCode" to courseCode,
                "professorName" to professorName,
                "department" to Department.fromCode(lecture.department).name,
                "degreeProgram" to DegreeProgram.fromCode(lecture.degreeProgram).name,
                "dayOfWeek" to WeekDay.fromCode(lecture.dayOfWeek).name,
                "startTime" to startTime,
                "endTime" to endTime,
                "hallName" to hallName,
                "semester" to semester,
                "creditHours" to lecture.creditHours,
                "notes" to lecture.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (isCreate) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                val cleanPayload = payload.filterValues { it != null }.mapValues { it.value!! }
                docRef.set(cleanPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>()
                payload.forEach { (key, value) ->
                    updatePayload[key] = value ?: FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLecture(userId: String, lectureId: String): Result<Unit> {
        val docPath = "users/$userId/lectures/$lectureId"
        return try {
            val uid = requireUserId(userId)
            require(lectureId.isNotBlank()) { "Lecture ID must not be blank." }
            userDoc(uid).collection("lectures").document(lectureId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Academic Results CRUD ---

    suspend fun saveResult(userId: String, result: AcademicResult): Result<String> {
        val isCreate = result.id.isBlank()
        var docPath = "users/$userId/results"
        return try {
            val uid = requireUserId(userId)
            require(result.studentId.isNotBlank()) { "Student ID required." }
            require(result.lectureId.isNotBlank()) { "Lecture ID required." }
            require(result.courseworkScore in 0.0..50.0) { "Coursework score must be 0..50." }
            require(result.finalExamScore in 0.0..50.0) { "Final exam score must be 0..50." }
            require(result.creditHours in 1L..12L) { "Credit hours must be 1..12." }

            val total = (result.courseworkScore + result.finalExamScore).coerceIn(0.0, 100.0)
            val gradeTier = GradeTier.fromScore(total)
            val passed = total >= 50.0

            val colRef = userDoc(uid).collection("results")
            val docRef = if (isCreate) colRef.document() else colRef.document(result.id)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "studentName" to result.studentName.trim().take(100),
                "studentCode" to result.studentCode.trim().take(30),
                "courseTitle" to result.courseTitle.trim().take(120),
                "courseCode" to result.courseCode.trim().take(20),
                "semester" to result.semester.trim().take(40),
                "creditHours" to result.creditHours,
                "courseworkScore" to result.courseworkScore,
                "finalExamScore" to result.finalExamScore,
                "totalScore" to total,
                "gradeLabel" to gradeTier.name,
                "passed" to passed,
                "attempt" to ExamAttempt.fromCode(result.attempt).name,
                "remarks" to result.remarks?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (isCreate) {
                payload["userId"] = uid
                payload["studentId"] = result.studentId
                payload["lectureId"] = result.lectureId
                payload["createdAt"] = FieldValue.serverTimestamp()
                val cleanPayload = payload.filterValues { it != null }.mapValues { it.value!! }
                docRef.set(cleanPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>()
                payload.forEach { (key, value) ->
                    updatePayload[key] = value ?: FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteResult(userId: String, resultId: String): Result<Unit> {
        val docPath = "users/$userId/results/$resultId"
        return try {
            val uid = requireUserId(userId)
            require(resultId.isNotBlank()) { "Result ID must not be blank." }
            userDoc(uid).collection("results").document(resultId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Attendance Record Upsert ---

    suspend fun recordAttendance(
        userId: String,
        lectureId: String,
        student: Student,
        sessionDate: String,
        status: AttendanceStatus,
        note: String? = null,
    ): Result<Unit> {
        val safeId = "${lectureId}_${student.id}_${sessionDate}".take(128)
        val docPath = "users/$userId/attendance/$safeId"
        return try {
            val uid = requireUserId(userId)
            require(lectureId.isNotBlank() && student.id.isNotBlank()) { "Lecture and Student IDs required." }
            require(sessionDate.length in 8..16) { "Session date invalid." }

            val docRef = userDoc(uid).collection("attendance").document(safeId)
            val existingSnap = docRef.get().await()
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(150)

            if (existingSnap.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "studentName" to student.fullName.trim().take(100),
                    "status" to status.name,
                    "note" to (cleanNote ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "lectureId" to lectureId,
                    "studentId" to student.id,
                    "studentName" to student.fullName.trim().take(100),
                    "sessionDate" to sessionDate,
                    "status" to status.name,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }.mapValues { it.value!! }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
