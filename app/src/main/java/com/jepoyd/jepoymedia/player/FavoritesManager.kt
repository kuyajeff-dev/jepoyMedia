
package com.jepoyd.jepoymedia.player

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object FavoritesManager {

    private const val PREFS_NAME = "jepoymedia_favorites"
    private const val FAVORITES_KEY = "favorite_song_ids"

    var favoriteSongIds by mutableStateOf<Set<Long>>(emptySet())
        private set

    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return

        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        favoriteSongIds = prefs
            .getStringSet(FAVORITES_KEY, emptySet())
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

        initialized = true
    }

    fun isFavorite(songId: Long): Boolean {
        return favoriteSongIds.contains(songId)
    }

    fun toggleFavorite(
        context: Context,
        songId: Long
    ) {
        initialize(context)

        val updatedFavorites = favoriteSongIds.toMutableSet()

        if (updatedFavorites.contains(songId)) {
            updatedFavorites.remove(songId)
        } else {
            updatedFavorites.add(songId)
        }

        favoriteSongIds = updatedFavorites

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(
                FAVORITES_KEY,
                updatedFavorites.map { it.toString() }.toSet()
            )
            .apply()
    }
}
