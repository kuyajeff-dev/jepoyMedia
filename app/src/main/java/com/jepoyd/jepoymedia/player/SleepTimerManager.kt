
package com.jepoyd.jepoymedia.player

import android.os.CountDownTimer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object SleepTimerManager {

    var remainingTimeMillis by mutableStateOf(0L)
        private set

    var isRunning by mutableStateOf(false)
        private set

    private var timer: CountDownTimer? = null

    fun start(
        durationMillis: Long,
        onFinish: () -> Unit
    ) {
        cancel()

        if (durationMillis <= 0L) return

        remainingTimeMillis = durationMillis
        isRunning = true

        timer = object : CountDownTimer(durationMillis, 1000L) {

            override fun onTick(millisUntilFinished: Long) {
                remainingTimeMillis = millisUntilFinished
            }

            override fun onFinish() {
                remainingTimeMillis = 0L
                isRunning = false
                timer = null
                onFinish()
            }
        }.start()
    }

    fun cancel() {
        timer?.cancel()
        timer = null
        remainingTimeMillis = 0L
        isRunning = false
    }

    fun formatTime(timeMillis: Long): String {
        val totalSeconds = timeMillis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return if (hours > 0) {
            "%02d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
