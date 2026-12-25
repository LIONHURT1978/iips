package com.example.data

import androidx.annotation.StringRes
import com.example.R
import java.util.Calendar

enum class DegreeProgram(@param:StringRes val labelRes: Int) {
    DIPLOMA(R.string.program_diploma),
    MASTER(R.string.program_master),
    PHD(R.string.program_phd);

    companion object {
        fun fromCode(raw: String?): DegreeProgram =
            entries.firstOrNull { it.name == raw } ?: MASTER
    }
}

enum class Department(@param:StringRes val labelRes: Int) {
    CS(R.string.dept_cs),
    AI(R.string.dept_ai),
    CYBER(R.string.dept_cyber),
    DATA(R.string.dept_data),
    SE(R.string.dept_se);

    companion object {
        fun fromCode(raw: String?): Department =
            entries.firstOrNull { it.name == raw } ?: CS
    }
}

enum class StudentStatus(@param:StringRes val labelRes: Int) {
    ACTIVE(R.string.status_active),
    RESEARCH(R.string.status_research),
    DEFERRED(R.string.status_deferred),
    GRADUATED(R.string.status_graduated);

    companion object {
        fun fromCode(raw: String?): StudentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class WeekDay(@param:StringRes val labelRes: Int, val sortOrder: Int) {
    SAT(R.string.day_sat, 0),
    SUN(R.string.day_sun, 1),
    MON(R.string.day_mon, 2),
    TUE(R.string.day_tue, 3),
    WED(R.string.day_wed, 4),
    THU(R.string.day_thu, 5);

    companion object {
        fun fromCode(raw: String?): WeekDay =
            entries.firstOrNull { it.name == raw } ?: SUN

        fun today(): WeekDay = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> SAT
            Calendar.SUNDAY -> SUN
            Calendar.MONDAY -> MON
            Calendar.TUESDAY -> TUE
            Calendar.WEDNESDAY -> WED
            Calendar.THURSDAY -> THU
            else -> SUN
        }
    }
}

enum class GradeTier(@param:StringRes val labelRes: Int) {
    EXCELLENT(R.string.grade_excellent),
    VERY_GOOD(R.string.grade_very_good),
    GOOD(R.string.grade_good),
    MEDIUM(R.string.grade_medium),
    PASS(R.string.grade_pass),
    FAIL(R.string.grade_fail);

    companion object {
        fun fromCode(raw: String?): GradeTier =
            entries.firstOrNull { it.name == raw } ?: PASS

        fun fromScore(total: Double): GradeTier = when {
            total >= 90.0 -> EXCELLENT
            total >= 80.0 -> VERY_GOOD
            total >= 70.0 -> GOOD
            total >= 60.0 -> MEDIUM
            total >= 50.0 -> PASS
            else -> FAIL
        }
    }
}

enum class ExamAttempt(@param:StringRes val labelRes: Int) {
    FIRST(R.string.attempt_first),
    SECOND(R.string.attempt_second);

    companion object {
        fun fromCode(raw: String?): ExamAttempt =
            entries.firstOrNull { it.name == raw } ?: FIRST
    }
}

enum class AttendanceStatus(@param:StringRes val labelRes: Int) {
    PRESENT(R.string.att_present),
    ABSENT(R.string.att_absent),
    EXCUSED(R.string.att_excused);

    companion object {
        fun fromCode(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}
