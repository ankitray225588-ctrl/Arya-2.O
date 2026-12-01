package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.StudyNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

object PdfHelper {
    private val okHttp = OkHttpClient()

    private fun notesDir(context: Context): File {
        val dir = File(context.filesDir, "offline_notes")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getPdfFile(context: Context, noteId: String): File =
        File(notesDir(context), "${noteId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}.pdf")

    suspend fun downloadOrGenerateNotePdf(context: Context, note: StudyNote): File =
        withContext(Dispatchers.IO) {
            val target = getPdfFile(context, note.id)
            val remoteUrl = note.pdfUrl?.trim()
            if (!remoteUrl.isNullOrBlank() && (remoteUrl.startsWith("https://") || remoteUrl.startsWith("http://"))) {
                try {
                    val req = Request.Builder().url(remoteUrl).build()
                    okHttp.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val bytes = resp.body?.bytes()
                            if (bytes != null && bytes.size > 100) {
                                target.writeBytes(bytes)
                                return@withContext target
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Fall back to generating rich native PDF from structured study note
                }
            }
            generateStructuredNotePdf(target, note)
            target
        }

    fun generateStructuredNotePdf(targetFile: File, note: StudyNote) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val document = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#1E40AF")
            style = Paint.Style.FILL
        }
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 11f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4338CA")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11.5f
        }

        // Draw top banner on page 1
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 74f, headerBgPaint)
        canvas.drawText("ARYA 2.O  •  Study Notes", margin, 32f, brandPaint)
        canvas.drawText(
            "Class ${note.classNumber}  |  ${note.board}  |  ${note.subjectName}  |  ${note.language}",
            margin,
            54f,
            metaPaint
        )

        var currentY = 96f

        fun ensureSpace(neededHeight: Float) {
            if (currentY + neededHeight > pageHeight - margin) {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                currentY = margin
            }
        }

        fun drawWrappedText(text: String, paint: TextPaint, extraBottom: Float = 10f) {
            if (text.isBlank()) return
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1f)
                .build()
            ensureSpace(layout.height + extraBottom)
            canvas.save()
            canvas.translate(margin, currentY)
            layout.draw(canvas)
            canvas.restore()
            currentY += layout.height + extraBottom
        }

        drawWrappedText(note.title, titlePaint, 6f)
        drawWrappedText("Chapter: ${note.chapterTitle}", metaPaint.apply { color = Color.parseColor("#475569") }, 14f)

        drawWrappedText("Chapter Summary", sectionPaint, 6f)
        drawWrappedText(note.summary, bodyPaint, 14f)

        if (note.keyPoints.isNotEmpty()) {
            drawWrappedText("Key Revision Points", sectionPaint, 6f)
            note.keyPoints.forEachIndexed { index, point ->
                drawWrappedText("${index + 1}. $point", bodyPaint, 6f)
            }
            currentY += 8f
        }

        if (note.importantQuestions.isNotEmpty()) {
            drawWrappedText("Important Questions", sectionPaint, 6f)
            note.importantQuestions.forEachIndexed { index, q ->
                drawWrappedText("Q${index + 1}. $q", bodyPaint, 6f)
            }
            currentY += 8f
        }

        if (note.shortAnswers.isNotEmpty()) {
            drawWrappedText("Short Answer Notes", sectionPaint, 6f)
            note.shortAnswers.forEachIndexed { index, item ->
                drawWrappedText("${index + 1}. $item", bodyPaint, 8f)
            }
            currentY += 8f
        }

        if (note.longAnswers.isNotEmpty()) {
            drawWrappedText("Long Answer Notes", sectionPaint, 6f)
            note.longAnswers.forEachIndexed { index, item ->
                drawWrappedText("${index + 1}. $item", bodyPaint, 10f)
            }
        }

        document.finishPage(page)
        FileOutputStream(targetFile).use { out ->
            document.writeTo(out)
        }
        document.close()
    }

    suspend fun renderPdfPages(file: File): List<Bitmap> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(
                            page.width * scale,
                            page.height * scale,
                            Bitmap.Config.ARGB_8888
                        )
                        val c = Canvas(bmp)
                        c.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        bitmaps
    }
}
