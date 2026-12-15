
package com.jepoyd.jepoymedia.ui.video

import android.content.ContentUris
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.widget.ImageView

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

import com.jepoyd.jepoymedia.data.model.Video

private val QueueBackground = Color(0xFF1C1727)
private val QueueItemBackground = Color(0xFF292137)
private val QueuePurple = Color(0xFF9B6DFF)
private val QueueText = Color(0xFFF8F5FF)
private val QueueMuted = Color(0xFFAAA2B8)

@Composable
fun VideoPlayingQueuePanel(
    videos: List<Video>,
    currentVideoId: String,
    onVideoSelected: (Video) -> Unit,
    onVideoRemoved: (Video) -> Unit,
    onMoveVideo: (Int, Int) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(
                QueueBackground,
                RoundedCornerShape(
                    topStart = 18.dp,
                    bottomStart = 18.dp
                )
            )
            .padding(12.dp)
    ) {

        // HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = "Now Playing",
                    color = QueueText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${videos.size} videos in queue",
                    color = QueueMuted,
                    fontSize = 12.sp
                )
            }

            Text(
                text = "✕",
                color = QueueText,
                fontSize = 22.sp,
                modifier = Modifier
                    .clickable(
                        onClick = { onClose() }
                    )
                    .padding(8.dp)
            )
        }

        if (videos.isEmpty()) {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "Queue is empty",
                    color = QueueMuted
                )
            }

        } else {

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                itemsIndexed(
                    items = videos,
                    key = { _, video ->
                        video.id.toString()
                    }
                ) { index, video ->

                    val isCurrent =
                        video.id.toString() == currentVideoId

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (isCurrent) {
                                    QueuePurple.copy(alpha = 0.18f)
                                } else {
                                    QueueItemBackground
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(
                                onClick = {
                                    onVideoSelected(video)
                                }
                            )
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // VIDEO THUMBNAIL
                        AndroidView(
                            factory = { viewContext ->

                                ImageView(viewContext).apply {
                                    scaleType =
                                        ImageView.ScaleType.CENTER_CROP
                                }
                            },

                            update = { imageView ->

                                imageView.setImageBitmap(null)

                                try {

                                    val videoId =
                                        video.id.toString().toLong()

                                    val uri =
                                        ContentUris.withAppendedId(
                                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                            videoId
                                        )

                                    val bitmap: Bitmap? =
                                        if (Build.VERSION.SDK_INT >= 29) {

                                            context.contentResolver.loadThumbnail(
                                                uri,
                                                Size(160, 100),
                                                null
                                            )

                                        } else {

                                            MediaStore.Video.Thumbnails.getThumbnail(
                                                context.contentResolver,
                                                videoId,
                                                MediaStore.Video.Thumbnails.MINI_KIND,
                                                null
                                            )
                                        }

                                    imageView.setImageBitmap(bitmap)

                                } catch (_: Exception) {

                                    imageView.setImageBitmap(null)
                                }
                            },

                            modifier = Modifier.size(
                                width = 76.dp,
                                height = 52.dp
                            )
                        )

                        Spacer(
                            modifier = Modifier.width(8.dp)
                        )

                        // VIDEO TITLE
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {

                            Text(
                                text = video.title,
                                color = if (isCurrent) {
                                    QueuePurple
                                } else {
                                    QueueText
                                },
                                fontSize = 13.sp,
                                fontWeight = if (isCurrent) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (isCurrent) {

                                Text(
                                    text = "NOW PLAYING",
                                    color = QueuePurple,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // REORDER CONTROLS
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Text(
                                text = "↑",
                                color = if (index > 0) {
                                    QueueText
                                } else {
                                    QueueMuted.copy(alpha = 0.3f)
                                },
                                fontSize = 18.sp,
                                modifier = Modifier
                                    .clickable(
                                        enabled = index > 0,
                                        onClick = {
                                            onMoveVideo(index, index - 1)
                                        }
                                    )
                                    .padding(horizontal = 6.dp)
                            )

                            Text(
                                text = "↓",
                                color = if (index < videos.lastIndex) {
                                    QueueText
                                } else {
                                    QueueMuted.copy(alpha = 0.3f)
                                },
                                fontSize = 18.sp,
                                modifier = Modifier
                                    .clickable(
                                        enabled = index < videos.lastIndex,
                                        onClick = {
                                            onMoveVideo(index, index + 1)
                                        }
                                    )
                                    .padding(horizontal = 6.dp)
                            )
                        }

                        // REMOVE FROM QUEUE ONLY
                        Text(
                            text = "✕",
                            color = QueueMuted,
                            fontSize = 16.sp,
                            modifier = Modifier
                                .clickable(
                                    enabled = !isCurrent,
                                    onClick = {
                                        onVideoRemoved(video)
                                    }
                                )
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}
