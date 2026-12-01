
package com.jepoyd.jepoymedia.ui.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewGroup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

import com.jepoyd.jepoymedia.data.model.Video

import kotlinx.coroutines.delay
import kotlin.math.abs

private val PlayerBackground = Color.Black

private fun Context.findActivity(): Activity? {
    var currentContext = this

    while (currentContext is ContextWrapper) {
        if (currentContext is Activity) {
            return currentContext
        }

        currentContext = currentContext.baseContext
    }

    return currentContext as? Activity
}

@Composable
fun VideoPlayerScreen(
    video: Video,
    onBack: () -> Unit,
    videoList: List<Video>,
    onVideoChange: (Video) -> Unit
) {
    val context = LocalContext.current

    val activity = remember(context) {
        context.findActivity()
    }

    val previousOrientation = remember(activity) {
        activity?.requestedOrientation
            ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    DisposableEffect(activity) {
        val window = activity?.window

        activity?.requestedOrientation =
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        if (window != null) {
            val controller =
                WindowCompat.getInsetsController(
                    window,
                    window.decorView
                )

            controller.hide(
                WindowInsetsCompat.Type.systemBars()
            )

            controller.systemBarsBehavior =
                WindowInsetsControllerCompat
                    .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        onDispose {
            activity?.requestedOrientation = previousOrientation

            if (window != null) {
                WindowCompat.getInsetsController(
                    window,
                    window.decorView
                ).show(
                    WindowInsetsCompat.Type.systemBars()
                )
            }
        }
    }

    BackHandler {
        onBack()
    }

    // ExoPlayer instance.
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

    // Persistent playback and progress storage.
    val playbackPreferences = remember(context) {
        context.getSharedPreferences(
            "video_playback_positions",
            Context.MODE_PRIVATE
        )
    }

    val positionKey = "video_position_${video.id}"
    val progressKey = "video_progress_${video.id}"
    val durationKey = "video_duration_${video.id}"

    // Load video and restore its saved playback position.
    LaunchedEffect(video.id, video.uri) {

        val savedPosition = playbackPreferences.getLong(
            positionKey,
            0L
        )

        exoPlayer.setMediaItem(
            MediaItem.fromUri(video.uri),
            savedPosition
        )

        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Automatically save watch progress every second.
    LaunchedEffect(video.id) {

        while (true) {

            delay(1000)

            val currentPosition = exoPlayer.currentPosition
            val duration = exoPlayer.duration

            if (
                duration > 0L &&
                currentPosition > 0L
            ) {

                val editor = playbackPreferences.edit()

                // Save total video duration.
                editor.putLong(
                    durationKey,
                    duration
                )

                if (
                    currentPosition >= duration - 1000L
                ) {

                    // Finished video: retain 100% progress.
                    editor.putLong(
                        progressKey,
                        duration
                    )

                    // Reopen finished video from beginning.
                    editor.remove(positionKey)

                } else {

                    // Save watched progress.
                    editor.putLong(
                        progressKey,
                        currentPosition.coerceAtMost(duration)
                    )

                    // Save resume position.
                    editor.putLong(
                        positionKey,
                        currentPosition
                    )
                }

                editor.apply()
            }
        }
    }

    // Save final playback progress when switching or leaving.
    DisposableEffect(exoPlayer, video.id) {

        onDispose {

            val currentPosition = exoPlayer.currentPosition
            val duration = exoPlayer.duration

            if (
                duration > 0L &&
                currentPosition > 0L
            ) {

                val editor = playbackPreferences.edit()

                editor.putLong(
                    durationKey,
                    duration
                )

                if (
                    currentPosition >= duration - 1000L
                ) {

                    // Preserve completed progress.
                    editor.putLong(
                        progressKey,
                        duration
                    )

                    editor.remove(positionKey)

                } else {

                    editor.putLong(
                        progressKey,
                        currentPosition.coerceAtMost(duration)
                    )

                    editor.putLong(
                        positionKey,
                        currentPosition
                    )
                }

                editor.apply()
            }
        }
    }

    // Release ExoPlayer when leaving the player screen.
    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    // Previous and next video information.
    val currentIndex = remember(video.id, videoList) {
        videoList.indexOfFirst { it.id == video.id }
    }

    val hasPrevious = currentIndex > 0

    val hasNext = currentIndex >= 0 &&
        currentIndex < videoList.lastIndex

    var dragAmount by remember {
        mutableStateOf(0f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayerBackground)

            // Swipe left/right to change videos.
            .pointerInput(currentIndex, videoList) {

                detectHorizontalDragGestures(
                    onDragEnd = {

                        if (abs(dragAmount) > 90f) {

                            if (dragAmount < 0f && hasNext) {

                                onVideoChange(
                                    videoList[currentIndex + 1]
                                )

                            } else if (
                                dragAmount > 0f && hasPrevious
                            ) {

                                onVideoChange(
                                    videoList[currentIndex - 1]
                                )
                            }
                        }

                        dragAmount = 0f
                    },
                    onDragCancel = {
                        dragAmount = 0f
                    },
                    onHorizontalDrag = { _, dragDelta ->
                        dragAmount += dragDelta
                    }
                )
            }
    ) {

        // Video player with double-tap seeking.
        AndroidView(
            factory = { viewContext: Context ->

                object : PlayerView(viewContext) {

                    private var lastTapTime = 0L
                    private var lastTapX = 0f
                    private var lastTapY = 0f

                    override fun dispatchTouchEvent(
                        event: MotionEvent
                    ): Boolean {

                        if (
                            event.action == MotionEvent.ACTION_UP
                        ) {

                            val now =
                                SystemClock.elapsedRealtime()

                            val deltaTime =
                                now - lastTapTime

                            val deltaX =
                                abs(event.x - lastTapX)

                            val deltaY =
                                abs(event.y - lastTapY)

                            if (
                                deltaTime in 1..350 &&
                                deltaX < 60f &&
                                deltaY < 60f
                            ) {

                                if (event.x < width / 2f) {

                                    // Double-tap left: rewind 10 seconds.
                                    val newPosition =
                                        (
                                            exoPlayer.currentPosition -
                                                10_000L
                                        ).coerceAtLeast(0L)

                                    exoPlayer.seekTo(newPosition)

                                } else {

                                    // Double-tap right: forward 10 seconds.
                                    val newPosition =
                                        exoPlayer.currentPosition +
                                            10_000L

                                    val duration =
                                        exoPlayer.duration

                                    exoPlayer.seekTo(
                                        if (duration > 0L) {
                                            newPosition.coerceAtMost(
                                                duration
                                            )
                                        } else {
                                            newPosition
                                        }
                                    )
                                }

                                lastTapTime = 0L

                                return true
                            }

                            lastTapTime = now
                            lastTapX = event.x
                            lastTapY = event.y
                        }

                        return super.dispatchTouchEvent(event)
                    }
                }.apply {

                    player = exoPlayer
                    useController = true
                    controllerAutoShow = true

                    resizeMode =
                        AspectRatioFrameLayout.RESIZE_MODE_FIT

                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                playerView.player = exoPlayer
            },
            modifier = Modifier.fillMaxSize()
        )

        // Video title and back button.
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(Color(0x99000000))
                .padding(
                    horizontal = 12.dp,
                    vertical = 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF292137))
                    .clickable {
                        onBack()
                    },
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "‹",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = "NOW PLAYING",
                    color = Color(0xFFB99AFF),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
