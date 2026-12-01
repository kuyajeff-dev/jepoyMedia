
package com.jepoyd.jepoymedia.ui.music

import android.content.Context
import android.net.Uri

import com.jepoyd.jepoymedia.data.model.Song

import org.json.JSONObject


// Stores edited song information locally.
object SongMetadataStore {

    private const val PREFS_NAME = "jepoymedia_song_metadata"

    private fun preferences(context: Context) =
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    private fun getData(
        context: Context,
        songId: Long
    ): JSONObject {

        val saved = preferences(context)
            .getString("song_$songId", null)

        return try {
            if (saved != null) JSONObject(saved)
            else JSONObject()
        } catch (e: Exception) {
            JSONObject()
        }
    }

    fun applyOverrides(
        context: Context,
        songs: List<Song>
    ): List<Song> {

        return songs.map { song ->

            val data = getData(context, song.id)

            val artwork = data.optString(
                "artworkUri",
                ""
            )

            song.copy(
                title = data.optString("title", song.title),
                artist = data.optString("artist", song.artist),
                album = data.optString("album", song.album),
                artworkUri = if (artwork.isNotBlank()) {
                    Uri.parse(artwork)
                } else {
                    null
                }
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

        val data = getData(context, songId)

        data.put("title", title)
        data.put("artist", artist)
        data.put("album", album)

        preferences(context)
            .edit()
            .putString("song_$songId", data.toString())
            .apply()
    }

    fun saveArtwork(
        context: Context,
        songId: Long,
        artworkUri: Uri?
    ) {

        val data = getData(context, songId)

        if (artworkUri == null) {
            data.remove("artworkUri")
        } else {
            data.put("artworkUri", artworkUri.toString())
        }

        preferences(context)
            .edit()
            .putString("song_$songId", data.toString())
            .apply()
    }
}
