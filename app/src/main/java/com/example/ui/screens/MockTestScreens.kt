package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MockTest
import com.example.data.model.MockTestQuestion
import com.example.data.model.TestAttempt
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.PremiumBadge
import com.example.ui.components.PremiumGateCard
import com.example.ui.theme.AcademicPurple
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.viewmodel.CatalogSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MockTestListScreen(
    catalogState: UiState<CatalogSnapshot>,
    testAttempts: List<TestAttempt>,
    isPremiumUser: Boolean,
    selectedClass: Int,
    selectedBoard: String,
    onStartTest: (MockTest) -> Unit,
    onOpenAttemptResult: (String) -> Unit,
    onOpenSubscription: () -> Unit
) {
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
                    text = "Mock Test Engine",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Class $selectedClass • $selectedBoard • Timed Assessments & Detailed Analysis",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (catalogState) {
                is UiState.Loading -> item { LoadingStateBox("Loading mock tests...") }
                is UiState.Error -> item { ErrorStateCard(catalogState.message) }
                is UiState.Success -> {
                    val tests = catalogState.data.mockTests.filter { t ->
                        t.classNumber == selectedClass &&
                            (t.board == "Both" || t.board.equals(selectedBoard, true))
                    }

                    if (tests.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No mock tests available for Class $selectedClass",
                                subtitle = "Switch classes or check back as administrators publish new tests."
                            )
                        }
                    } else {
                        items(tests, key = { it.id }) { test ->
                            val locked = test.premium && !isPremiumUser
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mock_test_card_${test.id}"),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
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
                                                text = "${test.subjectName} • ${test.board}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        PremiumBadge(isPremium = test.premium)
                                    }
                                    Text(test.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = test.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${test.durationMinutes} min  •  ${test.questionCount} MCQs",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = {
                                                if (locked) onOpenSubscription() else onStartTest(test)
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("start_test_btn_${test.id}")
                                        ) {
                                            Text(if (locked) "Unlock Pro" else "Start Test")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (testAttempts.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Recent Test History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(testAttempts.take(8), key = { it.id }) { attempt ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAttemptResult(attempt.id) }
                            .testTag("attempt_history_${attempt.id}"),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attempt.testTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${attempt.correctCount}/${attempt.totalQuestions} correct • ${attempt.timeTakenSeconds}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (attempt.percentage >= 70.0) EmeraldTint else AmberTint,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${attempt.percentage.toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (attempt.percentage >= 70.0) EmeraldSuccess else AmberGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MockTestRunnerScreen(
    test: MockTest?,
    isPremiumUser: Boolean,
    loadQuestions: suspend (String) -> Result<List<MockTestQuestion>>,
    onSubmitTest: suspend (MockTest, List<MockTestQuestion>, List<Int>, Int) -> Result<String>,
    onTestSubmitted: (String) -> Unit,
    onOpenSubscription: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var questions by remember { mutableStateOf<List<MockTestQuestion>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val selectedAnswers = remember { mutableStateListOf<Int>() }
    val markedForReview = remember { mutableStateListOf<Boolean>() }
    var currentIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf((test?.durationMinutes ?: 10) * 60) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    BackHandler(enabled = !isSubmitting) {
        showExitConfirm = true
    }

    LaunchedEffect(test?.id) {
        if (test == null) {
            isLoading = false
            loadError = "Mock test not found"
            return@LaunchedEffect
        }
        isLoading = true
        loadQuestions(test.id)
            .onSuccess { list ->
                questions = list
                selectedAnswers.clear()
                markedForReview.clear()
                repeat(list.size) {
                    selectedAnswers.add(-1)
                    markedForReview.add(false)
                }
                secondsLeft = test.durationMinutes * 60
                isLoading = false
            }
            .onFailure {
                loadError = it.localizedMessage ?: "Failed to load questions"
                isLoading = false
            }
    }

    fun performSubmit() {
        if (test == null || questions.isEmpty() || isSubmitting) return
        isSubmitting = true
        val elapsed = ((test.durationMinutes * 60) - secondsLeft).coerceAtLeast(1)
        scope.launch {
            onSubmitTest(test, questions, selectedAnswers.toList(), elapsed)
                .onSuccess { attemptId ->
                    isSubmitting = false
                    onTestSubmitted(attemptId)
                }
                .onFailure {
                    isSubmitting = false
                    loadError = it.localizedMessage ?: "Failed to submit test"
                }
        }
    }

    LaunchedEffect(isLoading, questions.size) {
        if (!isLoading && questions.isNotEmpty()) {
            while (secondsLeft > 0 && !isSubmitting) {
                delay(1000L)
                secondsLeft--
            }
            if (secondsLeft <= 0 && !isSubmitting) {
                performSubmit()
            }
        }
    }

    if (test != null && test.premium && !isPremiumUser) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(test.title) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { p ->
            Box(Modifier.fillMaxSize().padding(p).padding(16.dp)) {
                PremiumGateCard(
                    title = "Premium Mock Test",
                    subtitle = "Upgrade to ARYA Premium to take unlimited full-length mock tests and view detailed solutions.",
                    onUpgradeClick = onOpenSubscription
                )
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(test?.title ?: "Mock Test", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (questions.isNotEmpty()) {
                            Text(
                                text = "Question ${currentIndex + 1} of ${questions.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showExitConfirm = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit test")
                    }
                },
                actions = {
                    val mins = secondsLeft / 60
                    val secs = secondsLeft % 60
                    Surface(
                        color = if (secondsLeft < 60) CrimsonTint else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Remaining time",
                                tint = if (secondsLeft < 60) CrimsonAlert else RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "%02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (secondsLeft < 60) CrimsonAlert else RoyalBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(
                        onClick = { showPaletteDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("exam_palette_button")
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = "Question palette")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                isLoading -> LoadingStateBox("Preparing exam questions...")
                loadError != null -> ErrorStateCard(loadError!!)
                questions.isEmpty() -> EmptyStateCard("No questions in this test", "An admin needs to add questions to this test.")
                else -> {
                    val q = questions[currentIndex]
                    val currentAns = selectedAnswers.getOrElse(currentIndex) { -1 }
                    val isMarked = markedForReview.getOrElse(currentIndex) { false }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 860.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Q${currentIndex + 1}.",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoyalBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedButton(
                                        onClick = { markedForReview[currentIndex] = !isMarked },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("mark_review_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isMarked) Icons.Filled.Flag else Icons.Filled.OutlinedFlag,
                                            contentDescription = "Mark for review",
                                            tint = if (isMarked) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isMarked) "Marked" else "Mark for Review")
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = q.questionText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            itemsIndexed(q.options) { optIdx, optText ->
                                val selected = currentAns == optIdx
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedAnswers[currentIndex] = if (selected) -1 else optIdx
                                        }
                                        .minimumInteractiveComponentSize()
                                        .testTag("exam_option_$optIdx"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) RoyalBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) RoyalBlue else MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${'A' + optIdx}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(optText, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // Bottom Nav Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (currentIndex > 0) currentIndex-- },
                                enabled = currentIndex > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("exam_prev_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Previous")
                            }

                            if (currentIndex < questions.lastIndex) {
                                Button(
                                    onClick = { currentIndex++ },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("exam_next_button")
                                ) {
                                    Text("Next")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Button(
                                    onClick = { showSubmitConfirm = true },
                                    enabled = !isSubmitting,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("exam_submit_button")
                                ) {
                                    Text(if (isSubmitting) "Submitting..." else "Submit Test")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPaletteDialog) {
        AlertDialog(
            onDismissRequest = { showPaletteDialog = false },
            title = { Text("Question Navigation") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    questions.indices.forEach { idx ->
                        val answered = selectedAnswers.getOrElse(idx) { -1 } >= 0
                        val marked = markedForReview.getOrElse(idx) { false }
                        val bg = when {
                            marked -> AmberTint
                            answered -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable {
                                    currentIndex = idx
                                    showPaletteDialog = false
                                },
                            color = bg,
                            shape = RoundedCornerShape(10.dp),
                            border = if (idx == currentIndex) BorderStroke(2.dp, RoyalBlue) else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${idx + 1}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPaletteDialog = false
                    showSubmitConfirm = true
                }) {
                    Text("Submit Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaletteDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSubmitConfirm) {
        val answeredCount = selectedAnswers.count { it >= 0 }
        val reviewCount = markedForReview.count { it }
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Mock Test?") },
            text = {
                Text("Answered: $answeredCount / ${questions.size}\nMarked for review: $reviewCount\n\nOnce submitted, your score cannot be modified.")
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitConfirm = false
                    performSubmit()
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Continue Test") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Exit Mock Test?") },
            text = { Text("Your current answers will be discarded if you leave without submitting.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    onBack()
                }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Stay") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockTestResultScreen(
    attempt: TestAttempt?,
    loadQuestions: suspend (String) -> Result<List<MockTestQuestion>>,
    onDone: () -> Unit
) {
    var questions by remember { mutableStateOf<List<MockTestQuestion>>(emptyList()) }
    LaunchedEffect(attempt?.testId) {
        if (attempt != null) {
            loadQuestions(attempt.testId).onSuccess { questions = it }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Test Result Summary") },
                navigationIcon = {
                    IconButton(onClick = onDone, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (attempt == null) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                LoadingStateBox("Loading result...")
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(shape = MaterialTheme.shapes.extraLarge) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(RoyalBlueDeep, AcademicPurple)))
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = attempt.testTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CrispWhite
                                )
                                Text(
                                    text = "${attempt.percentage.toInt()}% Score",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = CrispWhite
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ResultStatPill("Correct", "${attempt.correctCount}", Modifier.weight(1f))
                                    ResultStatPill("Wrong", "${attempt.wrongCount}", Modifier.weight(1f))
                                    ResultStatPill("Skipped", "${attempt.unansweredCount}", Modifier.weight(1f))
                                    ResultStatPill("Time", "${attempt.timeTakenSeconds}s", Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (questions.isNotEmpty()) {
                    item {
                        Text(
                            text = "Detailed Answer Review",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    itemsIndexed(questions) { idx, q ->
                        val chosen = attempt.selectedAnswers.getOrElse(idx) { -1 }
                        val isCorrect = chosen == q.correctOptionIndex
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isCorrect) EmeraldSuccess.copy(alpha = 0.5f) else CrimsonAlert.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Q${idx + 1}. ${q.questionText}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                val chosenLabel = q.options.getOrNull(chosen) ?: "Not answered"
                                val correctLabel = q.options.getOrNull(q.correctOptionIndex) ?: ""
                                Text(
                                    text = "Your Answer: $chosenLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCorrect) EmeraldSuccess else CrimsonAlert,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!isCorrect) {
                                    Text(
                                        text = "Correct Answer: $correctLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (q.explanation.isNotBlank()) {
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = onDone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("result_done_button")
                    ) {
                        Text("Back to Mock Tests")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = CrispWhite.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFontFamily, color = CrispWhite)
            Text(label, style = MaterialTheme.typography.labelSmall, color = CrispWhite.copy(alpha = 0.85f))
        }
    }
}
