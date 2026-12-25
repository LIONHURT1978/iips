package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AcademicResult
import com.example.data.DegreeProgram
import com.example.data.Department
import com.example.data.ExamAttempt
import com.example.data.GradeTier
import com.example.data.Lecture
import com.example.data.Student
import com.example.data.StudentStatus
import com.example.data.WeekDay
import com.example.ui.components.AcademicDropdownField
import com.example.ui.components.StatusPill
import com.example.ui.components.gradeTierColors

@Composable
fun StudentFormDialog(
    initial: Student?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit,
) {
    var fullName by remember(initial) { mutableStateOf(initial?.fullName.orEmpty()) }
    var studentCode by remember(initial) { mutableStateOf(initial?.studentCode.orEmpty()) }
    var program by remember(initial) { mutableStateOf(initial?.programEnum ?: DegreeProgram.MASTER) }
    var department by remember(initial) { mutableStateOf(initial?.departmentEnum ?: Department.CS) }
    var enrollmentYearText by remember(initial) { mutableStateOf((initial?.enrollmentYear ?: 2026L).toString()) }
    var status by remember(initial) { mutableStateOf(initial?.statusEnum ?: StudentStatus.ACTIVE) }
    var email by remember(initial) { mutableStateOf(initial?.email.orEmpty()) }
    var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
    var supervisor by remember(initial) { mutableStateOf(initial?.supervisor.orEmpty()) }
    var thesisTitle by remember(initial) { mutableStateOf(initial?.thesisTitle.orEmpty()) }
    var validationError by remember { mutableStateOf<Int?>(null) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(if (initial == null) R.string.student_add_title else R.string.student_edit_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (it.length <= 100) fullName = it },
                    label = { Text(stringResource(R.string.field_full_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("student_name_input"),
                )
                OutlinedTextField(
                    value = studentCode,
                    onValueChange = { if (it.length <= 30) studentCode = it },
                    label = { Text(stringResource(R.string.field_student_code)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("student_code_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AcademicDropdownField(
                        label = stringResource(R.string.field_degree_program),
                        selectedText = stringResource(program.labelRes),
                        options = DegreeProgram.entries,
                        optionLabel = { stringResource(it.labelRes) },
                        onSelect = { program = it },
                        modifier = Modifier.weight(1f),
                    )
                    AcademicDropdownField(
                        label = stringResource(R.string.field_student_status),
                        selectedText = stringResource(status.labelRes),
                        options = StudentStatus.entries,
                        optionLabel = { stringResource(it.labelRes) },
                        onSelect = { status = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                AcademicDropdownField(
                    label = stringResource(R.string.field_department),
                    selectedText = stringResource(department.labelRes),
                    options = Department.entries,
                    optionLabel = { stringResource(it.labelRes) },
                    onSelect = { department = it },
                )
                OutlinedTextField(
                    value = enrollmentYearText,
                    onValueChange = { enrollmentYearText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.field_enrollment_year)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = supervisor,
                    onValueChange = { if (it.length <= 100) supervisor = it },
                    label = { Text(stringResource(R.string.field_supervisor)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = thesisTitle,
                    onValueChange = { if (it.length <= 200) thesisTitle = it },
                    label = { Text(stringResource(R.string.field_thesis_title)) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 120) email = it },
                    label = { Text(stringResource(R.string.field_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 30) phone = it },
                    label = { Text(stringResource(R.string.field_phone)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (validationError != null) {
                    Text(
                        text = stringResource(validationError!!),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, enabled = !isSaving) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            val year = enrollmentYearText.toLongOrNull()
                            when {
                                fullName.trim().length !in 2..100 -> validationError = R.string.validation_name_length
                                studentCode.trim().length !in 2..30 -> validationError = R.string.validation_required_fields
                                year == null || year !in 2000L..2100L -> validationError = R.string.validation_year_range
                                else -> {
                                    validationError = null
                                    onSave(
                                        Student(
                                            id = initial?.id.orEmpty(),
                                            userId = initial?.userId.orEmpty(),
                                            fullName = fullName.trim(),
                                            studentCode = studentCode.trim(),
                                            degreeProgram = program.name,
                                            department = department.name,
                                            enrollmentYear = year,
                                            studentStatus = status.name,
                                            email = email.trim().takeIf { it.isNotEmpty() },
                                            phone = phone.trim().takeIf { it.isNotEmpty() },
                                            supervisor = supervisor.trim().takeIf { it.isNotEmpty() },
                                            thesisTitle = thesisTitle.trim().takeIf { it.isNotEmpty() },
                                        )
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("save_student_button"),
                    ) {
                        if (isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

@Composable
fun LectureFormDialog(
    initial: Lecture?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Lecture) -> Unit,
) {
    var courseTitle by remember(initial) { mutableStateOf(initial?.courseTitle.orEmpty()) }
    var courseCode by remember(initial) { mutableStateOf(initial?.courseCode.orEmpty()) }
    var professorName by remember(initial) { mutableStateOf(initial?.professorName.orEmpty()) }
    var department by remember(initial) { mutableStateOf(initial?.departmentEnum ?: Department.CS) }
    var program by remember(initial) { mutableStateOf(initial?.programEnum ?: DegreeProgram.MASTER) }
    var dayOfWeek by remember(initial) { mutableStateOf(initial?.weekDayEnum ?: WeekDay.SUN) }
    var startTime by remember(initial) { mutableStateOf(initial?.startTime ?: "09:00") }
    var endTime by remember(initial) { mutableStateOf(initial?.endTime ?: "11:00") }
    var hallName by remember(initial) { mutableStateOf(initial?.hallName.orEmpty()) }
    var semester by remember(initial) { mutableStateOf(initial?.semester ?: "الفصل الأول") }
    var creditHoursText by remember(initial) { mutableStateOf((initial?.creditHours ?: 3L).toString()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<Int?>(null) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(if (initial == null) R.string.lecture_add_title else R.string.lecture_edit_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = courseTitle,
                    onValueChange = { if (it.length <= 120) courseTitle = it },
                    label = { Text(stringResource(R.string.field_course_title)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("lecture_title_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = courseCode,
                        onValueChange = { if (it.length <= 20) courseCode = it },
                        label = { Text(stringResource(R.string.field_course_code)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("lecture_code_input"),
                    )
                    OutlinedTextField(
                        value = creditHoursText,
                        onValueChange = { creditHoursText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text(stringResource(R.string.field_credit_hours)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = professorName,
                    onValueChange = { if (it.length <= 100) professorName = it },
                    label = { Text(stringResource(R.string.field_professor)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AcademicDropdownField(
                        label = stringResource(R.string.field_department),
                        selectedText = stringResource(department.labelRes),
                        options = Department.entries,
                        optionLabel = { stringResource(it.labelRes) },
                        onSelect = { department = it },
                        modifier = Modifier.weight(1f),
                    )
                    AcademicDropdownField(
                        label = stringResource(R.string.field_degree_program),
                        selectedText = stringResource(program.labelRes),
                        options = DegreeProgram.entries,
                        optionLabel = { stringResource(it.labelRes) },
                        onSelect = { program = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                AcademicDropdownField(
                    label = stringResource(R.string.field_day_of_week),
                    selectedText = stringResource(dayOfWeek.labelRes),
                    options = WeekDay.entries,
                    optionLabel = { stringResource(it.labelRes) },
                    onSelect = { dayOfWeek = it },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { if (it.length <= 10) startTime = it },
                        label = { Text(stringResource(R.string.field_start_time)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { if (it.length <= 10) endTime = it },
                        label = { Text(stringResource(R.string.field_end_time)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hallName,
                        onValueChange = { if (it.length <= 60) hallName = it },
                        label = { Text(stringResource(R.string.field_hall_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = semester,
                        onValueChange = { if (it.length <= 40) semester = it },
                        label = { Text(stringResource(R.string.field_semester)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text(stringResource(R.string.field_notes)) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (validationError != null) {
                    Text(
                        text = stringResource(validationError!!),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, enabled = !isSaving) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            val credits = creditHoursText.toLongOrNull()
                            when {
                                courseTitle.trim().length !in 2..120 ||
                                    courseCode.trim().length !in 2..20 ||
                                    professorName.trim().length !in 2..100 ||
                                    hallName.trim().isEmpty() ||
                                    semester.trim().isEmpty() ||
                                    startTime.trim().length !in 3..10 ||
                                    endTime.trim().length !in 3..10 -> validationError = R.string.validation_required_fields
                                credits == null || credits !in 1L..12L -> validationError = R.string.validation_credit_range
                                else -> {
                                    validationError = null
                                    onSave(
                                        Lecture(
                                            id = initial?.id.orEmpty(),
                                            userId = initial?.userId.orEmpty(),
                                            courseTitle = courseTitle.trim(),
                                            courseCode = courseCode.trim(),
                                            professorName = professorName.trim(),
                                            department = department.name,
                                            degreeProgram = program.name,
                                            dayOfWeek = dayOfWeek.name,
                                            startTime = startTime.trim(),
                                            endTime = endTime.trim(),
                                            hallName = hallName.trim(),
                                            semester = semester.trim(),
                                            creditHours = credits,
                                            notes = notes.trim().takeIf { it.isNotEmpty() },
                                        )
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("save_lecture_button"),
                    ) {
                        if (isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

@Composable
fun ResultFormDialog(
    initial: AcademicResult?,
    students: List<Student>,
    lectures: List<Lecture>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (AcademicResult) -> Unit,
) {
    val isEdit = initial != null
    var selectedStudent by remember(initial, students) {
        mutableStateOf(
            if (initial != null) students.firstOrNull { it.id == initial.studentId }
            else students.firstOrNull()
        )
    }
    var selectedLecture by remember(initial, lectures) {
        mutableStateOf(
            if (initial != null) lectures.firstOrNull { it.id == initial.lectureId }
            else lectures.firstOrNull()
        )
    }
    var courseworkText by remember(initial) {
        mutableStateOf(initial?.let { formatScore(it.courseworkScore) }.orEmpty())
    }
    var finalExamText by remember(initial) {
        mutableStateOf(initial?.let { formatScore(it.finalExamScore) }.orEmpty())
    }
    var attempt by remember(initial) { mutableStateOf(initial?.attemptEnum ?: ExamAttempt.FIRST) }
    var remarks by remember(initial) { mutableStateOf(initial?.remarks.orEmpty()) }
    var validationError by remember { mutableStateOf<Int?>(null) }

    val cw = courseworkText.toDoubleOrNull() ?: 0.0
    val fe = finalExamText.toDoubleOrNull() ?: 0.0
    val previewTotal = (cw + fe).coerceIn(0.0, 100.0)
    val previewTier = GradeTier.fromScore(previewTotal)
    val (tierBg, tierFg) = gradeTierColors(previewTier)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(if (isEdit) R.string.result_edit_title else R.string.result_add_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )

                if (!isEdit && (students.isEmpty() || lectures.isEmpty())) {
                    Text(
                        text = stringResource(R.string.result_need_prereq),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                    return@Column
                }

                AcademicDropdownField(
                    label = stringResource(R.string.field_select_student),
                    selectedText = selectedStudent?.fullName ?: initial?.studentName.orEmpty(),
                    options = students,
                    optionLabel = { "${it.fullName} (${it.studentCode})" },
                    onSelect = { selectedStudent = it },
                    enabled = !isEdit,
                )
                AcademicDropdownField(
                    label = stringResource(R.string.field_select_lecture),
                    selectedText = selectedLecture?.courseTitle ?: initial?.courseTitle.orEmpty(),
                    options = lectures,
                    optionLabel = { "${it.courseTitle} (${it.courseCode})" },
                    onSelect = { selectedLecture = it },
                    enabled = !isEdit,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = courseworkText,
                        onValueChange = { courseworkText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text(stringResource(R.string.field_coursework_score)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("coursework_score_input"),
                    )
                    OutlinedTextField(
                        value = finalExamText,
                        onValueChange = { finalExamText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text(stringResource(R.string.field_final_exam_score)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("final_exam_score_input"),
                    )
                }

                // Live Computed Grade Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tierBg.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${stringResource(R.string.result_total_label)}: ${formatScore(previewTotal)} / 100",
                        style = MaterialTheme.typography.titleSmall,
                        color = tierFg,
                        fontWeight = FontWeight.Bold,
                    )
                    StatusPill(
                        text = stringResource(previewTier.labelRes),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = tierFg,
                    )
                }

                AcademicDropdownField(
                    label = stringResource(R.string.field_attempt),
                    selectedText = stringResource(attempt.labelRes),
                    options = ExamAttempt.entries,
                    optionLabel = { stringResource(it.labelRes) },
                    onSelect = { attempt = it },
                )
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { if (it.length <= 200) remarks = it },
                    label = { Text(stringResource(R.string.field_remarks)) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (validationError != null) {
                    Text(
                        text = stringResource(validationError!!),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, enabled = !isSaving) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            val parsedCw = courseworkText.toDoubleOrNull()
                            val parsedFe = finalExamText.toDoubleOrNull()
                            val stu = selectedStudent
                            val lec = selectedLecture
                            when {
                                !isEdit && (stu == null || lec == null) -> validationError = R.string.validation_required_fields
                                parsedCw == null || parsedFe == null || parsedCw !in 0.0..50.0 || parsedFe !in 0.0..50.0 ->
                                    validationError = R.string.validation_score_range
                                else -> {
                                    validationError = null
                                    val total = parsedCw + parsedFe
                                    onSave(
                                        AcademicResult(
                                            id = initial?.id.orEmpty(),
                                            userId = initial?.userId.orEmpty(),
                                            studentId = stu?.id ?: initial!!.studentId,
                                            studentName = stu?.fullName ?: initial!!.studentName,
                                            studentCode = stu?.studentCode ?: initial!!.studentCode,
                                            lectureId = lec?.id ?: initial!!.lectureId,
                                            courseTitle = lec?.courseTitle ?: initial!!.courseTitle,
                                            courseCode = lec?.courseCode ?: initial!!.courseCode,
                                            semester = lec?.semester ?: initial!!.semester,
                                            creditHours = lec?.creditHours ?: initial!!.creditHours,
                                            courseworkScore = parsedCw,
                                            finalExamScore = parsedFe,
                                            totalScore = total,
                                            gradeLabel = GradeTier.fromScore(total).name,
                                            passed = total >= 50.0,
                                            attempt = attempt.name,
                                            remarks = remarks.trim().takeIf { it.isNotEmpty() },
                                        )
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("save_result_button"),
                    ) {
                        if (isSaving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}
