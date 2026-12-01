package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.StudyNote
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "offline_notes")
data class OfflineNoteEntity(
    @PrimaryKey val noteId: String,
    val subjectId: String,
    val chapterId: String,
    val subjectName: String,
    val chapterTitle: String,
    val classNumber: Int,
    val board: String,
    val language: String,
    val title: String,
    val summary: String,
    val keyPointsJson: String,
    val shortAnswersJson: String,
    val longAnswersJson: String,
    val importantQuestionsJson: String,
    val pdfLocalPath: String,
    val downloadedAtMillis: Long
) {
    fun toStudyNote(): StudyNote = StudyNote(
        id = noteId,
        subjectId = subjectId,
        chapterId = chapterId,
        subjectName = subjectName,
        chapterTitle = chapterTitle,
        classNumber = classNumber,
        board = board,
        language = language,
        title = title,
        summary = summary,
        keyPoints = decodeList(keyPointsJson),
        shortAnswers = decodeList(shortAnswersJson),
        longAnswers = decodeList(longAnswersJson),
        importantQuestions = decodeList(importantQuestionsJson),
        pdfUrl = null,
        premium = false,
        published = true
    )

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fromStudyNote(note: StudyNote, pdfLocalPath: String): OfflineNoteEntity = OfflineNoteEntity(
            noteId = note.id,
            subjectId = note.subjectId,
            chapterId = note.chapterId,
            subjectName = note.subjectName,
            chapterTitle = note.chapterTitle,
            classNumber = note.classNumber,
            board = note.board,
            language = note.language,
            title = note.title,
            summary = note.summary,
            keyPointsJson = json.encodeToString(note.keyPoints),
            shortAnswersJson = json.encodeToString(note.shortAnswers),
            longAnswersJson = json.encodeToString(note.longAnswers),
            importantQuestionsJson = json.encodeToString(note.importantQuestions),
            pdfLocalPath = pdfLocalPath,
            downloadedAtMillis = System.currentTimeMillis()
        )

        private fun decodeList(raw: String): List<String> = try {
            json.decodeFromString<List<String>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }
}
