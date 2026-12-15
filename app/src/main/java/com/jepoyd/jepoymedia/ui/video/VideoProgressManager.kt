
package com.jepoyd.jepoymedia.ui.video

import android.content.Context
import android.content.SharedPreferences

import androidx.media3.common.Player

class VideoProgressManager(context: Context) {

    private val preferences: SharedPreferences =
        context.getSharedPreferences(
            "video_playback_positions",
            Context.MODE_PRIVATE
        )

    companion object {
        private const val KEY_LAST_PLAYED_VIDEO =
            "last_played_video_id"
    }

    private fun positionKey(videoId: String) =
        "video_position_$videoId"

    private fun progressKey(videoId: String) =
        "video_progress_$videoId"

    private fun durationKey(videoId: String) =
        "video_duration_$videoId"

    // Save the most recently selected video.
    fun saveLastPlayedVideo(videoId: String) {
        preferences.edit()
            .putString(KEY_LAST_PLAYED_VIDEO, videoId)
            .apply()
    }

    // Retrieve the last played video ID.
    fun getLastPlayedVideoId(): String? {
        return preferences.getString(
            KEY_LAST_PLAYED_VIDEO,
            null
        )
    }

    fun getSavedPosition(videoId: String): Long {
        return preferences.getLong(
            positionKey(videoId),
            0L
        )
    }

    fun savePlayer(
        videoId: String,
        player: Player
    ) {
        val position = player.currentPosition
        val duration = player.duration

        if (duration <= 0L || position <= 0L) {
            return
        }

        saveProgress(
            videoId = videoId,
            currentPosition = position,
            duration = duration
        )
    }

    fun saveProgress(
        videoId: String,
        currentPosition: Long,
        duration: Long
    ) {
        if (duration <= 0L || currentPosition <= 0L) {
            return
        }

        val editor = preferences.edit()

        editor.putLong(
            durationKey(videoId),
            duration
        )

        if (currentPosition >= duration - 1000L) {

            editor.putLong(
                progressKey(videoId),
                duration
            )

            editor.remove(
                positionKey(videoId)
            )

        } else {

            val safePosition =
                currentPosition.coerceAtMost(duration)

            editor.putLong(
                progressKey(videoId),
                safePosition
            )

            editor.putLong(
                positionKey(videoId),
                safePosition
            )
        }

        editor.apply()
    }
}

