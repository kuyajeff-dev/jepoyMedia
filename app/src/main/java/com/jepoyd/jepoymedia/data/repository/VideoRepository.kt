
package com.jepoyd.jepoymedia.data.repository

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi

import com.jepoyd.jepoymedia.data.model.Video

object VideoRepository {

    fun getVideos(context: Context): List<Video> {

        val videos = mutableListOf<Video>()
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection.add(MediaStore.Video.Media.RELATIVE_PATH)
        } else {
            projection.add(MediaStore.Video.Media.DATA)
        }

        val sortOrder =
            "${MediaStore.Video.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                collection,
                projection.toTypedArray(),
                null,
                null,
                sortOrder
            )?.use { cursor ->

                val idColumn =
                    cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)

                val displayNameColumn =
                    cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)

                val durationColumn =
                    cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

                val sizeColumn =
                    cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)

                val dateAddedColumn =
                    cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)

                val folderColumn =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                    } else {
                        cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                    }

                while (cursor.moveToNext()) {

                    val id = cursor.getLong(idColumn)

                    val displayName =
                        cursor.getString(displayNameColumn)
                            ?: "Unknown Video"

                    // Use the actual filename as the source of the title.
                    val title = displayName.substringBeforeLast(
                        ".",
                        displayName
                    )

                    val duration = cursor.getLong(durationColumn)
                    val size = cursor.getLong(sizeColumn)
                    val dateAdded = cursor.getLong(dateAddedColumn)

                    val folderPath = if (folderColumn >= 0) {
                        cursor.getString(folderColumn) ?: ""
                    } else {
                        ""
                    }

                    val folderName = folderPath
                        .trimEnd('/')
                        .substringAfterLast('/')
                        .ifBlank { "Unknown Folder" }

                    val contentUri = ContentUris.withAppendedId(
                        collection,
                        id
                    )

                    videos.add(
                        Video(
                            id = id,
                            title = title,
                            displayName = displayName,
                            duration = duration,
                            size = size,
                            dateAdded = dateAdded,
                            uri = contentUri,
                            folderName = folderName
                        )
                    )
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return videos
    }

    // Request permission to rename a video on Android 11+.
    @RequiresApi(Build.VERSION_CODES.R)
    fun createRenameRequest(
        context: Context,
        video: Video
    ): IntentSender {
        return MediaStore.createWriteRequest(
            context.contentResolver,
            listOf(video.uri)
        ).intentSender
    }

    // Request permission to delete a video on Android 11+.
    @RequiresApi(Build.VERSION_CODES.R)
    fun createDeleteRequest(
        context: Context,
        video: Video
    ): IntentSender {
        return MediaStore.createDeleteRequest(
            context.contentResolver,
            listOf(video.uri)
        ).intentSender
    }

    // Rename the actual video file and update its MediaStore title.
    fun renameVideo(
        context: Context,
        video: Video,
        newDisplayName: String
    ): Boolean {

        val cleanName = newDisplayName.trim()

        if (cleanName.isBlank()) return false

        val extension = video.displayName
            .substringAfterLast('.', "")
            .let {
                if (it.isNotBlank()) ".$it" else ""
            }

        val finalName = if (
            extension.isNotEmpty() &&
            !cleanName.endsWith(extension, ignoreCase = true)
        ) {
            cleanName + extension
        } else {
            cleanName
        }

        val finalTitle = finalName.substringBeforeLast(
            ".",
            finalName
        )

        val values = ContentValues().apply {
            put(
                MediaStore.MediaColumns.DISPLAY_NAME,
                finalName
            )
            put(
                MediaStore.MediaColumns.TITLE,
                finalTitle
            )
        }

        return try {
            val updated = context.contentResolver.update(
                video.uri,
                values,
                null,
                null
            )

            updated > 0

        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Delete the actual video file.
    fun deleteVideo(
        context: Context,
        video: Video
    ): Boolean {

        return try {
            context.contentResolver.delete(
                video.uri,
                null,
                null
            ) > 0

        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
