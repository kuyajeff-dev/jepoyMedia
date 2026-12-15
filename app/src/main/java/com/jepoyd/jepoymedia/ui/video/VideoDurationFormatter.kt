
package com.jepoyd.jepoymedia.ui.video

fun formatVideoDuration(duration: Long): String {

    val totalSeconds = duration.coerceAtLeast(0L) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        String.format(
            "%d:%02d:%02d",
            hours,
            minutes,
            seconds
        )
    } else {
        String.format(
            "%02d:%02d",
            minutes,
            seconds
        )
    }
}
