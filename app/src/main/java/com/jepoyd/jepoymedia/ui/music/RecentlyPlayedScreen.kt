
package com.jepoyd.jepoymedia.ui.music

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jepoyd.jepoymedia.R
import com.jepoyd.jepoymedia.data.model.Song
import com.jepoyd.jepoymedia.data.repository.MusicRepository
import com.jepoyd.jepoymedia.data.repository.RecentlyPlayedManager
import com.jepoyd.jepoymedia.data.repository.SongMetadataManager
import com.jepoyd.jepoymedia.player.MusicPlaybackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RecentlyPlayedScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var allSongs by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    var recentSongs by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var showClearDialog by remember {
        mutableStateOf(false)
    }

    var refreshKey by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(refreshKey) {
        isLoading = true

        val result = withContext(Dispatchers.IO) {
            try {
                val loadedSongs = MusicRepository(
                    context.contentResolver
                ).getAllSongs()

                SongMetadataManager.applyOverrides(
                    context,
                    loadedSongs
                )
            } catch (e: Exception) {
                emptyList()
            }
        }

        allSongs = result

        val recentIds =
            RecentlyPlayedManager.getRecentlyPlayedIds(context)

        recentSongs = recentIds.mapNotNull { id ->
            result.find { it.id == id }
        }

        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹",
                fontSize = 34.sp,
                modifier = Modifier
                    .clickable { onBack() }
                    .padding(end = 16.dp),
                color = MaterialTheme.colorScheme.onBackground
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Recently Played",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = "${recentSongs.size} songs",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (recentSongs.isNotEmpty()) {
                TextButton(
                    onClick = {
                        showClearDialog = true
                    }
                ) {
                    Text("Clear")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            recentSongs.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "♫",
                            fontSize = 64.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Nothing played yet",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Your listening history will appear here.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = recentSongs,
                        key = { it.id }
                    ) { song ->

                        RecentlyPlayedSongItem(
                            song = song,
                            onClick = {
                                MusicPlaybackManager.playSong(
                                    context = context,
                                    song = song,
                                    songs = allSongs
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = {
                showClearDialog = false
            },
            title = {
                Text("Clear listening history?")
            },
            text = {
                Text(
                    "This will remove all your recently played songs."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        RecentlyPlayedManager.clearHistory(context)
                        recentSongs = emptyList()
                        showClearDialog = false
                    }
                ) {
                    Text(
                        "Clear",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RecentlyPlayedSongItem(
    song: Song,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        RecentlyPlayedArtwork(
            song = song,
            modifier = Modifier.size(
                width = 52.dp,
                height = 68.dp
            )
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = song.artist,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            Text(
                text = song.album,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        Text(
            text = "▶",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

@Composable
private fun RecentlyPlayedArtwork(
    song: Song,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = song.artworkUri
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                song.artworkUri?.let { uri ->
                    context.contentResolver
                        .openInputStream(uri)
                        ?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = song.title,
            modifier = modifier.clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Image(
            painter = painterResource(
                id = R.drawable.jepoymedia_fallback
            ),
            contentDescription = song.title,
            modifier = modifier.clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
    }
}
