package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.model.UiState
import com.example.data.model.VideoLesson
import com.example.data.model.VideoProgress
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.PremiumBadge
import com.example.ui.components.PremiumGateCard
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.viewmodel.CatalogSnapshot
import kotlinx.coroutines.delay

@Composable
fun VideoLecturesScreen(
    catalogState: UiState<CatalogSnapshot>,
    videoProgress: List<VideoProgress>,
    selectedClass: Int,
    selectedBoard: String,
    selectedLanguage: String,
    subjectFilterId: String,
    chapterFilterId: String,
    onOpenVideo: (VideoLesson) -> Unit
) {
    var filterMode by remember { mutableStateOf("All") } // All, Completed, English, Hindi
    val progressByVideo = remember(videoProgress) { videoProgress.associateBy { it.videoId } }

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
                    text = "Video Lectures",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Class $selectedClass • $selectedBoard • Chapter-wise HD Lessons",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Completed", "English", "Hindi").forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            when (catalogState) {
                is UiState.Loading -> item { LoadingStateBox("Loading video lectures...") }
                is UiState.Error -> item { ErrorStateCard(catalogState.message) }
                is UiState.Success -> {
                    val filtered = catalogState.data.videos.filter { v ->
                        val clsMatch = v.classNumber == selectedClass &&
                            (v.board == "Both" || v.board.equals(selectedBoard, true))
                        val subjMatch = subjectFilterId.isBlank() || v.subjectId == subjectFilterId
                        val chapMatch = chapterFilterId.isBlank() || v.chapterId == chapterFilterId
                        val modeMatch = when (filterMode) {
                            "Completed" -> progressByVideo[v.id]?.completed == true
                            "English" -> v.language.equals("English", true)
                            "Hindi" -> v.language.equals("Hindi", true)
                            else -> true
                        }
                        clsMatch && subjMatch && chapMatch && modeMatch
                    }.sortedByDescending { it.language.equals(selectedLanguage, true) }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No video lectures match this filter",
                                subtitle = "Switch language or browse another class/subject."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { video ->
                            val prog = progressByVideo[video.id]
                            VideoLessonRowCard(
                                video = video,
                                progress = prog,
                                onClick = { onOpenVideo(video) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoLessonRowCard(
    video: VideoLesson,
    progress: VideoProgress?,
    onClick: () -> Unit
) {
    val ratio = if (progress != null && progress.durationMs > 0L) {
        (progress.lastPositionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("video_card_${video.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (progress?.completed == true) Icons.Filled.CheckCircle else Icons.Filled.PlayCircle,
                        contentDescription = "Play video",
                        tint = if (progress?.completed == true) EmeraldSuccess else RoyalBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.subjectName} • ${video.instructorName} • ${video.durationSeconds / 60}m • ${video.language}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PremiumBadge(isPremium = video.premium)
            }
            if (ratio > 0f) {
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
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayerScreen(
    video: VideoLesson?,
    savedProgress: VideoProgress?,
    isPremiumUser: Boolean,
    onSaveProgress: (VideoLesson, Long, Long, Boolean) -> Unit,
    onOpenSubscription: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var isFullscreen by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var isCompleted by remember(savedProgress?.completed) { mutableStateOf(savedProgress?.completed == true) }

    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    DisposableEffect(isFullscreen) {
        if (isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    if (video == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Video Lecture") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { p ->
            Box(Modifier.fillMaxSize().padding(p)) {
                EmptyStateCard("Video not found", "Please select another lecture from the catalog.")
            }
        }
        return
    }

    val locked = video.premium && !isPremiumUser
    if (locked) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(video.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    title = "Premium Video Lesson",
                    subtitle = "Unlock all Class ${video.classNumber} HD lectures, speed controls, and resume sync with ARYA Premium.",
                    onUpgradeClick = onOpenSubscription
                )
            }
        }
        return
    }

    val exoPlayer = remember(video.id) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(video.videoUrl))
            prepare()
            val resumeMs = savedProgress?.lastPositionMs ?: 0L
            if (resumeMs > 2000L && (savedProgress?.durationMs ?: 0L) - resumeMs > 4000L) {
                seekTo(resumeMs)
            }
            playWhenReady = false
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    isCompleted = true
                    onSaveProgress(
                        video,
                        exoPlayer.duration.coerceAtLeast(0L),
                        exoPlayer.duration.coerceAtLeast(video.durationSeconds * 1000L),
                        true
                    )
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(video.durationSeconds * 1000L)
            if (pos > 0L) {
                onSaveProgress(video, pos, dur, isCompleted)
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        while (isPlaying) {
            delay(5000L)
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(video.durationSeconds * 1000L)
            onSaveProgress(video, pos, dur, isCompleted)
        }
    }

    if (isFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        keepScreenOn = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { isFullscreen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.FullscreenExit, contentDescription = "Exit fullscreen", tint = CrispWhite)
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(video.subjectName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                .padding(padding)
                .widthIn(max = 920.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            keepScreenOn = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { isFullscreen = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        .minimumInteractiveComponentSize()
                        .testTag("video_fullscreen_button")
                ) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = "Fullscreen", tint = CrispWhite)
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${video.instructorName} • Class ${video.classNumber} • ${video.board} • ${video.language}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Play/Pause + Speed Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("video_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play"
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlaying) "Pause" else "Play")
                    }

                    OutlinedButton(
                        onClick = {
                            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                            val nextIdx = (speeds.indexOf(playbackSpeed) + 1) % speeds.size
                            playbackSpeed = speeds[nextIdx]
                            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("video_speed_button")
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = "Playback speed", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${playbackSpeed}x")
                    }

                    Spacer(Modifier.weight(1f))

                    OutlinedButton(
                        onClick = {
                            isCompleted = true
                            val dur = exoPlayer.duration.coerceAtLeast(video.durationSeconds * 1000L)
                            onSaveProgress(video, exoPlayer.currentPosition.coerceAtLeast(0L), dur, true)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mark_video_complete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Mark lesson complete",
                            tint = if (isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isCompleted) "Completed" else "Complete")
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Lesson Overview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = video.description.ifBlank { "Concept walkthrough for ${video.chapterTitle}." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
