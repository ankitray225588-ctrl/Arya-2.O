package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflineNoteEntity
import com.example.data.model.Bookmark
import com.example.data.model.StudyNote
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.PremiumBadge
import com.example.ui.components.PremiumGateCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.CatalogSnapshot

@Composable
fun NotesListScreen(
    catalogState: UiState<CatalogSnapshot>,
    bookmarks: List<Bookmark>,
    offlineNotes: List<OfflineNoteEntity>,
    selectedClass: Int,
    selectedBoard: String,
    selectedLanguage: String,
    subjectFilterId: String,
    chapterFilterId: String,
    onOpenNote: (StudyNote) -> Unit,
    onToggleBookmark: (StudyNote, Boolean) -> Unit,
    onDownloadOffline: (StudyNote) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("All") } // All, Bookmarked, Offline, English, Hindi

    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.noteId }.toSet() }
    val offlineIds = remember(offlineNotes) { offlineNotes.map { it.noteId }.toSet() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Study Notes & PDF Library",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Class $selectedClass • $selectedBoard • Bilingual Notes & Offline PDFs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search chapter notes, topics, questions...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search notes") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_search_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Bookmarked", "Offline", "English", "Hindi").forEach { tab ->
                        FilterChip(
                            selected = filterTab == tab,
                            onClick = { filterTab = tab },
                            label = { Text(tab) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("notes_filter_$tab")
                        )
                    }
                }
            }

            if (filterTab == "Offline") {
                if (offlineNotes.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No offline notes downloaded yet",
                            subtitle = "Tap Download on any study note to save it locally as a PDF for offline reading."
                        )
                    }
                } else {
                    items(offlineNotes, key = { it.noteId }) { offline ->
                        val note = offline.toStudyNote()
                        NoteItemCard(
                            note = note,
                            isBookmarked = bookmarkedIds.contains(note.id),
                            isDownloaded = true,
                            onClick = { onOpenNote(note) },
                            onToggleBookmark = { onToggleBookmark(note, bookmarkedIds.contains(note.id)) },
                            onDownloadOffline = { onDownloadOffline(note) }
                        )
                    }
                }
            } else {
                when (catalogState) {
                    is UiState.Loading -> item { LoadingStateBox("Loading study notes...") }
                    is UiState.Error -> item { ErrorStateCard(catalogState.message) }
                    is UiState.Success -> {
                        val q = searchQuery.trim()
                        val filtered = catalogState.data.notes.filter { note ->
                            val matchesClassAndBoard = if (filterTab == "Bookmarked") true else {
                                note.classNumber == selectedClass &&
                                    (note.board == "Both" || note.board.equals(selectedBoard, ignoreCase = true))
                            }
                            val matchesSubject = subjectFilterId.isBlank() || note.subjectId == subjectFilterId
                            val matchesChapter = chapterFilterId.isBlank() || note.chapterId == chapterFilterId
                            val matchesQuery = q.isBlank() ||
                                note.title.contains(q, true) ||
                                note.summary.contains(q, true) ||
                                note.chapterTitle.contains(q, true) ||
                                note.subjectName.contains(q, true)
                            val matchesTab = when (filterTab) {
                                "Bookmarked" -> bookmarkedIds.contains(note.id)
                                "English" -> note.language.equals("English", true)
                                "Hindi" -> note.language.equals("Hindi", true)
                                else -> true
                            }
                            matchesClassAndBoard && matchesSubject && matchesChapter && matchesQuery && matchesTab
                        }.sortedByDescending { it.language.equals(selectedLanguage, true) }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No matching notes found",
                                    subtitle = "Try another filter or switch between English and Hindi notes."
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { note ->
                                NoteItemCard(
                                    note = note,
                                    isBookmarked = bookmarkedIds.contains(note.id),
                                    isDownloaded = offlineIds.contains(note.id),
                                    onClick = { onOpenNote(note) },
                                    onToggleBookmark = { onToggleBookmark(note, bookmarkedIds.contains(note.id)) },
                                    onDownloadOffline = { onDownloadOffline(note) }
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
private fun NoteItemCard(
    note: StudyNote,
    isBookmarked: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDownloadOffline: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("note_card_${note.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${note.subjectName} • ${note.language}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isDownloaded) {
                        Icon(
                            imageVector = Icons.Filled.OfflinePin,
                            contentDescription = "Available offline",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    PremiumBadge(isPremium = note.premium)
                }
            }
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = note.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bookmark_note_${note.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark note",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDownloadOffline,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("download_note_${note.id}")
                ) {
                    Icon(
                        imageVector = if (isDownloaded) Icons.Filled.CheckCircle else Icons.Filled.Download,
                        contentDescription = "Download offline PDF",
                        tint = if (isDownloaded) EmeraldSuccess else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    note: StudyNote?,
    isPremiumUser: Boolean,
    isBookmarked: Boolean,
    isDownloaded: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: (StudyNote, Boolean) -> Unit,
    onDownloadOffline: (StudyNote) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onOpenPdfViewer: (StudyNote) -> Unit,
    onOpenSubscription: () -> Unit,
    onMarkOpened: (StudyNote) -> Unit
) {
    LaunchedEffect(note?.id) {
        if (note != null && (!note.premium || isPremiumUser)) {
            onMarkOpened(note)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(note?.chapterTitle ?: "Study Note", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (note != null) {
                        IconButton(
                            onClick = { onToggleBookmark(note, isBookmarked) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Bookmark note"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (note == null) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyStateCard("Note not found", "This study note may have been removed or moved.")
            }
            return@Scaffold
        }

        val locked = note.premium && !isPremiumUser
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PremiumBadge(isPremium = note.premium)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Class ${note.classNumber} • ${note.board} • ${note.language}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (locked) {
                    item {
                        PremiumGateCard(
                            title = "Premium Chapter Note",
                            subtitle = "Upgrade to ARYA Premium to unlock complete chapter notes, PDF downloads, and long-answer guides.",
                            onUpgradeClick = onOpenSubscription
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onOpenPdfViewer(note) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_pdf_viewer_button")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View PDF")
                            }
                            if (isDownloaded) {
                                OutlinedButton(
                                    onClick = { onDeleteOffline(note.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Saved Offline")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onDownloadOffline(note) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("save_offline_pdf_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Offline")
                                }
                            }
                        }
                    }

                    item {
                        NoteSectionCard("Chapter Summary", listOf(note.summary))
                    }
                    if (note.keyPoints.isNotEmpty()) {
                        item { NoteSectionCard("Key Revision Points", note.keyPoints) }
                    }
                    if (note.importantQuestions.isNotEmpty()) {
                        item { NoteSectionCard("Important Questions", note.importantQuestions) }
                    }
                    if (note.shortAnswers.isNotEmpty()) {
                        item { NoteSectionCard("Short Answers", note.shortAnswers) }
                    }
                    if (note.longAnswers.isNotEmpty()) {
                        item { NoteSectionCard("Long Answers", note.longAnswers) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteSectionCard(title: String, items: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            items.forEachIndexed { idx, item ->
                Text(
                    text = if (items.size > 1) "${idx + 1}. $item" else item,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativePdfViewerScreen(
    note: StudyNote?,
    renderPdf: suspend (StudyNote) -> Result<List<Bitmap>>,
    onBack: () -> Unit
) {
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(note?.id) {
        if (note != null) {
            isLoading = true
            renderPdf(note)
                .onSuccess {
                    pages = it
                    isLoading = false
                }
                .onFailure {
                    errorMsg = it.localizedMessage ?: "Failed to render PDF"
                    isLoading = false
                }
        } else {
            isLoading = false
            errorMsg = "Note not found"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PDF Viewer • ${note?.title ?: ""}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close PDF")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                isLoading -> LoadingStateBox("Rendering native PDF pages...")
                errorMsg != null -> ErrorStateCard(errorMsg!!)
                pages.isEmpty() -> EmptyStateCard("No PDF pages found", "Please try downloading the note again.")
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(pages) { idx, bmp ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Column {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "PDF Page ${idx + 1}",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat()),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text(
                                        text = "Page ${idx + 1} of ${pages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
