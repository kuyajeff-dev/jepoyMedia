
package com.jepoyd.jepoymedia.data.repository

import android.content.Context

object RecentlyPlayedManager {

    private const val PREFS_NAME = "jepoymedia_recently_played"
    private const val KEY_RECENT_SONGS = "recent_song_ids"
    private const val MAX_HISTORY = 100

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    @Synchronized
    fun addSong(context: Context, songId: Long) {
        val prefs = preferences(context)

        val currentIds = getRecentlyPlayedIds(context).toMutableList()

        // Remove an existing entry to prevent duplicates.
        currentIds.remove(songId)

        // Add the latest song to the beginning.
        currentIds.add(0, songId)

        // Keep only the latest 100 songs.
        val updatedIds = currentIds.take(MAX_HISTORY)

        prefs.edit()
            .putString(
                KEY_RECENT_SONGS,
                updatedIds.joinToString(",")
            )
            .apply()
    }

    fun getRecentlyPlayedIds(context: Context): List<Long> {
        val saved = preferences(context)
            .getString(KEY_RECENT_SONGS, null)
            ?: return emptyList()

        return saved.split(",")
            .mapNotNull { it.toLongOrNull() }
    }

    fun clearHistory(context: Context) {
        preferences(context).edit()
            .remove(KEY_RECENT_SONGS)
            .apply()
    }
}
