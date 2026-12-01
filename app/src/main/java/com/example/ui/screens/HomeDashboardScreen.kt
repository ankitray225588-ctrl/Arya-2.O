package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MockTest
import com.example.data.model.StudyNote
import com.example.data.model.Subject
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VideoLesson
import com.example.data.model.VideoProgress
import com.example.ui.components.BoardAndLanguageRow
import com.example.ui.components.ClassSelectorStrip
import com.example.ui.components.DailyLearningProgressCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.PremiumBadge
import com.example.ui.components.subjectIconForKey
import com.example.ui.theme.AcademicPurple
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.viewmodel.CatalogSnapshot

@Composable
fun HomeDashboardScreen(
    profileState: UiState<UserProfile?>,
    catalogState: UiState<CatalogSnapshot>,
    videoProgress: List<VideoProgress>,
    selectedClass: Int,
    selectedBoard: String,
    selectedLanguage: String,
    isAdmin: Boolean,
    onSelectClass: (Int) -> Unit,
    onSelectBoard: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenSubject: (Subject) -> Unit,
    onOpenNote: (StudyNote) -> Unit,
    onOpenVideo: (VideoLesson) -> Unit,
    onStartMockTest: (MockTest) -> Unit,
    onOpenAllSubjects: () -> Unit,
    onOpenAllNotes: () -> Unit,
    onOpenAllVideos: () -> Unit,
    onOpenAllMockTests: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val profile = (profileState as? UiState.Success)?.data

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                DashboardHeader(
                    profile = profile,
                    selectedClass = selectedClass,
                    selectedBoard = selectedBoard,
                    isAdmin = isAdmin,
                    onOpenProfile = onOpenProfile,
                    onOpenSubscription = onOpenSubscription,
                    onOpenAdmin = onOpenAdmin
                )
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search courses, notes, videos, tests...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("dashboard_search_input")
                )
            }

            // Class 1-12 & Board/Language Selectors
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClassSelectorStrip(
                        selectedClass = selectedClass,
                        onSelectClass = onSelectClass
                    )
                    BoardAndLanguageRow(
                        selectedBoard = selectedBoard,
                        selectedLanguage = selectedLanguage,
                        onSelectBoard = onSelectBoard,
                        onSelectLanguage = onSelectLanguage
                    )
                }
            }

            // Daily Learning Progress
            item {
                DailyLearningProgressCard(
                    studiedMinutes = profile?.todayStudiedMinutes ?: 0,
                    goalMinutes = profile?.dailyGoalMinutes ?: 30,
                    streakDays = profile?.streakDays ?: 1,
                    totalXp = profile?.totalXp ?: 0,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            when (catalogState) {
                is UiState.Loading -> {
                    item { LoadingStateBox("Loading Class $selectedClass ($selectedBoard) curriculum...") }
                }
                is UiState.Error -> {
                    item { ErrorStateCard(catalogState.message) }
                }
                is UiState.Success -> {
                    val catalog = catalogState.data
                    val q = searchQuery.trim()
                    val matchingSubjects = catalog.subjects.filter { s ->
                        s.classNumber == selectedClass &&
                            (s.board == "Both" || s.board.equals(selectedBoard, ignoreCase = true)) &&
                            (q.isBlank() || s.name.contains(q, true) || s.nameHindi.contains(q, true))
                    }
                    val matchingNotes = catalog.notes.filter { n ->
                        n.classNumber == selectedClass &&
                            (n.board == "Both" || n.board.equals(selectedBoard, ignoreCase = true)) &&
                            (q.isBlank() || n.title.contains(q, true) || n.subjectName.contains(q, true) || n.chapterTitle.contains(q, true))
                    }.sortedByDescending { it.language.equals(selectedLanguage, ignoreCase = true) }

                    val matchingVideos = catalog.videos.filter { v ->
                        v.classNumber == selectedClass &&
                            (v.board == "Both" || v.board.equals(selectedBoard, ignoreCase = true)) &&
                            (q.isBlank() || v.title.contains(q, true) || v.subjectName.contains(q, true))
                    }.sortedByDescending { it.language.equals(selectedLanguage, ignoreCase = true) }

                    val matchingTests = catalog.mockTests.filter { t ->
                        t.classNumber == selectedClass &&
                            (t.board == "Both" || t.board.equals(selectedBoard, ignoreCase = true)) &&
                            (q.isBlank() || t.title.contains(q, true) || t.subjectName.contains(q, true))
                    }

                    // Continue Learning Section
                    val continueVideos = if (videoProgress.isNotEmpty()) {
                        videoProgress.mapNotNull { prog ->
                            catalog.videos.firstOrNull { it.id == prog.videoId }?.let { it to prog }
                        }
                    } else {
                        matchingVideos.take(2).map { it to null }
                    }

                    if (continueVideos.isNotEmpty() && q.isBlank()) {
                        item {
                            SectionHeader(
                                title = "Continue Learning",
                                actionLabel = "All Videos",
                                onAction = onOpenAllVideos
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(continueVideos, key = { it.first.id }) { (video, prog) ->
                                    ContinueLearningCard(
                                        video = video,
                                        progress = prog,
                                        onClick = { onOpenVideo(video) }
                                    )
                                }
                            }
                        }
                    }

                    // Popular Courses / Subjects
                    item {
                        SectionHeader(
                            title = "Popular Courses • Class $selectedClass",
                            actionLabel = "Explore All",
                            onAction = onOpenAllSubjects
                        )
                    }
                    if (matchingSubjects.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No matching subjects found",
                                subtitle = "Try clearing your search or switching boards."
                            )
                        }
                    } else {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(matchingSubjects, key = { it.id }) { subj ->
                                    SubjectQuickCard(
                                        subject = subj,
                                        selectedLanguage = selectedLanguage,
                                        onClick = { onOpenSubject(subj) }
                                    )
                                }
                            }
                        }
                    }

                    // Latest Notes
                    item {
                        SectionHeader(
                            title = "Latest Study Notes",
                            actionLabel = "View Notes",
                            onAction = onOpenAllNotes
                        )
                    }
                    items(matchingNotes.take(4), key = { it.id }) { note ->
                        NoteSummaryRowCard(
                            note = note,
                            onClick = { onOpenNote(note) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // Mock Tests
                    item {
                        SectionHeader(
                            title = "Mock Tests",
                            actionLabel = "All Tests",
                            onAction = onOpenAllMockTests
                        )
                    }
                    items(matchingTests.take(3), key = { it.id }) { test ->
                        MockTestQuickCard(
                            test = test,
                            onClick = { onStartMockTest(test) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    profile: UserProfile?,
    selectedClass: Int,
    selectedBoard: String,
    isAdmin: Boolean,
    onOpenProfile: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(RoyalBlue.copy(alpha = 0.12f))
                        .clickable(onClick = onOpenProfile)
                        .testTag("header_profile_avatar"),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile.photoUrl,
                            contentDescription = "Student profile picture",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = profile?.displayName?.firstOrNull()?.uppercase() ?: "A",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ARYA 2.O",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Class $selectedClass • $selectedBoard",
                                style = MaterialTheme.typography.labelSmall,
                                color = AcademicPurple,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Hi, ${profile?.displayName?.split(" ")?.firstOrNull() ?: "Scholar"}!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isAdmin) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenAdmin)
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_admin_button"),
                        color = AcademicPurple,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Open Admin Panel",
                                tint = CrispWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Admin", style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSubscription)
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_premium_button"),
                    color = if (profile?.isPremiumUser == true) AmberGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Subscription plan",
                            tint = if (profile?.isPremiumUser == true) AmberGold else RoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (profile?.isPremiumUser == true) "PRO" else "Upgrade",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (profile?.isPremiumUser == true) AmberGold else RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text(actionLabel)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ContinueLearningCard(
    video: VideoLesson,
    progress: VideoProgress?,
    onClick: () -> Unit
) {
    val ratio = if (progress != null && progress.durationMs > 0L) {
        (progress.lastPositionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .width(250.dp)
            .clickable(onClick = onClick)
            .testTag("continue_video_${video.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                )
                Icon(
                    imageVector = Icons.Filled.PlayCircle,
                    contentDescription = "Play lecture",
                    tint = CrispWhite,
                    modifier = Modifier
                        .size(38.dp)
                        .align(Alignment.Center)
                )
                PremiumBadge(
                    isPremium = video.premium,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
            }
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${video.subjectName} • ${video.language}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun SubjectQuickCard(
    subject: Subject,
    selectedLanguage: String,
    onClick: () -> Unit
) {
    val label = if (selectedLanguage == "Hindi" && subject.nameHindi.isNotBlank()) subject.nameHindi else subject.name
    Card(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick)
            .testTag("subject_card_${subject.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(listOf(RoyalBlueDeep, AcademicPurple))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = subjectIconForKey(subject.iconKey),
                    contentDescription = subject.name,
                    tint = CrispWhite
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Class ${subject.classNumber} • ${subject.board}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoteSummaryRowCard(
    note: StudyNote,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_note_${note.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = "Study note",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${note.subjectName} • ${note.language}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PremiumBadge(isPremium = note.premium)
        }
    }
}

@Composable
private fun MockTestQuickCard(
    test: MockTest,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_test_${test.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Quiz,
                    contentDescription = "Mock test",
                    tint = AcademicPurple
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = test.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${test.durationMinutes} min • ${test.questionCount} Qs • ${test.board}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            PremiumBadge(isPremium = test.premium)
        }
    }
}
