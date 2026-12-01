package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.firebase.signOut
import com.example.data.local.OfflineNoteEntity
import com.example.data.model.StudyNote
import com.example.data.model.UiState
import com.example.data.repository.CatalogRepository
import com.example.data.repository.LeaderboardRepository
import com.example.data.repository.OfflineNotesRepository
import com.example.data.repository.SubscriptionRepository
import com.example.data.repository.UserRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MockTestListScreen
import com.example.ui.screens.MockTestResultScreen
import com.example.ui.screens.MockTestRunnerScreen
import com.example.ui.screens.NativePdfViewerScreen
import com.example.ui.screens.NoteDetailScreen
import com.example.ui.screens.NotesListScreen
import com.example.ui.screens.PerformanceScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.SubjectsExplorerScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.VideoLecturesScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.CatalogSnapshot
import com.example.ui.viewmodel.MainViewModel
import kotlinx.serialization.json.Json

private data class TopNavItem(
    val label: String,
    val icon: ImageVector,
    val route: AppRoute,
    val tag: String
)

private val topNavItems = listOf(
    TopNavItem("Home", Icons.Filled.Home, AppRoute.Home, "nav_home"),
    TopNavItem("Syllabus", Icons.AutoMirrored.Filled.MenuBook, AppRoute.Subjects(), "nav_subjects"),
    TopNavItem("Tests", Icons.Filled.Quiz, AppRoute.MockTests, "nav_tests"),
    TopNavItem("Stats", Icons.Filled.BarChart, AppRoute.Performance, "nav_stats"),
    TopNavItem("Profile", Icons.Filled.Person, AppRoute.Profile, "nav_profile")
)

private fun OfflineNoteEntity.toFallbackStudyNote(): StudyNote {
    val safeJson = Json { ignoreUnknownKeys = true }
    val keyPts = runCatching { safeJson.decodeFromString<List<String>>(keyPointsJson) }.getOrDefault(emptyList())
    val shortAns = runCatching { safeJson.decodeFromString<List<String>>(shortAnswersJson) }.getOrDefault(emptyList())
    val longAns = runCatching { safeJson.decodeFromString<List<String>>(longAnswersJson) }.getOrDefault(emptyList())
    return StudyNote(
        id = noteId,
        subjectName = subjectName,
        chapterTitle = chapterTitle,
        classNumber = classNumber,
        board = board,
        language = language,
        title = title,
        summary = summary,
        keyPoints = keyPts,
        shortAnswers = shortAns,
        longAnswers = longAns,
        pdfUrl = null,
        premium = false,
        published = true
    )
}

