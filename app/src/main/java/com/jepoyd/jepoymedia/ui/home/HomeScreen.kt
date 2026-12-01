package com.jepoyd.jepoymedia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale

import com.jepoyd.jepoymedia.AppPurple
import com.jepoyd.jepoymedia.AppWhite
import com.jepoyd.jepoymedia.AppMuted
import com.jepoyd.jepoymedia.AppSurface
import com.jepoyd.jepoymedia.R

@Composable
fun HomeScreen(
    onFavoritesClick: () -> Unit,
    onMusicClick: () -> Unit,
    onAlbumsClick: () -> Unit,
    onRecentlyPlayedClick: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {

        Spacer(modifier = Modifier.height(24.dp))

        // App branding
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Image(
    painter = painterResource(
        id = R.drawable.jepoymedia_fallback
    ),
    contentDescription = "JepoyMedia Logo",
    modifier = Modifier
        .size(46.dp)
        .background(
            AppPurple,
            RoundedCornerShape(14.dp)
        ),
    contentScale = ContentScale.Fit
)

            Spacer(modifier = Modifier.width(12.dp))

            Column {

                Text(
                    text = "jepoyMedia",
                    color = AppWhite,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "YOUR MUSIC. YOUR WORLD.",
                    color = AppMuted,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Welcome message
        Text(
            text = "Welcome back",
            color = AppMuted,
            fontSize = 14.sp
        )

        Text(
            text = "Feel the music.",
            color = AppWhite,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Featured card
        FeaturedMusicCard()

        Spacer(modifier = Modifier.height(30.dp))

        // Library heading
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = "Your library",
                color = AppWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "ON DEVICE",
                color = AppMuted,
                fontSize = 10.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // All songs
        LibraryCard(
            icon = "♫",
            title = "All Songs",
            subtitle = "Browse your music collection",
            onClick = onMusicClick
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Albums
        LibraryCard(
            icon = "▤",
            title = "Albums",
            subtitle = "Explore your albums",
            onClick = onAlbumsClick
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Favorites
        LibraryCard(
            icon = "♥",
            title = "Favorites",
            subtitle = "Your favorite tracks",
            onClick = onFavoritesClick,
            iconColor = Color(0xFFFF4F87)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Recently played
        Text(
            text = "Recently played",
            color = AppWhite,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        EmptyRecentCard(
            onClick = onRecentlyPlayedClick
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}
