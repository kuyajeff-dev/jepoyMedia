
package com.jepoyd.jepoymedia.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

import androidx.core.content.ContextCompat

import com.jepoyd.jepoymedia.data.model.Video
import com.jepoyd.jepoymedia.player.MusicPlaybackManager

import com.jepoyd.jepoymedia.ui.music.EqualizerScreen
import com.jepoyd.jepoymedia.ui.music.FavoritesScreen
import com.jepoyd.jepoymedia.ui.music.MiniPlayer
import com.jepoyd.jepoymedia.ui.music.MusicLibraryScreen
import com.jepoyd.jepoymedia.ui.music.NowPlayingScreen
import com.jepoyd.jepoymedia.ui.music.PlaylistsScreen
import com.jepoyd.jepoymedia.ui.music.RecentlyPlayedScreen
import com.jepoyd.jepoymedia.ui.music.AlbumsScreen

import com.jepoyd.jepoymedia.ui.video.VideoPlayerScreen
import com.jepoyd.jepoymedia.ui.video.VideoLibraryScreen

import com.jepoyd.jepoymedia.AppBackground
import com.jepoyd.jepoymedia.ui.home.HomeScreen

@Composable
fun JepoyMediaApp() {

    val context = LocalContext.current

    var selectedTab by remember {
        mutableStateOf("Home")
    }

    var showNowPlaying by remember {
        mutableStateOf(false)
    }

    var showEqualizer by remember {
        mutableStateOf(false)
    }

    var selectedVideo by remember {
        mutableStateOf<Video?>(null)
    }

    // Shared video list from VideoLibraryScreen.
    var videoList by remember {
        mutableStateOf<List<Video>>(emptyList())
    }

    val currentSong = MusicPlaybackManager.currentSong

    // NOTIFICATION PERMISSION

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->

            if (isGranted) {
                Log.d("JepoyMedia", "Notification permission granted")
            } else {
                Log.d("JepoyMedia", "Notification permission denied")
            }
        }

    LaunchedEffect(Unit) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val permission = Manifest.permission.POST_NOTIFICATIONS

            val permissionStatus =
                ContextCompat.checkSelfPermission(context, permission)

            if (permissionStatus != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(permission)
            }
        }
    }

    // VIDEO PERMISSION

    val videoPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fullAccess =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                    permissions[Manifest.permission.READ_MEDIA_VIDEO] == true ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_MEDIA_VIDEO
                        ) == PackageManager.PERMISSION_GRANTED

                } else {

                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                }

            val selectedPermission =
                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

            val selectedAccess =
                Build.VERSION.SDK_INT >= 34 &&
                    (
                        permissions[selectedPermission] == true ||
                            ContextCompat.checkSelfPermission(
                                context,
                                selectedPermission
                            ) == PackageManager.PERMISSION_GRANTED
                    )

            if (fullAccess || selectedAccess) {

                selectedTab = "Videos"

                Log.d("JepoyMedia", "Video permission granted")

            } else {

                Log.d("JepoyMedia", "Video permission denied")
            }
        }

    // REQUEST VIDEO ACCESS

    val requestVideoAccess = {

        when {

            Build.VERSION.SDK_INT >= 34 -> {

                videoPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_MEDIA_VIDEO,
                        "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
                    )
                )
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {

                videoPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_MEDIA_VIDEO
                    )
                )
            }

            else -> {

                videoPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    )
                )
            }
        }
    }

    // ANDROID BACK BUTTON

    BackHandler(
        enabled = showEqualizer || showNowPlaying || selectedTab != "Home"
    ) {

        when {

            showEqualizer -> {
                showEqualizer = false
            }

            showNowPlaying -> {
                showNowPlaying = false
            }

            else -> {
                selectedTab = "Home"
            }
        }
    }

    // MAIN APP LAYOUT

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppBackground
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            // MAIN SCREEN CONTENT

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {

                // NOW PLAYING AND EQUALIZER

                if (showNowPlaying) {

                    if (showEqualizer) {

                        EqualizerScreen(
                            onBack = {
                                showEqualizer = false
                            }
                        )

                    } else {

                        NowPlayingScreen(
                            onBack = {
                                showNowPlaying = false
                            },
                            onEqualizerClick = {
                                showEqualizer = true
                            }
                        )
                    }

                } else {

                    // MAIN TAB NAVIGATION

                    when (selectedTab) {

                        "Home" -> {

                            HomeScreen(
                                onFavoritesClick = {
                                    selectedTab = "Favorites"
                                },
                                onMusicClick = {
                                    selectedTab = "Music"
                                },
                                onAlbumsClick = {
                                    selectedTab = "Albums"
                                },
                                onRecentlyPlayedClick = {
                                    selectedTab = "RecentlyPlayed"
                                }
                            )
                        }

                        "Music" -> {
                            MusicLibraryScreen()
                        }

                        "Videos" -> {

                            val currentVideo = selectedVideo

                            if (currentVideo != null) {

                                VideoPlayerScreen(
                                    video = currentVideo,
                                    onBack = {
                                        selectedVideo = null
                                    },
                                    videoList = videoList,
                                    onVideoChange = { newVideo ->
                                        selectedVideo = newVideo
                                    }
                                )

                            } else {

                                VideoLibraryScreen(
                                    onVideoClick = { video ->
                                        selectedVideo = video
                                    },
                                    onVideosLoaded = { loadedVideos ->
                                        videoList = loadedVideos
                                    }
                                )
                            }
                        }

                        "Favorites" -> {
                            FavoritesScreen()
                        }

                        "Albums" -> {

                            AlbumsScreen(
                                onBack = {
                                    selectedTab = "Home"
                                }
                            )
                        }

                        "Playlists" -> {
                            PlaylistsScreen()
                        }

                        "RecentlyPlayed" -> {

                            RecentlyPlayedScreen(
                                onBack = {
                                    selectedTab = "Home"
                                }
                            )
                        }

                        else -> {

                            HomeScreen(
                                onFavoritesClick = {
                                    selectedTab = "Favorites"
                                },
                                onMusicClick = {
                                    selectedTab = "Music"
                                },
                                onAlbumsClick = {
                                    selectedTab = "Albums"
                                },
                                onRecentlyPlayedClick = {
                                    selectedTab = "RecentlyPlayed"
                                }
                            )
                        }
                    }
                }
            }

            // MINI PLAYER

            if (!showNowPlaying &&
                selectedVideo == null &&
                currentSong != null
            ) {

                MiniPlayer(
                    onClick = {
                        showNowPlaying = true
                    }
                )
            }

            // BOTTOM NAVIGATION

            if (!showNowPlaying && selectedVideo == null) {

                BottomNavigationBar(
                    selectedTab = selectedTab,
                    onTabSelected = { selected ->

                        if (selected == "Videos") {

                            val videoPermission =
                                if (Build.VERSION.SDK_INT >=
                                    Build.VERSION_CODES.TIRAMISU
                                ) {
                                    Manifest.permission.READ_MEDIA_VIDEO
                                } else {
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                }

                            val selectedPermission =
                                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

                            val fullAccess =
                                ContextCompat.checkSelfPermission(
                                    context,
                                    videoPermission
                                ) == PackageManager.PERMISSION_GRANTED

                            val partialAccess =
                                Build.VERSION.SDK_INT >= 34 &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        selectedPermission
                                    ) == PackageManager.PERMISSION_GRANTED

                            if (fullAccess || partialAccess) {

                                selectedTab = "Videos"

                            } else {

                                requestVideoAccess()
                            }

                        } else {

                            selectedTab = selected
                        }
                    }
                )
            }
        }
    }
}
