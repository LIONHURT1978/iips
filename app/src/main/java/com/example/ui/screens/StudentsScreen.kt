package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AcademicResult
import com.example.data.DegreeProgram
import com.example.data.Student
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SearchBarField
import com.example.ui.components.StatusPill
import com.example.ui.components.departmentAccentColor
import com.example.ui.components.gradeTierColors
import com.example.ui.components.programShortTint
import com.example.ui.components.studentStatusColors
import java.util.Locale

@Composable
fun StudentsScreen(
    students: List<Student>,
    results: List<AcademicResult>,
    selectedStudent: Student?,
    onSelectStudent: (Student?) -> Unit,
    onAddStudentClick: () -> Unit,
    onEditStudentClick: (Student) -> Unit,
    onDeleteStudentClick: (Student) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selectedStudent != null) {
        val freshStudent = students.firstOrNull { it.id == selectedStudent.id } ?: selectedStudent
        val studentResults = remember(results, freshStudent.id) {
            results.filter { it.studentId == freshStudent.id }
        }
        StudentDetailView(
            student = freshStudent,
            results = studentResults,
            onBack = { onSelectStudent(null) },
            onEdit = { onEditStudentClick(freshStudent) },
            onDelete = { onDeleteStudentClick(freshStudent) },
            modifier = modifier,
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedProgram by remember { mutableStateOf<DegreeProgram?>(null) }

    val filteredStudents = remember(students, searchQuery, selectedProgram) {
        val q = searchQuery.trim().lowercase()
        students.filter { student ->
            val matchesProgram = selectedProgram == null || student.programEnum == selectedProgram
            val matchesQuery = q.isEmpty() ||
                student.fullName.lowercase().contains(q) ||
                student.studentCode.lowercase().contains(q) ||
                (student.supervisor?.lowercase()?.contains(q) == true) ||
                (student.thesisTitle?.lowercase()?.contains(q) == true)
            matchesProgram && matchesQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.students_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            SearchBarField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.students_search_hint),
                testTag = "students_search_input",
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedProgram == null,
                        onClick = { selectedProgram = null },
                        label = { Text(stringResource(R.string.filter_all)) },
                    )
                }
                items(DegreeProgram.entries) { program ->
                    FilterChip(
                        selected = selectedProgram == program,
                        onClick = {
                            selectedProgram = if (selectedProgram == program) null else program
                        },
                        label = { Text(stringResource(program.labelRes)) },
                    )
                }
            }
        }

        if (filteredStudents.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Groups,
                title = stringResource(R.string.students_empty_title),
                body = stringResource(R.string.students_empty_body),
                actionLabel = if (students.isEmpty()) stringResource(R.string.action_add_student) else null,
                onAction = if (students.isEmpty()) onAddStudentClick else null,
                actionTag = "students_empty_add_button",
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredStudents, key = { it.id }) { student ->
                    StudentListCard(
                        student = student,
                        onClick = { onSelectStudent(student) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentListCard(
    student: Student,
    onClick: () -> Unit,
) {
    val deptColor = departmentAccentColor(student.departmentEnum)
    val (statusBg, statusFg) = studentStatusColors(student.statusEnum)
    val (progBg, progFg) = programShortTint(student.programEnum)
    val initial = student.fullName.trim().firstOrNull()?.toString() ?: "ط"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("student_card_${student.studentCode}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(deptColor.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleLarge,
                    color = deptColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${student.studentCode} • ${stringResource(student.departmentEnum.labelRes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = stringResource(student.programEnum.labelRes),
                        containerColor = progBg,
                        contentColor = progFg,
                    )
                    StatusPill(
                        text = stringResource(student.statusEnum.labelRes),
                        containerColor = statusBg,
                        contentColor = statusFg,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentDetailView(
    student: Student,
    results: List<AcademicResult>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val deptColor = departmentAccentColor(student.departmentEnum)
    val (statusBg, statusFg) = studentStatusColors(student.statusEnum)
    val (progBg, progFg) = programShortTint(student.programEnum)
    val totalCredits = results.filter { it.passed }.sumOf { it.creditHours }
    val gpa = remember(results) {
        if (results.isEmpty()) 0.0
        else {
            val weightedSum = results.sumOf { it.totalScore * it.creditHours }
            val creditSum = results.sumOf { it.creditHours }
            if (creditSum > 0L) weightedSum / creditSum else results.map { it.totalScore }.average()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("student_detail_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
                Text(
                    text = stringResource(R.string.student_detail_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("student_edit_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("student_delete_button")) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        // Student Profile Header Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(deptColor.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = student.fullName.trim().firstOrNull()?.toString() ?: "ط",
                            style = MaterialTheme.typography.headlineLarge,
                            color = deptColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${student.studentCode} • ${stringResource(student.departmentEnum.labelRes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = stringResource(student.programEnum.labelRes),
                            containerColor = progBg,
                            contentColor = progFg,
                        )
                        StatusPill(
                            text = stringResource(student.statusEnum.labelRes),
                            containerColor = statusBg,
                            contentColor = statusFg,
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (results.isEmpty()) "—" else String.format(Locale.US, "%.1f", gpa),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.student_gpa_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = totalCredits.toString(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.student_credits_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = student.enrollmentYear.toString(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.field_enrollment_year),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Academic & Contact Details Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DetailInfoRow(Icons.Rounded.Badge, stringResource(R.string.field_student_code), student.studentCode)
                    DetailInfoRow(Icons.Rounded.School, stringResource(R.string.field_department), stringResource(student.departmentEnum.labelRes))
                    if (!student.supervisor.isNullOrBlank()) {
                        DetailInfoRow(Icons.Rounded.Person, stringResource(R.string.field_supervisor), student.supervisor)
                    }
                    if (!student.thesisTitle.isNullOrBlank()) {
                        DetailInfoRow(Icons.Rounded.MenuBook, stringResource(R.string.field_thesis_title), student.thesisTitle)
                    }
                    if (!student.email.isNullOrBlank()) {
                        DetailInfoRow(Icons.Rounded.Email, stringResource(R.string.field_email), student.email)
                    }
                    if (!student.phone.isNullOrBlank()) {
                        DetailInfoRow(Icons.Rounded.Phone, stringResource(R.string.field_phone), student.phone)
                    }
                }
            }
        }

        // Transcript Results Section
        item {
            Text(
                text = stringResource(R.string.student_results_section),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        if (results.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.empty_recent_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(results, key = { it.id }) { res ->
                val (bg, fg) = gradeTierColors(res.gradeTierEnum)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(bg, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = formatScore(res.totalScore),
                                style = MaterialTheme.typography.titleSmall,
                                color = fg,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = res.courseTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${res.courseCode} • ${res.semester} • ${stringResource(res.attemptEnum.labelRes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(
                            text = stringResource(res.gradeTierEnum.labelRes),
                            containerColor = bg,
                            contentColor = fg,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
