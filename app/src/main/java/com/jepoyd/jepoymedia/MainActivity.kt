
package com.jepoyd.jepoymedia

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.widget.Toast

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

import com.jepoyd.jepoymedia.ui.theme.MyComposeApplicationTheme
import com.jepoyd.jepoymedia.ui.navigation.JepoyMediaApp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MyComposeApplicationTheme {
                JepoyMediaApp()
            }
        }
    }

    // --------------------------------------------
    // ENTER PICTURE-IN-PICTURE
    // --------------------------------------------

    fun enterVideoPictureInPicture() {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            showPipMessage(
                "PiP requires Android 8.0 or newer"
            )
            return
        }

        // Check whether this device supports PiP.
        val supportsPip = packageManager.hasSystemFeature(
            PackageManager.FEATURE_PICTURE_IN_PICTURE
        )

        if (!supportsPip) {
            showPipMessage(
                "This device does not support Picture-in-Picture"
            )
            return
        }

        if (isInPictureInPictureMode) {
            return
        }

        try {

            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()

            val entered =
                enterPictureInPictureMode(params)

            if (!entered) {
                showPipMessage(
                    "Android rejected PiP. Check the app's PiP permission and manifest."
                )
            }

        } catch (e: Exception) {

            showPipMessage(
                "PiP error: ${e.message}"
            )
        }
    }

    private fun showPipMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}

