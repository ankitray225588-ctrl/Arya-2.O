package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val selectedClass: Int = 10,
    val selectedBoard: String = BoardType.CBSE.label,
    val preferredLanguage: String = StudyLanguage.ENGLISH.label,
    val role: String = UserRole.STUDENT.wireValue,
    val subscriptionTier: String = SubscriptionTier.FREE.wireValue,
    val dailyGoalMinutes: Int = 30,
    val todayStudiedMinutes: Int = 0,
    val streakDays: Int = 1,
    val totalXp: Int = 20,
    val leaderboardOptIn: Boolean = false,
    val earnedBadges: List<String> = listOf("first_step"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPremiumUser: Boolean get() = subscriptionTier == SubscriptionTier.PREMIUM.wireValue || isAdminUser
    val isAdminUser: Boolean get() = role == UserRole.ADMIN.wireValue

    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("displayName", displayName.take(80).ifBlank { "Student" })
        put("email", email.take(160).ifBlank { "student@arya2o.app" })
        put("photoUrl", photoUrl?.take(500))
        put("selectedClass", selectedClass.coerceIn(1, 12))
        put("selectedBoard", BoardType.fromString(selectedBoard).label)
        put("preferredLanguage", StudyLanguage.fromString(preferredLanguage).label)
        put("role", role)
        put("subscriptionTier", subscriptionTier)
        put("dailyGoalMinutes", dailyGoalMinutes.coerceIn(5, 720))
        put("todayStudiedMinutes", todayStudiedMinutes.coerceIn(0, 1440))
        put("streakDays", streakDays.coerceAtLeast(0))
        put("totalXp", totalXp.coerceAtLeast(0))
        put("leaderboardOptIn", leaderboardOptIn)
        put("earnedBadges", earnedBadges.take(25))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val classNumber: Int = 10,
    val board: String = "Both",
    val name: String = "",
    val nameHindi: String = "",
    val description: String = "",
    val iconKey: String = "book",
    val popular: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "classNumber" to classNumber.coerceIn(1, 12),
        "board" to board,
        "name" to name.take(80),
        "nameHindi" to nameHindi.ifBlank { name }.take(100),
        "description" to description.take(400),
        "iconKey" to iconKey.ifBlank { "book" }.take(40),
        "popular" to popular,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val classNumber: Int = 10,
    val board: String = "Both",
    val chapterNumber: Int = 1,
    val title: String = "",
    val titleHindi: String = "",
    val summary: String = "",
    val topics: List<String> = emptyList(),
    val premium: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "subjectId" to subjectId,
        "classNumber" to classNumber.coerceIn(1, 12),
        "board" to board,
        "chapterNumber" to chapterNumber.coerceIn(1, 100),
        "title" to title.take(160),
        "titleHindi" to titleHindi.ifBlank { title }.take(200),
        "summary" to summary.take(1000),
        "topics" to topics.take(25),
        "premium" to premium,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val classNumber: Int = 10,
    val board: String = "Both",
    val language: String = StudyLanguage.ENGLISH.label,
    val title: String = "",
    val summary: String = "",
    val keyPoints: List<String> = emptyList(),
    val shortAnswers: List<String> = emptyList(),
    val longAnswers: List<String> = emptyList(),
    val importantQuestions: List<String> = emptyList(),
    val pdfUrl: String? = null,
    val premium: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("subjectId", subjectId)
        put("chapterId", chapterId)
        put("subjectName", subjectName.take(80))
        put("chapterTitle", chapterTitle.take(160))
        put("classNumber", classNumber.coerceIn(1, 12))
        put("board", board)
        put("language", StudyLanguage.fromString(language).label)
        put("title", title.take(200))
        put("summary", summary.take(4000))
        put("keyPoints", keyPoints.take(30))
        put("shortAnswers", shortAnswers.take(20))
        put("longAnswers", longAnswers.take(15))
        put("importantQuestions", importantQuestions.take(25))
        put("pdfUrl", pdfUrl?.takeIf { it.isNotBlank() }?.take(500))
        put("premium", premium)
        put("published", published)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class VideoLesson(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val classNumber: Int = 10,
    val board: String = "Both",
    val language: String = StudyLanguage.ENGLISH.label,
    val title: String = "",
    val instructorName: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val durationSeconds: Int = 300,
    val premium: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "subjectId" to subjectId,
        "chapterId" to chapterId,
        "subjectName" to subjectName.take(80),
        "chapterTitle" to chapterTitle.take(160),
        "classNumber" to classNumber.coerceIn(1, 12),
        "board" to board,
        "language" to StudyLanguage.fromString(language).label,
        "title" to title.take(200),
        "instructorName" to instructorName.ifBlank { "ARYA Faculty" }.take(80),
        "description" to description.take(1500),
        "videoUrl" to videoUrl.take(600),
        "durationSeconds" to durationSeconds.coerceIn(1, 36000),
        "premium" to premium,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class QuestionItem(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val subjectName: String = "",
    val classNumber: Int = 10,
    val board: String = "Both",
    val language: String = StudyLanguage.ENGLISH.label,
    val questionType: String = QuestionType.MCQ.wireValue,
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val modelAnswer: String = "",
    val explanation: String = "",
    val difficulty: String = DifficultyLevel.MEDIUM.label,
    val premium: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "subjectId" to subjectId,
        "chapterId" to chapterId,
        "subjectName" to subjectName.take(80),
        "classNumber" to classNumber.coerceIn(1, 12),
        "board" to board,
        "language" to StudyLanguage.fromString(language).label,
        "questionType" to QuestionType.fromString(questionType).wireValue,
        "questionText" to questionText.take(1500),
        "options" to options.take(6),
        "correctOptionIndex" to correctOptionIndex.coerceIn(0, 5),
        "modelAnswer" to modelAnswer.take(3000),
        "explanation" to explanation.take(2000),
        "difficulty" to DifficultyLevel.fromString(difficulty).label,
        "premium" to premium,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MockTest(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val classNumber: Int = 10,
    val board: String = "Both",
    val language: String = StudyLanguage.ENGLISH.label,
    val title: String = "",
    val description: String = "",
    val durationMinutes: Int = 15,
    val questionCount: Int = 5,
    val premium: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "subjectId" to subjectId,
        "subjectName" to subjectName.take(80),
        "classNumber" to classNumber.coerceIn(1, 12),
        "board" to board,
        "language" to StudyLanguage.fromString(language).label,
        "title" to title.take(200),
        "description" to description.take(1000),
        "durationMinutes" to durationMinutes.coerceIn(1, 300),
        "questionCount" to questionCount.coerceIn(1, 100),
        "premium" to premium,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MockTestQuestion(
    @DocumentId val id: String = "",
    val orderIndex: Int = 0,
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val explanation: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "orderIndex" to orderIndex.coerceIn(0, 200),
        "questionText" to questionText.take(1500),
        "options" to options.take(6),
        "correctOptionIndex" to correctOptionIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
        "explanation" to explanation.take(2000)
    )
}

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val noteId: String = "",
    val title: String = "",
    val subjectName: String = "",
    val classNumber: Int = 10,
    val board: String = "CBSE",
    val language: String = "English",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val title: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val lastPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val testId: String = "",
    val testTitle: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val classNumber: Int = 10,
    val board: String = "CBSE",
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val unansweredCount: Int = 0,
    val percentage: Double = 0.0,
    val timeTakenSeconds: Int = 0,
    val selectedAnswers: List<Int> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val minutesStudied: Int = 0,
    val notesRead: Int = 0,
    val videosWatched: Int = 0,
    val questionsSolved: Int = 0,
    val testsCompleted: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayAlias: String = "",
    val selectedClass: Int = 10,
    val selectedBoard: String = "CBSE",
    val averageScore: Double = 0.0,
    val testsCompleted: Int = 0,
    val totalXp: Int = 0,
    val optIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val planType: String = "monthly",
    val status: String = "pending",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
