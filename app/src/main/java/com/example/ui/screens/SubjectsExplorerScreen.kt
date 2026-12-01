package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Chapter
import com.example.data.model.Subject
import com.example.data.model.UiState
import com.example.ui.components.BoardAndLanguageRow
import com.example.ui.components.ClassSelectorStrip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.PremiumBadge
import com.example.ui.components.subjectIconForKey
import com.example.ui.theme.AcademicPurple
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.viewmodel.CatalogSnapshot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectsExplorerScreen(
    catalogState: UiState<CatalogSnapshot>,
    selectedClass: Int,
    selectedBoard: String,
    selectedLanguage: String,
    initialSubjectId: String,
    onSelectClass: (Int) -> Unit,
    onSelectBoard: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenChapterNotes: (subjectId: String, chapterId: String) -> Unit,
    onOpenChapterVideos: (subjectId: String, chapterId: String) -> Unit,
    onOpenChapterQuestions: (subjectId: String, chapterId: String) -> Unit
) {
    var selectedSubjectId by remember(initialSubjectId) { mutableStateOf(initialSubjectId) }
    var expandedChapterId by remember { mutableStateOf<String?>(null) }

    val activeSubjects = remember(catalogState, selectedClass, selectedBoard) {
        (catalogState as? UiState.Success)?.data?.subjects.orEmpty().filter { s ->
            s.classNumber == selectedClass &&
                (s.board == "Both" || s.board.equals(selectedBoard, ignoreCase = true))
        }
    }
    LaunchedEffect(activeSubjects) {
        if (activeSubjects.isNotEmpty() && activeSubjects.none { it.id == selectedSubjectId }) {
            selectedSubjectId = activeSubjects.first().id
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Classes 1–12 & Syllabus Explorer",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Select Class, Board, Subject, Chapter & Topics (Original Sample Curriculum)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClassSelectorStrip(
                        selectedClass = selectedClass,
                        onSelectClass = {
                            onSelectClass(it)
                            selectedSubjectId = ""
                        }
                    )
                    BoardAndLanguageRow(
                        selectedBoard = selectedBoard,
                        selectedLanguage = selectedLanguage,
                        onSelectBoard = {
                            onSelectBoard(it)
                            selectedSubjectId = ""
                        },
                        onSelectLanguage = onSelectLanguage
                    )
                }
            }

            when (catalogState) {
                is UiState.Loading -> item { LoadingStateBox("Loading Class $selectedClass subjects...") }
                is UiState.Error -> item { ErrorStateCard(catalogState.message) }
                is UiState.Success -> {
                    val catalog = catalogState.data
                    val subjects = activeSubjects

                    if (subjects.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No subjects configured for Class $selectedClass",
                                subtitle = "Administrators can add subjects for this class and board anytime."
                            )
                        }
                    } else {
                        item {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subjects.forEach { subj ->
                                    val isSelected = subj.id == selectedSubjectId
                                    val title = if (selectedLanguage == "Hindi" && subj.nameHindi.isNotBlank()) {
                                        subj.nameHindi
                                    } else {
                                        subj.name
                                    }
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedSubjectId = subj.id },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = subjectIconForKey(subj.iconKey),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        label = { Text(title) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("explorer_subject_${subj.id}")
                                    )
                                }
                            }
                        }

                        val activeSubject = subjects.firstOrNull { it.id == selectedSubjectId } ?: subjects.first()
                        val chapters = catalog.chapters.filter { it.subjectId == activeSubject.id }
                            .sortedBy { it.chapterNumber }

                        item {
                            SubjectHeaderBanner(
                                subject = activeSubject,
                                chapterCount = chapters.size,
                                selectedLanguage = selectedLanguage,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        if (chapters.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No chapters yet for ${activeSubject.name}",
                                    subtitle = "Select another subject or ask an admin to publish chapters."
                                )
                            }
                        } else {
                            items(chapters, key = { it.id }) { chapter ->
                                ChapterCard(
                                    chapter = chapter,
                                    selectedLanguage = selectedLanguage,
                                    expanded = expandedChapterId == chapter.id,
                                    onToggleExpand = {
                                        expandedChapterId = if (expandedChapterId == chapter.id) null else chapter.id
                                    },
                                    onOpenNotes = { onOpenChapterNotes(activeSubject.id, chapter.id) },
                                    onOpenVideos = { onOpenChapterVideos(activeSubject.id, chapter.id) },
                                    onOpenQuestions = { onOpenChapterQuestions(activeSubject.id, chapter.id) },
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectHeaderBanner(
    subject: Subject,
    chapterCount: Int,
    selectedLanguage: String,
    modifier: Modifier = Modifier
) {
    val displayTitle = if (selectedLanguage == "Hindi" && subject.nameHindi.isNotBlank()) {
        "${subject.nameHindi} (${subject.name})"
    } else {
        subject.name
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(RoyalBlueDeep, AcademicPurple)))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CrispWhite.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = subjectIconForKey(subject.iconKey),
                        contentDescription = subject.name,
                        tint = CrispWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite
                    )
                    Text(
                        text = "Class ${subject.classNumber} • ${subject.board} • $chapterCount Chapters",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrispWhite.copy(alpha = 0.85f)
                    )
                    if (subject.description.isNotBlank()) {
                        Text(
                            text = subject.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterCard(
    chapter: Chapter,
    selectedLanguage: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenQuestions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chapterTitle = if (selectedLanguage == "Hindi" && chapter.titleHindi.isNotBlank()) {
        chapter.titleHindi
    } else {
        chapter.title
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .testTag("chapter_card_${chapter.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Ch ${chapter.chapterNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chapterTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (chapter.topics.isNotEmpty()) {
                        Text(
                            text = "${chapter.topics.size} Topics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                PremiumBadge(isPremium = chapter.premium)
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse chapter" else "Expand chapter"
                )
            }

            if (chapter.summary.isNotBlank()) {
                Text(
                    text = chapter.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (chapter.topics.isNotEmpty()) {
                        Text(
                            text = "Topics Covered",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chapter.topics.forEach { topic ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenNotes,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("chapter_notes_btn_${chapter.id}")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Notes", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenVideos,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("chapter_videos_btn_${chapter.id}")
                        ) {
                            Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Videos", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenQuestions,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("chapter_questions_btn_${chapter.id}")
                        ) {
                            Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Q&A", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
