
package com.jepoyd.jepoymedia.ui.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

import com.jepoyd.jepoymedia.MainActivity

import kotlin.math.abs

class FloatingVideoService : Service() {

    companion object {
        const val ACTION_START =
            "com.jepoyd.jepoymedia.FLOATING_START"

        const val ACTION_STOP =
            "com.jepoyd.jepoymedia.FLOATING_STOP"

        private const val CHANNEL_ID =
            "floating_video_channel"

        private const val NOTIFICATION_ID = 2401

        private const val WINDOW_WIDTH_RATIO = 0.40f
    }

    private var windowManager: WindowManager? = null
    private var floatingRoot: FrameLayout? = null
    private var floatingPlayerView: PlayerView? = null
    private var player: ExoPlayer? = null

    private var windowParams: WindowManager.LayoutParams? = null

    private var isDragging = false

    private val touchSlop by lazy {
        ViewConfiguration.get(this).scaledTouchSlop
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_STOP -> {
                closeFloatingVideo()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                startForegroundNotification()

                player = FloatingVideoManager.currentPlayer

                if (player == null) {
                    FloatingVideoManager.finishFloating()
                    stopForeground(true)
                    stopSelf()
                    return START_NOT_STICKY
                }

                showFloatingWindow()
            }
        }

        return START_NOT_STICKY
    }

    // --------------------------------------------
    // FOREGROUND NOTIFICATION
    // --------------------------------------------

    private fun startForegroundNotification() {

        createNotificationChannel()

        val openIntent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val openPendingIntent = PendingIntent.getActivity(
            this,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(
            this,
            FloatingVideoService::class.java
        ).apply {
            action = ACTION_STOP
        }

        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }

        val notification = builder
            .setContentTitle("JepoyMedia")
            .setContentText("Floating video is playing")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Close video",
                stopPendingIntent
            )
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(
                NOTIFICATION_ID,
                notification
            )
        }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Floating Video",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager =
                getSystemService(
                    Context.NOTIFICATION_SERVICE
                ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    // --------------------------------------------
    // FLOATING WINDOW
    // --------------------------------------------

    private fun showFloatingWindow() {

        if (floatingRoot != null) return

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !android.provider.Settings.canDrawOverlays(this)
        ) {
            Toast.makeText(
                this,
                "Allow display over other apps first",
                Toast.LENGTH_LONG
            ).show()

            FloatingVideoManager.finishFloating()
            stopForeground(true)
            stopSelf()
            return
        }

        try {

            windowManager =
                getSystemService(WINDOW_SERVICE) as WindowManager

            val screenWidth =
                resources.displayMetrics.widthPixels

            val screenHeight =
                resources.displayMetrics.heightPixels

            val width =
                (screenWidth * WINDOW_WIDTH_RATIO).toInt()

            val height =
                (width * 9f / 16f).toInt()

            val root = FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                clipToOutline = true
                elevation = dp(8).toFloat()
            }

            // VIDEO
            val videoView = PlayerView(this).apply {
                player = this@FloatingVideoService.player
                useController = true
                controllerAutoShow = false
                controllerHideOnTouch = true
                resizeMode =
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                setBackgroundColor(Color.BLACK)
            }

            val videoParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            root.addView(videoView, videoParams)

            // FLOATING CONTROLS
            val controls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(3), dp(3), dp(3), dp(3))
                background = roundedBackground(
                    0x99000000.toInt(),
                    22
                )
            }

            val returnButton = createControlButton("↗")
            val closeButton = createControlButton("×")

            controls.addView(
                returnButton,
                LinearLayout.LayoutParams(
                    dp(36),
                    dp(36)
                )
            )

            controls.addView(
                closeButton,
                LinearLayout.LayoutParams(
                    dp(36),
                    dp(36)
                )
            )

            val controlsParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply {
                topMargin = dp(7)
                marginEnd = dp(7)
            }

            root.addView(controls, controlsParams)

            returnButton.setOnClickListener {
                returnToApp()
            }

            closeButton.setOnClickListener {
                closeFloatingVideo()
            }

            // WINDOW POSITION
            val params = WindowManager.LayoutParams(
                width,
                height,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {

                gravity = Gravity.TOP or Gravity.START

                x = (screenWidth - width - dp(12)).coerceAtLeast(0)

                y = dp(120).coerceAtMost(
                    (screenHeight - height).coerceAtLeast(0)
                )
            }

            windowParams = params
            floatingRoot = root
            floatingPlayerView = videoView

            windowManager?.addView(root, params)

            // ENABLE TOUCH-AND-DRAG ON THE VIDEO
            makeWindowDraggable(videoView)

            // SHOW HOME SCREEN
            openHomeScreen()

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Unable to create floating window: ${e.message}",
                Toast.LENGTH_LONG
            ).show()

            removeFloatingWindow()
            FloatingVideoManager.finishFloating()
            stopForeground(true)
            stopSelf()
        }
    }

    // --------------------------------------------
    // DRAG WINDOW WHILE PRESERVING PLAYER TAPS
    // --------------------------------------------

    private fun makeWindowDraggable(dragView: View) {

        var initialX = 0
        var initialY = 0

        var initialTouchX = 0f
        var initialTouchY = 0f

        dragView.setOnTouchListener { view, event ->

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {

                    val params = windowParams

                    if (params != null) {
                        initialX = params.x
                        initialY = params.y
                    }

                    initialTouchX = event.rawX
                    initialTouchY = event.rawY

                    isDragging = false

                    // Let PlayerView receive normal taps.
                    view.parent?.requestDisallowInterceptTouchEvent(
                        false
                    )

                    false
                }

                MotionEvent.ACTION_MOVE -> {

                    val deltaX =
                        event.rawX - initialTouchX

                    val deltaY =
                        event.rawY - initialTouchY

                    if (
                        !isDragging &&
                        (
                            abs(deltaX) > touchSlop ||
                            abs(deltaY) > touchSlop
                        )
                    ) {
                        isDragging = true

                        // Once dragging starts, take control
                        // of the gesture from PlayerView.
                        view.parent?.requestDisallowInterceptTouchEvent(
                            true
                        )
                    }

                    if (isDragging) {

                        val params = windowParams
                        val root = floatingRoot
                        val manager = windowManager

                        if (
                            params != null &&
                            root != null &&
                            manager != null
                        ) {

                            val screenWidth =
                                resources.displayMetrics.widthPixels

                            val screenHeight =
                                resources.displayMetrics.heightPixels

                            val newX =
                                initialX + deltaX.toInt()

                            val newY =
                                initialY + deltaY.toInt()

                            val maxX =
                                (screenWidth - root.width)
                                    .coerceAtLeast(0)

                            val maxY =
                                (screenHeight - root.height)
                                    .coerceAtLeast(0)

                            params.x =
                                newX.coerceIn(0, maxX)

                            params.y =
                                newY.coerceIn(0, maxY)

                            try {
                                manager.updateViewLayout(
                                    root,
                                    params
                                )
                            } catch (_: Exception) {
                            }
                        }

                        true

                    } else {
                        false
                    }
                }

                MotionEvent.ACTION_UP -> {

                    val wasDragging = isDragging
                    isDragging = false

                    wasDragging
                }

                MotionEvent.ACTION_CANCEL -> {

                    val wasDragging = isDragging
                    isDragging = false

                    wasDragging
                }

                else -> false
            }
        }
    }

    // --------------------------------------------
    // FLOATING CONTROL BUTTONS
    // --------------------------------------------

    private fun createControlButton(
        label: String
    ): TextView {

        return TextView(this).apply {
            text = label
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = true
            isFocusable = true
        }
    }

    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    // --------------------------------------------
    // SHOW HOME SCREEN
    // --------------------------------------------

    private fun openHomeScreen() {

        try {
            val homeIntent = Intent(
                Intent.ACTION_MAIN
            ).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            startActivity(homeIntent)

        } catch (_: Exception) {
        }
    }

    // --------------------------------------------
    // RETURN TO JEPoyMEDIA
    // --------------------------------------------

    private fun returnToApp() {

        val intent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        try {
            startActivity(intent)
        } catch (_: Exception) {
        }

        removeFloatingWindow()

        FloatingVideoManager.finishFloating()

        stopForeground(true)
        stopSelf()
    }

    // --------------------------------------------
    // CLOSE FLOATING VIDEO
    // --------------------------------------------

    private fun closeFloatingVideo() {

        player?.pause()

        removeFloatingWindow()

        FloatingVideoManager.finishFloating()

        stopForeground(true)
        stopSelf()
    }

    // --------------------------------------------
    // REMOVE FLOATING WINDOW
    // --------------------------------------------

    private fun removeFloatingWindow() {

        floatingPlayerView?.player = null

        floatingRoot?.let { root ->
            try {
                windowManager?.removeView(root)
            } catch (_: Exception) {
            }
        }

        floatingPlayerView = null
        floatingRoot = null
        windowParams = null

        FloatingVideoManager.restoreOriginalPlayerView()
    }

    // --------------------------------------------
    // DP CONVERSION
    // --------------------------------------------

    private fun dp(value: Int): Int {
        return (
            value * resources.displayMetrics.density
        ).toInt()
    }

    override fun onDestroy() {

        removeFloatingWindow()

        FloatingVideoManager.finishFloating()

        super.onDestroy()
    }
}

