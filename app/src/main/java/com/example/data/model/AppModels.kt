package com.example.data.model

enum class BoardType(val label: String, val shortLabel: String) {
    CBSE("CBSE", "CBSE"),
    BIHAR_BOARD("Bihar Board", "Bihar Board");

    companion object {
        fun fromString(raw: String?): BoardType =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: CBSE
    }
}

enum class StudyLanguage(val label: String, val nativeLabel: String) {
    ENGLISH("English", "English"),
    HINDI("Hindi", "हिन्दी");

    companion object {
        fun fromString(raw: String?): StudyLanguage =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: ENGLISH
    }
}

enum class QuestionType(val wireValue: String, val displayLabel: String) {
    MCQ("MCQ", "MCQ"),
    SHORT("SHORT", "Short Answer"),
    LONG("LONG", "Long Answer");

    companion object {
        fun fromString(raw: String?): QuestionType =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: MCQ
    }
}

enum class DifficultyLevel(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard");

    companion object {
        fun fromString(raw: String?): DifficultyLevel =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class SubscriptionTier(val wireValue: String, val label: String) {
    FREE("free", "Free Plan"),
    PREMIUM("premium", "ARYA Premium");

    companion object {
        fun fromString(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class UserRole(val wireValue: String) {
    STUDENT("student"),
    ADMIN("admin");

    companion object {
        fun fromString(raw: String?): UserRole =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String,
    val requirementLabel: String
)

object AryaBadges {
    val allBadges = listOf(
        BadgeInfo("first_step", "First Step", "Started your learning journey on ARYA 2.O", "Sign in & set class"),
        BadgeInfo("note_scholar", "Note Scholar", "Saved or downloaded 3+ chapter notes", "3+ notes saved/offline"),
        BadgeInfo("video_learner", "Active Viewer", "Completed 2+ video lectures", "2+ lectures finished"),
        BadgeInfo("quiz_starter", "Test Taker", "Completed your first mock test", "1+ mock test"),
        BadgeInfo("top_scorer", "Merit Star", "Scored 80% or above in a mock test", "80%+ in any test"),
        BadgeInfo("streak_keeper", "Consistent Scholar", "Maintained a 3-day study streak", "3+ day streak")
    )
}
