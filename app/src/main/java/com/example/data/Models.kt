package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val studentCode: String = "",
    val degreeProgram: String = DegreeProgram.MASTER.name,
    val department: String = Department.CS.name,
    val enrollmentYear: Long = 2026L,
    val studentStatus: String = StudentStatus.ACTIVE.name,
    val email: String? = null,
    val phone: String? = null,
    val thesisTitle: String? = null,
    val supervisor: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val programEnum: DegreeProgram get() = DegreeProgram.fromCode(degreeProgram)
    val departmentEnum: Department get() = Department.fromCode(department)
    val statusEnum: StudentStatus get() = StudentStatus.fromCode(studentStatus)
}

@Keep
@IgnoreExtraProperties
data class Lecture(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseTitle: String = "",
    val courseCode: String = "",
    val professorName: String = "",
    val department: String = Department.CS.name,
    val degreeProgram: String = DegreeProgram.MASTER.name,
    val dayOfWeek: String = WeekDay.SUN.name,
    val startTime: String = "09:00",
    val endTime: String = "11:00",
    val hallName: String = "",
    val semester: String = "الفصل الأول",
    val creditHours: Long = 3L,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val departmentEnum: Department get() = Department.fromCode(department)
    val programEnum: DegreeProgram get() = DegreeProgram.fromCode(degreeProgram)
    val weekDayEnum: WeekDay get() = WeekDay.fromCode(dayOfWeek)
}

@Keep
@IgnoreExtraProperties
data class AcademicResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentCode: String = "",
    val lectureId: String = "",
    val courseTitle: String = "",
    val courseCode: String = "",
    val semester: String = "الفصل الأول",
    val creditHours: Long = 3L,
    val courseworkScore: Double = 0.0,
    val finalExamScore: Double = 0.0,
    val totalScore: Double = 0.0,
    val gradeLabel: String = GradeTier.PASS.name,
    val passed: Boolean = true,
    val attempt: String = ExamAttempt.FIRST.name,
    val remarks: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val gradeTierEnum: GradeTier get() = GradeTier.fromCode(gradeLabel)
    val attemptEnum: ExamAttempt get() = ExamAttempt.fromCode(attempt)
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lectureId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val sessionDate: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: AttendanceStatus get() = AttendanceStatus.fromCode(status)
}
