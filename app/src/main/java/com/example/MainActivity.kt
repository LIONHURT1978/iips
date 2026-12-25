package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.data.AcademicResult
import com.example.data.InstituteRepository
import com.example.data.Lecture
import com.example.data.Student
import com.example.ui.AuthScreen
import com.example.ui.FeedbackEvent
import com.example.ui.InstituteViewModel
import com.example.ui.UiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LectureFormDialog
import com.example.ui.screens.LecturesScreen
import com.example.ui.screens.ResultFormDialog
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.StudentFormDialog
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.InstituteTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    STUDENTS(R.string.nav_students, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_students"),
    LECTURES(R.string.nav_lectures, Icons.Filled.EventNote, Icons.Outlined.EventNote, "nav_lectures"),
    RESULTS(R.string.nav_results, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_results"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InstituteTheme {
                InstituteAppRoot()
            }
        }
    }
}

@Composable
private fun InstituteAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        // Key composition & ViewModel by uid so switching accounts cleanly disposes Firestore listeners
        key(user.uid) {
            val viewModel: InstituteViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        InstituteViewModel(
                            repository = InstituteRepository(db),
                            currentUserId = user.uid,
                        )
                    }
                },
            )
            AuthenticatedInstituteScaffold(
                userName = user.displayName ?: user.email?.substringBefore("@"),
                viewModel = viewModel,
            )
        }
    }
}

