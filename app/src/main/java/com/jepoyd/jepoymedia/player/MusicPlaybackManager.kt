
package com.jepoyd.jepoymedia.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.jepoyd.jepoymedia.R
import com.jepoyd.jepoymedia.data.model.Song
import com.jepoyd.jepoymedia.data.repository.RecentlyPlayedManager

object MusicPlaybackManager {

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private var playlist: List<Song> = emptyList()
    private var appContext: Context? = null

    private val pendingActions =
        mutableListOf<(MediaController) -> Unit>()

    var currentSong by mutableStateOf<Song?>(null)
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var isBuffering by mutableStateOf(false)
        private set

    var durationMs by mutableStateOf(0L)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var isShuffleEnabled by mutableStateOf(false)
        private set

    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF)
        private set

    private fun getArtworkUri(
        context: Context,
        song: Song
    ): Uri {
        return song.artworkUri ?: Uri.parse(
            "android.resource://${context.packageName}/${R.drawable.jepoymedia_fallback}"
        )
    }

    private val playerListener = object : Player.Listener {

        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing

            if (playing) {
                val song = currentSong
                val context = appContext

                if (song != null && context != null) {
                    RecentlyPlayedManager.addSong(
                        context,
                        song.id
                    )
                }
            }
        }

        override fun onPlaybackStateChanged(state: Int) {
            isBuffering = state == Player.STATE_BUFFERING

            val controller = mediaController

            if (state == Player.STATE_READY && controller != null) {
                durationMs = controller.duration.takeIf {
                    it > 0
                } ?: (currentSong?.duration ?: 0L)
            }

            // Restart the playlist when it reaches the end.
            // This allows continuous playback even when Repeat is OFF.
            if (state == Player.STATE_ENDED && controller != null) {
                if (controller.mediaItemCount > 0) {
                    controller.seekTo(0, 0L)
                    controller.play()
                } else {
                    isPlaying = false
                }
            }
        }

        override fun onMediaItemTransition(
            mediaItem: MediaItem?,
            reason: Int
        ) {
            val songId = mediaItem?.mediaId?.toLongOrNull()

            currentSong = playlist.find {
                it.id == songId
            }

            val song = currentSong
            val context = appContext

            if (song != null && context != null) {
                RecentlyPlayedManager.addSong(
                    context,
                    song.id
                )
            }

            val controller = mediaController

            durationMs = controller?.duration?.takeIf {
                it > 0
            } ?: (currentSong?.duration ?: 0L)
        }

        override fun onShuffleModeEnabledChanged(
            shuffleModeEnabled: Boolean
        ) {
            isShuffleEnabled = shuffleModeEnabled
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            this@MusicPlaybackManager.repeatMode = repeatMode
        }

        override fun onPlayerError(
            error: androidx.media3.common.PlaybackException
        ) {
            isPlaying = false
            isBuffering = false
            errorMessage = error.message
                ?: "Unable to play this song."
        }
    }

    private fun connect(
        context: Context,
        action: (MediaController) -> Unit
    ) {
        val existingController = mediaController

        if (existingController != null) {
            action(existingController)
            return
        }

        pendingActions.add(action)

        if (controllerFuture != null) return

        val sessionToken = SessionToken(
            context.applicationContext,
            ComponentName(
                context.applicationContext,
                MusicPlaybackService::class.java
            )
        )

        val future = MediaController.Builder(
            context.applicationContext,
            sessionToken
        ).buildAsync()

        controllerFuture = future

        future.addListener(
            {
                try {
                    val controller = future.get()

                    mediaController = controller
                    controller.addListener(playerListener)

                    isPlaying = controller.isPlaying

                    isBuffering =
                        controller.playbackState == Player.STATE_BUFFERING

                    isShuffleEnabled =
                        controller.shuffleModeEnabled

                    repeatMode = controller.repeatMode

                    val mediaId =
                        controller.currentMediaItem?.mediaId

                    val songId = mediaId?.toLongOrNull()

                    currentSong = playlist.find {
                        it.id == songId
                    }

                    durationMs = controller.duration.takeIf {
                        it > 0
                    } ?: (currentSong?.duration ?: 0L)

                    val actions = pendingActions.toList()
                    pendingActions.clear()

                    actions.forEach { pendingAction ->
                        pendingAction(controller)
                    }

                } catch (exception: Exception) {
                    pendingActions.clear()
                    controllerFuture = null

                    errorMessage = exception.message
                        ?: "Unable to connect to music service."
                }
            },
            context.mainExecutor
        )
    }

    fun playSong(
        context: Context,
        song: Song,
        songs: List<Song>
    ) {
        val appContext = context.applicationContext
        this.appContext = appContext

        playlist = if (songs.any { it.id == song.id }) {
            songs
        } else {
            listOf(song)
        }

        val selectedPlaylist = playlist.toList()

        val startIndex = selectedPlaylist.indexOfFirst {
            it.id == song.id
        }

        errorMessage = null
        currentSong = song
        durationMs = song.duration

        connect(appContext) { controller ->

            val mediaItems = selectedPlaylist.map { item ->

                val artworkUri = getArtworkUri(
                    appContext,
                    item
                )

                MediaItem.Builder()
                    .setMediaId(item.id.toString())
                    .setUri(item.uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setDisplayTitle(item.title)
                            .setArtist(item.artist)
                            .setAlbumTitle(item.album)
                            .setArtworkUri(artworkUri)
                            .build()
                    )
                    .build()
            }

            controller.setMediaItems(
                mediaItems,
                startIndex.coerceAtLeast(0),
                0L
            )

            controller.prepare()
            controller.play()
        }
    }

    fun playPause() {
        mediaController?.let { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                controller.play()
            }
        }
    }

    fun play() {
        mediaController?.play()
    }

    fun pause() {
        mediaController?.pause()
    }

    // Move to the next song.
    // If this is the last song, return to the first song.
    fun next() {
        mediaController?.let { controller ->

            if (controller.mediaItemCount <= 0) return

            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
            } else {
                controller.seekTo(0, 0L)
            }

            controller.play()
        }
    }

    // Previous song behavior.
    fun previous() {
        mediaController?.let { controller ->

            if (controller.currentPosition > 3000L) {
                controller.seekTo(0L)

            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
                controller.play()

            } else if (controller.mediaItemCount > 0) {
                // At the first song: go to the last song.
                val lastIndex = controller.mediaItemCount - 1
                controller.seekTo(lastIndex, 0L)
                controller.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(
            positionMs.coerceAtLeast(0L)
        )
    }

    fun getCurrentPosition(): Long {
        return mediaController?.currentPosition ?: 0L
    }

    fun toggleShuffle() {
        mediaController?.let { controller ->

            controller.shuffleModeEnabled =
                !controller.shuffleModeEnabled

            isShuffleEnabled =
                controller.shuffleModeEnabled
        }
    }

    fun cycleRepeatMode() {
        mediaController?.let { controller ->

            val nextMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF ->
                    Player.REPEAT_MODE_ALL

                Player.REPEAT_MODE_ALL ->
                    Player.REPEAT_MODE_ONE

                else ->
                    Player.REPEAT_MODE_OFF
            }

            controller.repeatMode = nextMode
            repeatMode = nextMode
        }
    }
}
