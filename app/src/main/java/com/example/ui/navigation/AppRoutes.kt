package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data class Subjects(val initialSubjectId: String = "") : AppRoute

    @Serializable
    data class Notes(val subjectId: String = "", val chapterId: String = "") : AppRoute

    @Serializable
    data class NoteDetail(val noteId: String) : AppRoute

    @Serializable
    data class PdfViewer(val noteId: String) : AppRoute

    @Serializable
    data class Videos(val subjectId: String = "", val chapterId: String = "") : AppRoute

    @Serializable
    data class VideoPlayer(val videoId: String) : AppRoute

    @Serializable
    data class QuestionBank(val subjectId: String = "", val chapterId: String = "") : AppRoute

    @Serializable
    data object MockTests : AppRoute

    @Serializable
    data class ExamRunner(val testId: String) : AppRoute

    @Serializable
    data class ExamResult(val attemptId: String) : AppRoute

    @Serializable
    data object Performance : AppRoute

    @Serializable
    data object Profile : AppRoute

    @Serializable
    data object Subscription : AppRoute

    @Serializable
    data object Admin : AppRoute
}
