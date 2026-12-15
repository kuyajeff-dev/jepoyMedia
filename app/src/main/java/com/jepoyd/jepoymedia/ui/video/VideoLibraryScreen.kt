
package com.jepoyd.jepoymedia.ui.video

import android.content.Context
import android.app.Activity
import android.os.Build
import android.widget.Toast

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

import com.jepoyd.jepoymedia.data.model.Video
import com.jepoyd.jepoymedia.data.repository.VideoRepository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState

import androidx.compose.material3.FloatingActionButton

import androidx.compose.runtime.snapshotFlow

import androidx.media3.common.MediaItem

import com.jepoyd.jepoymedia.ui.floating.FloatingVideoManager

import kotlinx.coroutines.flow.collect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState

import androidx.compose.material3.FloatingActionButton

import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.media3.common.Player

internal val VideoBackground = Color(0xFF100D18)
internal val VideoSurface = Color(0xFF1C1727)
internal val VideoPurple = Color(0xFF9B6DFF)
internal val VideoWhite = Color(0xFFF8F5FF)
internal val VideoMuted = Color(0xFFAAA2B8)
internal val VideoProgressTrack = Color(0xFF3A3048)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoLibraryScreen(
    onVideoClick: (Video) -> Unit,
    onVideosLoaded: (List<Video>) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var videos by remember {
        mutableStateOf<List<Video>>(emptyList())
    }

    var progressMap by remember {
        mutableStateOf<Map<Long, Float>>(emptyMap())
    }

    var watchedMap by remember {
        mutableStateOf<Map<Long, Long>>(emptyMap())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var refreshKey by remember {
        mutableStateOf(0)
    }

    var renameVideo by remember {
        mutableStateOf<Video?>(null)
    }

    var renameText by remember {
        mutableStateOf("")
    }

    var deleteVideo by remember {
        mutableStateOf<Video?>(null)
    }

    var pendingVideo by remember {
        mutableStateOf<Video?>(null)
    }

    var pendingAction by remember {
        mutableStateOf("")
    }

    var pendingRenameName by remember {
        mutableStateOf("")
    }

    var isGridView by remember {
        mutableStateOf(false)
    }

    // Scroll states.
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    // Floating button visibility.
    var showFloatingButton by remember {
        mutableStateOf(true)
    }

    // Playback progress manager.
    val progressManager = remember(context) {
        VideoProgressManager(context)
    }

    // Refresh when returning to the library.
    DisposableEffect(lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_RESUME) {
                refreshKey++
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Detect scrolling direction.
    LaunchedEffect(isGridView) {

        var previousIndex = 0
        var previousOffset = 0

        showFloatingButton = true

        if (isGridView) {

            snapshotFlow {
                gridState.firstVisibleItemIndex to
                    gridState.firstVisibleItemScrollOffset
            }.collect { (index, offset) ->

                val movingDown =
                    index > previousIndex ||
                    (index == previousIndex && offset > previousOffset)

                val movingUp =
                    index < previousIndex ||
                    (index == previousIndex && offset < previousOffset)

                if (movingDown) {
                    showFloatingButton = false
                } else if (movingUp) {
                    showFloatingButton = true
                }

                previousIndex = index
                previousOffset = offset
            }

        } else {

            snapshotFlow {
                listState.firstVisibleItemIndex to
                    listState.firstVisibleItemScrollOffset
            }.collect { (index, offset) ->

                val movingDown =
                    index > previousIndex ||
                    (index == previousIndex && offset > previousOffset)

                val movingUp =
                    index < previousIndex ||
                    (index == previousIndex && offset < previousOffset)

                if (movingDown) {
                    showFloatingButton = false
                } else if (movingUp) {
                    showFloatingButton = true
                }

                previousIndex = index
                previousOffset = offset
            }
        }
    }

    // Load videos and playback progress.
    LaunchedEffect(refreshKey) {

        isLoading = true

        val loadedVideos = withContext(Dispatchers.IO) {
            VideoRepository.getVideos(context)
        }

        val preferences = context.getSharedPreferences(
            "video_playback_positions",
            Context.MODE_PRIVATE
        )

        val loadedProgress = mutableMapOf<Long, Float>()
        val loadedWatched = mutableMapOf<Long, Long>()

        loadedVideos.forEach { video ->

            val watched = preferences.getLong(
                "video_progress_${video.id}",
                0L
            )

            val duration = preferences.getLong(
                "video_duration_${video.id}",
                video.duration
            )

            val safeWatched = watched.coerceAtLeast(0L)
            val safeDuration = duration.coerceAtLeast(0L)

            val progress = if (safeDuration > 0L) {
                (safeWatched.toFloat() / safeDuration.toFloat())
                    .coerceIn(0f, 1f)
            } else {
                0f
            }

            loadedProgress[video.id] = progress
            loadedWatched[video.id] = safeWatched
        }

        videos = loadedVideos
        progressMap = loadedProgress
        watchedMap = loadedWatched

        onVideosLoaded(loadedVideos)

        isLoading = false
    }

    // Permission launcher for rename and delete.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->

        val selectedVideo = pendingVideo
        val selectedAction = pendingAction
        val newName = pendingRenameName

        if (
            result.resultCode == Activity.RESULT_OK &&
            selectedVideo != null
        ) {

            when (selectedAction) {

                "rename" -> {
                    scope.launch {

                        val success = withContext(Dispatchers.IO) {
                            VideoRepository.renameVideo(
                                context,
                                selectedVideo,
                                newName
                            )
                        }

                        if (success) {
                            refreshKey++

                            Toast.makeText(
                                context,
                                "Video renamed successfully",
                                Toast.LENGTH_SHORT
                            ).show()

                        } else {
                            Toast.makeText(
                                context,
                                "Rename failed. The file was not changed.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                "delete" -> {
                    refreshKey++

                    Toast.makeText(
                        context,
                        "Video deleted",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

        } else {

            Toast.makeText(
                context,
                "Permission was cancelled or denied",
                Toast.LENGTH_SHORT
            ).show()
        }

        pendingVideo = null
        pendingAction = ""
        pendingRenameName = ""
    }

    // Rename video.
    fun performRename(
        video: Video,
        enteredName: String
    ) {

        val originalExtension = video.displayName
            .substringAfterLast('.', "")
            .let {
                if (it.isNotBlank()) ".$it" else ""
            }

        val cleanName = enteredName.trim()

        if (cleanName.isBlank()) return

        val finalName = if (
            originalExtension.isNotEmpty() &&
            !cleanName.endsWith(
                originalExtension,
                ignoreCase = true
            )
        ) {
            cleanName + originalExtension
        } else {
            cleanName
        }

        renameVideo = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            try {

                pendingVideo = video
                pendingAction = "rename"
                pendingRenameName = finalName

                val sender = VideoRepository.createRenameRequest(
                    context,
                    video
                )

                permissionLauncher.launch(
                    IntentSenderRequest.Builder(sender).build()
                )

            } catch (e: Exception) {

                e.printStackTrace()

                pendingVideo = null
                pendingAction = ""
                pendingRenameName = ""

                Toast.makeText(
                    context,
                    "Unable to request rename permission",
                    Toast.LENGTH_LONG
                ).show()
            }

        } else {

            scope.launch {

                val success = withContext(Dispatchers.IO) {
                    VideoRepository.renameVideo(
                        context,
                        video,
                        finalName
                    )
                }

                if (success) {
                    refreshKey++

                    Toast.makeText(
                        context,
                        "Video renamed successfully",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {
                    Toast.makeText(
                        context,
                        "Rename failed",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Delete video.
    fun performDelete(video: Video) {

        deleteVideo = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            try {

                pendingVideo = video
                pendingAction = "delete"

                val sender = VideoRepository.createDeleteRequest(
                    context,
                    video
                )

                permissionLauncher.launch(
                    IntentSenderRequest.Builder(sender).build()
                )

            } catch (e: Exception) {

                e.printStackTrace()

                pendingVideo = null
                pendingAction = ""

                Toast.makeText(
                    context,
                    "Unable to request delete permission",
                    Toast.LENGTH_LONG
                ).show()
            }

        } else {

            scope.launch {

                val success = withContext(Dispatchers.IO) {
                    VideoRepository.deleteVideo(
                        context,
                        video
                    )
                }

                if (success) {
                    refreshKey++

                    Toast.makeText(
                        context,
                        "Video deleted",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {
                    Toast.makeText(
                        context,
                        "Delete failed",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Start floating playback using the last played videos
    val resumeLastVideo: () -> Unit = {
    if (videos.isEmpty()) {
        Toast.makeText(
            context,
            "No videos available",
            Toast.LENGTH_SHORT
        ).show()
    } else {
        val progressManager = VideoProgressManager(context)

        val lastPlayedId =
            progressManager.getLastPlayedVideoId()

        val selectedVideo = videos.firstOrNull {
            it.id.toString() == lastPlayedId
        } ?: videos.first()

        onVideoClick(selectedVideo)
    }
}

    // Main screen.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VideoBackground)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "My Videos",
                color = VideoWhite,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "${videos.size} videos on your device",
                    color = VideoMuted,
                    fontSize = 13.sp
                )

                Row(
                    modifier = Modifier
                        .background(
                            VideoSurface,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    IconButton(
                        onClick = {
                            refreshKey++
                        }
                    ) {
                        Text(
                            text = "↻",
                            color = VideoPurple,
                            fontSize = 24.sp
                        )
                    }

                    IconButton(
                        onClick = {
                            isGridView = !isGridView
                        }
                    ) {
                        Text(
                            text = if (isGridView) "☷" else "▦",
                            color = VideoPurple,
                            fontSize = 21.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when {

                isLoading -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = VideoPurple
                        )
                    }
                }

                videos.isEmpty() -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Text(
                                text = "▶",
                                color = VideoPurple,
                                fontSize = 48.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "No videos found",
                                color = VideoWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Videos stored on your device will appear here.",
                                color = VideoMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                else -> {

                    if (isGridView) {

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            state = gridState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 20.dp)
                        ) {

                            items(
                                items = videos,
                                key = { it.id }
                            ) { video ->

                                VideoGridItem(
                                    video = video,
                                    progress = progressMap[video.id] ?: 0f,
                                    watchedDuration = watchedMap[video.id] ?: 0L,
                                    onClick = {
                                        onVideoClick(video)
                                    },
                                    onRename = {
                                        renameText = video.displayName
                                        renameVideo = video
                                    },
                                    onDelete = {
                                        deleteVideo = video
                                    }
                                )
                            }
                        }

                    } else {

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 20.dp)
                        ) {

                            items(
                                items = videos,
                                key = { it.id }
                            ) { video ->

                                VideoListItem(
                                    video = video,
                                    progress = progressMap[video.id] ?: 0f,
                                    watchedDuration = watchedMap[video.id] ?: 0L,
                                    onClick = {
                                        onVideoClick(video)
                                    },
                                    onRename = {
                                        renameText = video.displayName
                                        renameVideo = video
                                    },
                                    onDelete = {
                                        deleteVideo = video
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated floating play button.
        AnimatedVisibility(
            visible = showFloatingButton &&
                !isLoading &&
                videos.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 18.dp,
                    bottom = 90.dp
                ),
            enter = fadeIn() +
                slideInVertically { it / 2 },
            exit = fadeOut() +
                slideOutVertically { it / 2 }
        ) {

            FloatingActionButton(
                onClick = resumeLastVideo,
                containerColor = VideoPurple,
                contentColor = VideoWhite
            ) {

                Text(
                    text = "▶",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    VideoLibraryDialogs(
        renameVideo = renameVideo,
        renameText = renameText,
        onRenameTextChange = {
            renameText = it
        },
        onRenameDismiss = {
            renameVideo = null
        },
        onRenameConfirm = { video, name ->
            performRename(video, name)
        },
        deleteVideo = deleteVideo,
        onDeleteDismiss = {
            deleteVideo = null
        },
        onDeleteConfirm = { video ->
            performDelete(video)
        }
    )
}
