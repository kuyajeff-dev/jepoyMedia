
package com.jepoyd.jepoymedia.ui.music

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.jepoyd.jepoymedia.data.model.Song
import com.jepoyd.jepoymedia.data.repository.MusicRepository
import com.jepoyd.jepoymedia.player.MusicPlaybackManager

import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLibraryScreen() {

    val context = LocalContext.current

    val repository = remember {
        MusicRepository(context.contentResolver)
    }

    val executor = remember {
        Executors.newSingleThreadExecutor()
    }

    val mainHandler = remember {
        Handler(Looper.getMainLooper())
    }

    var songs by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(false)
    }

    var hasPermission by remember {
        mutableStateOf(false)
    }

    var searchQuery by remember {
        mutableStateOf("")
    }

    // Remember the music list scroll position.
    val listState = rememberLazyListState()

    var sortOption by remember {
        mutableStateOf("Title")
    }

    var isAscending by remember {
        mutableStateOf(true)
    }

    var sortMenuExpanded by remember {
        mutableStateOf(false)
    }

    var editingSong by remember {
        mutableStateOf<Song?>(null)
    }

    var artworkSongId by remember {
        mutableStateOf<Long?>(null)
    }

    val currentSong = MusicPlaybackManager.currentSong

    val permission = remember {
        if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun scanMusic() {

        isLoading = true

        executor.execute {

            val result = try {
                repository.getAllSongs()
            } catch (e: Exception) {
                emptyList()
            }

            val customizedSongs =
                SongMetadataStore.applyOverrides(
                    context,
                    result
                )

            mainHandler.post {

                songs = customizedSongs
                isLoading = false
            }
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->

            hasPermission = granted

            if (granted) {
                scanMusic()
            }
        }

    // Select artwork from the device.
    val artworkLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->

            val songId = artworkSongId

            if (uri != null && songId != null) {

                try {
                    context.contentResolver
                        .takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                } catch (e: Exception) {
                    // Continue if persistent permission is unavailable.
                }

                SongMetadataStore.saveArtwork(
                    context,
                    songId,
                    uri
                )

                songs = songs.map { song ->

                    if (song.id == songId) {
                        song.copy(artworkUri = uri)
                    } else {
                        song
                    }
                }
            }

            artworkSongId = null
        }

    LaunchedEffect(Unit) {

        hasPermission =
            context.checkSelfPermission(permission) ==
                PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            scanMusic()
        }
    }

    DisposableEffect(executor) {
        onDispose {
            executor.shutdown()
        }
    }

    // Reset the list position whenever the search changes.
    LaunchedEffect(searchQuery) {
        listState.scrollToItem(0)
    }

    // Search and sorting.
    val filteredSongs = remember(
        songs,
        searchQuery,
        sortOption,
        isAscending
    ) {

        val filtered = songs.filter { song ->

            searchQuery.isBlank() ||
                song.title.contains(searchQuery, ignoreCase = true) ||
                song.artist.contains(searchQuery, ignoreCase = true) ||
                song.album.contains(searchQuery, ignoreCase = true)
        }

        val sorted = when (sortOption) {

            "Artist" -> filtered.sortedBy {
                it.artist.lowercase()
            }

            "Album" -> filtered.sortedBy {
                it.album.lowercase()
            }

            "Duration" -> filtered.sortedBy {
                it.duration
            }

            else -> filtered.sortedBy {
                it.title.lowercase()
            }
        }

        if (isAscending) sorted else sorted.reversed()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusicBackground)
            .padding(horizontal = 20.dp)
    ) {

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "My Music",
            color = MusicWhite,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Your personal music collection",
            color = MusicMuted,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Search bar.
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "Search songs, artists, albums...",
                    color = MusicMuted,
                    fontSize = 13.sp
                )
            },
            leadingIcon = {
                Text(
                    "⌕",
                    color = MusicPurple,
                    fontSize = 25.sp
                )
            },
            trailingIcon = {

                if (searchQuery.isNotEmpty()) {

                    TextButton(
                        onClick = {
                            searchQuery = ""
                        }
                    ) {
                        Text(
                            "Clear",
                            color = MusicPurple
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.outlinedTextFieldColors(
                textColor = MusicWhite,
                focusedBorderColor = MusicPurple,
                unfocusedBorderColor = MusicSurface,
                cursorColor = MusicPurple,
                containerColor = MusicSurface
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Song count and refresh.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column {

                Text(
                    text = "ALL SONGS",
                    color = MusicPurple,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    text = "${filteredSongs.size} of ${songs.size} songs",
                    color = MusicMuted,
                    fontSize = 12.sp
                )
            }

            TextButton(
                onClick = {
                    if (hasPermission) {
                        scanMusic()
                    } else {
                        permissionLauncher.launch(permission)
                    }
                }
            ) {
                Text(
                    text = "↻ Refresh",
                    color = MusicPurple
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Sort controls.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Box {

                TextButton(
                    onClick = {
                        sortMenuExpanded = true
                    }
                ) {
                    Text(
                        text = "Sort: $sortOption ▾",
                        color = MusicPurple,
                        fontSize = 13.sp
                    )
                }

                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = {
                        sortMenuExpanded = false
                    },
                    modifier = Modifier.background(MusicSurface)
                ) {

                    listOf(
                        "Title",
                        "Artist",
                        "Album",
                        "Duration"
                    ).forEach { option ->

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option,
                                    color = if (sortOption == option) {
                                        MusicPurple
                                    } else {
                                        MusicWhite
                                    }
                                )
                            },
                            onClick = {
                                sortOption = option
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }

            TextButton(
                onClick = {
                    isAscending = !isAscending
                }
            ) {
                Text(
                    text = if (isAscending) {
                        "↑ Ascending"
                    } else {
                        "↓ Descending"
                    },
                    color = MusicPurple,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {

            !hasPermission -> {

                EmptyMusicState(
                    title = "Music permission required",
                    message = "Allow JepoyMedia to access audio files on your device."
                )

                Spacer(modifier = Modifier.height(15.dp))

                Button(
                    onClick = {
                        permissionLauncher.launch(permission)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MusicPurple
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Allow Music Access")
                }
            }

            isLoading -> {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        CircularProgressIndicator(
                            color = MusicPurple
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Scanning your music...",
                            color = MusicMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            filteredSongs.isEmpty() -> {

                EmptyMusicState(
                    title = if (songs.isEmpty()) {
                        "No music found"
                    } else {
                        "No matching songs"
                    },
                    message = if (songs.isEmpty()) {
                        "Add audio files to your device and refresh the library."
                    } else {
                        "Try another song or artist name."
                    }
                )
            }

            else -> {

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(
                        items = filteredSongs,
                        key = { it.id }
                    ) { song ->

                        SongItem(
                            song = song,
                            isCurrentSong = currentSong?.id == song.id,

                            onClick = {
                                MusicPlaybackManager.playSong(
                                    context = context,
                                    song = song,
                                    songs = songs
                                )
                            },

                            onEdit = {
                                editingSong = song
                            },

                            onChangeArtwork = {
                                artworkSongId = song.id
                                artworkLauncher.launch(
                                    arrayOf("image/*")
                                )
                            },

                            onRestoreArtwork = {

                                SongMetadataStore.saveArtwork(
                                    context,
                                    song.id,
                                    null
                                )

                                songs = songs.map { item ->

                                    if (item.id == song.id) {
                                        item.copy(artworkUri = null)
                                    } else {
                                        item
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Edit song details dialog.
    editingSong?.let { song ->

        EditSongDialog(
            song = song,

            onDismiss = {
                editingSong = null
            },

            onSave = { title, artist, album ->

                SongMetadataStore.saveDetails(
                    context = context,
                    songId = song.id,
                    title = title,
                    artist = artist,
                    album = album
                )

                songs = songs.map { item ->

                    if (item.id == song.id) {

                        item.copy(
                            title = title,
                            artist = artist,
                            album = album
                        )

                    } else {
                        item
                    }
                }

                editingSong = null
            }
        )
    }
}
