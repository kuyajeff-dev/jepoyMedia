
package com.jepoyd.jepoymedia.ui.music

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.jepoyd.jepoymedia.R
import com.jepoyd.jepoymedia.data.model.Song

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


@Composable
fun SongItem(
    song: Song,
    isCurrentSong: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onChangeArtwork: () -> Unit,
    onRestoreArtwork: () -> Unit
) {

    var menuExpanded by remember {
        mutableStateOf(false)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isCurrentSong) {
                    Color(0xFF302344)
                } else {
                    MusicSurface
                },
                RoundedCornerShape(15.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        SongArtwork(
            artworkUri = song.artworkUri
        )

        Spacer(modifier = Modifier.width(13.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
        ) {

            Text(
                text = song.title,
                color = MusicWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = song.artist,
                color = MusicMuted,
                fontSize = 11.sp,
                maxLines = 1
            )

            Text(
                text = song.album,
                color = MusicMuted,
                fontSize = 10.sp,
                maxLines = 1
            )
        }

        Text(
            text = formatSongDuration(song.duration),
            color = MusicMuted,
            fontSize = 11.sp
        )

        Box {

            TextButton(
                onClick = {
                    menuExpanded = true
                },
                contentPadding = PaddingValues(
                    horizontal = 6.dp,
                    vertical = 0.dp
                )
            ) {
                Text(
                    text = "⋮",
                    color = MusicWhite,
                    fontSize = 24.sp
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = {
                    menuExpanded = false
                },
                modifier = Modifier.background(MusicSurface)
            ) {

                DropdownMenuItem(
                    text = {
                        Text(
                            "Edit Song Details",
                            color = MusicWhite
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    }
                )

                DropdownMenuItem(
                    text = {
                        Text(
                            "Change Artwork",
                            color = MusicWhite
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onChangeArtwork()
                    }
                )

                DropdownMenuItem(
                    text = {
                        Text(
                            "Restore Default Artwork",
                            color = MusicWhite
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRestoreArtwork()
                    }
                )
            }
        }
    }
}


@Composable
private fun SongArtwork(
    artworkUri: Uri?
) {

    val context = LocalContext.current

    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = artworkUri
    ) {

        value = null

        if (artworkUri != null) {

            value = withContext(Dispatchers.IO) {

                try {
                    context.contentResolver
                        .openInputStream(artworkUri)
                        ?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                } catch (e: Exception) {
                    null
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF292137)),
        contentAlignment = Alignment.Center
    ) {

        if (bitmap != null) {

            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Song artwork",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

        } else {

            Image(
                painter = painterResource(
                    id = R.drawable.jepoymedia_fallback
                ),
                contentDescription = "JepoyMedia default artwork",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSongDialog(
    song: Song,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {

    var title by remember(song.id) {
        mutableStateOf(song.title)
    }

    var artist by remember(song.id) {
        mutableStateOf(song.artist)
    }

    var album by remember(song.id) {
        mutableStateOf(song.album)
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        containerColor = MusicSurface,

        title = {
            Text(
                text = "Edit Song Details",
                color = MusicWhite,
                fontWeight = FontWeight.Bold
            )
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text("Song Title")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = editFieldColors()
                )

                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = {
                        Text("Artist")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = editFieldColors()
                )

                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = {
                        Text("Album")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = editFieldColors()
                )
            }
        },

        confirmButton = {

            TextButton(
                onClick = {
                    onSave(
                        title.trim(),
                        artist.trim(),
                        album.trim()
                    )
                },
                enabled = title.isNotBlank()
            ) {
                Text(
                    "Save",
                    color = MusicPurple
                )
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    "Cancel",
                    color = MusicMuted
                )
            }
        }
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun editFieldColors() =
    TextFieldDefaults.outlinedTextFieldColors(
        textColor = MusicWhite,
        focusedBorderColor = MusicPurple,
        unfocusedBorderColor = MusicMuted,
        focusedLabelColor = MusicPurple,
        unfocusedLabelColor = MusicMuted,
        cursorColor = MusicPurple
    )


@Composable
fun EmptyMusicState(
    title: String,
    message: String
) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MusicSurface,
                RoundedCornerShape(18.dp)
            )
            .padding(25.dp),
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "♫",
                color = MusicPurple,
                fontSize = 38.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                color = MusicWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message,
                color = MusicMuted,
                fontSize = 12.sp
            )
        }
    }
}


private fun formatSongDuration(duration: Long): String {

    val totalSeconds = duration / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%d:%02d".format(minutes, seconds)
}
