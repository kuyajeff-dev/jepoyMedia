
package com.jepoyd.jepoymedia.data.repository

import android.content.Context
import android.net.Uri
import com.jepoyd.jepoymedia.data.model.Song
import org.json.JSONObject

object SongMetadataManager {

    private const val PREFS_NAME = "jepoymedia_song_metadata"

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    private fun songKey(songId: Long) = "song_$songId"

    private fun readSongData(
        context: Context,
        songId: Long
    ): JSONObject {
        val saved = preferences(context).getString(
            songKey(songId),
            null
        )

        return try {
            if (saved.isNullOrBlank()) {
                JSONObject()
            } else {
                JSONObject(saved)
            }
        } catch (e: Exception) {
            JSONObject()
        }
    }

    private fun saveSongData(
        context: Context,
        songId: Long,
        data: JSONObject
    ) {
        preferences(context).edit()
            .putString(songKey(songId), data.toString())
            .apply()
    }

    fun applyOverrides(
        context: Context,
        songs: List<Song>
    ): List<Song> {
        return songs.map { song ->
            val data = readSongData(context, song.id)

            val savedTitle = data.optString("title", "")
            val savedArtist = data.optString("artist", "")
            val savedAlbum = data.optString("album", "")
            val savedArtwork = data.optString("artworkUri", "")

            song.copy(
                title = savedTitle.takeIf { it.isNotBlank() }
                    ?: song.title,
                artist = savedArtist.takeIf { it.isNotBlank() }
                    ?: song.artist,
                album = savedAlbum.takeIf { it.isNotBlank() }
                    ?: song.album,
                artworkUri = savedArtwork
                    .takeIf { it.isNotBlank() }
                    ?.let { Uri.parse(it) }
            )
        }
    }

    fun saveDetails(
        context: Context,
        songId: Long,
        title: String,
        artist: String,
        album: String
    ) {
        val data = readSongData(context, songId)

        data.put("title", title.trim())
        data.put("artist", artist.trim())
        data.put("album", album.trim())

        saveSongData(context, songId, data)
    }

    fun saveArtwork(
        context: Context,
        songId: Long,
        uri: Uri?
    ) {
        val data = readSongData(context, songId)

        if (uri == null) {
            data.remove("artworkUri")
        } else {
            data.put("artworkUri", uri.toString())
        }

        saveSongData(context, songId, data)
    }
}
