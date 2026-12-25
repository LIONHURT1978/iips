package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicResult
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.DegreeProgram
import com.example.data.Department
import com.example.data.GradeTier
import com.example.data.InstituteRepository
import com.example.data.Lecture
import com.example.data.Student
import com.example.data.WeekDay
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface FeedbackEvent {
    data object Saved : FeedbackEvent
    data object Deleted : FeedbackEvent
    data object SaveError : FeedbackEvent
    data object DeleteError : FeedbackEvent
}

data class DashboardSummary(
    val totalStudents: Int = 0,
    val totalLectures: Int = 0,
    val totalResults: Int = 0,
    val passRatePercent: Int = 0,
    val averageScore: Double = 0.0,
    val programCounts: Map<DegreeProgram, Int> = emptyMap(),
    val departmentCounts: Map<Department, Int> = emptyMap(),
    val gradeCounts: Map<GradeTier, Int> = emptyMap(),
    val todayLectures: List<Lecture> = emptyList(),
    val recentResults: List<AcademicResult> = emptyList(),
)

class InstituteViewModel(
    private val repository: InstituteRepository,
    val currentUserId: String,
) : ViewModel() {

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents(currentUserId)
            .toUiStateFlow("students")

    val lecturesState: StateFlow<UiState<List<Lecture>>> =
        repository.observeLectures(currentUserId)
            .toUiStateFlow("lectures")

    val resultsState: StateFlow<UiState<List<AcademicResult>>> =
        repository.observeResults(currentUserId)
            .toUiStateFlow("results")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedback = MutableSharedFlow<FeedbackEvent>(extraBufferCapacity = 4)
    val feedback: SharedFlow<FeedbackEvent> = _feedback.asSharedFlow()

    private val _retryTrigger = MutableStateFlow(0)
    val retryTrigger: StateFlow<Int> = _retryTrigger.asStateFlow()

    fun observeAttendance(lectureId: String): Flow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendanceForLecture(currentUserId, lectureId)
            .toUiStatePlainFlow("attendance/$lectureId")

    fun saveStudent(student: Student, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveStudent(currentUserId, student)
            _isSaving.value = false
            if (result.isSuccess) {
                _feedback.emit(FeedbackEvent.Saved)
                onSuccess()
            } else {
                _feedback.emit(FeedbackEvent.SaveError)
            }
        }
    }

    fun deleteStudent(studentId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteStudent(currentUserId, studentId)
            _isSaving.value = false
            if (result.isSuccess) {
                _feedback.emit(FeedbackEvent.Deleted)
                onSuccess()
            } else {
                _feedback.emit(FeedbackEvent.DeleteError)
            }
        }
    }

    fun saveLecture(lecture: Lecture, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveLecture(currentUserId, lecture)
            _isSaving.value = false
            if (result.isSuccess) {
                _feedback.emit(FeedbackEvent.Saved)
                onSuccess()
            } else {
                _feedback.emit(FeedbackEvent.SaveError)
            }
        }
    }

    fun deleteLecture(lectureId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteLecture(currentUserId, lectureId)
            _isSaving.value = false
            if (result.isSuccess) {
                _feedback.emit(FeedbackEvent.Deleted)
                onSuccess()
            } else {
                _feedback.emit(FeedbackEvent.DeleteError)
            }
        }
    }

    fun saveResult(resultModel: AcademicResult, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveResult(currentUserId, resultModel)
            _isSaving.value = false
            if (result.isSuccess) {
                _feedback.emit(FeedbackEvent.Saved)
                onSuccess()
            } else {
                _feedback.emit(FeedbackEvent.SaveError)
            }
        }
    }

    fun deleteResult(resultId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteResult(currentUserId, resultId)
            _isSaving.value = false
            if (result.isSuccess) {
                _feedback.emit(FeedbackEvent.Deleted)
                onSuccess()
            } else {
                _feedback.emit(FeedbackEvent.DeleteError)
            }
        }
    }

    fun recordAttendance(
        lectureId: String,
        student: Student,
        sessionDate: String,
        status: AttendanceStatus,
    ) {
        viewModelScope.launch {
            val result = repository.recordAttendance(currentUserId, lectureId, student, sessionDate, status)
            if (result.isFailure) {
                _feedback.emit(FeedbackEvent.SaveError)
            }
        }
    }

    private fun <T> Flow<List<T>>.toUiStateFlow(label: String): StateFlow<UiState<List<T>>> =
        map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private fun <T> Flow<List<T>>.toUiStatePlainFlow(label: String): Flow<UiState<List<T>>> =
        map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }

    companion object {
        private const val TAG = "InstituteVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun buildDashboardSummary(
            students: List<Student>,
            lectures: List<Lecture>,
            results: List<AcademicResult>,
        ): DashboardSummary {
            val today = WeekDay.today()
            val todayLectures = lectures
                .filter { it.weekDayEnum == today }
                .sortedBy { it.startTime }
            val passCount = results.count { it.passed }
            val passRate = if (results.isEmpty()) 0 else ((passCount * 100.0) / results.size).toInt()
            val avgScore = if (results.isEmpty()) 0.0 else results.map { it.totalScore }.average()
            val programCounts = DegreeProgram.entries.associateWith { prog ->
                students.count { it.programEnum == prog }
            }
            val departmentCounts = Department.entries.associateWith { dept ->
                students.count { it.departmentEnum == dept }
            }
            val gradeCounts = GradeTier.entries.associateWith { tier ->
                results.count { it.gradeTierEnum == tier }
            }
            return DashboardSummary(
                totalStudents = students.size,
                totalLectures = lectures.size,
                totalResults = results.size,
                passRatePercent = passRate,
                averageScore = avgScore,
                programCounts = programCounts,
                departmentCounts = departmentCounts,
                gradeCounts = gradeCounts,
                todayLectures = todayLectures,
                recentResults = results.take(5),
            )
        }
    }
}
