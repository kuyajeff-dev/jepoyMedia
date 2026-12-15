
package com.jepoyd.jepoymedia.ui.video

import android.content.Context
import android.graphics.Color
import android.media.AudioManager
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

import kotlin.math.abs
import kotlin.math.roundToInt

class VideoPlayerGestureView(
    context: Context,
    private val exoPlayer: ExoPlayer
) : PlayerView(context) {

    // ------------------------------------------------
    // CALLBACKS
    // ------------------------------------------------

    var onLongPress: (() -> Unit)? = null

    var onBrightnessChange: ((Float) -> Unit)? = null

    var onVolumeChange: ((Float) -> Unit)? = null

    var onPlaybackSpeedChange: ((Float) -> Unit)? = null

    var onGestureIndicator: ((String, Float) -> Unit)? = null

    var onPictureInPictureClick: (() -> Unit)? = null

    // Direction:
    // -1 = previous video
    //  1 = next video
    var onHorizontalSwipe: ((Int) -> Unit)? = null

    // ------------------------------------------------
    // PIP BUTTON
    // ------------------------------------------------

    private var pipButton: ImageButton? = null
    private var pipInstallAttempts = 0
    private var controllerTouch = false

    // ------------------------------------------------
    // AUDIO
    // ------------------------------------------------

    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE)
            as AudioManager

    // ------------------------------------------------
    // TOUCH STATE
    // ------------------------------------------------

    private var downX = 0f
    private var downY = 0f

    private var lastX = 0f
    private var lastY = 0f

    private var lastTapTime = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f

    private var longPressTriggered = false
    private var gestureMode = ""

    private var volumeLevel = 0f
    private var playbackSpeed = 1f

    private var brightnessValue = 0f

    private var touchHandled = false

    private val minimumSpeed = 0.25f
    private val maximumSpeed = 4.0f

    private val touchSlop = 25f
    private val swipeDistance = 90f

    // ------------------------------------------------
    // SINGLE TAP
    // ------------------------------------------------

    private val singleTapRunnable = Runnable {

        if (!longPressTriggered && gestureMode.isEmpty()) {

            if (isControllerFullyVisible) {
                hideController()
            } else {
                showController()
            }
        }
    }

    // ------------------------------------------------
    // LONG PRESS
    // ------------------------------------------------

    private val longPressRunnable = Runnable {

        if (gestureMode.isEmpty()) {

            longPressTriggered = true

            onGestureIndicator?.invoke(
                "longpress",
                playbackSpeed
            )
        }
    }

    // ------------------------------------------------
    // CONTROLLER TOUCH DETECTION
    // ------------------------------------------------

    private fun isTouchOnController(
        x: Float,
        y: Float
    ): Boolean {

        val controller = findViewById<View>(
            androidx.media3.ui.R.id.exo_controller
        ) ?: return false

        if (!controller.isShown) {
            return false
        }

        val playerLocation = IntArray(2)
        val controllerLocation = IntArray(2)

        getLocationOnScreen(playerLocation)
        controller.getLocationOnScreen(controllerLocation)

        val screenX = playerLocation[0] + x
        val screenY = playerLocation[1] + y

        return (
            screenX >= controllerLocation[0] &&
                screenX <= controllerLocation[0] + controller.width &&
                screenY >= controllerLocation[1] &&
                screenY <= controllerLocation[1] + controller.height
            )
    }

    // ------------------------------------------------
    // PIP BUTTON
    // ------------------------------------------------

    private fun installPictureInPictureButton() {

        if (pipButton != null) return

        val settingsButton: View? =
            findViewById(
                androidx.media3.ui.R.id.exo_settings
            )

        if (settingsButton == null) {

            if (pipInstallAttempts < 10) {

                pipInstallAttempts++

                postDelayed({
                    installPictureInPictureButton()
                }, 300L)
            }

            return
        }

        val parent =
            settingsButton.parent as? ViewGroup
                ?: return

        for (index in 0 until parent.childCount) {

            val child = parent.getChildAt(index)

            if (child.tag == "jepoymedia_pip") {

                pipButton = child as? ImageButton
                return
            }
        }

        val button = ImageButton(context).apply {

            tag = "jepoymedia_pip"

            setImageResource(
                com.jepoyd.jepoymedia.R.drawable.ic_pip
            )

            background =
                settingsButton.background
                    ?.constantState
                    ?.newDrawable()
                    ?.mutate()

            scaleType = ImageView.ScaleType.CENTER

            contentDescription = "Picture in picture"

            isFocusable = true
            isClickable = true

            setColorFilter(Color.WHITE)

            setPadding(
                settingsButton.paddingLeft,
                settingsButton.paddingTop,
                settingsButton.paddingRight,
                settingsButton.paddingBottom
            )

            setOnClickListener {
                onPictureInPictureClick?.invoke()
            }
        }

        val originalParams =
            settingsButton.layoutParams

        val newParams = ViewGroup.LayoutParams(
            originalParams.width,
            originalParams.height
        )

        val settingsIndex =
            parent.indexOfChild(settingsButton)

        parent.addView(
            button,
            settingsIndex,
            newParams
        )

        pipButton = button
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        pipInstallAttempts = 0

        postDelayed({
            installPictureInPictureButton()
        }, 300L)
    }

    // ------------------------------------------------
    // TOUCH HANDLING
    // ------------------------------------------------

    override fun dispatchTouchEvent(
        event: MotionEvent
    ): Boolean {

        // Let Media3 buttons receive their own touches.
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {

            controllerTouch =
                isTouchOnController(
                    event.x,
                    event.y
                )
        }

        if (controllerTouch) {

            val result =
                super.dispatchTouchEvent(event)

            if (
                event.actionMasked == MotionEvent.ACTION_UP ||
                event.actionMasked == MotionEvent.ACTION_CANCEL
            ) {
                controllerTouch = false
            }

            return result
        }

        when (event.actionMasked) {

            // ----------------------------------------
            // DOWN
            // ----------------------------------------

            MotionEvent.ACTION_DOWN -> {

                removeCallbacks(singleTapRunnable)
                removeCallbacks(longPressRunnable)

                downX = event.x
                downY = event.y

                lastX = event.x
                lastY = event.y

                gestureMode = ""
                longPressTriggered = false
                touchHandled = false

                playbackSpeed =
                    exoPlayer.playbackParameters.speed
                        .coerceIn(
                            minimumSpeed,
                            maximumSpeed
                        )

                val maxVolume =
                    audioManager.getStreamMaxVolume(
                        AudioManager.STREAM_MUSIC
                    )

                val currentVolume =
                    audioManager.getStreamVolume(
                        AudioManager.STREAM_MUSIC
                    )

                volumeLevel =
                    if (maxVolume > 0) {
                        currentVolume.toFloat() /
                            maxVolume.toFloat()
                    } else {
                        0f
                    }

                postDelayed(
                    longPressRunnable,
                    500L
                )

                return true
            }

            // ----------------------------------------
            // MOVE
            // ----------------------------------------

            MotionEvent.ACTION_MOVE -> {

                val deltaX =
                    event.x - downX

                val deltaY =
                    event.y - downY

                val movedX = abs(deltaX)
                val movedY = abs(deltaY)

                // Cancel long press after movement.
                if (
                    !longPressTriggered &&
                    (movedX > touchSlop ||
                        movedY > touchSlop)
                ) {
                    removeCallbacks(longPressRunnable)
                }

                // Horizontal swipe:
                // previous / next queue item.
                if (
                    gestureMode.isEmpty() &&
                    movedX > swipeDistance &&
                    movedX > movedY * 1.3f
                ) {

                    gestureMode = "horizontal"

                    removeCallbacks(singleTapRunnable)

                    val direction =
                        if (deltaX < 0f) {
                            1
                        } else {
                            -1
                        }

                    onHorizontalSwipe?.invoke(direction)

                    touchHandled = true

                    return true
                }

                // Vertical gesture classification.
                if (
                    gestureMode.isEmpty() &&
                    movedY > 35f &&
                    movedY > movedX * 1.2f
                ) {

                    gestureMode =
                        when {
                            longPressTriggered &&
                                downX > width * 0.30f &&
                                downX < width * 0.70f -> {
                                "speed"
                            }

                            downX < width / 2f -> {
                                "brightness"
                            }

                            else -> {
                                "volume"
                            }
                        }

                    removeCallbacks(singleTapRunnable)
                }

                if (gestureMode.isNotEmpty()) {

                    val delta =
                        lastY - event.y

                    lastX = event.x
                    lastY = event.y

                    val viewHeight =
                        height.coerceAtLeast(1)
                            .toFloat()

                    when (gestureMode) {

                        // --------------------------------
                        // BRIGHTNESS
                        // --------------------------------

                        "brightness" -> {

                            val change =
                                (delta / viewHeight) * 1.5f

                            brightnessValue =
                                (
                                    brightnessValue +
                                        change
                                ).coerceIn(0f, 1f)

                            onBrightnessChange?.invoke(
                                change
                            )

                            onGestureIndicator?.invoke(
                                "brightness",
                                brightnessValue
                            )
                        }

                        // --------------------------------
                        // VOLUME
                        // --------------------------------

                        "volume" -> {

                            volumeLevel =
                                (
                                    volumeLevel +
                                        (delta / viewHeight) * 1.5f
                                ).coerceIn(0f, 1f)

                            val maxVolume =
                                audioManager.getStreamMaxVolume(
                                    AudioManager.STREAM_MUSIC
                                )

                            val newVolume =
                                (
                                    volumeLevel *
                                        maxVolume
                                    ).roundToInt()
                                        .coerceIn(
                                            0,
                                            maxVolume
                                        )

                            audioManager.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                newVolume,
                                0
                            )

                            onVolumeChange?.invoke(
                                volumeLevel
                            )

                            onGestureIndicator?.invoke(
                                "volume",
                                volumeLevel
                            )
                        }

                        // --------------------------------
                        // PLAYBACK SPEED
                        // --------------------------------

                        "speed" -> {

                            playbackSpeed =
                                (
                                    playbackSpeed +
                                        (delta / viewHeight) * 3f
                                ).coerceIn(
                                    minimumSpeed,
                                    maximumSpeed
                                )

                            onPlaybackSpeedChange?.invoke(
                                playbackSpeed
                            )

                            onGestureIndicator?.invoke(
                                "speed",
                                playbackSpeed
                            )
                        }
                    }

                    touchHandled = true

                    return true
                }
            }

            // ----------------------------------------
            // UP
            // ----------------------------------------

            MotionEvent.ACTION_UP -> {

                removeCallbacks(longPressRunnable)

                // Horizontal or vertical gesture ended.
                if (gestureMode.isNotEmpty()) {

                    gestureMode = ""

                    touchHandled = false

                    return true
                }

                // Long press opens the speed panel.
                if (longPressTriggered) {

                    onLongPress?.invoke()

                    longPressTriggered = false

                    return true
                }

                val now =
                    SystemClock.elapsedRealtime()

                val deltaTime =
                    now - lastTapTime

                val deltaX =
                    abs(event.x - lastTapX)

                val deltaY =
                    abs(event.y - lastTapY)

                // ----------------------------------------
                // DOUBLE TAP
                // ----------------------------------------

                if (
                    deltaTime in 1..350 &&
                    deltaX < 60f &&
                    deltaY < 60f
                ) {

                    removeCallbacks(singleTapRunnable)

                    lastTapTime = 0L

                    when {

                        // Left: rewind 10 seconds.
                        event.x < width * 0.35f -> {

                            val position =
                                (
                                    exoPlayer.currentPosition -
                                        10_000L
                                ).coerceAtLeast(0L)

                            exoPlayer.seekTo(position)

                            onGestureIndicator?.invoke(
                                "rewind",
                                position.toFloat()
                            )
                        }

                        // Right: forward 10 seconds.
                        event.x > width * 0.65f -> {

                            val position =
                                exoPlayer.currentPosition +
                                    10_000L

                            val duration =
                                exoPlayer.duration

                            exoPlayer.seekTo(
                                if (duration > 0L) {
                                    position.coerceAtMost(
                                        duration
                                    )
                                } else {
                                    position
                                }
                            )

                            onGestureIndicator?.invoke(
                                "forward",
                                position.toFloat()
                            )
                        }

                        // Center: play / pause.
                        else -> {

                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                        }
                    }

                    return true
                }

                // ----------------------------------------
                // SINGLE TAP
                // ----------------------------------------

                lastTapTime = now
                lastTapX = event.x
                lastTapY = event.y

                postDelayed(
                    singleTapRunnable,
                    350L
                )

                return true
            }

            // ----------------------------------------
            // CANCEL
            // ----------------------------------------

            MotionEvent.ACTION_CANCEL -> {

                removeCallbacks(singleTapRunnable)
                removeCallbacks(longPressRunnable)

                gestureMode = ""
                longPressTriggered = false
                touchHandled = false

                return true
            }
        }

        return true
    }
}