@Composable
fun AryaAppShell(uid: String) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_$uid",
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    currentUserId = uid,
                    userRepository = UserRepository(appContext),
                    catalogRepository = CatalogRepository(appContext),
                    offlineNotesRepository = OfflineNotesRepository(appContext),
                    subscriptionRepository = SubscriptionRepository(appContext),
                    leaderboardRepository = LeaderboardRepository(appContext)
                )
            }
        }
    )

    val profileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val catalogState by mainViewModel.catalogState.collectAsStateWithLifecycle()
    val bookmarks by mainViewModel.bookmarks.collectAsStateWithLifecycle()
    val videoProgress by mainViewModel.videoProgress.collectAsStateWithLifecycle()
    val testAttempts by mainViewModel.testAttempts.collectAsStateWithLifecycle()
    val offlineNotes by mainViewModel.offlineNotes.collectAsStateWithLifecycle()
    val leaderboard by mainViewModel.leaderboard.collectAsStateWithLifecycle()
    val subscriptionRequests by mainViewModel.subscriptionRequests.collectAsStateWithLifecycle()
    val performanceSummary by mainViewModel.performanceSummary.collectAsStateWithLifecycle()
    val selectedClass by mainViewModel.selectedClass.collectAsStateWithLifecycle()
    val selectedBoard by mainViewModel.selectedBoard.collectAsStateWithLifecycle()
    val selectedLanguage by mainViewModel.selectedLanguage.collectAsStateWithLifecycle()
    val isAdminVerified by mainViewModel.isAdminVerified.collectAsStateWithLifecycle()
    val snackbarMessage by mainViewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            mainViewModel.clearSnackbar()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val isPremiumUser = profile?.isPremiumUser == true
    val catalog = (catalogState as? UiState.Success)?.data ?: CatalogSnapshot()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    val showPrimaryNav = currentDest == null ||
        currentDest.hasRoute<AppRoute.Home>() ||
        currentDest.hasRoute<AppRoute.Subjects>() ||
        currentDest.hasRoute<AppRoute.MockTests>() ||
        currentDest.hasRoute<AppRoute.Performance>() ||
        currentDest.hasRoute<AppRoute.Profile>()

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && showPrimaryNav) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    topNavItems.forEach { item ->
                        val selected = when (item.route) {
                            is AppRoute.Home -> currentDest?.hasRoute<AppRoute.Home>() == true
                            is AppRoute.Subjects -> currentDest?.hasRoute<AppRoute.Subjects>() == true
                            is AppRoute.MockTests -> currentDest?.hasRoute<AppRoute.MockTests>() == true
                            is AppRoute.Performance -> currentDest?.hasRoute<AppRoute.Performance>() == true
                            is AppRoute.Profile -> currentDest?.hasRoute<AppRoute.Profile>() == true
                            else -> false
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag(item.tag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    if (!useRail && showPrimaryNav) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topNavItems.forEach { item ->
                                val selected = when (item.route) {
                                    is AppRoute.Home -> currentDest?.hasRoute<AppRoute.Home>() == true
                                    is AppRoute.Subjects -> currentDest?.hasRoute<AppRoute.Subjects>() == true
                                    is AppRoute.MockTests -> currentDest?.hasRoute<AppRoute.MockTests>() == true
                                    is AppRoute.Performance -> currentDest?.hasRoute<AppRoute.Performance>() == true
                                    is AppRoute.Profile -> currentDest?.hasRoute<AppRoute.Profile>() == true
                                    else -> false
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Home,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable<AppRoute.Home> {
                        HomeDashboardScreen(
                            profileState = profileState,
                            catalogState = catalogState,
                            videoProgress = videoProgress,
                            selectedClass = selectedClass,
                            selectedBoard = selectedBoard,
                            selectedLanguage = selectedLanguage,
                            isAdmin = isAdminVerified,
                            onSelectClass = mainViewModel::selectClassFilter,
                            onSelectBoard = mainViewModel::selectBoardFilter,
                            onSelectLanguage = mainViewModel::selectLanguageFilter,
                            onOpenSubject = { subj ->
                                navController.navigate(AppRoute.Subjects(initialSubjectId = subj.id))
                            },
                            onOpenNote = { note ->
                                navController.navigate(AppRoute.NoteDetail(noteId = note.id))
                            },
                            onOpenVideo = { video ->
                                navController.navigate(AppRoute.VideoPlayer(videoId = video.id))
                            },
                            onStartMockTest = { test ->
                                navController.navigate(AppRoute.ExamRunner(testId = test.id))
                            },
                            onOpenAllSubjects = { navigateTopLevel(AppRoute.Subjects()) },
                            onOpenAllNotes = { navController.navigate(AppRoute.Notes()) },
                            onOpenAllVideos = { navController.navigate(AppRoute.Videos()) },
                            onOpenAllMockTests = { navigateTopLevel(AppRoute.MockTests) },
                            onOpenProfile = { navigateTopLevel(AppRoute.Profile) },
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) },
                            onOpenAdmin = {
                                if (isAdminVerified) navController.navigate(AppRoute.Admin)
                            }
                        )
                    }

                    composable<AppRoute.Subjects> { entry ->
                        val args = entry.toRoute<AppRoute.Subjects>()
                        SubjectsExplorerScreen(
                            catalogState = catalogState,
                            selectedClass = selectedClass,
                            selectedBoard = selectedBoard,
                            selectedLanguage = selectedLanguage,
                            initialSubjectId = args.initialSubjectId,
                            onSelectClass = mainViewModel::selectClassFilter,
                            onSelectBoard = mainViewModel::selectBoardFilter,
                            onSelectLanguage = mainViewModel::selectLanguageFilter,
                            onOpenChapterNotes = { subjectId, chapterId ->
                                navController.navigate(AppRoute.Notes(subjectId = subjectId, chapterId = chapterId))
                            },
                            onOpenChapterVideos = { subjectId, chapterId ->
                                navController.navigate(AppRoute.Videos(subjectId = subjectId, chapterId = chapterId))
                            },
                            onOpenChapterQuestions = { subjectId, chapterId ->
                                navController.navigate(AppRoute.QuestionBank(subjectId = subjectId, chapterId = chapterId))
                            }
                        )
                    }

                    composable<AppRoute.Notes> { entry ->
                        val args = entry.toRoute<AppRoute.Notes>()
                        NotesListScreen(
                            catalogState = catalogState,
                            bookmarks = bookmarks,
                            offlineNotes = offlineNotes,
                            selectedClass = selectedClass,
                            selectedBoard = selectedBoard,
                            selectedLanguage = selectedLanguage,
                            subjectFilterId = args.subjectId,
                            chapterFilterId = args.chapterId,
                            onOpenNote = { note ->
                                navController.navigate(AppRoute.NoteDetail(noteId = note.id))
                            },
                            onToggleBookmark = mainViewModel::toggleBookmark,
                            onDownloadOffline = mainViewModel::downloadNoteOffline
                        )
                    }

                    composable<AppRoute.NoteDetail> { entry ->
                        val args = entry.toRoute<AppRoute.NoteDetail>()
                        val note = catalog.notes.firstOrNull { it.id == args.noteId }
                            ?: offlineNotes.firstOrNull { it.noteId == args.noteId }?.toFallbackStudyNote()
                        val isBookmarked = bookmarks.any { it.noteId == args.noteId }
                        val isDownloaded = offlineNotes.any { it.noteId == args.noteId }
                        NoteDetailScreen(
                            note = note,
                            isPremiumUser = isPremiumUser,
                            isBookmarked = isBookmarked,
                            isDownloaded = isDownloaded,
                            onBack = { navController.popBackStack() },
                            onToggleBookmark = mainViewModel::toggleBookmark,
                            onDownloadOffline = mainViewModel::downloadNoteOffline,
                            onDeleteOffline = mainViewModel::deleteOfflineNote,
                            onOpenPdfViewer = { target ->
                                navController.navigate(AppRoute.PdfViewer(noteId = target.id))
                            },
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) },
                            onMarkOpened = mainViewModel::markNoteOpened
                        )
                    }

                    composable<AppRoute.PdfViewer> { entry ->
                        val args = entry.toRoute<AppRoute.PdfViewer>()
                        val note = catalog.notes.firstOrNull { it.id == args.noteId }
                            ?: offlineNotes.firstOrNull { it.noteId == args.noteId }?.toFallbackStudyNote()
                        NativePdfViewerScreen(
                            note = note,
                            renderPdf = mainViewModel::renderNotePdfPages,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.Videos> { entry ->
                        val args = entry.toRoute<AppRoute.Videos>()
                        VideoLecturesScreen(
                            catalogState = catalogState,
                            videoProgress = videoProgress,
                            selectedClass = selectedClass,
                            selectedBoard = selectedBoard,
                            selectedLanguage = selectedLanguage,
                            subjectFilterId = args.subjectId,
                            chapterFilterId = args.chapterId,
                            onOpenVideo = { video ->
                                navController.navigate(AppRoute.VideoPlayer(videoId = video.id))
                            }
                        )
                    }

                    composable<AppRoute.VideoPlayer> { entry ->
                        val args = entry.toRoute<AppRoute.VideoPlayer>()
                        val video = catalog.videos.firstOrNull { it.id == args.videoId }
                        val saved = videoProgress.firstOrNull { it.videoId == args.videoId }
                        VideoPlayerScreen(
                            video = video,
                            savedProgress = saved,
                            isPremiumUser = isPremiumUser,
                            onSaveProgress = mainViewModel::saveVideoProgress,
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.QuestionBank> { entry ->
                        val args = entry.toRoute<AppRoute.QuestionBank>()
                        QuestionBankScreen(
                            catalogState = catalogState,
                            isPremiumUser = isPremiumUser,
                            selectedClass = selectedClass,
                            selectedBoard = selectedBoard,
                            selectedLanguage = selectedLanguage,
                            subjectFilterId = args.subjectId,
                            chapterFilterId = args.chapterId,
                            onPracticeRecorded = mainViewModel::recordQuestionPractice,
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) }
                        )
                    }

                    composable<AppRoute.MockTests> {
                        MockTestListScreen(
                            catalogState = catalogState,
                            testAttempts = testAttempts,
                            isPremiumUser = isPremiumUser,
                            selectedClass = selectedClass,
                            selectedBoard = selectedBoard,
                            onStartTest = { test ->
                                navController.navigate(AppRoute.ExamRunner(testId = test.id))
                            },
                            onOpenAttemptResult = { attemptId ->
                                navController.navigate(AppRoute.ExamResult(attemptId = attemptId))
                            },
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) }
                        )
                    }

                    composable<AppRoute.ExamRunner> { entry ->
                        val args = entry.toRoute<AppRoute.ExamRunner>()
                        val test = catalog.mockTests.firstOrNull { it.id == args.testId }
                        MockTestRunnerScreen(
                            test = test,
                            isPremiumUser = isPremiumUser,
                            loadQuestions = mainViewModel::loadMockTestQuestions,
                            onSubmitTest = mainViewModel::submitMockTest,
                            onTestSubmitted = { attemptId ->
                                navController.navigate(AppRoute.ExamResult(attemptId = attemptId)) {
                                    popUpTo(AppRoute.ExamRunner(args.testId)) { inclusive = true }
                                }
                            },
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.ExamResult> { entry ->
                        val args = entry.toRoute<AppRoute.ExamResult>()
                        val attempt = testAttempts.firstOrNull { it.id == args.attemptId }
                        MockTestResultScreen(
                            attempt = attempt,
                            loadQuestions = mainViewModel::loadMockTestQuestions,
                            onDone = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.Performance> {
                        PerformanceScreen(
                            profile = profile,
                            summary = performanceSummary,
                            testAttempts = testAttempts,
                            leaderboard = leaderboard,
                            onToggleLeaderboardOptIn = mainViewModel::toggleLeaderboardOptIn,
                            onOpenAttemptResult = { attemptId ->
                                navController.navigate(AppRoute.ExamResult(attemptId = attemptId))
                            },
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) }
                        )
                    }

                    composable<AppRoute.Profile> {
                        ProfileScreen(
                            profile = profile,
                            bookmarks = bookmarks,
                            offlineNotes = offlineNotes,
                            testAttempts = testAttempts,
                            isAdmin = isAdminVerified,
                            onUpdateAcademicProfile = mainViewModel::updateAcademicProfile,
                            onOpenNote = { noteId ->
                                navController.navigate(AppRoute.NoteDetail(noteId = noteId))
                            },
                            onOpenOfflinePdf = { noteId ->
                                navController.navigate(AppRoute.PdfViewer(noteId = noteId))
                            },
                            onDeleteOfflineNote = mainViewModel::deleteOfflineNote,
                            onOpenAttemptResult = { attemptId ->
                                navController.navigate(AppRoute.ExamResult(attemptId = attemptId))
                            },
                            onOpenSubscription = { navController.navigate(AppRoute.Subscription) },
                            onOpenAdmin = {
                                if (isAdminVerified) navController.navigate(AppRoute.Admin)
                            },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }

                    composable<AppRoute.Subscription> {
                        SubscriptionScreen(
                            profile = profile,
                            plans = mainViewModel.subscriptionPlans,
                            requests = subscriptionRequests,
                            billingNotice = mainViewModel.billingNotice,
                            onRequestUpgrade = mainViewModel::requestPremiumUpgrade,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.Admin> {
                        val adminViewModel: AdminViewModel? = if (isAdminVerified) {
                            viewModel(
                                key = "admin_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        AdminViewModel(CatalogRepository(appContext))
                                    }
                                }
                            )
                        } else null
                        AdminPanelScreen(
                            isAdmin = isAdminVerified,
                            catalogState = catalogState,
                            adminViewModel = adminViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
