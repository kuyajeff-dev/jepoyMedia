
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

    // ------------------------------------------------
    // PICTURE-IN-PICTURE BUTTON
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
    // TOUCH VARIABLES
    // ------------------------------------------------

    private var downX = 0f
    private var downY = 0f
    private var lastY = 0f

    private var lastTapTime = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f

    private var longPressTriggered = false
    private var gestureMode = ""

    private var volumeLevel = 0f
    private var playbackSpeed = 1f

    private var autoAdjustDirection = 0f

    private val minimumSpeed = 0.25f
    private val maximumSpeed = 4.0f

    // ------------------------------------------------
    // CONTINUOUS GESTURE ADJUSTMENT
    // ------------------------------------------------

    private val autoAdjustRunnable = object : Runnable {

        override fun run() {

            if (gestureMode.isEmpty()) {
                return
            }

            if (autoAdjustDirection == 0f) {
                postDelayed(this, 40L)
                return
            }

            when (gestureMode) {

                "brightness" -> {

                    val adjustment =
                        autoAdjustDirection * 0.025f

                    onBrightnessChange?.invoke(adjustment)
                }

                "volume" -> {

                    volumeLevel =
                        (
                            volumeLevel +
                                autoAdjustDirection * 0.025f
                        ).coerceIn(0f, 1f)

                    val maxVolume =
                        audioManager.getStreamMaxVolume(
                            AudioManager.STREAM_MUSIC
                        )

                    val newVolume =
                        (volumeLevel * maxVolume)
                            .roundToInt()
                            .coerceIn(0, maxVolume)

                    audioManager.setStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        newVolume,
                        0
                    )

                    onVolumeChange?.invoke(volumeLevel)
                }

                "speed" -> {

                    playbackSpeed =
                        (
                            playbackSpeed +
                                autoAdjustDirection * 0.025f
                        ).coerceIn(
                            minimumSpeed,
                            maximumSpeed
                        )

                    onPlaybackSpeedChange?.invoke(playbackSpeed)

                    onGestureIndicator?.invoke(
                        "speed",
                        playbackSpeed
                    )
                }
            }

            val indicatorValue =
                when (gestureMode) {
                    "volume" -> volumeLevel
                    "speed" -> playbackSpeed
                    else -> 0f
                }

            if (gestureMode != "speed") {
                onGestureIndicator?.invoke(
                    gestureMode,
                    indicatorValue
                )
            }

            postDelayed(this, 40L)
        }
    }

    // ------------------------------------------------
    // LONG PRESS
    // ------------------------------------------------

    private val longPressRunnable = Runnable {

        if (gestureMode.isEmpty()) {

            longPressTriggered = true

            // Speed overlay opens when the user releases.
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
    // PICTURE-IN-PICTURE BUTTON INSTALLATION
    // ------------------------------------------------

    private fun installPictureInPictureButton() {

        if (pipButton != null) return

        val settingsButton: View? =
            findViewById(androidx.media3.ui.R.id.exo_settings)

        if (settingsButton == null) {

            // Media3 may still be creating its controller.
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

        // Prevent duplicate buttons.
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

        // Use the same dimensions as the Settings button.
        val originalParams = settingsButton.layoutParams

        val newParams = ViewGroup.LayoutParams(
            originalParams.width,
            originalParams.height
        )

        // Insert immediately before Settings.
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
    // TOUCH EVENT HANDLING
    // ------------------------------------------------

    override fun dispatchTouchEvent(
        event: MotionEvent
    ): Boolean {

        // Do not apply video gestures to Media3 controls.
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {

            controllerTouch =
                isTouchOnController(event.x, event.y)
        }

        if (controllerTouch) {

            val result = super.dispatchTouchEvent(event)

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
            // ACTION DOWN
            // ----------------------------------------

            MotionEvent.ACTION_DOWN -> {

                downX = event.x
                downY = event.y
                lastY = event.y

                gestureMode = ""
                longPressTriggered = false
                autoAdjustDirection = 0f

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

                removeCallbacks(longPressRunnable)
                removeCallbacks(autoAdjustRunnable)

                postDelayed(
                    longPressRunnable,
                    500L
                )
            }

            // ----------------------------------------
            // ACTION MOVE
            // ----------------------------------------

            MotionEvent.ACTION_MOVE -> {

                val movedX =
                    abs(event.x - downX)

                val movedY =
                    abs(event.y - downY)

                val isCenterTouch =
                    downX > width * 0.30f &&
                        downX < width * 0.70f

                // Cancel long press when the user moves.
                if (
                    !longPressTriggered &&
                    (movedX > 25f || movedY > 25f)
                ) {
                    removeCallbacks(longPressRunnable)
                }

                // Center long press + vertical movement
                // activates continuous playback speed.
                if (
                    longPressTriggered &&
                    isCenterTouch &&
                    gestureMode.isEmpty() &&
                    movedY > 20f &&
                    movedY > movedX * 1.2f
                ) {

                    gestureMode = "speed"

                    lastY = event.y
                    autoAdjustDirection = 0f

                    removeCallbacks(autoAdjustRunnable)

                    postDelayed(
                        autoAdjustRunnable,
                        40L
                    )

                    onGestureIndicator?.invoke(
                        "speed",
                        playbackSpeed
                    )

                    return true
                }

                // Brightness and volume gestures.
                if (
                    gestureMode.isEmpty() &&
                    !longPressTriggered &&
                    movedY > 35f &&
                    movedY > movedX * 1.2f
                ) {

                    gestureMode =
                        if (downX < width / 2f) {
                            "brightness"
                        } else {
                            "volume"
                        }
                }

                if (gestureMode.isNotEmpty()) {

                    val deltaY =
                        lastY - event.y

                    lastY = event.y

                    if (abs(deltaY) > 0.5f) {

                        autoAdjustDirection =
                            if (deltaY > 0f) {
                                1f
                            } else {
                                -1f
                            }
                    }

                    val viewHeight =
                        height.coerceAtLeast(1).toFloat()

                    when (gestureMode) {

                        "brightness" -> {

                            val change =
                                (deltaY / viewHeight) * 1.5f

                            onBrightnessChange?.invoke(change)
                        }

                        "volume" -> {

                            volumeLevel =
                                (
                                    volumeLevel +
                                        (deltaY / viewHeight) * 1.5f
                                ).coerceIn(0f, 1f)

                            val maxVolume =
                                audioManager.getStreamMaxVolume(
                                    AudioManager.STREAM_MUSIC
                                )

                            val newVolume =
                                (volumeLevel * maxVolume)
                                    .roundToInt()
                                    .coerceIn(0, maxVolume)

                            audioManager.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                newVolume,
                                0
                            )

                            onVolumeChange?.invoke(volumeLevel)
                        }

                        "speed" -> {

                            playbackSpeed =
                                (
                                    playbackSpeed +
                                        (deltaY / viewHeight) * 3f
                                ).coerceIn(
                                    minimumSpeed,
                                    maximumSpeed
                                )

                            onPlaybackSpeedChange?.invoke(playbackSpeed)
                        }
                    }

                    val indicatorValue =
                        when (gestureMode) {
                            "volume" -> volumeLevel
                            "speed" -> playbackSpeed
                            else -> 0f
                        }

                    onGestureIndicator?.invoke(
                        gestureMode,
                        indicatorValue
                    )

                    removeCallbacks(autoAdjustRunnable)

                    postDelayed(
                        autoAdjustRunnable,
                        40L
                    )

                    return true
                }
            }

            // ----------------------------------------
            // ACTION UP
            // ----------------------------------------

            MotionEvent.ACTION_UP -> {

                removeCallbacks(longPressRunnable)
                removeCallbacks(autoAdjustRunnable)

                if (gestureMode.isNotEmpty()) {

                    gestureMode = ""
                    autoAdjustDirection = 0f

                    return true
                }

                // Long press without sliding opens speed panel.
                if (longPressTriggered) {

                    onLongPress?.invoke()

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

                // Double tap to seek 10 seconds.
                if (
                    deltaTime in 1..350 &&
                    deltaX < 60f &&
                    deltaY < 60f
                ) {

                    if (event.x < width / 2f) {

                        val newPosition =
                            (
                                exoPlayer.currentPosition -
                                    10_000L
                            ).coerceAtLeast(0L)

                        exoPlayer.seekTo(newPosition)

                    } else {

                        val newPosition =
                            exoPlayer.currentPosition +
                                10_000L

                        val duration =
                            exoPlayer.duration

                        exoPlayer.seekTo(
                            if (duration > 0L) {
                                newPosition.coerceAtMost(duration)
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

            // ----------------------------------------
            // ACTION CANCEL
            // ----------------------------------------

            MotionEvent.ACTION_CANCEL -> {

                removeCallbacks(longPressRunnable)
                removeCallbacks(autoAdjustRunnable)

                gestureMode = ""
                autoAdjustDirection = 0f
            }
        }

        return super.dispatchTouchEvent(event)
    }
}
