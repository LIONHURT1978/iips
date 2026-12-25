package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AcademicResult
import com.example.data.Department
import com.example.data.GradeTier
import com.example.data.Student
import com.example.ui.components.DistributionBarRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SearchBarField
import com.example.ui.components.StatusPill
import com.example.ui.components.departmentAccentColor
import com.example.ui.components.gradeTierColors
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.InformaticsAzure
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import java.util.Locale

private enum class ResultFilter { ALL, PASSED, FAILED }

@Composable
fun ResultsScreen(
    results: List<AcademicResult>,
    students: List<Student>,
    onAddResultClick: () -> Unit,
    onEditResultClick: (AcademicResult) -> Unit,
    onDeleteResultClick: (AcademicResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(ResultFilter.ALL) }

    val filteredResults = remember(results, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        results.filter { res ->
            val matchesFilter = when (statusFilter) {
                ResultFilter.ALL -> true
                ResultFilter.PASSED -> res.passed
                ResultFilter.FAILED -> !res.passed
            }
            val matchesQuery = q.isEmpty() ||
                res.studentName.lowercase().contains(q) ||
                res.studentCode.lowercase().contains(q) ||
                res.courseTitle.lowercase().contains(q) ||
                res.courseCode.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.results_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            SecondaryTabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(stringResource(R.string.tab_records)) },
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(stringResource(R.string.tab_analytics)) },
                )
            }
        }

        if (activeTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchBarField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.results_search_hint),
                    testTag = "results_search_input",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == ResultFilter.ALL,
                            onClick = { statusFilter = ResultFilter.ALL },
                            label = { Text(stringResource(R.string.filter_all)) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == ResultFilter.PASSED,
                            onClick = { statusFilter = ResultFilter.PASSED },
                            label = { Text(stringResource(R.string.filter_passed)) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == ResultFilter.FAILED,
                            onClick = { statusFilter = ResultFilter.FAILED },
                            label = { Text(stringResource(R.string.filter_failed)) },
                        )
                    }
                }
            }

            if (filteredResults.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Assessment,
                    title = stringResource(R.string.results_empty_title),
                    body = stringResource(R.string.results_empty_body),
                    actionLabel = if (results.isEmpty()) stringResource(R.string.action_add_result) else null,
                    onAction = if (results.isEmpty()) onAddResultClick else null,
                    actionTag = "results_empty_add_button",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredResults, key = { it.id }) { res ->
                        ResultRecordCard(
                            result = res,
                            onClick = { onEditResultClick(res) },
                            onDelete = { onDeleteResultClick(res) },
                        )
                    }
                }
            }
        } else {
            ResultsAnalyticsView(
                results = results,
                students = students,
            )
        }
    }
}

@Composable
private fun ResultRecordCard(
    result: AcademicResult,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val (bg, fg) = gradeTierColors(result.gradeTierEnum)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("result_card_${result.studentCode}_${result.courseCode}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(bg, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatScore(result.totalScore),
                        style = MaterialTheme.typography.titleMedium,
                        color = fg,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = fg.copy(alpha = 0.8f),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = result.studentName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${result.courseTitle} (${result.courseCode})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = stringResource(result.gradeTierEnum.labelRes),
                        containerColor = bg,
                        contentColor = fg,
                    )
                    Text(
                        text = "سعي ${formatScore(result.courseworkScore)} • نهائي ${formatScore(result.finalExamScore)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ResultsAnalyticsView(
    results: List<AcademicResult>,
    students: List<Student>,
) {
    if (results.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.Assessment,
            title = stringResource(R.string.results_empty_title),
            body = stringResource(R.string.results_empty_body),
        )
        return
    }

    val passCount = results.count { it.passed }
    val failCount = results.size - passCount
    val passRate = passCount.toFloat() / results.size.toFloat()
    val avgScore = results.map { it.totalScore }.average()
    val animatedSweep by animateFloatAsState(
        targetValue = passRate * 360f,
        animationSpec = spring(),
        label = "pass_sweep",
    )

    val studentDeptMap = remember(students) { students.associateBy({ it.id }, { it.departmentEnum }) }
    val deptStats = remember(results, studentDeptMap) {
        Department.entries.mapNotNull { dept ->
            val list = results.filter { studentDeptMap[it.studentId] == dept }
            if (list.isEmpty()) null
            else dept to list.map { it.totalScore }.average()
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = if (passRate >= 0.5f) StatusSuccess else StatusError,
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(passRate * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.metric_pass_rate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniRow(
                            label = stringResource(R.string.metric_avg_gpa),
                            value = String.format(Locale.US, "%.1f / 100", avgScore),
                            color = InformaticsAzure,
                        )
                        StatMiniRow(
                            label = stringResource(R.string.result_status_passed),
                            value = passCount.toString(),
                            color = StatusSuccess,
                        )
                        StatMiniRow(
                            label = stringResource(R.string.result_status_failed),
                            value = failCount.toString(),
                            color = StatusError,
                        )
                    }
                }
            }
        }

        // Grade Tier Distribution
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
                    Text(
                        text = "توزيع التقديرات الأكاديمية",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    GradeTier.entries.forEach { tier ->
                        val (_, fg) = gradeTierColors(tier)
                        val count = results.count { it.gradeTierEnum == tier }
                        DistributionBarRow(
                            label = stringResource(tier.labelRes),
                            count = count,
                            total = results.size,
                            barColor = fg,
                        )
                    }
                }
            }
        }

        // Department Averages
        if (deptStats.isNotEmpty()) {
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
                        Text(
                            text = "متوسط الدرجات حسب القسم",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        deptStats.forEach { (dept, avg) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(dept.labelRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                StatusPill(
                                    text = String.format(Locale.US, "%.1f", avg),
                                    containerColor = departmentAccentColor(dept).copy(alpha = 0.14f),
                                    contentColor = departmentAccentColor(dept),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniRow(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = if (color == ChampagneGold) MaterialTheme.colorScheme.tertiary else color,
            fontWeight = FontWeight.Bold,
        )
    }
}
