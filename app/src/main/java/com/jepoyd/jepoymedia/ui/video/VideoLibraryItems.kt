
package com.jepoyd.jepoymedia.ui.video

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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

import com.jepoyd.jepoymedia.data.model.Video

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val VideoItemSurface = Color(0xFF1C1727)
private val VideoItemPurple = Color(0xFF9B6DFF)
private val VideoItemWhite = Color(0xFFF8F5FF)
private val VideoItemMuted = Color(0xFFAAA2B8)
private val VideoItemProgressTrack = Color(0xFF3A3048)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoListItem(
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
internal fun VideoGridItem(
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
