
package com.jepoyd.jepoymedia.ui.music

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jepoyd.jepoymedia.R
import com.jepoyd.jepoymedia.data.model.Song
import com.jepoyd.jepoymedia.data.repository.MusicRepository
import com.jepoyd.jepoymedia.player.FavoritesManager
import com.jepoyd.jepoymedia.player.MusicPlaybackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.jepoyd.jepoymedia.data.repository.SongMetadataManager

private val FavoritesBackground = Color(0xFF100D18)
private val FavoritesSurface = Color(0xFF1C1727)
private val FavoritesPurple = Color(0xFF9B6DFF)
private val FavoritesWhite = Color(0xFFF8F5FF)
private val FavoritesMuted = Color(0xFFAAA2B8)

@Composable
fun FavoritesScreen() {

    val context = LocalContext.current

    var songs by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                if (Build.VERSION.SDK_INT >= 33) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasPermission = granted
            if (!granted) {
                isLoading = false
            }
        }

    LaunchedEffect(Unit) {
        FavoritesManager.initialize(context)
    }

    LaunchedEffect(hasPermission) {

        if (hasPermission) {
            isLoading = true

        songs = withContext(Dispatchers.IO) {
            try {
                val loadedSongs = MusicRepository(
                    context.contentResolver
                ).getAllSongs()

                SongMetadataManager.applyOverrides(
                    context,
                    loadedSongs
                )
            } catch (e: SecurityException) {
                emptyList()
            } catch (e: Exception) {
                    emptyList()
                }
            }

            isLoading = false

        } else {
            val permission =
                if (Build.VERSION.SDK_INT >= 33) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }

            permissionLauncher.launch(permission)
        }
    }

    val favoriteIds = FavoritesManager.favoriteSongIds

    val favoriteSongs = songs.filter { song ->
        favoriteIds.contains(song.id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FavoritesBackground)
            .padding(horizontal = 20.dp)
    ) {

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Favorites",
            color = FavoritesWhite,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Your favorite tracks, all in one place.",
            color = FavoritesMuted,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    FavoritesSurface,
                    RoundedCornerShape(16.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "♥",
                color = Color(0xFFFF4F87),
                fontSize = 30.sp
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = "${favoriteSongs.size} Favorite Songs",
                    color = FavoritesWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Your personal collection",
                    color = FavoritesMuted,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = FavoritesPurple
                    )
                }
            }

            !hasPermission -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Audio permission is required to show your favorites.",
                        color = FavoritesMuted
                    )
                }
            }

            favoriteSongs.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "♡",
                            color = FavoritesPurple,
                            fontSize = 65.sp
                        )

                        Spacer(
                            modifier = Modifier.height(12.dp)
                        )

                        Text(
                            text = "No favorites yet",
                            color = FavoritesWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(
                            modifier = Modifier.height(6.dp)
                        )

                        Text(
                            text = "Tap the heart on a song in Now Playing to save it here.",
                            color = FavoritesMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = favoriteSongs,
                        key = { it.id }
                    ) { song ->

                        FavoriteSongItem(
                            song = song,
                            onClick = {
                                MusicPlaybackManager.playSong(
                                    context = context,
                                    song = song,
                                    songs = favoriteSongs
                                )
                            },
                            onRemove = {
                                FavoritesManager.toggleFavorite(
                                    context = context,
                                    songId = song.id
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteSongItem(
    song: Song,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                FavoritesSurface,
                RoundedCornerShape(15.dp)
            )
            .clickable {
                onClick()
            }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        FavoriteArtwork(
            song = song,
            modifier = Modifier
    .width(48.dp)
    .height(64.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.title,
                color = FavoritesWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = song.artist,
                color = FavoritesMuted,
                fontSize = 11.sp,
                maxLines = 1
            )

            Text(
                text = song.album,
                color = FavoritesPurple,
                fontSize = 10.sp,
                maxLines = 1
            )
        }

        IconButton(
            onClick = onRemove
        ) {
            Text(
                text = "♥",
                color = Color(0xFFFF4F87),
                fontSize = 25.sp
            )
        }
    }
}
@Composable
private fun FavoriteArtwork(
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
                song.artworkUri?.let { artworkUri ->
                    context.contentResolver
                        .openInputStream(artworkUri)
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