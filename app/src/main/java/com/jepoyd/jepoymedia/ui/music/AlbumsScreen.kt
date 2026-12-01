
package com.jepoyd.jepoymedia.ui.music

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri

import androidx.activity.compose.BackHandler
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
import com.jepoyd.jepoymedia.ui.music.SongMetadataStore
import com.jepoyd.jepoymedia.player.MusicPlaybackManager

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val AlbumPurple = androidx.compose.ui.graphics.Color(0xFF9B6DFF)
private val AlbumWhite = androidx.compose.ui.graphics.Color(0xFFF8F5FF)
private val AlbumMuted = androidx.compose.ui.graphics.Color(0xFFAAA2B8)
private val AlbumSurface = androidx.compose.ui.graphics.Color(0xFF1C1727)

// --------------------------------------------------
// ALBUM DATA
// --------------------------------------------------

private data class AlbumItem(
    val albumId: Long,
    val title: String,
    val artist: String,
    val songs: List<Song>
)

// --------------------------------------------------
// ALBUMS SCREEN
// --------------------------------------------------

@Composable
fun AlbumsScreen(
    onBack: () -> Unit
) {

    val context = LocalContext.current

    var allSongs by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var selectedAlbumId by remember {
        mutableStateOf<Long?>(null)
    }

    // Load songs
    LaunchedEffect(Unit) {

        isLoading = true

        allSongs = withContext(Dispatchers.IO) {
            try {
                val songs = MusicRepository(
                    context.contentResolver
                ).getAllSongs()

                SongMetadataStore.applyOverrides(
                    context,
                    songs
                )
            } catch (e: Exception) {
                emptyList()
            }
        }

        isLoading = false
    }

    // Group songs by album
    val albums = remember(allSongs) {

        allSongs
            .groupBy { it.albumId }
            .map { (albumId, songs) ->

                AlbumItem(
                    albumId = albumId,

                    title = songs.firstOrNull()?.album
                        ?.takeIf {
                            it.isNotBlank() && it != "<unknown>"
                        }
                        ?: "Unknown Album",

                    artist = songs.firstOrNull()?.artist
                        ?.takeIf {
                            it.isNotBlank() && it != "<unknown>"
                        }
                        ?: "Unknown Artist",

                    songs = songs.sortedBy {
                        it.title.lowercase()
                    }
                )
            }
            .sortedBy {
                it.title.lowercase()
            }
    }

    val selectedAlbum = albums.find {
        it.albumId == selectedAlbumId
    }

    // Handle Android Back button
    BackHandler(
        enabled = selectedAlbumId != null
    ) {
        selectedAlbumId = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.background
            )
            .padding(16.dp)
    ) {

        // --------------------------------------------------
        // ALBUM DETAIL SCREEN
        // --------------------------------------------------

        if (selectedAlbum != null) {

            // Album header stays visible
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "‹",
                    fontSize = 34.sp,
                    color = AlbumWhite,
                    modifier = Modifier
                        .clickable {
                            selectedAlbumId = null
                        }
                        .padding(end = 16.dp)
                )

                Text(
                    text = "Album Details",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AlbumWhite
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Everything below the header scrolls together
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Album information
                item {

                    AlbumArtwork(
                        song = selectedAlbum.songs.first(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = selectedAlbum.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlbumWhite
                    )

                    Text(
                        text = selectedAlbum.artist,
                        fontSize = 14.sp,
                        color = AlbumMuted
                    )

                    Text(
                        text = "${selectedAlbum.songs.size} songs",
                        fontSize = 12.sp,
                        color = AlbumMuted
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Play entire album
                    Button(
                        onClick = {
                            selectedAlbum.songs.firstOrNull()?.let { song ->

                                MusicPlaybackManager.playSong(
                                    context = context,
                                    song = song,
                                    songs = selectedAlbum.songs
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlbumPurple
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {

                        Text(
                            text = "▶  Play Album",
                            color = AlbumWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "TRACKS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlbumMuted,
                        letterSpacing = 1.5.sp
                    )
                }

                // Album songs
                items(
                    items = selectedAlbum.songs,
                    key = { it.id }
                ) { song ->

                    AlbumSongRow(
                        song = song,
                        onClick = {

                            MusicPlaybackManager.playSong(
                                context = context,
                                song = song,
                                songs = selectedAlbum.songs
                            )
                        }
                    )
                }
            }

        } else {

            // --------------------------------------------------
            // ALBUM LIST SCREEN
            // --------------------------------------------------

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "‹",
                    fontSize = 34.sp,
                    color = AlbumWhite,
                    modifier = Modifier
                        .clickable {
                            onBack()
                        }
                        .padding(end = 16.dp)
                )

                Column {

                    Text(
                        text = "Albums",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlbumWhite
                    )

                    Text(
                        text = "${albums.size} albums",
                        fontSize = 13.sp,
                        color = AlbumMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            when {

                isLoading -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        CircularProgressIndicator(
                            color = AlbumPurple
                        )
                    }
                }

                albums.isEmpty() -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Text(
                                text = "▤",
                                fontSize = 55.sp,
                                color = AlbumPurple
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "No albums found",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = AlbumWhite
                            )

                            Text(
                                text = "Your music albums will appear here.",
                                fontSize = 13.sp,
                                color = AlbumMuted
                            )
                        }
                    }
                }

                else -> {

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                        items(
                            items = albums,
                            key = { it.albumId }
                        ) { album ->

                            AlbumListItem(
                                album = album,
                                onClick = {
                                    selectedAlbumId = album.albumId
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// --------------------------------------------------
// ALBUM LIST ITEM
// --------------------------------------------------

@Composable
private fun AlbumListItem(
    album: AlbumItem,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AlbumSurface)
            .clickable {
                onClick()
            }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        AlbumArtwork(
            song = album.songs.first(),
            modifier = Modifier.size(76.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = album.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AlbumWhite,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = album.artist,
                fontSize = 12.sp,
                color = AlbumMuted,
                maxLines = 1
            )

            Text(
                text = "${album.songs.size} songs",
                fontSize = 11.sp,
                color = AlbumMuted
            )
        }

        Text(
            text = "›",
            fontSize = 28.sp,
            color = AlbumPurple,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

// --------------------------------------------------
// ALBUM SONG ROW
// --------------------------------------------------

@Composable
private fun AlbumSongRow(
    song: Song,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                onClick()
            }
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        AlbumArtwork(
            song = song,
            modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = song.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AlbumWhite,
                maxLines = 1
            )

            Text(
                text = song.artist,
                fontSize = 12.sp,
                color = AlbumMuted,
                maxLines = 1
            )
        }

        Text(
            text = "▶",
            fontSize = 16.sp,
            color = AlbumPurple
        )
    }
}

// --------------------------------------------------
// ALBUM ARTWORK
// --------------------------------------------------

@Composable
private fun AlbumArtwork(
    song: Song,
    modifier: Modifier = Modifier
) {

    val context = LocalContext.current

    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = song.artworkUri,
        key2 = song.albumId
    ) {

        value = withContext(Dispatchers.IO) {

            val albumArtworkUri = Uri.parse(
                "content://media/external/audio/albumart/${song.albumId}"
            )

            val artworkUris = listOfNotNull(
                song.artworkUri,
                albumArtworkUri
            )

            var decodedBitmap: Bitmap? = null

            for (uri in artworkUris) {

                decodedBitmap = try {

                    context.contentResolver
                        .openInputStream(uri)
                        ?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }

                } catch (e: Exception) {
                    null
                }

                if (decodedBitmap != null) {
                    break
                }
            }

            decodedBitmap
        }
    }

    if (bitmap != null) {

        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = song.album,
            modifier = modifier.clip(
                RoundedCornerShape(10.dp)
            ),
            contentScale = ContentScale.Crop
        )

    } else {

        Image(
            painter = painterResource(
                id = R.drawable.jepoymedia_fallback
            ),
            contentDescription = song.album,
            modifier = modifier.clip(
                RoundedCornerShape(10.dp)
            ),
            contentScale = ContentScale.Crop
        )
    }
}
