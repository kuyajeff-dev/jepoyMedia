
package com.jepoyd.jepoymedia.ui.video

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.widget.Toast

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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

private val VideoBackground = Color(0xFF100D18)
private val VideoSurface = Color(0xFF1C1727)
private val VideoPurple = Color(0xFF9B6DFF)
private val VideoWhite = Color(0xFFF8F5FF)
private val VideoMuted = Color(0xFFAAA2B8)
private val VideoProgressTrack = Color(0xFF3A3048)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoLibraryScreen(
    onVideoClick: (Video) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    val lifecycleOwner = LocalLifecycleOwner.current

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

    // Refresh video library and playback progress.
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

        isLoading = false
    }

    // Handle Android system permission result.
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

    // Perform the actual rename.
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

    // Perform the actual deletion.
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VideoBackground)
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

                // Single Grid/List toggle button.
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
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = VideoPurple
                    )
                }
            }

            videos.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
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
                        modifier = Modifier.fillMaxSize(),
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
                        modifier = Modifier.fillMaxSize(),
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

    // Rename dialog.
    renameVideo?.let { video ->

        AlertDialog(
            onDismissRequest = {
                renameVideo = null
            },
            containerColor = VideoSurface,
            title = {
                Text(
                    text = "Rename video",
                    color = VideoWhite
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter the new filename:",
                        color = VideoMuted,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = renameText,
                        onValueChange = {
                            renameText = it
                        },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            color = VideoWhite
                        ),
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            focusedBorderColor = VideoPurple,
                            unfocusedBorderColor = VideoMuted,
                            cursorColor = VideoPurple,
                            textColor = VideoWhite
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        performRename(video, renameText)
                    },
                    enabled = renameText.isNotBlank()
                ) {
                    Text(
                        "Rename",
                        color = VideoPurple
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        renameVideo = null
                    }
                ) {
                    Text(
                        "Cancel",
                        color = VideoMuted
                    )
                }
            }
        )
    }

    // Delete confirmation dialog.
    deleteVideo?.let { video ->

        AlertDialog(
            onDismissRequest = {
                deleteVideo = null
            },
            containerColor = VideoSurface,
            title = {
                Text(
                    text = "Delete video?",
                    color = VideoWhite
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${video.displayName}\" from your device?",
                    color = VideoMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        performDelete(video)
                    }
                ) {
                    Text(
                        "Delete",
                        color = Color(0xFFFF6B6B)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteVideo = null
                    }
                ) {
                    Text(
                        "Cancel",
                        color = VideoMuted
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoListItem(
    video: Video,
    progress: Float,
    watchedDuration: Long,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current

    var thumbnail by remember(video.uri) {
        mutableStateOf<Bitmap?>(null)
    }

    var menuExpanded by remember {
        mutableStateOf(false)
    }

    // Load actual video thumbnail.
    LaunchedEffect(video.uri) {

        thumbnail = withContext(Dispatchers.IO) {

            val retriever = MediaMetadataRetriever()

            try {
                retriever.setDataSource(
                    context.applicationContext,
                    video.uri
                )

                retriever.getFrameAtTime(
                    1_000_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: retriever.getFrameAtTime(
                    -1L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )

            } catch (e: Exception) {
                null

            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                VideoSurface,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // Video thumbnail.
        Box(
            modifier = Modifier
                .size(width = 88.dp, height = 68.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF302541)),
            contentAlignment = Alignment.Center
        ) {
            if (thumbnail != null) {

                Image(
                    bitmap = thumbnail!!.asImageBitmap(),
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

            } else {

                Text(
                    text = "▶",
                    color = VideoPurple,
                    fontSize = 28.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(13.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = video.title,
                color = VideoWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = video.folderName,
                color = VideoMuted,
                fontSize = 11.sp,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = formatVideoDuration(video.duration),
                color = VideoPurple,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Playback progress bar.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(VideoProgressTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(
                            progress.coerceIn(0f, 1f)
                        )
                        .fillMaxHeight()
                        .background(
                            VideoPurple,
                            RoundedCornerShape(50)
                        )
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "${formatVideoDuration(watchedDuration)} / ${formatVideoDuration(video.duration)}",
                    color = VideoMuted,
                    fontSize = 10.sp
                )

                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = VideoPurple,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Three-dot menu.
        Box {

            IconButton(
                onClick = {
                    menuExpanded = true
                },
                modifier = Modifier.size(36.dp)
            ) {
                Text(
                    text = "⋮",
                    color = VideoWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = {
                    menuExpanded = false
                },
                modifier = Modifier.background(VideoSurface)
            ) {

                DropdownMenuItem(
                    text = {
                        Text(
                            "Rename",
                            color = VideoWhite
                        )
                    },
                    leadingIcon = {
                        Text(
                            "✎",
                            color = VideoPurple,
                            fontSize = 18.sp
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    }
                )

                DropdownMenuItem(
                    text = {
                        Text(
                            "Delete",
                            color = Color(0xFFFF6B6B)
                        )
                    },
                    leadingIcon = {
                        Text(
                            "✕",
                            color = Color(0xFFFF6B6B),
                            fontSize = 18.sp
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoGridItem(
    video: Video,
    progress: Float,
    watchedDuration: Long,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current

    var thumbnail by remember(video.uri) {
        mutableStateOf<Bitmap?>(null)
    }

    var menuExpanded by remember {
        mutableStateOf(false)
    }

    // Load actual video thumbnail.
    LaunchedEffect(video.uri) {
        thumbnail = withContext(Dispatchers.IO) {

            val retriever = MediaMetadataRetriever()

            try {
                retriever.setDataSource(
                    context.applicationContext,
                    video.uri
                )

                retriever.getFrameAtTime(
                    1_000_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: retriever.getFrameAtTime(
                    -1L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )

            } catch (e: Exception) {
                null

            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                VideoSurface,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(9.dp)
    ) {

        // Thumbnail and duration.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF302541))
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail!!.asImageBitmap(),
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "▶",
                        color = VideoPurple,
                        fontSize = 30.sp
                    )
                }
            }

            // Duration badge.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .background(
                        Color.Black.copy(alpha = 0.75f),
                        RoundedCornerShape(4.dp)
                    )
                    .padding(
                        horizontal = 6.dp,
                        vertical = 3.dp
                    )
            ) {
                Text(
                    text = formatVideoDuration(video.duration),
                    color = Color.White,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        // Video title and menu.
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = video.title,
                color = VideoWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )

            Box {
                IconButton(
                    onClick = {
                        menuExpanded = true
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Text(
                        text = "⋮",
                        color = VideoWhite,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = {
                        menuExpanded = false
                    },
                    modifier = Modifier.background(VideoSurface)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text("Rename", color = VideoWhite)
                        },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                "Delete",
                                color = Color(0xFFFF6B6B)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }

        Text(
            text = video.folderName,
            color = VideoMuted,
            fontSize = 10.sp,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Playback progress bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(VideoProgressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(
                        progress.coerceIn(0f, 1f)
                    )
                    .fillMaxHeight()
                    .background(
                        VideoPurple,
                        RoundedCornerShape(50)
                    )
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = "${(progress * 100).toInt()}% watched",
            color = VideoMuted,
            fontSize = 10.sp
        )
    }
}

private fun formatVideoDuration(duration: Long): String {

    val totalSeconds = duration.coerceAtLeast(0L) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        String.format(
            "%d:%02d:%02d",
            hours,
            minutes,
            seconds
        )
    } else {
        String.format(
            "%02d:%02d",
            minutes,
            seconds
        )
    }
}