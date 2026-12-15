
package com.jepoyd.jepoymedia.ui.video

import android.content.Context

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

import com.jepoyd.jepoymedia.data.model.Video
import com.jepoyd.jepoymedia.ui.floating.FloatingVideoManager

class VideoPlayerController internal constructor(
    val player: ExoPlayer,
    val isPlaying: State<Boolean>,
    val playbackSpeed: State<Float>,
    private val speedState: MutableState<Float>
) {

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.25f, 4.0f)

        speedState.value = safeSpeed

        player.setPlaybackParameters(
            PlaybackParameters(safeSpeed)
        )
    }

    fun resetPlaybackSpeed() {
        setPlaybackSpeed(1f)
    }
}

@Composable
fun rememberVideoPlayerController(
    context: Context,
    video: Video,
    progressManager: VideoProgressManager
): VideoPlayerController {

    val player = remember(context) {
        FloatingVideoManager.obtainPlayer(context)
    }

    val playingState = remember(player) {
        mutableStateOf(player.isPlaying)
    }

    val speedState = remember(player) {
        mutableStateOf(player.playbackParameters.speed)
    }

    val controller = remember(player) {
        VideoPlayerController(
            player = player,
            isPlaying = playingState,
            playbackSpeed = speedState,
            speedState = speedState
        )
    }

    // Listen for player state changes.
    DisposableEffect(player) {

        val listener = object : Player.Listener {

            override fun onIsPlayingChanged(
                isPlaying: Boolean
            ) {
                playingState.value = isPlaying
            }

            override fun onPlaybackParametersChanged(
                playbackParameters: PlaybackParameters
            ) {
                speedState.value = playbackParameters.speed
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
        }
    }

    // Load the selected video without interrupting
    // the same video when the floating window is active.
    LaunchedEffect(video.id, video.uri) {
    
        progressManager.saveLastPlayedVideo(video.id.toString())

        val currentUri = player.currentMediaItem
            ?.localConfiguration
            ?.uri
            ?.toString()

        val requestedUri = video.uri.toString()

        if (
            currentUri != requestedUri ||
            player.currentMediaItem == null
        ) {

            val savedPosition =
                progressManager.getSavedPosition(
                    video.id.toString()
                )

            player.setMediaItem(
                MediaItem.fromUri(video.uri),
                savedPosition
            )

            player.prepare()
            player.playWhenReady = true
        }

        controller.resetPlaybackSpeed()
    }

    // Keep the player alive while it is being used
    // by the floating video service.
    DisposableEffect(player) {

        onDispose {
            FloatingVideoManager.releasePlayer(player)
        }
    }

    return controller
}
