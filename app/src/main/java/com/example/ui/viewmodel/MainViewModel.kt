package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineNoteEntity
import com.example.data.model.BoardType
import com.example.data.model.Bookmark
import com.example.data.model.Chapter
import com.example.data.model.DailyActivity
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MockTest
import com.example.data.model.MockTestQuestion
import com.example.data.model.QuestionItem
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.Subject
import com.example.data.model.SubscriptionRequest
import com.example.data.model.TestAttempt
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VideoLesson
import com.example.data.model.VideoProgress
import com.example.data.repository.CatalogRepository
import com.example.data.repository.LeaderboardRepository
import com.example.data.repository.OfflineNotesRepository
import com.example.data.repository.SubscriptionPlan
import com.example.data.repository.SubscriptionRepository
import com.example.data.repository.UserRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubjectPerformance(
    val subjectName: String,
    val averagePercentage: Double,
    val attemptCount: Int
)

data class PerformanceSummary(
    val totalTests: Int = 0,
    val averageScore: Double = 0.0,
    val highestScore: Double = 0.0,
    val subjectBreakdown: List<SubjectPerformance> = emptyList(),
    val recentActivities: List<DailyActivity> = emptyList()
)

data class CatalogSnapshot(
    val subjects: List<Subject> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val notes: List<StudyNote> = emptyList(),
    val videos: List<VideoLesson> = emptyList(),
    val questions: List<QuestionItem> = emptyList(),
    val mockTests: List<MockTest> = emptyList()
)

