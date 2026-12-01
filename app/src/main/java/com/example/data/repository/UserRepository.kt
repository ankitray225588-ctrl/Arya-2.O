package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BoardType
import com.example.data.model.Bookmark
import com.example.data.model.DailyActivity
import com.example.data.model.MockTest
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.TestAttempt
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.SubscriptionTier
import com.example.data.model.VideoLesson
import com.example.data.model.VideoProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "ankitray225588@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }

            val isBootstrapAdmin = user.isEmailVerified &&
                user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

            val initialProfile = UserProfile(
                id = user.uid,
                userId = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "ARYA Student",
                email = user.email?.takeIf { it.isNotBlank() } ?: "student@arya2o.app",
                photoUrl = user.photoUrl?.toString(),
                selectedClass = 10,
                selectedBoard = BoardType.CBSE.label,
                preferredLanguage = StudyLanguage.ENGLISH.label,
                role = if (isBootstrapAdmin) UserRole.ADMIN.wireValue else UserRole.STUDENT.wireValue,
                subscriptionTier = if (isBootstrapAdmin) SubscriptionTier.PREMIUM.wireValue else SubscriptionTier.FREE.wireValue,
                dailyGoalMinutes = 30,
                todayStudiedMinutes = 0,
                streakDays = 1,
                totalXp = 25,
                leaderboardOptIn = false,
                earnedBadges = listOf("first_step")
            )
            docRef.set(initialProfile.toCreateMap()).await()
            Result.success(initialProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun checkIsAdminDoc(userId: String): Boolean {
        if (userId.isBlank()) return false
        return try {
            db.collection("admins").document(userId).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun updateStudentPreferences(
        userId: String,
        displayName: String,
        selectedClass: Int,
        selectedBoard: String,
        preferredLanguage: String,
        dailyGoalMinutes: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Student" }.take(80),
                    "selectedClass" to selectedClass.coerceIn(1, 12),
                    "selectedBoard" to BoardType.fromString(selectedBoard).label,
                    "preferredLanguage" to StudyLanguage.fromString(preferredLanguage).label,
                    "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5, 720),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setLeaderboardOptIn(userId: String, optIn: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "leaderboardOptIn" to optIn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBookmarks(userId: String): Flow<List<Bookmark>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Bookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun setBookmark(userId: String, note: StudyNote, bookmarked: Boolean): Result<Unit> {
        val safeNoteId = note.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/$userId/bookmarks/$safeNoteId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("users").document(uid).collection("bookmarks").document(safeNoteId)
            if (bookmarked) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "noteId" to safeNoteId,
                        "title" to note.title.take(200),
                        "subjectName" to note.subjectName.ifBlank { "Subject" }.take(80),
                        "classNumber" to note.classNumber.coerceIn(1, 12),
                        "board" to note.board,
                        "language" to StudyLanguage.fromString(note.language).label,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (bookmarked) OperationType.CREATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeVideoProgress(userId: String): Flow<List<VideoProgress>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/video_progress"
        emitAll(
            db.collection("users").document(userId).collection("video_progress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        VideoProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveVideoProgress(
        userId: String,
        video: VideoLesson,
        positionMs: Long,
        durationMs: Long,
        completed: Boolean
    ): Result<Unit> {
        val safeVideoId = video.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/$userId/video_progress/$safeVideoId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("users").document(uid)
                .collection("video_progress").document(safeVideoId)
            val existing = ref.get().await()
            val safePos = positionMs.coerceIn(0L, 36_000_000L)
            val safeDur = durationMs.coerceIn(0L, 36_000_000L)

            if (existing.exists()) {
                val alreadyDone = existing.getBoolean("completed") ?: false
                ref.update(
                    mapOf(
                        "title" to video.title.take(200),
                        "subjectId" to video.subjectId,
                        "chapterId" to video.chapterId,
                        "lastPositionMs" to safePos,
                        "durationMs" to safeDur,
                        "completed" to (alreadyDone || completed),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "videoId" to safeVideoId,
                        "title" to video.title.take(200),
                        "subjectId" to video.subjectId,
                        "chapterId" to video.chapterId,
                        "lastPositionMs" to safePos,
                        "durationMs" to safeDur,
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeTestAttempts(userId: String): Flow<List<TestAttempt>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/test_attempts"
        emitAll(
            db.collection("users").document(userId).collection("test_attempts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        TestAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitTestAttempt(
        userId: String,
        test: MockTest,
        selectedAnswers: List<Int>,
        correctCount: Int,
        wrongCount: Int,
        unansweredCount: Int,
        percentage: Double,
        timeTakenSeconds: Int
    ): Result<String> {
        var path = "users/$userId/test_attempts"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val total = (correctCount + wrongCount + unansweredCount).coerceAtLeast(1)
            val ref = db.collection("users").document(uid).collection("test_attempts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "testId" to test.id,
                    "testTitle" to test.title.take(200),
                    "subjectId" to test.subjectId,
                    "subjectName" to test.subjectName.ifBlank { "Subject" }.take(80),
                    "classNumber" to test.classNumber.coerceIn(1, 12),
                    "board" to test.board,
                    "totalQuestions" to total,
                    "correctCount" to correctCount.coerceIn(0, total),
                    "wrongCount" to wrongCount.coerceIn(0, total),
                    "unansweredCount" to unansweredCount.coerceIn(0, total),
                    "percentage" to percentage.coerceIn(0.0, 100.0),
                    "timeTakenSeconds" to timeTakenSeconds.coerceIn(0, 18000),
                    "selectedAnswers" to selectedAnswers.take(100),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeDailyActivities(userId: String): Flow<List<DailyActivity>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/daily_activity"
        emitAll(
            db.collection("users").document(userId).collection("daily_activity")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DailyActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordActivity(
        userId: String,
        minutesDelta: Int = 0,
        notesDelta: Int = 0,
        videosDelta: Int = 0,
        questionsDelta: Int = 0,
        testsDelta: Int = 0,
        xpDelta: Int = 0,
        unlockBadgeIds: List<String> = emptyList()
    ): Result<Unit> {
        val dateKey = todayDateKey()
        val activityPath = "users/$userId/daily_activity/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val actRef = db.collection("users").document(uid)
                .collection("daily_activity").document(dateKey)
            val actSnap = actRef.get().await()
            if (actSnap.exists()) {
                val curMin = (actSnap.getLong("minutesStudied") ?: 0L).toInt()
                val curNotes = (actSnap.getLong("notesRead") ?: 0L).toInt()
                val curVideos = (actSnap.getLong("videosWatched") ?: 0L).toInt()
                val curQuestions = (actSnap.getLong("questionsSolved") ?: 0L).toInt()
                val curTests = (actSnap.getLong("testsCompleted") ?: 0L).toInt()
                actRef.update(
                    mapOf(
                        "minutesStudied" to (curMin + minutesDelta).coerceIn(0, 1440),
                        "notesRead" to (curNotes + notesDelta).coerceIn(0, 500),
                        "videosWatched" to (curVideos + videosDelta).coerceIn(0, 500),
                        "questionsSolved" to (curQuestions + questionsDelta).coerceIn(0, 5000),
                        "testsCompleted" to (curTests + testsDelta).coerceIn(0, 200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                actRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "minutesStudied" to minutesDelta.coerceIn(0, 1440),
                        "notesRead" to notesDelta.coerceIn(0, 500),
                        "videosWatched" to videosDelta.coerceIn(0, 500),
                        "questionsSolved" to questionsDelta.coerceIn(0, 5000),
                        "testsCompleted" to testsDelta.coerceIn(0, 200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update user summary counters + badges
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val currentXp = (userSnap.getLong("totalXp") ?: 0L).toInt()
                val currentTodayMin = (userSnap.getLong("todayStudiedMinutes") ?: 0L).toInt()
                val existingBadges = (userSnap.get("earnedBadges") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val mergedBadges = (existingBadges + unlockBadgeIds).distinct().take(25)
                userRef.update(
                    mapOf(
                        "todayStudiedMinutes" to (currentTodayMin + minutesDelta).coerceIn(0, 1440),
                        "totalXp" to (currentXp + xpDelta).coerceIn(0, 10_000_000),
                        "earnedBadges" to mergedBadges,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, activityPath)
            Result.failure(e)
        }
    }
}
