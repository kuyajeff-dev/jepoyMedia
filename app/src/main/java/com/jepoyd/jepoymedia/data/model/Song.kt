
package com.jepoyd.jepoymedia.data.model

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val albumId: Long,
    val uri: Uri,
    val artworkUri: Uri? = null
)
