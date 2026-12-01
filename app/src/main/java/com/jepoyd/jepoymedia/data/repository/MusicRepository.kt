
package com.jepoyd.jepoymedia.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.MediaStore
import com.jepoyd.jepoymedia.data.model.Song

class MusicRepository(
    private val contentResolver: ContentResolver
) {

    fun getAllSongs(): List<Song> {

        val songs = mutableListOf<Song>()

        // Music collection URI
        val collection =
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        // Columns to retrieve
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.IS_MUSIC
        )

        // Filter music files
        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        // Sort songs alphabetically
        val sortOrder =
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        // Query Android MediaStore
        contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->

            // Get column indexes
            val idColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media._ID
            )

            val titleColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media.TITLE
            )

            val artistColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media.ARTIST
            )

            val albumColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media.ALBUM
            )

            val durationColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media.DURATION
            )

            val albumIdColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media.ALBUM_ID
            )

            // Read each music file
            while (cursor.moveToNext()) {

                val id = cursor.getLong(idColumn)

                val title = cursor.getString(titleColumn)
                    ?: "Unknown Title"

                val artist = cursor.getString(artistColumn)
                    ?: "Unknown Artist"

                val album = cursor.getString(albumColumn)
                    ?: "Unknown Album"

                val duration = cursor.getLong(durationColumn)

                val albumId = cursor.getLong(albumIdColumn)

                // Generate the song content URI
                val songUri =
                    ContentUris.withAppendedId(
                        collection,
                        id
                    )

                // Add song to library
                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration,
                        albumId = albumId,
                        uri = songUri
                    )
                )
            }
        }

        return songs
    }
}
