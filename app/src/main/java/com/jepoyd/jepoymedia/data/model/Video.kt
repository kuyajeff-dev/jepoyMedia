package com.jepoyd.jepoymedia.data.model

import android.net.Uri

data class Video(
    val id: Long,
    val title: String,
    val displayName: String,
    val duration: Long,
    val size: Long,
    val dateAdded: Long,
    val uri: Uri,
    val folderName: String
)