@Composable
private fun AuthenticatedInstituteScaffold(
    userName: String?,
    viewModel: InstituteViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val lecturesState by viewModel.lecturesState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val lectures = (lecturesState as? UiState.Success)?.data.orEmpty()
    val results = (resultsState as? UiState.Success)?.data.orEmpty()

    val dashboardSummary = remember(students, lectures, results) {
        InstituteViewModel.buildDashboardSummary(students, lectures, results)
    }

    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var selectedLecture by remember { mutableStateOf<Lecture?>(null) }

    var showStudentForm by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }

    var showLectureForm by remember { mutableStateOf(false) }
    var editingLecture by remember { mutableStateOf<Lecture?>(null) }

    var showResultForm by remember { mutableStateOf(false) }
    var editingResult by remember { mutableStateOf<AcademicResult?>(null) }

    var deletingStudent by remember { mutableStateOf<Student?>(null) }
    var deletingLecture by remember { mutableStateOf<Lecture?>(null) }
    var deletingResult by remember { mutableStateOf<AcademicResult?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val savedMsg = stringResource(R.string.saved_successfully)
    val deletedMsg = stringResource(R.string.deleted_successfully)
    val saveErrMsg = stringResource(R.string.error_saving_data)
    val deleteErrMsg = stringResource(R.string.error_deleting_data)

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { event ->
            val msg = when (event) {
                FeedbackEvent.Saved -> savedMsg
                FeedbackEvent.Deleted -> deletedMsg
                FeedbackEvent.SaveError -> saveErrMsg
                FeedbackEvent.DeleteError -> deleteErrMsg
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back from secondary tabs returns to Dashboard
    if (currentTab != AppTab.DASHBOARD && selectedStudent == null && selectedLecture == null) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    selectedStudent = null
                                    selectedLecture = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when {
                    currentTab == AppTab.STUDENTS && selectedStudent == null -> {
                        FloatingActionButton(
                            onClick = { editingStudent = null; showStudentForm = true },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_student_fab"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_student))
                        }
                    }
                    currentTab == AppTab.LECTURES && selectedLecture == null -> {
                        FloatingActionButton(
                            onClick = { editingLecture = null; showLectureForm = true },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_lecture_fab"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_lecture))
                        }
                    }
                    currentTab == AppTab.RESULTS -> {
                        FloatingActionButton(
                            onClick = { editingResult = null; showResultForm = true },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_result_fab"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_result))
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    selectedStudent = null
                                    selectedLecture = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val isLoading = studentsState is UiState.Loading &&
                        lecturesState is UiState.Loading &&
                        resultsState is UiState.Loading

                    val errorState = listOf(studentsState, lecturesState, resultsState)
                        .filterIsInstance<UiState.Error>()
                        .firstOrNull()

                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)

                    when {
                        isLoading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        errorState != null && students.isEmpty() && lectures.isEmpty() && results.isEmpty() -> {
                            EmptyStateView(
                                icon = Icons.Outlined.Assessment,
                                title = stringResource(R.string.error_loading_data),
                                body = errorState.message,
                                modifier = contentModifier,
                            )
                        }
                        currentTab == AppTab.DASHBOARD -> {
                            DashboardScreen(
                                userName = userName,
                                summary = dashboardSummary,
                                onQuickAddStudent = { editingStudent = null; showStudentForm = true },
                                onQuickAddLecture = { editingLecture = null; showLectureForm = true },
                                onQuickAddResult = { editingResult = null; showResultForm = true },
                                onOpenStudents = { currentTab = AppTab.STUDENTS },
                                onOpenLectures = { currentTab = AppTab.LECTURES },
                                onOpenResults = { currentTab = AppTab.RESULTS },
                                onSelectLecture = { lec ->
                                    selectedLecture = lec
                                    currentTab = AppTab.LECTURES
                                },
                                onSignOutClick = { showSignOutDialog = true },
                                modifier = contentModifier,
                            )
                        }
                        currentTab == AppTab.STUDENTS -> {
                            StudentsScreen(
                                students = students,
                                results = results,
                                selectedStudent = selectedStudent,
                                onSelectStudent = { selectedStudent = it },
                                onAddStudentClick = { editingStudent = null; showStudentForm = true },
                                onEditStudentClick = { editingStudent = it; showStudentForm = true },
                                onDeleteStudentClick = { deletingStudent = it },
                                modifier = contentModifier,
                            )
                        }
                        currentTab == AppTab.LECTURES -> {
                            LecturesScreen(
                                lectures = lectures,
                                students = students,
                                selectedLecture = selectedLecture,
                                observeAttendance = viewModel::observeAttendance,
                                onRecordAttendance = viewModel::recordAttendance,
                                onSelectLecture = { selectedLecture = it },
                                onAddLectureClick = { editingLecture = null; showLectureForm = true },
                                onEditLectureClick = { editingLecture = it; showLectureForm = true },
                                onDeleteLectureClick = { deletingLecture = it },
                                modifier = contentModifier,
                            )
                        }
                        currentTab == AppTab.RESULTS -> {
                            ResultsScreen(
                                results = results,
                                students = students,
                                onAddResultClick = { editingResult = null; showResultForm = true },
                                onEditResultClick = { editingResult = it; showResultForm = true },
                                onDeleteResultClick = { deletingResult = it },
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }
        }
    }

    // Form Modals
    if (showStudentForm) {
        StudentFormDialog(
            initial = editingStudent,
            isSaving = isSaving,
            onDismiss = { showStudentForm = false; editingStudent = null },
            onSave = { stu ->
                viewModel.saveStudent(stu) {
                    showStudentForm = false
                    editingStudent = null
                }
            },
        )
    }

    if (showLectureForm) {
        LectureFormDialog(
            initial = editingLecture,
            isSaving = isSaving,
            onDismiss = { showLectureForm = false; editingLecture = null },
            onSave = { lec ->
                viewModel.saveLecture(lec) {
                    showLectureForm = false
                    editingLecture = null
                }
            },
        )
    }

    if (showResultForm) {
        ResultFormDialog(
            initial = editingResult,
            students = students,
            lectures = lectures,
            isSaving = isSaving,
            onDismiss = { showResultForm = false; editingResult = null },
            onSave = { res ->
                viewModel.saveResult(res) {
                    showResultForm = false
                    editingResult = null
                }
            },
        )
    }

    // Delete Confirmation Dialogs
    deletingStudent?.let { stu ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_student),
            onConfirm = {
                viewModel.deleteStudent(stu.id) {
                    if (selectedStudent?.id == stu.id) selectedStudent = null
                    deletingStudent = null
                }
            },
            onDismiss = { deletingStudent = null },
        )
    }

    deletingLecture?.let { lec ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_lecture),
            onConfirm = {
                viewModel.deleteLecture(lec.id) {
                    if (selectedLecture?.id == lec.id) selectedLecture = null
                    deletingLecture = null
                }
            },
            onDismiss = { deletingLecture = null },
        )
    }

    deletingResult?.let { res ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_result),
            onConfirm = {
                viewModel.deleteResult(res.id) {
                    deletingResult = null
                }
            },
            onDismiss = { deletingResult = null },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(stringResource(R.string.confirm_sign_out_title)) },
            text = { Text(stringResource(R.string.confirm_sign_out_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        performSignOut(credentialManager, scope)
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) {
                    Text(stringResource(R.string.sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
