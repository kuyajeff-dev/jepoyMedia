
package com.jepoyd.jepoymedia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.jepoyd.jepoymedia.ui.theme.MyComposeApplicationTheme
import com.jepoyd.jepoymedia.ui.navigation.JepoyMediaApp
import com.jepoyd.jepoymedia.ui.components.EmptyLibraryScreen

// --------------------------------------------------
// MAIN ACTIVITY
// --------------------------------------------------

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MyComposeApplicationTheme {
                JepoyMediaApp()
            }
        }
    }
}