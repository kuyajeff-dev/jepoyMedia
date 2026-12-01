
package com.jepoyd.jepoymedia.ui.music

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jepoyd.jepoymedia.R
import com.jepoyd.jepoymedia.data.model.Playlist
import com.jepoyd.jepoymedia.data.model.Song
import com.jepoyd.jepoymedia.data.repository.MusicRepository
import com.jepoyd.jepoymedia.player.MusicPlaybackManager
import com.jepoyd.jepoymedia.player.PlaylistManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.ui.draw.clip
import com.jepoyd.jepoymedia.data.repository.SongMetadataManager

private val PlaylistBackground = Color(0xFF100D18)
private val PlaylistSurface = Color(0xFF1C1727)
private val PlaylistPurple = Color(0xFF9B6DFF)
private val PlaylistWhite = Color(0xFFF8F5FF)
private val PlaylistMuted = Color(0xFFAAA2B8)

// PLAYLIST COLLECTION

@Composable
fun PlaylistsScreen() {
    val context = LocalContext.current
    val playlists = PlaylistManager.playlists

    var selectedPlaylistId by remember {
        mutableStateOf<String?>(null)
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var deletingPlaylist by remember { mutableStateOf<Playlist?>(null) }

    LaunchedEffect(Unit) {
        PlaylistManager.initialize(context)
    }

    val selectedPlaylist = playlists.firstOrNull {
        it.id == selectedPlaylistId
    }

    if (selectedPlaylist != null) {
        PlaylistDetailsScreen(
            playlist = selectedPlaylist,
            onBack = { selectedPlaylistId = null }
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(PlaylistBackground)
            .padding(20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Your Playlists",
                    color = PlaylistWhite,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${playlists.size} playlists",
                    color = PlaylistMuted,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlaylistPurple
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("+ Create")
            }
        }

        Spacer(Modifier.height(24.dp))

        if (playlists.isEmpty()) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("♫", color = PlaylistPurple, fontSize = 48.sp)

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "No playlists yet",
                        color = PlaylistWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Create your first playlist to get started.",
                        color = PlaylistMuted,
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlaylistPurple
                        )
                    ) {
                        Text("Create Playlist")
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistCard(
                        playlist = playlist,
                        onOpen = { selectedPlaylistId = playlist.id },
                        onRename = { editingPlaylist = playlist },
                        onDelete = { deletingPlaylist = playlist }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            title = "Create Playlist",
            confirmText = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                PlaylistManager.createPlaylist(context, name)
                showCreateDialog = false
            }
        )
    }

    editingPlaylist?.let { playlist ->
        PlaylistNameDialog(
            title = "Rename Playlist",
            initialName = playlist.name,
            confirmText = "Save",
            onDismiss = { editingPlaylist = null },
            onConfirm = { name ->
                PlaylistManager.renamePlaylist(
                    context,
                    playlist.id,
                    name
                )
                editingPlaylist = null
            }
        )
    }

    deletingPlaylist?.let { playlist ->
        AlertDialog(
            onDismissRequest = { deletingPlaylist = null },
            title = { Text("Delete Playlist?") },
            text = {
                Text("Are you sure you want to delete \"${playlist.name}\"?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        PlaylistManager.deletePlaylist(
                            context,
                            playlist.id
                        )
                        deletingPlaylist = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFFF4F87))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlaylist = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// PLAYLIST CARD

@Composable
private fun PlaylistCard(
    playlist: Playlist,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(PlaylistSurface, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .background(
                    PlaylistPurple.copy(alpha = 0.15f),
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("♫", color = PlaylistPurple, fontSize = 27.sp)
        }

        Spacer(Modifier.width(14.dp))

        Column(Modifier.weight(1f)) {
            Text(
                playlist.name,
                color = PlaylistWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                "${playlist.songIds.size} songs",
                color = PlaylistMuted,
                fontSize = 12.sp
            )
        }

        TextButton(onClick = onRename) {
            Text("Edit", color = PlaylistPurple)
        }

        TextButton(onClick = onDelete) {
            Text("Delete", color = Color(0xFFFF4F87))
        }
    }
}

// PLAYLIST DETAILS

@Composable
private fun PlaylistDetailsScreen(
    playlist: Playlist,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var allSongs by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    var isLoading by remember { mutableStateOf(true) }
    var showAddSongsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        allSongs = withContext(Dispatchers.IO) {
    val loadedSongs = MusicRepository(
        context.contentResolver
    ).getAllSongs()

    SongMetadataManager.applyOverrides(
        context,
        loadedSongs
    )
}
        isLoading = false
    }

    val currentPlaylist = PlaylistManager.playlists.firstOrNull {
        it.id == playlist.id
    } ?: playlist

    val playlistSongs = PlaylistManager.getPlaylistSongs(
        currentPlaylist,
        allSongs
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(PlaylistBackground)
            .padding(20.dp)
    ) {
        // HEADER

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("‹ Back", color = PlaylistPurple, fontSize = 16.sp)
            }

            Spacer(Modifier.width(8.dp))

            Column {
                Text(
                    currentPlaylist.name,
                    color = PlaylistWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${playlistSongs.size} songs",
                    color = PlaylistMuted,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // PLAYBACK BUTTONS

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (playlistSongs.isNotEmpty()) {
                        MusicPlaybackManager.playSong(
                            context,
                            playlistSongs.first(),
                            playlistSongs
                        )
                    }
                },
                enabled = playlistSongs.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlaylistPurple
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("▶ Play")
            }

            Button(
                onClick = {
                    if (playlistSongs.isNotEmpty()) {
                        val shuffledSongs = playlistSongs.shuffled()

                        if (!MusicPlaybackManager.isShuffleEnabled) {
                            MusicPlaybackManager.toggleShuffle()
                        }

                        MusicPlaybackManager.playSong(
                            context,
                            shuffledSongs.first(),
                            shuffledSongs
                        )
                    }
                },
                enabled = playlistSongs.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlaylistSurface,
                    contentColor = PlaylistPurple
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("⤨ Shuffle")
            }

            OutlinedButton(
                onClick = { showAddSongsDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = PlaylistPurple
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("+ Add")
            }
        }

        Spacer(Modifier.height(20.dp))

        // SONG LIST

        when {
            isLoading -> {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PlaylistPurple)
                }
            }

            playlistSongs.isEmpty() -> {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("♫", color = PlaylistPurple, fontSize = 45.sp)

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "This playlist is empty",
                            color = PlaylistWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Add songs from your music library.",
                            color = PlaylistMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(playlistSongs, key = { it.id }) { song ->
                        PlaylistSongItem(
                            song = song,
                            onRemove = {
                                PlaylistManager.removeSong(
                                    context,
                                    currentPlaylist.id,
                                    song.id
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSongsDialog) {
        AddSongsDialog(
            allSongs = allSongs,
            playlist = currentPlaylist,
            onDismiss = { showAddSongsDialog = false },
            onAdd = { song ->
                PlaylistManager.addSong(
                    context,
                    currentPlaylist.id,
                    song.id
                )
            }
        )
    }
}

// SONG ITEM WITH ALBUM ARTWORK

@Composable
private fun PlaylistSongItem(
    song: Song,
    onRemove: () -> Unit
) {
    val context = LocalContext.current

    val artwork by produceState<Bitmap?>(
        initialValue = null,
        key1 = song.albumId
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                if (song.albumId > 0L) {
                    val uri = Uri.parse(
                        "content://media/external/audio/albumart/${song.albumId}"
                    )

                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    }
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .background(PlaylistSurface, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (artwork != null) {
            Image(
                bitmap = artwork!!.asImageBitmap(),
                contentDescription = "Album artwork",
                modifier = Modifier.size(52.dp),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(R.drawable.jepoymedia_fallback),
                contentDescription = "Default album artwork",
                modifier = Modifier
    .width(48.dp)
    .height(64.dp),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = PlaylistWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Text(
                song.artist,
                color = PlaylistMuted,
                fontSize = 12.sp,
                maxLines = 1
            )
        }

        TextButton(onClick = onRemove) {
            Text("Remove", color = Color(0xFFFF4F87))
        }
    }
}

// ADD SONGS DIALOG

@Composable
private fun AddSongsDialog(
    allSongs: List<Song>,
    playlist: Playlist,
    onDismiss: () -> Unit,
    onAdd: (Song) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Songs") },
        text = {
            if (allSongs.isEmpty()) {
                Text(
                    "No music found. Check your music library permission.",
                    color = PlaylistMuted
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allSongs, key = { it.id }) { song ->
                        val alreadyAdded = song.id in playlist.songIds

                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    song.title,
                                    color = PlaylistWhite,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )

                                Text(
                                    song.artist,
                                    color = PlaylistMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }

                            TextButton(
                                onClick = { onAdd(song) },
                                enabled = !alreadyAdded
                            ) {
                                Text(
                                    if (alreadyAdded) "Added" else "Add",
                                    color = if (alreadyAdded) {
                                        PlaylistMuted
                                    } else {
                                        PlaylistPurple
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = PlaylistPurple)
            }
        }
    )
}
@Composable
private fun PlaylistArtwork(
    song: Song,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val bitmap = produceState<Bitmap?>(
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
    }.value

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF292137)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Custom song artwork",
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


// CREATE / RENAME DIALOG
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistNameDialog(
    title: String,
    initialName: String = "",
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(title, initialName) {
        mutableStateOf(initialName)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank()
            ) {
                Text(confirmText, color = PlaylistPurple)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}