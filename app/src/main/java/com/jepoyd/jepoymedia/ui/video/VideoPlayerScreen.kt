
package com.jepoyd.jepoymedia.ui.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import android.view.ViewGroup
import android.widget.Toast

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

import androidx.media3.ui.AspectRatioFrameLayout

import com.jepoyd.jepoymedia.data.model.Video
import com.jepoyd.jepoymedia.ui.floating.FloatingVideoManager

import kotlinx.coroutines.delay
import kotlin.math.abs

private val PlayerBackground = Color.Black

@Composable
fun VideoPlayerScreen(
    video: Video,
    onBack: () -> Unit,
    videoList: List<Video>,
    onVideoChange: (Video) -> Unit
) {
    val context = LocalContext.current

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

    // Aspect ratio selection
    var selectedAspectRatio by remember(video.id) {
        mutableStateOf("Fit")
    }

    // Menu states
    var showMenu by remember {
        mutableStateOf(false)
    }

    var showSpeedPanel by remember {
        mutableStateOf(false)
    }

    var showDisplaySettings by remember {
        mutableStateOf(false)
    }

    // Brightness state
    var displayBrightness by remember {
        mutableStateOf(0.5f)
    }

    // Gesture indicator state
    var gestureType by remember {
        mutableStateOf("")
    }

    var gestureValue by remember {
        mutableStateOf(0.5f)
    }

    // Remember original brightness
    val originalWindowBrightness = remember(playerWindow) {
        playerWindow?.attributes?.screenBrightness ?: -1f
    }

    // Restore original brightness
    DisposableEffect(playerWindow) {
        onDispose {
            playerWindow?.let { window ->
                val params = window.attributes
                params.screenBrightness = originalWindowBrightness
                window.attributes = params
            }
        }
    }

    // Apply brightness adjustment
    fun applyBrightness(change: Float) {

        displayBrightness =
            (displayBrightness + change).coerceIn(0f, 1f)

        playerWindow?.let { window ->
            val params = window.attributes
            params.screenBrightness = displayBrightness
            window.attributes = params
        }
    }

    // Reset brightness
    fun resetBrightness() {

        playerWindow?.let { window ->
            val params = window.attributes
            params.screenBrightness = -1f
            window.attributes = params
        }

        displayBrightness = 0.5f
    }

    // Start floating video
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

    // Player lifecycle
    VideoPlayerLifecycle(
        isPlaying = isVideoPlaying
    )

    // Back button handling
    BackHandler {

        if (showDisplaySettings) {
            showDisplaySettings = false

        } else if (showSpeedPanel) {
            showSpeedPanel = false

        } else if (showMenu) {
            showMenu = false

        } else {
            onBack()
        }
    }

    // Save playback progress every second
    LaunchedEffect(video.id, exoPlayer) {

        while (true) {

            delay(1000)

            progressManager.savePlayer(
                videoId = video.id.toString(),
                player = exoPlayer
            )
        }
    }

    // Save progress when leaving or changing video
    DisposableEffect(exoPlayer, video.id) {

        onDispose {
            progressManager.savePlayer(
                videoId = video.id.toString(),
                player = exoPlayer
            )
        }
    }

    // Current playlist position
    val currentIndex = remember(video.id, videoList) {
        videoList.indexOfFirst {
            it.id == video.id
        }
    }

    val hasPrevious = currentIndex > 0

    val hasNext =
        currentIndex >= 0 &&
            currentIndex < videoList.lastIndex

    // Horizontal swipe
    var dragAmount by remember {
        mutableStateOf(0f)
    }

    // Automatically close speed panel
    LaunchedEffect(showSpeedPanel) {

        if (showSpeedPanel) {
            delay(6000)
            showSpeedPanel = false
        }
    }

    // Automatically hide gesture indicator
    LaunchedEffect(gestureType, gestureValue) {

        if (gestureType.isNotEmpty()) {
            delay(900)
            gestureType = ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayerBackground)
            .pointerInput(currentIndex, videoList) {

                detectHorizontalDragGestures(

                    onDragEnd = {

                        if (abs(dragAmount) > 90f) {

                            if (
                                dragAmount < 0f &&
                                hasNext
                            ) {
                                onVideoChange(
                                    videoList[currentIndex + 1]
                                )

                            } else if (
                                dragAmount > 0f &&
                                hasPrevious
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

                    onHorizontalDrag = { _, delta ->
                        dragAmount += delta
                    }
                )
            }
    ) {

        // ----------------------------------------
        // MAIN VIDEO PLAYER
        // ----------------------------------------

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

                    // Register the original video surface.
                    FloatingVideoManager.registerOriginalPlayerView(
                        this
                    )

                    // Floating video button
                    onPictureInPictureClick = {
                        startFloatingVideo()
                    }

                    // Center long press opens speed panel
                    onLongPress = {
                        showSpeedPanel = true
                    }

                    // Continuous playback speed gesture
                    onPlaybackSpeedChange = { speed ->
                        playerController.setPlaybackSpeed(speed)
                    }

                    // Left-side brightness gesture
                    onBrightnessChange = { change ->

                        applyBrightness(change)

                        gestureValue = displayBrightness
                        gestureType = "brightness"
                    }

                    // Right-side volume gesture
                    onVolumeChange = { value ->

                        gestureValue = value
                        gestureType = "volume"
                    }

                    // Gesture indicator
                    onGestureIndicator = { type, value ->

                        gestureType = type

                        if (
                            type == "volume" ||
                            type == "speed"
                        ) {
                            gestureValue = value
                        }
                    }

                    layoutParams =
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                }
            },

            update = { playerView ->

                playerView.player = exoPlayer

                // Keep the original PlayerView registered.
                FloatingVideoManager.registerOriginalPlayerView(
                    playerView
                )

                // Apply selected aspect ratio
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

                // Floating video callback
                playerView.onPictureInPictureClick = {
                    startFloatingVideo()
                }

                // Long press callback
                playerView.onLongPress = {
                    showSpeedPanel = true
                }

                // Playback speed callback
                playerView.onPlaybackSpeedChange = { speed ->
                    playerController.setPlaybackSpeed(speed)
                }

                // Brightness callback
                playerView.onBrightnessChange = { change ->

                    applyBrightness(change)

                    gestureValue = displayBrightness
                    gestureType = "brightness"
                }

                // Volume callback
                playerView.onVolumeChange = { value ->

                    gestureValue = value
                    gestureType = "volume"
                }

                // Gesture indicator callback
                playerView.onGestureIndicator = { type, value ->

                    gestureType = type

                    if (
                        type == "volume" ||
                        type == "speed"
                    ) {
                        gestureValue = value
                    }
                }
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
                    playerController.setPlaybackSpeed(speed)
                },

                onSpeedSelected = { speed ->

                    playerController.setPlaybackSpeed(speed)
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
    }
}

// --------------------------------------------
// FIND ACTIVITY FROM COMPOSE CONTEXT
// --------------------------------------------

private fun findActivity(
    context: Context
): Activity? {

    var currentContext = context

    while (currentContext is ContextWrapper) {

        if (currentContext is Activity) {
            return currentContext
        }

        currentContext = currentContext.baseContext
    }

    return null
}

// --------------------------------------------
// FIND ACTIVITY WINDOW
// --------------------------------------------

private fun findActivityWindow(
    context: Context
): Window? {

    return findActivity(context)?.window
}

