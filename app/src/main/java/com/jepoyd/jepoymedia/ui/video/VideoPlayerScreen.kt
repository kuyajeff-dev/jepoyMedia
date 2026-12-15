package com.jepoyd.jepoymedia.ui.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import android.view.ViewGroup
import android.widget.Toast

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

import androidx.media3.ui.AspectRatioFrameLayout

import com.jepoyd.jepoymedia.data.model.Video
import com.jepoyd.jepoymedia.ui.floating.FloatingVideoManager

import kotlinx.coroutines.delay

private val PlayerBackground = Color.Black

@Composable
fun VideoPlayerScreen(
    video: Video,
    onBack: () -> Unit,
    videoList: List<Video>,
    onVideoChange: (Video) -> Unit
) {
    val context = LocalContext.current

    // ----------------------------------------
    // PLAYING QUEUE
    // ----------------------------------------

    val queueVideos = remember {
        mutableStateListOf<Video>().apply {
            addAll(videoList)
        }
    }

    // Synchronize newly loaded library videos.
    // Existing queue order is preserved.
    LaunchedEffect(videoList) {

        if (queueVideos.isEmpty()) {
            queueVideos.addAll(videoList)
        } else {
            videoList.forEach { libraryVideo ->

                val exists = queueVideos.any {
                    it.id == libraryVideo.id
                }

                if (!exists) {
                    queueVideos.add(libraryVideo)
                }
            }
        }

        // Keep the currently playing video in the queue.
        if (queueVideos.none { it.id == video.id }) {
            queueVideos.add(0, video)
        }
    }

    var showQueuePanel by remember {
        mutableStateOf(false)
    }

    fun moveQueueVideo(from: Int, to: Int) {

        if (
            from in queueVideos.indices &&
            to in queueVideos.indices &&
            from != to
        ) {
            val movedVideo = queueVideos.removeAt(from)
            queueVideos.add(to, movedVideo)
        }
    }

    val playerWindow = remember(context) {
        findActivityWindow(context)
    }

    val progressManager = remember(context) {
        VideoProgressManager(context)
    }

    val playerController =
        rememberVideoPlayerController(
            context = context,
            video = video,
            progressManager = progressManager
        )

    val exoPlayer = playerController.player

    val isVideoPlaying =
        playerController.isPlaying.value

    val playbackSpeed =
        playerController.playbackSpeed.value

    // ----------------------------------------
    // ASPECT RATIO
    // ----------------------------------------

    var selectedAspectRatio by remember(video.id) {
        mutableStateOf("Fit")
    }

    // ----------------------------------------
    // MENU STATES
    // ----------------------------------------

    var showMenu by remember {
        mutableStateOf(false)
    }

    var showSpeedPanel by remember {
        mutableStateOf(false)
    }

    var showDisplaySettings by remember {
        mutableStateOf(false)
    }

    // ----------------------------------------
    // BRIGHTNESS
    // ----------------------------------------

    var displayBrightness by remember {
        mutableStateOf(0.5f)
    }

    // ----------------------------------------
    // GESTURE INDICATOR
    // ----------------------------------------

    var gestureType by remember {
        mutableStateOf("")
    }

    var gestureValue by remember {
        mutableStateOf(0.5f)
    }

    // Remember original brightness.
    val originalWindowBrightness = remember(playerWindow) {
        playerWindow?.attributes?.screenBrightness ?: -1f
    }

    // Restore original brightness.
    DisposableEffect(playerWindow) {

        onDispose {
            playerWindow?.let { window ->

                val params = window.attributes

                params.screenBrightness =
                    originalWindowBrightness

                window.attributes = params
            }
        }
    }

    // ----------------------------------------
    // APPLY BRIGHTNESS
    // ----------------------------------------

    fun applyBrightness(change: Float) {

        displayBrightness =
            (displayBrightness + change).coerceIn(0f, 1f)

        playerWindow?.let { window ->

            val params = window.attributes

            params.screenBrightness =
                displayBrightness

            window.attributes = params
        }
    }

    // ----------------------------------------
    // RESET BRIGHTNESS
    // ----------------------------------------

    fun resetBrightness() {

        playerWindow?.let { window ->

            val params = window.attributes

            params.screenBrightness = -1f

            window.attributes = params
        }

        displayBrightness = 0.5f
    }

    // ----------------------------------------
    // START FLOATING VIDEO
    // ----------------------------------------

    fun startFloatingVideo() {

        val activity = findActivity(context)

        if (activity == null) {

            Toast.makeText(
                context,
                "Unable to access the current activity",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val started =
            FloatingVideoManager.startFloating(
                activity = activity,
                player = exoPlayer
            )

        if (!started) {

            Toast.makeText(
                context,
                "Allow JepoyMedia to display over other apps. Return to the player and tap the floating button again.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ----------------------------------------
    // PLAYER LIFECYCLE
    // ----------------------------------------

    VideoPlayerLifecycle(
        isPlaying = isVideoPlaying
    )

    // ----------------------------------------
    // BACK BUTTON HANDLING
    // ----------------------------------------

    BackHandler {

        when {

            showQueuePanel -> {
                showQueuePanel = false
            }

            showDisplaySettings -> {
                showDisplaySettings = false
            }

            showSpeedPanel -> {
                showSpeedPanel = false
            }

            showMenu -> {
                showMenu = false
            }

            else -> {
                onBack()
            }
        }
    }

    // ----------------------------------------
    // SAVE PLAYBACK PROGRESS
    // ----------------------------------------

    LaunchedEffect(video.id, exoPlayer) {

        while (true) {

            delay(1000)

            progressManager.savePlayer(
                videoId = video.id.toString(),
                player = exoPlayer
            )
        }
    }

    // Save progress when leaving or changing video.
    DisposableEffect(exoPlayer, video.id) {

        onDispose {

            progressManager.savePlayer(
                videoId = video.id.toString(),
                player = exoPlayer
            )
        }
    }

    // ----------------------------------------
    // CURRENT QUEUE POSITION
    // ----------------------------------------

    val currentIndex = queueVideos.indexOfFirst {
        it.id == video.id
    }

    /*
     * Gesture direction:
     *
     * -1 = previous video
     *  1 = next video
     *
     * The gesture view calls this callback after
     * detecting a horizontal swipe.
     */

    val handleQueueSwipe: (Int) -> Unit = { direction ->

        val nextIndex = currentIndex + direction

        if (
            currentIndex >= 0 &&
            nextIndex in queueVideos.indices
        ) {
            onVideoChange(
                queueVideos[nextIndex]
            )
        }
    }

    // ----------------------------------------
    // AUTO CLOSE SPEED PANEL
    // ----------------------------------------

    LaunchedEffect(showSpeedPanel) {

        if (showSpeedPanel) {

            delay(6000)

            showSpeedPanel = false
        }
    }

    // ----------------------------------------
    // AUTO HIDE GESTURE INDICATOR
    // ----------------------------------------

    LaunchedEffect(gestureType, gestureValue) {

        if (gestureType.isNotEmpty()) {

            delay(900)

            gestureType = ""
        }
    }

    // ----------------------------------------
    // MAIN PLAYER
    // ----------------------------------------

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayerBackground)
    ) {

        AndroidView(

            factory = { viewContext ->

                VideoPlayerGestureView(
                    context = viewContext,
                    exoPlayer = exoPlayer
                ).apply {

                    player = exoPlayer

                    useController = true
                    controllerAutoShow = true

                    resizeMode =
                        AspectRatioFrameLayout.RESIZE_MODE_FIT

                    FloatingVideoManager.registerOriginalPlayerView(
                        this
                    )

                    // --------------------------------
                    // FLOATING VIDEO / PIP
                    // --------------------------------

                    onPictureInPictureClick = {
                        startFloatingVideo()
                    }

                    // --------------------------------
                    // LONG PRESS
                    // --------------------------------

                    onLongPress = {
                        showSpeedPanel = true
                    }

                    // --------------------------------
                    // PLAYBACK SPEED
                    // --------------------------------

                    onPlaybackSpeedChange = { speed ->

                        playerController.setPlaybackSpeed(
                            speed
                        )
                    }

                    // --------------------------------
                    // BRIGHTNESS GESTURE
                    // --------------------------------

                    onBrightnessChange = { change ->

                        applyBrightness(change)

                        gestureValue =
                            displayBrightness

                        gestureType = "brightness"
                    }

                    // --------------------------------
                    // VOLUME GESTURE
                    // --------------------------------

                    onVolumeChange = { value ->

                        gestureValue = value

                        gestureType = "volume"
                    }

                    // --------------------------------
                    // GESTURE INDICATOR
                    // --------------------------------

                    onGestureIndicator = { type, value ->

                        gestureType = type

                        if (
                            type == "volume" ||
                            type == "speed"
                        ) {
                            gestureValue = value
                        }
                    }

                    // --------------------------------
                    // HORIZONTAL QUEUE SWIPE
                    // --------------------------------

                    onHorizontalSwipe = handleQueueSwipe

                    // --------------------------------
                    // VIEW SIZE
                    // --------------------------------

                    layoutParams =
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                }
            },

            update = { playerView ->

                playerView.player = exoPlayer

                FloatingVideoManager.registerOriginalPlayerView(
                    playerView
                )

                // --------------------------------
                // ASPECT RATIO
                // --------------------------------

                playerView.resizeMode =
                    when (selectedAspectRatio) {

                        "Fit" ->
                            AspectRatioFrameLayout.RESIZE_MODE_FIT

                        "Fill" ->
                            AspectRatioFrameLayout.RESIZE_MODE_FILL

                        "Zoom" ->
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM

                        "Stretch" ->
                            AspectRatioFrameLayout.RESIZE_MODE_FILL

                        else ->
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }

                // --------------------------------
                // FLOATING VIDEO / PIP
                // --------------------------------

                playerView.onPictureInPictureClick = {
                    startFloatingVideo()
                }

                // --------------------------------
                // LONG PRESS
                // --------------------------------

                playerView.onLongPress = {
                    showSpeedPanel = true
                }

                // --------------------------------
                // PLAYBACK SPEED
                // --------------------------------

                playerView.onPlaybackSpeedChange = { speed ->

                    playerController.setPlaybackSpeed(
                        speed
                    )
                }

                // --------------------------------
                // BRIGHTNESS GESTURE
                // --------------------------------

                playerView.onBrightnessChange = { change ->

                    applyBrightness(change)

                    gestureValue =
                        displayBrightness

                    gestureType = "brightness"
                }

                // --------------------------------
                // VOLUME GESTURE
                // --------------------------------

                playerView.onVolumeChange = { value ->

                    gestureValue = value

                    gestureType = "volume"
                }

                // --------------------------------
                // GESTURE INDICATOR
                // --------------------------------

                playerView.onGestureIndicator = { type, value ->

                    gestureType = type

                    if (
                        type == "volume" ||
                        type == "speed"
                    ) {
                        gestureValue = value
                    }
                }

                // --------------------------------
                // HORIZONTAL QUEUE SWIPE
                // --------------------------------

                playerView.onHorizontalSwipe =
                    handleQueueSwipe
            },

            modifier = Modifier.fillMaxSize()
        )

        // ----------------------------------------
        // BRIGHTNESS AND VOLUME INDICATOR
        // ----------------------------------------

        if (gestureType.isNotEmpty()) {

            VideoGestureIndicator(
                gestureType = gestureType,
                value = gestureValue,

                modifier = Modifier
                    .align(
                        if (gestureType == "brightness") {
                            Alignment.CenterStart
                        } else {
                            Alignment.CenterEnd
                        }
                    )
                    .padding(horizontal = 24.dp)
            )
        }

        // ----------------------------------------
        // PLAYBACK SPEED OVERLAY
        // ----------------------------------------

        if (showSpeedPanel) {

            PlaybackSpeedOverlay(
                playbackSpeed = playbackSpeed,

                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp),

                onSpeedChange = { speed ->

                    playerController.setPlaybackSpeed(
                        speed
                    )
                },

                onSpeedSelected = { speed ->

                    playerController.setPlaybackSpeed(
                        speed
                    )

                    showSpeedPanel = false
                }
            )
        }

        // ----------------------------------------
        // PLAYER HEADER AND THREE-DOT MENU
        // ----------------------------------------

        VideoPlayerHeader(
            title = video.title,

            showMenu = showMenu,

            onBack = onBack,

            onMenuClick = {
                showMenu = true
            },

            onMenuDismiss = {
                showMenu = false
            },

            onPlaybackSpeed = {

                showMenu = false

                showSpeedPanel = true
            },

            onNormalSpeed = {

                playerController.resetPlaybackSpeed()

                showMenu = false
            },

            selectedAspectRatio = selectedAspectRatio,

            onAspectRatio = { selected ->

                selectedAspectRatio = selected

                showMenu = false
            },

            onAction = { action ->

                when (action) {

                    "Playing Queue" -> {

                        showMenu = false

                        showQueuePanel = true
                    }

                    "Display Settings" -> {

                        showMenu = false

                        showDisplaySettings = true
                    }
                }
            }
        )

        // ----------------------------------------
        // DISPLAY SETTINGS PANEL
        // ----------------------------------------

        if (showDisplaySettings) {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000)),

                contentAlignment = Alignment.Center
            ) {

                VideoDisplaySettings(
                    brightness = displayBrightness,

                    onBrightnessChange = { value ->

                        displayBrightness =
                            value.coerceIn(0f, 1f)

                        playerWindow?.let { window ->

                            val params = window.attributes

                            params.screenBrightness =
                                displayBrightness

                            window.attributes = params
                        }
                    },

                    onResetBrightness = {
                        resetBrightness()
                    },

                    onClose = {
                        showDisplaySettings = false
                    }
                )
            }
        }

        // ----------------------------------------
        // PLAYING QUEUE PANEL
        // ----------------------------------------

        if (showQueuePanel) {

            // Dark background overlay.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable {
                        showQueuePanel = false
                    }
            )

            // Queue panel.
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterEnd
            ) {

                VideoPlayingQueuePanel(
                    videos = queueVideos.toList(),

                    currentVideoId = video.id.toString(),

                    onVideoSelected = { selectedVideo ->

                        showQueuePanel = false

                        onVideoChange(selectedVideo)
                    },

                    onVideoRemoved = { removedVideo ->

                        if (removedVideo.id != video.id) {

                            queueVideos.removeAll {
                                it.id == removedVideo.id
                            }
                        }
                    },

                    onMoveVideo = { from, to ->

                        moveQueueVideo(from, to)
                    },

                    onClose = {
                        showQueuePanel = false
                    }
                )
            }
        }
    }
}

// --------------------------------------------
// FIND ACTIVITY WINDOW
// --------------------------------------------

private fun findActivityWindow(
    context: Context
): Window? {

    return findActivity(context)?.window
}