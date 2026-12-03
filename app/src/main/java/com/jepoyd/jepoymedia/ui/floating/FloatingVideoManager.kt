
package com.jepoyd.jepoymedia.ui.floating

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

import com.jepoyd.jepoymedia.ui.video.VideoPlayerGestureView

object FloatingVideoManager {

    @Volatile
    var currentPlayer: ExoPlayer? = null
        private set

    @Volatile
    var isFloating: Boolean = false
        private set

    private var originalPlayerView: PlayerView? = null

    @Synchronized
    fun obtainPlayer(context: Context): ExoPlayer {
        val existing = currentPlayer

        if (existing != null) {
            return existing
        }

        return ExoPlayer.Builder(context.applicationContext)
            .build()
            .also {
                currentPlayer = it
            }
    }

    fun registerOriginalPlayerView(view: PlayerView) {
        originalPlayerView = view
    }

    fun restoreOriginalPlayerView() {
        val player = currentPlayer
        val view = originalPlayerView

        if (player != null && view != null) {
            view.post {
                view.player = null
                view.player = player
            }
        }
    }

    @Synchronized
    fun releasePlayer(player: ExoPlayer) {
        if (isFloating) return

        if (currentPlayer === player) {
            currentPlayer = null
        }

        player.release()
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun requestOverlayPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !Settings.canDrawOverlays(activity)
        ) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${activity.packageName}")
            )

            activity.startActivity(intent)
        }
    }

    fun startFloating(
        activity: Activity,
        player: ExoPlayer
    ): Boolean {

        if (!hasOverlayPermission(activity)) {
            requestOverlayPermission(activity)
            return false
        }

        currentPlayer = player
        isFloating = true

        val intent = Intent(
            activity,
            FloatingVideoService::class.java
        ).apply {
            action = FloatingVideoService.ACTION_START
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activity.startForegroundService(intent)
            } else {
                activity.startService(intent)
            }

            return true

        } catch (e: Exception) {
            isFloating = false
            return false
        }
    }

    fun finishFloating() {
        isFloating = false
        restoreOriginalPlayerView()
    }

    fun stopFloating(context: Context) {
        val intent = Intent(
            context,
            FloatingVideoService::class.java
        ).apply {
            action = FloatingVideoService.ACTION_STOP
        }

        context.startService(intent)
    }
}
