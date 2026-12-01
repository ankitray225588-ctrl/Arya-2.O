package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.data.local.AryaDatabase
import com.example.data.local.OfflineNoteDao
import com.example.data.local.OfflineNoteEntity
import com.example.data.local.PdfHelper
import com.example.data.model.StudyNote
import kotlinx.coroutines.flow.Flow
import java.io.File

class OfflineNotesRepository(
    private val dao: OfflineNoteDao,
    appContext: Context
) {
    private val context = appContext.applicationContext

    constructor(context: Context) : this(
        dao = AryaDatabase.getInstance(context).offlineNoteDao(),
        appContext = context
    )

    fun observeOfflineNotes(): Flow<List<OfflineNoteEntity>> = dao.observeAll()

    suspend fun getOfflineNote(noteId: String): OfflineNoteEntity? = dao.getById(noteId)

    suspend fun saveNoteOffline(note: StudyNote): Result<OfflineNoteEntity> = try {
        val pdfFile = PdfHelper.downloadOrGenerateNotePdf(context, note)
        val entity = OfflineNoteEntity.fromStudyNote(note, pdfFile.absolutePath)
        dao.upsert(entity)
        Result.success(entity)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteOfflineNote(noteId: String): Result<Unit> = try {
        val existing = dao.getById(noteId)
        if (existing != null) {
            File(existing.pdfLocalPath).takeIf { it.exists() }?.delete()
        }
        dao.deleteById(noteId)
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun ensureAndRenderPdf(note: StudyNote): Result<List<Bitmap>> = try {
        val existing = dao.getById(note.id)
        val file = if (existing != null && File(existing.pdfLocalPath).exists()) {
            File(existing.pdfLocalPath)
        } else {
            PdfHelper.downloadOrGenerateNotePdf(context, note)
        }
        Result.success(PdfHelper.renderPdfPages(file))
    } catch (e: Exception) {
        Result.failure(e)
    }
}
