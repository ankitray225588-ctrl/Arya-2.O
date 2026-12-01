package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Chapter
import com.example.data.model.QuestionItem
import com.example.data.model.StudyNote
import com.example.data.model.Subject
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VideoLesson
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PremiumBadge
import com.example.ui.theme.AcademicPurple
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.CatalogSnapshot
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    catalogState: UiState<CatalogSnapshot>,
    adminViewModel: AdminViewModel?,
    onBack: () -> Unit
) {
    if (!isAdmin || adminViewModel == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Admin Panel") },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    title = "Authorized Administrators Only",
                    subtitle = "Your account does not have administrator privileges for ARYA 2.O content management.",
                    actionLabel = "Go Back",
                    onAction = onBack
                )
            }
        }
        return
    }

    val students by adminViewModel.students.collectAsStateWithLifecycle()
    val requests by adminViewModel.subscriptionRequests.collectAsStateWithLifecycle()
    val attempts by adminViewModel.allAttempts.collectAsStateWithLifecycle()
    val busyMessage by adminViewModel.busyMessage.collectAsStateWithLifecycle()
    val feedback by adminViewModel.adminFeedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        if (!feedback.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedback!!)
            adminViewModel.clearFeedback()
        }
    }

    val catalog = (catalogState as? UiState.Success)?.data ?: CatalogSnapshot()
    var selectedTab by remember { mutableIntStateOf(0) }
    var catalogSection by remember { mutableStateOf("Subjects") }

    var showSubjectDialog by remember { mutableStateOf<Pair<Boolean, Subject?>>(false to null) }
    var showChapterDialog by remember { mutableStateOf<Pair<Boolean, Chapter?>>(false to null) }
    var showNoteDialog by remember { mutableStateOf<Pair<Boolean, StudyNote?>>(false to null) }
    var showVideoDialog by remember { mutableStateOf<Pair<Boolean, VideoLesson?>>(false to null) }
    var showQuestionDialog by remember { mutableStateOf<Pair<Boolean, QuestionItem?>>(false to null) }
    var showMockTestDialog by remember { mutableStateOf(false) }
    var roleConfirmStudent by remember { mutableStateOf<UserProfile?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = AcademicPurple)
                        Text("ARYA 2.O Admin")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.widthIn(max = 960.dp)
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Overview") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Content") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Students") })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            val avgAll = if (attempts.isNotEmpty()) attempts.map { it.percentage }.average() else 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminStatCard("Students", "${students.size}", Modifier.weight(1f))
                                AdminStatCard("Tests Taken", "${attempts.size}", Modifier.weight(1f))
                                AdminStatCard("Avg Score", String.format(Locale.US, "%.0f%%", avgAll), Modifier.weight(1f))
                            }
                        }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Curriculum Seeder (Original Sample Content)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Publish the full Classes 1–12 CBSE & Bihar Board original sample curriculum (subjects, chapters, Hindi/English notes, video links, questions, mock tests) to Cloud Firestore so all students can study immediately and you can edit any item.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (busyMessage != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            Text(busyMessage!!, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Button(
                                        onClick = { adminViewModel.seedSampleCurriculum() },
                                        enabled = busyMessage == null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_seed_curriculum_button")
                                    ) {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Publish Sample Curriculum to Firestore")
                                    }
                                }
                            }
                        }
                        item {
                            Text(
                                text = "Recent Platform Test Statistics (${attempts.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (attempts.isEmpty()) {
                            item {
                                Text(
                                    text = "No student test attempts recorded yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(attempts.take(12), key = { "${it.userId}_${it.id}" }) { att ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(att.testTitle, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "Class ${att.classNumber} • ${att.board} • ${att.correctCount}/${att.totalQuestions}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = String.format(Locale.US, "%.0f%%", att.percentage),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = RoyalBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("Subjects", "Chapters", "Notes", "Videos", "Questions", "Mock Tests")) { sec ->
                                    FilterChip(
                                        selected = catalogSection == sec,
                                        onClick = { catalogSection = sec },
                                        label = { Text(sec) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    when (catalogSection) {
                                        "Subjects" -> showSubjectDialog = true to null
                                        "Chapters" -> showChapterDialog = true to null
                                        "Notes" -> showNoteDialog = true to null
                                        "Videos" -> showVideoDialog = true to null
                                        "Questions" -> showQuestionDialog = true to null
                                        "Mock Tests" -> showMockTestDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_add_content_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Add New $catalogSection Item")
                            }
                        }

                        when (catalogSection) {
                            "Subjects" -> items(catalog.subjects, key = { it.id }) { s ->
                                AdminContentCard(
                                    title = "Class ${s.classNumber}: ${s.name}",
                                    subtitle = "${s.board} • ${s.nameHindi}",
                                    isPremium = false,
                                    showPremiumToggle = false,
                                    onTogglePremium = {},
                                    onEdit = { showSubjectDialog = true to s },
                                    onDelete = { adminViewModel.deleteSubject(s.id) }
                                )
                            }
                            "Chapters" -> items(catalog.chapters, key = { it.id }) { c ->
                                AdminContentCard(
                                    title = "Ch ${c.chapterNumber}: ${c.title}",
                                    subtitle = "Class ${c.classNumber} • ${c.board}",
                                    isPremium = c.premium,
                                    showPremiumToggle = true,
                                    onTogglePremium = { adminViewModel.saveChapter(c.copy(premium = !c.premium)) },
                                    onEdit = { showChapterDialog = true to c },
                                    onDelete = { adminViewModel.deleteChapter(c.id) }
                                )
                            }
                            "Notes" -> items(catalog.notes, key = { it.id }) { n ->
                                AdminContentCard(
                                    title = n.title,
                                    subtitle = "Class ${n.classNumber} • ${n.subjectName} • ${n.language}",
                                    isPremium = n.premium,
                                    showPremiumToggle = true,
                                    onTogglePremium = { adminViewModel.saveStudyNote(n.copy(premium = !n.premium)) },
                                    onEdit = { showNoteDialog = true to n },
                                    onDelete = { adminViewModel.deleteStudyNote(n.id) }
                                )
                            }
                            "Videos" -> items(catalog.videos, key = { it.id }) { v ->
                                AdminContentCard(
                                    title = v.title,
                                    subtitle = "Class ${v.classNumber} • ${v.subjectName} • ${v.language}",
                                    isPremium = v.premium,
                                    showPremiumToggle = true,
                                    onTogglePremium = { adminViewModel.saveVideoLesson(v.copy(premium = !v.premium)) },
                                    onEdit = { showVideoDialog = true to v },
                                    onDelete = { adminViewModel.deleteVideoLesson(v.id) }
                                )
                            }
                            "Questions" -> items(catalog.questions, key = { it.id }) { q ->
                                AdminContentCard(
                                    title = q.questionText,
                                    subtitle = "${q.questionType} • Class ${q.classNumber} • ${q.subjectName}",
                                    isPremium = q.premium,
                                    showPremiumToggle = true,
                                    onTogglePremium = { adminViewModel.saveQuestion(q.copy(premium = !q.premium)) },
                                    onEdit = { showQuestionDialog = true to q },
                                    onDelete = { adminViewModel.deleteQuestion(q.id) }
                                )
                            }
                            "Mock Tests" -> items(catalog.mockTests, key = { it.id }) { t ->
                                AdminContentCard(
                                    title = t.title,
                                    subtitle = "Class ${t.classNumber} • ${t.board} • ${t.questionCount} Qs • ${t.durationMinutes}m",
                                    isPremium = t.premium,
                                    showPremiumToggle = false,
                                    onTogglePremium = {},
                                    onEdit = {},
                                    showEdit = false,
                                    onDelete = { adminViewModel.deleteMockTest(t.id) }
                                )
                            }
                        }
                    }

                    2 -> {
                        val pending = requests.filter { it.status == "pending" }
                        item {
                            Text(
                                text = "Premium Access Requests (${pending.size} pending)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (requests.isEmpty()) {
                            item {
                                Text(
                                    text = "No subscription access requests yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(requests, key = { it.id }) { req ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(req.studentName, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "Plan: ${req.planType} • Status: ${req.status}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                color = if (req.status == "approved") EmeraldTint else AmberTint,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = req.status.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (req.status == "approved") EmeraldSuccess else AmberGold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (req.status == "pending") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { adminViewModel.resolveSubscriptionRequest(req, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Approve")
                                                }
                                                OutlinedButton(
                                                    onClick = { adminViewModel.resolveSubscriptionRequest(req, false) },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Decline")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Registered Student Accounts (${students.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(students, key = { it.userId }) { st ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${st.email} • Class ${st.selectedClass} (${st.selectedBoard})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        PremiumBadge(isPremium = st.isPremiumUser)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { adminViewModel.toggleStudentSubscription(st) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (st.isPremiumUser) "Set Free" else "Grant Premium")
                                        }
                                        OutlinedButton(
                                            onClick = { roleConfirmStudent = st },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (st.role == UserRole.ADMIN.wireValue) "Revoke Admin" else "Make Admin")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubjectDialog.first) {
        AdminSubjectDialog(
            initial = showSubjectDialog.second,
            onDismiss = { showSubjectDialog = false to null },
            onSave = {
                adminViewModel.saveSubject(it)
                showSubjectDialog = false to null
            }
        )
    }
    if (showChapterDialog.first) {
        AdminChapterDialog(
            initial = showChapterDialog.second,
            subjects = catalog.subjects,
            onDismiss = { showChapterDialog = false to null },
            onSave = {
                adminViewModel.saveChapter(it)
                showChapterDialog = false to null
            }
        )
    }
    if (showNoteDialog.first) {
        AdminStudyNoteDialog(
            initial = showNoteDialog.second,
            subjects = catalog.subjects,
            chapters = catalog.chapters,
            onDismiss = { showNoteDialog = false to null },
            onSave = {
                adminViewModel.saveStudyNote(it)
                showNoteDialog = false to null
            }
        )
    }
    if (showVideoDialog.first) {
        AdminVideoDialog(
            initial = showVideoDialog.second,
            subjects = catalog.subjects,
            chapters = catalog.chapters,
            onDismiss = { showVideoDialog = false to null },
            onSave = {
                adminViewModel.saveVideoLesson(it)
                showVideoDialog = false to null
            }
        )
    }
    if (showQuestionDialog.first) {
        AdminQuestionDialog(
            initial = showQuestionDialog.second,
            subjects = catalog.subjects,
            chapters = catalog.chapters,
            onDismiss = { showQuestionDialog = false to null },
            onSave = {
                adminViewModel.saveQuestion(it)
                showQuestionDialog = false to null
            }
        )
    }
    if (showMockTestDialog) {
        AdminMockTestDialog(
            subjects = catalog.subjects,
            onDismiss = { showMockTestDialog = false },
            onSave = { test, qs ->
                adminViewModel.saveMockTest(test, qs)
                showMockTestDialog = false
            }
        )
    }
    roleConfirmStudent?.let { st ->
        AlertDialog(
            onDismissRequest = { roleConfirmStudent = null },
            title = { Text("Change Admin Role?") },
            text = {
                Text(
                    if (st.role == UserRole.ADMIN.wireValue) {
                        "Remove administrator access from ${st.displayName} (${st.email})?"
                    } else {
                        "Grant full ARYA 2.O administrator privileges to ${st.displayName} (${st.email})?"
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.toggleStudentAdminRole(st)
                    roleConfirmStudent = null
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { roleConfirmStudent = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = RoyalBlue)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminContentCard(
    title: String,
    subtitle: String,
    isPremium: Boolean,
    showPremiumToggle: Boolean,
    onTogglePremium: () -> Unit,
    onEdit: () -> Unit,
    showEdit: Boolean = true,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showPremiumToggle) {
                Surface(
                    onClick = onTogglePremium,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPremium) AmberTint else EmeraldTint
                ) {
                    Text(
                        text = if (isPremium) "PRO" else "FREE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPremium) AmberGold else EmeraldSuccess,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (showEdit) {
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit")
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonAlert)
            }
        }
    }
}