class MainViewModel(
    private val currentUserId: String,
    private val userRepository: UserRepository,
    private val catalogRepository: CatalogRepository,
    private val offlineNotesRepository: OfflineNotesRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val leaderboardRepository: LeaderboardRepository
) : ViewModel() {

    private val _selectedClass = MutableStateFlow(10)
    val selectedClass: StateFlow<Int> = _selectedClass.asStateFlow()

    private val _selectedBoard = MutableStateFlow(BoardType.CBSE.label)
    val selectedBoard: StateFlow<String> = _selectedBoard.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(StudyLanguage.ENGLISH.label)
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _hasSyncedInitialFilters = MutableStateFlow(false)

    private val _isAdminVerified = MutableStateFlow(false)
    val isAdminVerified: StateFlow<Boolean> = _isAdminVerified.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading, tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Stream error [$tag]", root)
                emit(UiState.Error(root.message ?: "Unable to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        userRepository.observeUserProfile(currentUserId)
            .toUiStateFlow(tag = "profile")

    val catalogState: StateFlow<UiState<CatalogSnapshot>> = combine(
        catalogRepository.observeSubjects(),
        catalogRepository.observeChapters(),
        catalogRepository.observeStudyNotes(),
        catalogRepository.observeVideoLessons(),
        catalogRepository.observeQuestions(),
        catalogRepository.observeMockTests()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        CatalogSnapshot(
            subjects = arr[0] as List<Subject>,
            chapters = arr[1] as List<Chapter>,
            notes = arr[2] as List<StudyNote>,
            videos = arr[3] as List<VideoLesson>,
            questions = arr[4] as List<QuestionItem>,
            mockTests = arr[5] as List<MockTest>
        )
    }.toUiStateFlow(tag = "catalog")

    val bookmarks: StateFlow<List<Bookmark>> =
        userRepository.observeBookmarks(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val videoProgress: StateFlow<List<VideoProgress>> =
        userRepository.observeVideoProgress(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val testAttempts: StateFlow<List<TestAttempt>> =
        userRepository.observeTestAttempts(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dailyActivities: StateFlow<List<DailyActivity>> =
        userRepository.observeDailyActivities(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val leaderboard: StateFlow<List<LeaderboardEntry>> =
        leaderboardRepository.observeOptInLeaderboard()
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val offlineNotes: StateFlow<List<OfflineNoteEntity>> =
        offlineNotesRepository.observeOfflineNotes()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val subscriptionRequests: StateFlow<List<SubscriptionRequest>> =
        subscriptionRepository.observeMyRequests(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val performanceSummary: StateFlow<PerformanceSummary> = combine(
        testAttempts,
        dailyActivities
    ) { attempts, activities ->
        val total = attempts.size
        val avg = if (total > 0) attempts.map { it.percentage }.average() else 0.0
        val highest = attempts.maxOfOrNull { it.percentage } ?: 0.0
        val breakdown = attempts.groupBy { it.subjectName.ifBlank { "General" } }
            .map { (subj, list) ->
                SubjectPerformance(
                    subjectName = subj,
                    averagePercentage = list.map { it.percentage }.average(),
                    attemptCount = list.size
                )
            }
            .sortedByDescending { it.averagePercentage }
        PerformanceSummary(
            totalTests = total,
            averageScore = avg,
            highestScore = highest,
            subjectBreakdown = breakdown,
            recentActivities = activities.take(7).reversed()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PerformanceSummary())

    val subscriptionPlans: List<SubscriptionPlan> = subscriptionRepository.availablePlans
    val billingNotice: String = subscriptionRepository.billingGateway.configurationNotice

    init {
        viewModelScope.launch {
            val firebaseUser = Firebase.auth.currentUser
            if (firebaseUser != null && firebaseUser.uid == currentUserId) {
                userRepository.ensureUserProfile(firebaseUser)
                val emailMatch = firebaseUser.isEmailVerified &&
                    firebaseUser.email.equals(UserRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                val adminDocExists = userRepository.checkIsAdminDoc(currentUserId)
                _isAdminVerified.value = emailMatch || adminDocExists
            }
        }
        viewModelScope.launch {
            userProfileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val p = state.data
                    if (p.isAdminUser) _isAdminVerified.value = true
                    if (!_hasSyncedInitialFilters.value) {
                        _selectedClass.value = p.selectedClass
                        _selectedBoard.value = p.selectedBoard
                        _selectedLanguage.value = p.preferredLanguage
                        _hasSyncedInitialFilters.value = true
                    }
                }
            }
        }
    }

    fun selectClassFilter(classNumber: Int) {
        _selectedClass.value = classNumber.coerceIn(1, 12)
    }

    fun selectBoardFilter(board: String) {
        _selectedBoard.value = BoardType.fromString(board).label
    }

    fun selectLanguageFilter(language: String) {
        _selectedLanguage.value = StudyLanguage.fromString(language).label
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun updateAcademicProfile(
        displayName: String,
        classNumber: Int,
        board: String,
        language: String,
        dailyGoalMinutes: Int
    ) {
        viewModelScope.launch {
            val res = userRepository.updateStudentPreferences(
                userId = currentUserId,
                displayName = displayName,
                selectedClass = classNumber,
                selectedBoard = board,
                preferredLanguage = language,
                dailyGoalMinutes = dailyGoalMinutes
            )
            res.onSuccess {
                _selectedClass.value = classNumber
                _selectedBoard.value = board
                _selectedLanguage.value = language
                _snackbarMessage.value = "Academic profile updated"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to update profile"
            }
        }
    }

    fun toggleBookmark(note: StudyNote, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            userRepository.setBookmark(currentUserId, note, !currentlyBookmarked)
                .onSuccess {
                    if (!currentlyBookmarked) {
                        val totalBookmarks = bookmarks.value.size + 1
                        val badges = if (totalBookmarks >= 3) listOf("note_scholar") else emptyList()
                        userRepository.recordActivity(
                            userId = currentUserId,
                            notesDelta = 0,
                            xpDelta = 5,
                            unlockBadgeIds = badges
                        )
                    }
                    _snackbarMessage.value = if (!currentlyBookmarked) "Note bookmarked" else "Bookmark removed"
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Could not update bookmark"
                }
        }
    }

    fun downloadNoteOffline(note: StudyNote) {
        viewModelScope.launch {
            offlineNotesRepository.saveNoteOffline(note)
                .onSuccess {
                    val count = offlineNotes.value.size + 1
                    val badges = if (count >= 3) listOf("note_scholar") else emptyList()
                    userRepository.recordActivity(
                        userId = currentUserId,
                        minutesDelta = 2,
                        notesDelta = 1,
                        xpDelta = 10,
                        unlockBadgeIds = badges
                    )
                    _snackbarMessage.value = "Saved offline as PDF"
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Offline save failed"
                }
        }
    }

    fun deleteOfflineNote(noteId: String) {
        viewModelScope.launch {
            offlineNotesRepository.deleteOfflineNote(noteId)
                .onSuccess { _snackbarMessage.value = "Removed from offline downloads" }
        }
    }

    suspend fun renderNotePdfPages(note: StudyNote): Result<List<Bitmap>> =
        offlineNotesRepository.ensureAndRenderPdf(note)

    fun markNoteOpened(note: StudyNote) {
        viewModelScope.launch {
            userRepository.recordActivity(
                userId = currentUserId,
                minutesDelta = 3,
                notesDelta = 1,
                xpDelta = 5
            )
        }
    }

    fun saveVideoProgress(
        video: VideoLesson,
        positionMs: Long,
        durationMs: Long,
        completed: Boolean
    ) {
        viewModelScope.launch {
            userRepository.saveVideoProgress(currentUserId, video, positionMs, durationMs, completed)
            if (completed) {
                val completedCount = videoProgress.value.count { it.completed } + 1
                val badges = if (completedCount >= 2) listOf("video_learner") else emptyList()
                userRepository.recordActivity(
                    userId = currentUserId,
                    minutesDelta = (durationMs / 60000L).toInt().coerceIn(1, 30),
                    videosDelta = 1,
                    xpDelta = 20,
                    unlockBadgeIds = badges
                )
            }
        }
    }

    fun recordQuestionPractice(correct: Boolean) {
        viewModelScope.launch {
            userRepository.recordActivity(
                userId = currentUserId,
                minutesDelta = 1,
                questionsDelta = 1,
                xpDelta = if (correct) 10 else 3
            )
        }
    }

    suspend fun loadMockTestQuestions(testId: String): Result<List<MockTestQuestion>> =
        catalogRepository.getMockTestQuestions(testId)

    suspend fun submitMockTest(
        test: MockTest,
        questions: List<MockTestQuestion>,
        selectedAnswers: List<Int>,
        timeTakenSeconds: Int
    ): Result<String> {
        var correct = 0
        var wrong = 0
        var unanswered = 0
        questions.forEachIndexed { idx, q ->
            val ans = selectedAnswers.getOrNull(idx) ?: -1
            when {
                ans < 0 -> unanswered++
                ans == q.correctOptionIndex -> correct++
                else -> wrong++
            }
        }
        val total = questions.size.coerceAtLeast(1)
        val percentage = (correct * 100.0) / total
        val result = userRepository.submitTestAttempt(
            userId = currentUserId,
            test = test,
            selectedAnswers = selectedAnswers,
            correctCount = correct,
            wrongCount = wrong,
            unansweredCount = unanswered,
            percentage = percentage,
            timeTakenSeconds = timeTakenSeconds
        )
        result.onSuccess {
            val badges = buildList {
                add("quiz_starter")
                if (percentage >= 80.0) add("top_scorer")
            }
            val minutes = (timeTakenSeconds / 60).coerceAtLeast(1)
            userRepository.recordActivity(
                userId = currentUserId,
                minutesDelta = minutes,
                questionsDelta = total,
                testsDelta = 1,
                xpDelta = 30 + (correct * 5),
                unlockBadgeIds = badges
            )
            // Sync leaderboard if opted in
            val profile = (userProfileState.value as? UiState.Success)?.data
            if (profile != null && profile.leaderboardOptIn) {
                val allAttempts = testAttempts.value
                val newCount = allAttempts.size + 1
                val newAvg = ((allAttempts.sumOf { it.percentage }) + percentage) / newCount
                leaderboardRepository.syncLeaderboardEntry(
                    displayAlias = profile.displayName.split(" ").firstOrNull()?.take(20) ?: "Learner",
                    selectedClass = profile.selectedClass,
                    selectedBoard = profile.selectedBoard,
                    averageScore = newAvg,
                    testsCompleted = newCount,
                    totalXp = profile.totalXp + 30 + (correct * 5),
                    optIn = true
                )
            }
        }
        return result
    }

    fun toggleLeaderboardOptIn(optIn: Boolean) {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data ?: return@launch
            userRepository.setLeaderboardOptIn(currentUserId, optIn)
            val summary = performanceSummary.value
            leaderboardRepository.syncLeaderboardEntry(
                displayAlias = profile.displayName.split(" ").firstOrNull()?.take(20) ?: "Learner",
                selectedClass = profile.selectedClass,
                selectedBoard = profile.selectedBoard,
                averageScore = summary.averageScore,
                testsCompleted = summary.totalTests,
                totalXp = profile.totalXp,
                optIn = optIn
            )
            _snackbarMessage.value = if (optIn) "Joined privacy-friendly leaderboard" else "Removed from leaderboard"
        }
    }

    fun requestPremiumUpgrade(planType: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val studentName = profile?.displayName ?: "Student"
        viewModelScope.launch {
            subscriptionRepository.submitAccessRequest(studentName, planType)
                .onSuccess {
                    _snackbarMessage.value = "Premium access request submitted for review"
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to submit request"
                }
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
