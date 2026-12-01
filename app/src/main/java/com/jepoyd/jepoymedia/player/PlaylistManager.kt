
package com.jepoyd.jepoymedia.player

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jepoyd.jepoymedia.data.model.Playlist
import com.jepoyd.jepoymedia.data.model.Song
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object PlaylistManager {

    private const val PREFS_NAME = "jepoymedia_playlists"
    private const val PLAYLISTS_KEY = "playlists"

    var playlists by mutableStateOf<List<Playlist>>(emptyList())
        private set

    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return

        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedData = prefs.getString(PLAYLISTS_KEY, null)

        playlists = try {
            if (savedData.isNullOrBlank()) {
                emptyList()
            } else {
                val array = JSONArray(savedData)

                List(array.length()) { index ->
                    val item = array.getJSONObject(index)
                    val songArray = item.optJSONArray("songIds") ?: JSONArray()

                    Playlist(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        songIds = List(songArray.length()) {
                            songArray.getLong(it)
                        }
                    )
                }
            }
        } catch (e: Exception) {
            emptyList()
        }

        initialized = true
    }

    fun createPlaylist(context: Context, name: String): Boolean {
        initialize(context)

        val cleanName = name.trim()

        if (cleanName.isBlank()) return false

        if (playlists.any {
                it.name.equals(cleanName, ignoreCase = true)
            }) return false

        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = cleanName
        )

        playlists = playlists + playlist
        save(context)
        return true
    }

    fun renamePlaylist(
        context: Context,
        playlistId: String,
        newName: String
    ): Boolean {
        initialize(context)

        val cleanName = newName.trim()

        if (cleanName.isBlank()) return false

        if (playlists.any {
                it.id != playlistId &&
                    it.name.equals(cleanName, ignoreCase = true)
            }) return false

        if (playlists.none { it.id == playlistId }) return false

        playlists = playlists.map {
            if (it.id == playlistId) it.copy(name = cleanName)
            else it
        }

        save(context)
        return true
    }

    fun deletePlaylist(context: Context, playlistId: String) {
        initialize(context)

        playlists = playlists.filterNot { it.id == playlistId }
        save(context)
    }

    fun addSong(
        context: Context,
        playlistId: String,
        songId: Long
    ) {
        initialize(context)

        playlists = playlists.map { playlist ->
            if (playlist.id == playlistId &&
                songId !in playlist.songIds
            ) {
                playlist.copy(songIds = playlist.songIds + songId)
            } else {
                playlist
            }
        }

        save(context)
    }

    fun removeSong(
        context: Context,
        playlistId: String,
        songId: Long
    ) {
        initialize(context)

        playlists = playlists.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(
                    songIds = playlist.songIds.filterNot { it == songId }
                )
            } else {
                playlist
            }
        }

        save(context)
    }

    fun getPlaylistSongs(
        playlist: Playlist,
        allSongs: List<Song>
    ): List<Song> {
        val songsById = allSongs.associateBy { it.id }

        return playlist.songIds.mapNotNull { songsById[it] }
    }

    private fun save(context: Context) {
        val array = JSONArray()

        playlists.forEach { playlist ->
            val songArray = JSONArray()

            playlist.songIds.forEach { songId ->
                songArray.put(songId)
            }

            array.put(
                JSONObject().apply {
                    put("id", playlist.id)
                    put("name", playlist.name)
                    put("songIds", songArray)
                }
            )
        }

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PLAYLISTS_KEY, array.toString())
            .apply()
    }
}
