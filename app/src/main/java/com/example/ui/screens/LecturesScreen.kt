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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.Lecture
import com.example.data.Student
import com.example.data.WeekDay
import com.example.ui.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SearchBarField
import com.example.ui.components.StatusPill
import com.example.ui.components.departmentAccentColor
import com.example.ui.components.programShortTint
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LecturesScreen(
    lectures: List<Lecture>,
    students: List<Student>,
    selectedLecture: Lecture?,
    observeAttendance: (String) -> Flow<UiState<List<AttendanceRecord>>>,
    onRecordAttendance: (lectureId: String, student: Student, sessionDate: String, status: AttendanceStatus) -> Unit,
    onSelectLecture: (Lecture?) -> Unit,
    onAddLectureClick: () -> Unit,
    onEditLectureClick: (Lecture) -> Unit,
    onDeleteLectureClick: (Lecture) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selectedLecture != null) {
        val freshLecture = lectures.firstOrNull { it.id == selectedLecture.id } ?: selectedLecture
        val attendanceFlow = remember(freshLecture.id) { observeAttendance(freshLecture.id) }
        val attendanceState by attendanceFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
        val attendanceList = (attendanceState as? UiState.Success)?.data.orEmpty()

        LectureDetailView(
            lecture = freshLecture,
            students = students,
            attendanceRecords = attendanceList,
            onRecordAttendance = onRecordAttendance,
            onBack = { onSelectLecture(null) },
            onEdit = { onEditLectureClick(freshLecture) },
            onDelete = { onDeleteLectureClick(freshLecture) },
            modifier = modifier,
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedDay by remember { mutableStateOf<WeekDay?>(null) }

    val filteredLectures = remember(lectures, searchQuery, selectedDay) {
        val q = searchQuery.trim().lowercase()
        lectures.filter { lec ->
            val matchesDay = selectedDay == null || lec.weekDayEnum == selectedDay
            val matchesQuery = q.isEmpty() ||
                lec.courseTitle.lowercase().contains(q) ||
                lec.courseCode.lowercase().contains(q) ||
                lec.professorName.lowercase().contains(q) ||
                lec.hallName.lowercase().contains(q)
            matchesDay && matchesQuery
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
                text = stringResource(R.string.lectures_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            SearchBarField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.lectures_search_hint),
                testTag = "lectures_search_input",
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedDay == null,
                        onClick = { selectedDay = null },
                        label = { Text(stringResource(R.string.filter_all)) },
                    )
                }
                items(WeekDay.entries) { day ->
                    FilterChip(
                        selected = selectedDay == day,
                        onClick = { selectedDay = if (selectedDay == day) null else day },
                        label = { Text(stringResource(day.labelRes)) },
                    )
                }
            }
        }

        if (filteredLectures.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.EventNote,
                title = stringResource(R.string.lectures_empty_title),
                body = stringResource(R.string.lectures_empty_body),
                actionLabel = if (lectures.isEmpty()) stringResource(R.string.action_add_lecture) else null,
                onAction = if (lectures.isEmpty()) onAddLectureClick else null,
                actionTag = "lectures_empty_add_button",
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredLectures, key = { it.id }) { lecture ->
                    LectureListCard(
                        lecture = lecture,
                        onClick = { onSelectLecture(lecture) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LectureListCard(
    lecture: Lecture,
    onClick: () -> Unit,
) {
    val deptColor = departmentAccentColor(lecture.departmentEnum)
    val (progBg, progFg) = programShortTint(lecture.programEnum)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("lecture_card_${lecture.courseCode}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(deptColor.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(lecture.weekDayEnum.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = deptColor,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = lecture.startTime,
                        style = MaterialTheme.typography.labelLarge,
                        color = deptColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = lecture.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${lecture.professorName} • ${lecture.hallName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = lecture.courseCode,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                    StatusPill(
                        text = stringResource(lecture.programEnum.labelRes),
                        containerColor = progBg,
                        contentColor = progFg,
                    )
                    StatusPill(
                        text = "${lecture.creditHours} و",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun LectureDetailView(
    lecture: Lecture,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord>,
    onRecordAttendance: (lectureId: String, student: Student, sessionDate: String, status: AttendanceStatus) -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val todayDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val matchingStudents = remember(students, lecture.department, lecture.degreeProgram) {
        val exact = students.filter {
            it.department == lecture.department && it.degreeProgram == lecture.degreeProgram
        }
        if (exact.isNotEmpty()) exact else students.filter { it.department == lecture.department }.ifEmpty { students }
    }
    val todayStatusMap = remember(attendanceRecords, todayDate) {
        attendanceRecords
            .filter { it.sessionDate == todayDate }
            .associateBy { it.studentId }
    }
    val deptColor = departmentAccentColor(lecture.departmentEnum)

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("lecture_detail_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
                Text(
                    text = stringResource(R.string.lecture_detail_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("lecture_edit_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("lecture_delete_button")) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        // Lecture Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = lecture.courseCode,
                            containerColor = deptColor.copy(alpha = 0.14f),
                            contentColor = deptColor,
                        )
                        StatusPill(
                            text = stringResource(lecture.departmentEnum.labelRes),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = lecture.courseTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(lecture.professorName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            "${stringResource(lecture.weekDayEnum.labelRes)} • ${lecture.startTime} - ${lecture.endTime}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.MeetingRoom, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text("${lecture.hallName} • ${lecture.semester} • ${lecture.creditHours} وحدات", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!lecture.notes.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = lecture.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }

        // Attendance Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.attendance_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                StatusPill(
                    text = todayDate,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        if (matchingStudents.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.attendance_no_students),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(matchingStudents, key = { it.id }) { student ->
                val currentStatus = todayStatusMap[student.id]?.statusEnum
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = student.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = student.studentCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AttendanceStatus.entries.forEach { statusOption ->
                                val selected = currentStatus == statusOption
                                val (bg, fg) = when (statusOption) {
                                    AttendanceStatus.PRESENT -> StatusSuccessContainer to StatusSuccess
                                    AttendanceStatus.ABSENT -> StatusErrorContainer to StatusError
                                    AttendanceStatus.EXCUSED -> StatusWarningContainer to StatusWarning
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onRecordAttendance(lecture.id, student, todayDate, statusOption)
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(statusOption.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = bg,
                                        selectedLabelColor = fg,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
