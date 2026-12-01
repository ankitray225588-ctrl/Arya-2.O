package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.Chapter
import com.example.data.model.DifficultyLevel
import com.example.data.model.MockTest
import com.example.data.model.MockTestQuestion
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionType
import com.example.data.model.StudyLanguage
import com.example.data.model.StudyNote
import com.example.data.model.Subject
import com.example.data.model.VideoLesson
import java.util.UUID

private val adminBoards = listOf("CBSE", "Bihar Board", "Both")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSubjectDialog(
    initial: Subject?,
    onDismiss: () -> Unit,
    onSave: (Subject) -> Unit
) {
    var classNumber by remember { mutableIntStateOf(initial?.classNumber ?: 10) }
    var board by remember { mutableStateOf(initial?.board ?: "Both") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var nameHindi by remember { mutableStateOf(initial?.nameHindi ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "book") }
    var popular by remember { mutableStateOf(initial?.popular ?: true) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Subject" else "Edit Subject") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Class (1–12)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..12).forEach { cls ->
                        FilterChip(selected = classNumber == cls, onClick = { classNumber = cls }, label = { Text("$cls") })
                    }
                }
                Text("Board", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    adminBoards.forEach { b ->
                        FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameHindi, onValueChange = { nameHindi = it }, label = { Text("Hindi Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Text("Icon Key", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("math", "science", "physics", "chemistry", "biology", "social", "english", "hindi").forEach { key ->
                        FilterChip(selected = iconKey == key, onClick = { iconKey = key }, label = { Text(key) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Popular Course")
                    Switch(checked = popular, onCheckedChange = { popular = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Published")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            Subject(
                                id = initial?.id?.ifBlank { UUID.randomUUID().toString() } ?: UUID.randomUUID().toString(),
                                classNumber = classNumber,
                                board = board,
                                name = name.trim(),
                                nameHindi = nameHindi.trim().ifBlank { name.trim() },
                                description = description.trim(),
                                iconKey = iconKey,
                                popular = popular,
                                published = published
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save Subject") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminChapterDialog(
    initial: Chapter?,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (Chapter) -> Unit
) {
    var selectedSubject by remember {
        mutableStateOf(subjects.firstOrNull { it.id == initial?.subjectId } ?: subjects.firstOrNull())
    }
    var chapterNum by remember { mutableStateOf((initial?.chapterNumber ?: 1).toString()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var titleHindi by remember { mutableStateOf(initial?.titleHindi ?: "") }
    var summary by remember { mutableStateOf(initial?.summary ?: "") }
    var topicsText by remember { mutableStateOf(initial?.topics?.joinToString(", ") ?: "") }
    var premium by remember { mutableStateOf(initial?.premium ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Chapter" else "Edit Chapter") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Subject", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.take(12).forEach { s ->
                        FilterChip(
                            selected = selectedSubject?.id == s.id,
                            onClick = { selectedSubject = s },
                            label = { Text("C${s.classNumber} ${s.name}") }
                        )
                    }
                }
                OutlinedTextField(value = chapterNum, onValueChange = { chapterNum = it }, label = { Text("Chapter Number") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Chapter Title *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleHindi, onValueChange = { titleHindi = it }, label = { Text("Hindi Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = topicsText, onValueChange = { topicsText = it }, label = { Text("Topics (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Premium Chapter")
                    Switch(checked = premium, onCheckedChange = { premium = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Published")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val subj = selectedSubject
                    if (subj != null && title.isNotBlank()) {
                        onSave(
                            Chapter(
                                id = initial?.id?.ifBlank { UUID.randomUUID().toString() } ?: UUID.randomUUID().toString(),
                                subjectId = subj.id,
                                classNumber = subj.classNumber,
                                board = subj.board,
                                chapterNumber = chapterNum.toIntOrNull()?.coerceIn(1, 100) ?: 1,
                                title = title.trim(),
                                titleHindi = titleHindi.trim().ifBlank { title.trim() },
                                summary = summary.trim(),
                                topics = topicsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                premium = premium,
                                published = published
                            )
                        )
                    }
                },
                enabled = selectedSubject != null && title.isNotBlank()
            ) { Text("Save Chapter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStudyNoteDialog(
    initial: StudyNote?,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    onDismiss: () -> Unit,
    onSave: (StudyNote) -> Unit
) {
    val context = LocalContext.current
    var selectedSubject by remember {
        mutableStateOf(subjects.firstOrNull { it.id == initial?.subjectId } ?: subjects.firstOrNull())
    }
    var selectedChapter by remember {
        mutableStateOf(chapters.firstOrNull { it.id == initial?.chapterId })
    }
    var language by remember { mutableStateOf(initial?.language ?: StudyLanguage.ENGLISH.label) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var summary by remember { mutableStateOf(initial?.summary ?: "") }
    var keyPoints by remember { mutableStateOf(initial?.keyPoints?.joinToString("\n") ?: "") }
    var shortAnswers by remember { mutableStateOf(initial?.shortAnswers?.joinToString("\n") ?: "") }
    var longAnswers by remember { mutableStateOf(initial?.longAnswers?.joinToString("\n") ?: "") }
    var importantQs by remember { mutableStateOf(initial?.importantQuestions?.joinToString("\n") ?: "") }
    var pdfUrl by remember { mutableStateOf(initial?.pdfUrl ?: "") }
    var pickedPdfName by remember { mutableStateOf<String?>(null) }
    var premium by remember { mutableStateOf(initial?.premium ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
            } ?: uri.lastPathSegment
            pickedPdfName = name ?: "Selected PDF"
            if (title.isBlank() && !name.isNullOrBlank()) {
                title = name.removeSuffix(".pdf")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Study Note" else "Edit Study Note") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Subject", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.take(12).forEach { s ->
                        FilterChip(
                            selected = selectedSubject?.id == s.id,
                            onClick = {
                                selectedSubject = s
                                selectedChapter = chapters.firstOrNull { it.subjectId == s.id }
                            },
                            label = { Text("C${s.classNumber} ${s.name}") }
                        )
                    }
                }
                val subjectChapters = chapters.filter { it.subjectId == selectedSubject?.id }
                if (subjectChapters.isNotEmpty()) {
                    Text("Chapter", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subjectChapters.forEach { c ->
                            FilterChip(
                                selected = selectedChapter?.id == c.id,
                                onClick = { selectedChapter = c },
                                label = { Text("Ch ${c.chapterNumber}: ${c.title.take(18)}") }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyLanguage.entries.forEach { lang ->
                        FilterChip(selected = language == lang.label, onClick = { language = lang.label }, label = { Text(lang.nativeLabel) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note Title *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = keyPoints, onValueChange = { keyPoints = it }, label = { Text("Key Points (one per line)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shortAnswers, onValueChange = { shortAnswers = it }, label = { Text("Short Answers (one per line)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = longAnswers, onValueChange = { longAnswers = it }, label = { Text("Long Answers (one per line)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = importantQs, onValueChange = { importantQs = it }, label = { Text("Important Questions (one per line)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pdfUrl, onValueChange = { pdfUrl = it }, label = { Text("External HTTPS PDF URL (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(pickedPdfName ?: "Pick Local PDF File (System Picker)")
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Premium Note")
                    Switch(checked = premium, onCheckedChange = { premium = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Published")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val subj = selectedSubject ?: return@Button
                    val chap = selectedChapter ?: chapters.firstOrNull { it.subjectId == subj.id }
                    onSave(
                        StudyNote(
                            id = initial?.id?.ifBlank { UUID.randomUUID().toString() } ?: UUID.randomUUID().toString(),
                            subjectId = subj.id,
                            chapterId = chap?.id?.ifBlank { "general_${subj.id}" } ?: "general_${subj.id}",
                            subjectName = subj.name,
                            chapterTitle = chap?.title?.ifBlank { subj.name } ?: subj.name,
                            classNumber = subj.classNumber,
                            board = subj.board,
                            language = language,
                            title = title.trim(),
                            summary = summary.trim().ifBlank { "Chapter notes for ${subj.name}" },
                            keyPoints = keyPoints.lines().map { it.trim() }.filter { it.isNotBlank() },
                            shortAnswers = shortAnswers.lines().map { it.trim() }.filter { it.isNotBlank() },
                            longAnswers = longAnswers.lines().map { it.trim() }.filter { it.isNotBlank() },
                            importantQuestions = importantQs.lines().map { it.trim() }.filter { it.isNotBlank() },
                            pdfUrl = pdfUrl.trim().takeIf { it.isNotBlank() },
                            premium = premium,
                            published = published
                        )
                    )
                },
                enabled = selectedSubject != null && title.isNotBlank()
            ) { Text("Save Note") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminVideoDialog(
    initial: VideoLesson?,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    onDismiss: () -> Unit,
    onSave: (VideoLesson) -> Unit
) {
    var selectedSubject by remember { mutableStateOf(subjects.firstOrNull { it.id == initial?.subjectId } ?: subjects.firstOrNull()) }
    var selectedChapter by remember { mutableStateOf(chapters.firstOrNull { it.id == initial?.chapterId }) }
    var language by remember { mutableStateOf(initial?.language ?: StudyLanguage.ENGLISH.label) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var instructor by remember { mutableStateOf(initial?.instructorName ?: "ARYA Faculty") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var videoUrl by remember { mutableStateOf(initial?.videoUrl ?: "") }
    var durationSec by remember { mutableStateOf((initial?.durationSeconds ?: 300).toString()) }
    var premium by remember { mutableStateOf(initial?.premium ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Video Lecture" else "Edit Video Lecture") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.take(12).forEach { s ->
                        FilterChip(
                            selected = selectedSubject?.id == s.id,
                            onClick = {
                                selectedSubject = s
                                selectedChapter = chapters.firstOrNull { it.subjectId == s.id }
                            },
                            label = { Text("C${s.classNumber} ${s.name}") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyLanguage.entries.forEach { lang ->
                        FilterChip(selected = language == lang.label, onClick = { language = lang.label }, label = { Text(lang.nativeLabel) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Video Title *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Instructor Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("MP4 / HLS Video URL *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = durationSec, onValueChange = { durationSec = it }, label = { Text("Duration (seconds)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Premium Video")
                    Switch(checked = premium, onCheckedChange = { premium = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Published")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val subj = selectedSubject ?: return@Button
                    val chap = selectedChapter ?: chapters.firstOrNull { it.subjectId == subj.id }
                    onSave(
                        VideoLesson(
                            id = initial?.id?.ifBlank { UUID.randomUUID().toString() } ?: UUID.randomUUID().toString(),
                            subjectId = subj.id,
                            chapterId = chap?.id?.ifBlank { "general_${subj.id}" } ?: "general_${subj.id}",
                            subjectName = subj.name,
                            chapterTitle = chap?.title?.ifBlank { subj.name } ?: subj.name,
                            classNumber = subj.classNumber,
                            board = subj.board,
                            language = language,
                            title = title.trim(),
                            instructorName = instructor.trim(),
                            description = description.trim(),
                            videoUrl = videoUrl.trim(),
                            durationSeconds = durationSec.toIntOrNull()?.coerceIn(1, 36000) ?: 300,
                            premium = premium,
                            published = published
                        )
                    )
                },
                enabled = selectedSubject != null && title.isNotBlank() && videoUrl.isNotBlank()
            ) { Text("Save Video") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminQuestionDialog(
    initial: QuestionItem?,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    onDismiss: () -> Unit,
    onSave: (QuestionItem) -> Unit
) {
    var selectedSubject by remember { mutableStateOf(subjects.firstOrNull { it.id == initial?.subjectId } ?: subjects.firstOrNull()) }
    var selectedChapter by remember { mutableStateOf(chapters.firstOrNull { it.id == initial?.chapterId }) }
    var language by remember { mutableStateOf(initial?.language ?: StudyLanguage.ENGLISH.label) }
    var qType by remember { mutableStateOf(initial?.questionType ?: QuestionType.MCQ.wireValue) }
    var questionText by remember { mutableStateOf(initial?.questionText ?: "") }
    var optA by remember { mutableStateOf(initial?.options?.getOrNull(0) ?: "") }
    var optB by remember { mutableStateOf(initial?.options?.getOrNull(1) ?: "") }
    var optC by remember { mutableStateOf(initial?.options?.getOrNull(2) ?: "") }
    var optD by remember { mutableStateOf(initial?.options?.getOrNull(3) ?: "") }
    var correctIdx by remember { mutableIntStateOf(initial?.correctOptionIndex ?: 0) }
    var modelAnswer by remember { mutableStateOf(initial?.modelAnswer ?: "") }
    var explanation by remember { mutableStateOf(initial?.explanation ?: "") }
    var difficulty by remember { mutableStateOf(initial?.difficulty ?: DifficultyLevel.MEDIUM.label) }
    var premium by remember { mutableStateOf(initial?.premium ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Question" else "Edit Question") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.take(12).forEach { s ->
                        FilterChip(
                            selected = selectedSubject?.id == s.id,
                            onClick = {
                                selectedSubject = s
                                selectedChapter = chapters.firstOrNull { it.subjectId == s.id }
                            },
                            label = { Text("C${s.classNumber} ${s.name}") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuestionType.entries.forEach { t ->
                        FilterChip(selected = qType == t.wireValue, onClick = { qType = t.wireValue }, label = { Text(t.displayLabel) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyLanguage.entries.forEach { lang ->
                        FilterChip(selected = language == lang.label, onClick = { language = lang.label }, label = { Text(lang.nativeLabel) })
                    }
                }
                OutlinedTextField(value = questionText, onValueChange = { questionText = it }, label = { Text("Question *") }, modifier = Modifier.fillMaxWidth())
                if (qType == QuestionType.MCQ.wireValue) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, modifier = Modifier.fillMaxWidth())
                    Text("Correct Option", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { idx, l ->
                            FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text(l) })
                        }
                    }
                } else {
                    OutlinedTextField(value = modelAnswer, onValueChange = { modelAnswer = it }, label = { Text("Model Answer *") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Explanation") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DifficultyLevel.entries.forEach { d ->
                        FilterChip(selected = difficulty == d.label, onClick = { difficulty = d.label }, label = { Text(d.label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Premium Question")
                    Switch(checked = premium, onCheckedChange = { premium = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val subj = selectedSubject ?: return@Button
                    val chap = selectedChapter ?: chapters.firstOrNull { it.subjectId == subj.id }
                    val opts = if (qType == QuestionType.MCQ.wireValue) listOf(optA, optB, optC, optD).filter { it.isNotBlank() } else emptyList()
                    onSave(
                        QuestionItem(
                            id = initial?.id?.ifBlank { UUID.randomUUID().toString() } ?: UUID.randomUUID().toString(),
                            subjectId = subj.id,
                            chapterId = chap?.id?.ifBlank { "general_${subj.id}" } ?: "general_${subj.id}",
                            subjectName = subj.name,
                            classNumber = subj.classNumber,
                            board = subj.board,
                            language = language,
                            questionType = qType,
                            questionText = questionText.trim(),
                            options = opts,
                            correctOptionIndex = correctIdx.coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                            modelAnswer = modelAnswer.trim(),
                            explanation = explanation.trim(),
                            difficulty = difficulty,
                            premium = premium,
                            published = true
                        )
                    )
                },
                enabled = selectedSubject != null && questionText.trim().length >= 3
            ) { Text("Save Question") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminMockTestDialog(
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (MockTest, List<MockTestQuestion>) -> Unit
) {
    var selectedSubject by remember { mutableStateOf(subjects.firstOrNull()) }
    var language by remember { mutableStateOf(StudyLanguage.ENGLISH.label) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableStateOf("15") }
    var premium by remember { mutableStateOf(false) }

    val draftQuestions = remember { mutableStateListOf<MockTestQuestion>() }
    var qText by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var explanation by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Mock Test") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.take(12).forEach { s ->
                        FilterChip(
                            selected = selectedSubject?.id == s.id,
                            onClick = { selectedSubject = s },
                            label = { Text("C${s.classNumber} ${s.name}") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyLanguage.entries.forEach { lang ->
                        FilterChip(selected = language == lang.label, onClick = { language = lang.label }, label = { Text(lang.nativeLabel) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Test Title *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = durationMinutes, onValueChange = { durationMinutes = it }, label = { Text("Duration (minutes)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Premium Mock Test")
                    Switch(checked = premium, onCheckedChange = { premium = it })
                }

                Text("Questions Added (${draftQuestions.size})", style = MaterialTheme.typography.titleSmall)
                draftQuestions.forEachIndexed { idx, q ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${idx + 1}. ${q.questionText.take(40)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { draftQuestions.removeAt(idx) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove question")
                            }
                        }
                    }
                }

                OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("New MCQ Question") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("A", "B", "C", "D").forEachIndexed { idx, l ->
                        FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text("Ans $l") })
                    }
                }
                OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Explanation") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        val opts = listOf(optA, optB, optC, optD).filter { it.isNotBlank() }
                        if (qText.trim().length >= 3 && opts.size >= 2) {
                            draftQuestions.add(
                                MockTestQuestion(
                                    id = "q_${draftQuestions.size + 1}",
                                    orderIndex = draftQuestions.size,
                                    questionText = qText.trim(),
                                    options = opts,
                                    correctOptionIndex = correctIdx.coerceIn(0, opts.size - 1),
                                    explanation = explanation.trim()
                                )
                            )
                            qText = ""; optA = ""; optB = ""; optC = ""; optD = ""; explanation = ""; correctIdx = 0
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Question to Test")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val subj = selectedSubject ?: return@Button
                    val test = MockTest(
                        id = UUID.randomUUID().toString(),
                        subjectId = subj.id,
                        subjectName = subj.name,
                        classNumber = subj.classNumber,
                        board = subj.board,
                        language = language,
                        title = title.trim(),
                        description = description.trim(),
                        durationMinutes = durationMinutes.toIntOrNull()?.coerceIn(1, 180) ?: 15,
                        questionCount = draftQuestions.size,
                        premium = premium,
                        published = true
                    )
                    onSave(test, draftQuestions.toList())
                },
                enabled = selectedSubject != null && title.isNotBlank() && draftQuestions.isNotEmpty()
            ) { Text("Publish Test") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
