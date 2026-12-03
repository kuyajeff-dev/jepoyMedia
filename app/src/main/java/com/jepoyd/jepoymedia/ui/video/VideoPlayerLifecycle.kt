
package com.jepoyd.jepoymedia.ui.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private fun findPlayerActivity(
    context: android.content.Context
): Activity? {

    var current = context

    while (current is ContextWrapper) {

        if (current is Activity) {
            return current
        }

        current = current.baseContext
    }

    return current as? Activity
}

@Composable
fun VideoPlayerLifecycle(
    isPlaying: Boolean
) {
    val context = LocalContext.current

    val activity = remember(context) {
        findPlayerActivity(context)
    }

    val previousOrientation = remember(activity) {
        activity?.requestedOrientation
            ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    // Fullscreen and orientation.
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

            activity?.requestedOrientation =
                previousOrientation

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

    // Keep screen awake during playback.
    DisposableEffect(activity, isPlaying) {

        val window = activity?.window

        if (isPlaying) {
            window?.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        } else {
            window?.clearFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        onDispose {
            window?.clearFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}
