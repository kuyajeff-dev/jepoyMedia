
package com.jepoyd.jepoymedia.ui.music

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.compose.material3.ExperimentalMaterial3Api
import com.jepoyd.jepoymedia.data.model.Song
import com.jepoyd.jepoymedia.player.MusicPlaybackManager
import com.jepoyd.jepoymedia.player.FavoritesManager
import com.jepoyd.jepoymedia.player.SleepTimerManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.painterResource
import com.jepoyd.jepoymedia.R

private val PlayerBackground = Color(0xFF100D18)
private val PlayerSurface = Color(0xFF1C1727)
private val PlayerPurple = Color(0xFF9B6DFF)
private val PlayerWhite = Color(0xFFF8F5FF)
private val PlayerMuted = Color(0xFFAAA2B8)

@Composable
fun MiniPlayer(
    onClick: () -> Unit
) {
    val song = MusicPlaybackManager.currentSong
    val isPlaying = MusicPlaybackManager.isPlaying

    if (song == null) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .background(
                PlayerSurface,
                RoundedCornerShape(15.dp)
            )
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtwork(
            song = song,
            modifier = Modifier
                .width(42.dp)
                .height(56.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.title,
                color = PlayerWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Text(
                text = song.artist,
                color = PlayerMuted,
                fontSize = 11.sp,
                maxLines = 1
            )
        }

        IconButton(
            onClick = {
                MusicPlaybackManager.playPause()
            }
        ) {
            Text(
                text = if (isPlaying) "Ⅱ" else "▶",
                color = PlayerPurple,
                fontSize = 23.sp
            )
        }

        IconButton(
            onClick = {
                MusicPlaybackManager.next()
            }
        ) {
            Text(
                text = "»",
                color = PlayerWhite,
                fontSize = 25.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    onBack: () -> Unit,
    onEqualizerClick: () -> Unit = {}
) {
    val song = MusicPlaybackManager.currentSong
    val isPlaying = MusicPlaybackManager.isPlaying
    val isBuffering = MusicPlaybackManager.isBuffering
    val duration = song?.duration ?: 0L

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        FavoritesManager.initialize(context)
    }

    val isFavorite = song?.let {
        FavoritesManager.isFavorite(it.id)
    } ?: false

    val isShuffleEnabled =
        MusicPlaybackManager.isShuffleEnabled

    val repeatMode =
        MusicPlaybackManager.repeatMode

    var currentPosition by remember {
        mutableStateOf(0L)
    }

    var isSeeking by remember {
        mutableStateOf(false)
    }

    var showSleepTimerDialog by remember {
        mutableStateOf(false)
    }

    var customMinutes by remember {
        mutableStateOf("30")
    }

    LaunchedEffect(song?.id) {
        currentPosition = 0L

        while (true) {
            if (!isSeeking) {
                currentPosition =
                    MusicPlaybackManager.getCurrentPosition()
            }
            delay(500)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayerBackground)
    ) {
        // Artwork uses only part of the available screen height.
        val artworkHeight = (maxHeight * 0.32f)
            .coerceIn(140.dp, 250.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {

            // Top navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⌄",
                    color = PlayerWhite,
                    fontSize = 32.sp,
                    modifier = Modifier.clickable {
                        onBack()
                    }
                )

                Spacer(modifier = Modifier.weight(1f))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NOW PLAYING",
                        color = PlayerWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Text(
                        text = "JEPOYMEDIA",
                        color = PlayerPurple,
                        fontSize = 9.sp,
                        letterSpacing = 3.sp
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onEqualizerClick
                ) {
                    Text(
                        text = "♫",
                        color = PlayerPurple,
                        fontSize = 28.sp
                    )
                }
            }

            if (song == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Choose a song to start playing",
                        color = PlayerMuted
                    )
                }
            } else {

                Spacer(modifier = Modifier.height(8.dp))

                // Album artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(artworkHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0x889B6DFF),
                                        Color(0x559B6DFF),
                                        Color(0x009B6DFF)
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    AlbumArtwork(
                        song = song,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Song information and Favorite button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = song.title,
                            color = PlayerWhite,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = song.artist,
                            color = PlayerMuted,
                            fontSize = 14.sp,
                            maxLines = 1
                        )

                        Text(
                            text = song.album,
                            color = PlayerPurple,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = {
                            FavoritesManager.toggleFavorite(
                                context = context,
                                songId = song.id
                            )
                        },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Text(
                            text = if (isFavorite) "♥" else "♡",
                            color = if (isFavorite) {
                                Color(0xFFFF4F87)
                            } else {
                                PlayerMuted
                            },
                            fontSize = 34.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Playback progress
                Slider(
                    value = currentPosition.coerceIn(
                        0L,
                        duration.coerceAtLeast(1L)
                    ).toFloat(),
                    onValueChange = {
                        isSeeking = true
                        currentPosition = it.toLong()
                    },
                    onValueChangeFinished = {
                        MusicPlaybackManager.seekTo(currentPosition)
                        isSeeking = false
                    },
                    valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = PlayerPurple,
                        activeTrackColor = PlayerPurple,
                        inactiveTrackColor = PlayerSurface
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatPlayerTime(currentPosition),
                        color = PlayerMuted,
                        fontSize = 11.sp
                    )

                    Text(
                        text = formatPlayerTime(duration),
                        color = PlayerMuted,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Shuffle and Repeat controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            MusicPlaybackManager.toggleShuffle()
                        }
                    ) {
                        Text(
                            text = if (isShuffleEnabled) {
                                "🔀 ON"
                            } else {
                                "🔀"
                            },
                            color = if (isShuffleEnabled) {
                                PlayerPurple
                            } else {
                                PlayerMuted
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TextButton(
                        onClick = {
                            MusicPlaybackManager.cycleRepeatMode()
                        }
                    ) {
                        val repeatText = when (repeatMode) {
                            Player.REPEAT_MODE_ALL -> "↻ ALL"
                            Player.REPEAT_MODE_ONE -> "↻ 1"
                            else -> "↻ OFF"
                        }

                        Text(
                            text = repeatText,
                            color = if (
                                repeatMode != Player.REPEAT_MODE_OFF
                            ) {
                                PlayerPurple
                            } else {
                                PlayerMuted
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Sleep Timer controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            showSleepTimerDialog = true
                        }
                    ) {
                        Text(
                            text = if (SleepTimerManager.isRunning) {
                                "◷ ${SleepTimerManager.formatTime(SleepTimerManager.remainingTimeMillis)}"
                            } else {
                                "◷ Sleep Timer"
                            },
                            color = if (SleepTimerManager.isRunning) {
                                PlayerPurple
                            } else {
                                PlayerMuted
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (SleepTimerManager.isRunning) {
                        TextButton(
                            onClick = {
                                SleepTimerManager.cancel()
                            }
                        ) {
                            Text(
                                text = "CANCEL",
                                color = Color(0xFFFF6B6B),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Previous, Play/Pause and Next controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            MusicPlaybackManager.previous()
                        },
                        modifier = Modifier.size(54.dp)
                    ) {
                        Text(
                            text = "◀|",
                            color = PlayerWhite,
                            fontSize = 22.sp
                        )
                    }

                    Button(
                        onClick = {
                            MusicPlaybackManager.playPause()
                        },
                        modifier = Modifier.size(76.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlayerPurple
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = if (isBuffering) {
                                "…"
                            } else if (isPlaying) {
                                "Ⅱ"
                            } else {
                                "▶"
                            },
                            color = PlayerWhite,
                            fontSize = 29.sp
                        )
                    }

                    IconButton(
                        onClick = {
                            MusicPlaybackManager.next()
                        },
                        modifier = Modifier.size(54.dp)
                    ) {
                        Text(
                            text = "|▶",
                            color = PlayerWhite,
                            fontSize = 22.sp
                        )
                    }
                }
            }
        }
    }

    // Sleep Timer dialog
    if (showSleepTimerDialog) {
        AlertDialog(
            onDismissRequest = {
                showSleepTimerDialog = false
            },
            containerColor = PlayerSurface,
            title = {
                Text(
                    text = "Sleep Timer",
                    color = PlayerWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pause music automatically after:",
                        color = PlayerMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(15, 30, 45, 60).forEach { minutes ->
                            TextButton(
                                onClick = {
                                    SleepTimerManager.start(
                                        minutes * 60_000L
                                    ) {
                                        MusicPlaybackManager.pause()
                                    }

                                    showSleepTimerDialog = false
                                }
                            ) {
                                Text(
                                    text = "${minutes}m",
                                    color = PlayerPurple
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = {
                            customMinutes = it.filter { char ->
                                char.isDigit()
                            }
                        },
                        label = {
                            Text("Custom minutes")
                        },
                        singleLine = true
                    )

                    Text(
                        text = "Maximum duration: 24 hours",
                        color = PlayerMuted,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minutes = customMinutes.toLongOrNull()

                        if (minutes != null && minutes in 1L..1440L) {
                            SleepTimerManager.start(
                                minutes * 60_000L
                            ) {
                                MusicPlaybackManager.pause()
                            }

                            showSleepTimerDialog = false
                        }
                    }
                ) {
                    Text(
                        text = "START",
                        color = PlayerPurple
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSleepTimerDialog = false
                    }
                ) {
                    Text(
                        text = "CLOSE",
                        color = PlayerMuted
                    )
                }
            }
        )
    }
}


@Composable
private fun AlbumArtwork(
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
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF292137)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Artwork for ${song.title}",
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

private fun formatPlayerTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0L) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%d:%02d".format(minutes, seconds)
}