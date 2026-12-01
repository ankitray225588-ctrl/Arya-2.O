package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Chapter
import com.example.data.model.MockTest
import com.example.data.model.MockTestQuestion
import com.example.data.model.QuestionItem
import com.example.data.model.StudyNote
import com.example.data.model.Subject
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.TestAttempt
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VideoLesson
import com.example.data.repository.CatalogRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _busyMessage = MutableStateFlow<String?>(null)
    val busyMessage: StateFlow<String?> = _busyMessage.asStateFlow()

    private val _adminFeedback = MutableStateFlow<String?>(null)
    val adminFeedback: StateFlow<String?> = _adminFeedback.asStateFlow()

    private val _allAttempts = MutableStateFlow<List<TestAttempt>>(emptyList())
    val allAttempts: StateFlow<List<TestAttempt>> = _allAttempts.asStateFlow()

    val students: StateFlow<List<UserProfile>> = catalogRepository.observeAllStudents()
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w("AdminViewModel", "Error observing students", fsErr ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val subscriptionRequests: StateFlow<List<SubscriptionRequest>> =
        catalogRepository.observeAllSubscriptionRequests()
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            students.collect { list ->
                if (list.isNotEmpty()) {
                    _allAttempts.value = catalogRepository.fetchAllAttemptsSummaryForAdmin(
                        list.map { it.userId }
                    )
                }
            }
        }
    }

    fun clearFeedback() {
        _adminFeedback.value = null
    }

    fun seedSampleCurriculum() {
        viewModelScope.launch {
            _busyMessage.value = "Publishing sample curriculum to Cloud Firestore..."
            catalogRepository.seedSampleCatalogToFirestore()
                .onSuccess { count ->
                    _adminFeedback.value = "Published $count sample curriculum items to Firestore"
                }
                .onFailure {
                    _adminFeedback.value = it.localizedMessage ?: "Failed to publish sample curriculum"
                }
            _busyMessage.value = null
        }
    }

    fun saveSubject(subject: Subject) {
        viewModelScope.launch {
            catalogRepository.upsertSubject(subject)
                .onSuccess { _adminFeedback.value = "Subject '${subject.name}' saved" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to save subject" }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            catalogRepository.deleteSubject(subjectId)
                .onSuccess { _adminFeedback.value = "Subject deleted" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun saveChapter(chapter: Chapter) {
        viewModelScope.launch {
            catalogRepository.upsertChapter(chapter)
                .onSuccess { _adminFeedback.value = "Chapter '${chapter.title}' saved" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to save chapter" }
        }
    }

    fun deleteChapter(chapterId: String) {
        viewModelScope.launch {
            catalogRepository.deleteChapter(chapterId)
                .onSuccess { _adminFeedback.value = "Chapter deleted" }
        }
    }

    fun saveStudyNote(note: StudyNote) {
        viewModelScope.launch {
            catalogRepository.upsertStudyNote(note)
                .onSuccess { _adminFeedback.value = "Study note '${note.title}' saved" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to save study note" }
        }
    }

    fun deleteStudyNote(noteId: String) {
        viewModelScope.launch {
            catalogRepository.deleteStudyNote(noteId)
                .onSuccess { _adminFeedback.value = "Study note deleted" }
        }
    }

    fun saveVideoLesson(video: VideoLesson) {
        viewModelScope.launch {
            catalogRepository.upsertVideoLesson(video)
                .onSuccess { _adminFeedback.value = "Video lecture '${video.title}' saved" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to save video" }
        }
    }

    fun deleteVideoLesson(videoId: String) {
        viewModelScope.launch {
            catalogRepository.deleteVideoLesson(videoId)
                .onSuccess { _adminFeedback.value = "Video deleted" }
        }
    }

    fun saveQuestion(question: QuestionItem) {
        viewModelScope.launch {
            catalogRepository.upsertQuestion(question)
                .onSuccess { _adminFeedback.value = "Question saved to bank" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to save question" }
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch {
            catalogRepository.deleteQuestion(questionId)
                .onSuccess { _adminFeedback.value = "Question deleted" }
        }
    }

    fun saveMockTest(test: MockTest, questions: List<MockTestQuestion>) {
        viewModelScope.launch {
            catalogRepository.createMockTestWithQuestions(test, questions)
                .onSuccess { _adminFeedback.value = "Mock test '${test.title}' published" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to publish mock test" }
        }
    }

    fun deleteMockTest(testId: String) {
        viewModelScope.launch {
            catalogRepository.deleteMockTest(testId)
                .onSuccess { _adminFeedback.value = "Mock test deleted" }
        }
    }

    fun toggleStudentSubscription(student: UserProfile) {
        val nextTier = if (student.subscriptionTier == SubscriptionTier.PREMIUM.wireValue) {
            SubscriptionTier.FREE
        } else {
            SubscriptionTier.PREMIUM
        }
        viewModelScope.launch {
            catalogRepository.updateStudentSubscription(student.userId, nextTier)
                .onSuccess { _adminFeedback.value = "${student.displayName} set to ${nextTier.label}" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to update tier" }
        }
    }

    fun toggleStudentAdminRole(student: UserProfile) {
        val nextRole = if (student.role == UserRole.ADMIN.wireValue) UserRole.STUDENT else UserRole.ADMIN
        viewModelScope.launch {
            catalogRepository.updateStudentRole(student.userId, student.email, nextRole)
                .onSuccess { _adminFeedback.value = "${student.displayName} role updated to ${nextRole.wireValue}" }
                .onFailure { _adminFeedback.value = it.localizedMessage ?: "Failed to update role" }
        }
    }

    fun resolveSubscriptionRequest(request: SubscriptionRequest, approve: Boolean) {
        viewModelScope.launch {
            val note = if (approve) "Approved by Admin" else "Declined by Admin"
            catalogRepository.resolveSubscriptionRequest(request, approve, note)
                .onSuccess {
                    _adminFeedback.value = if (approve) {
                        "Approved Premium access for ${request.studentName}"
                    } else {
                        "Declined request from ${request.studentName}"
                    }
                }
                .onFailure {
                    _adminFeedback.value = it.localizedMessage ?: "Failed to update request"
                }
        }
    }
}
