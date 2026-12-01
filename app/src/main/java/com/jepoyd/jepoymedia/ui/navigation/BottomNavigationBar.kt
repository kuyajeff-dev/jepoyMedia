package com.jepoyd.jepoymedia.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color

import com.jepoyd.jepoymedia.AppBackground
import com.jepoyd.jepoymedia.AppSurface
import com.jepoyd.jepoymedia.AppPurple
import com.jepoyd.jepoymedia.AppWhite
import com.jepoyd.jepoymedia.AppMuted

@Composable
fun BottomNavigationBar(
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    val tabs = listOf(
        Triple("Home", "⌂", "Home"),
        Triple("Music", "♫", "Music"),
        Triple("Videos", "▶", "Videos"),
        Triple("Favorites", "♥", "Favorites"),
        Triple("Albums", "▤", "Albums"),
        Triple("Playlists", "☷", "Playlists"),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface)
            .navigationBarsPadding()
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val isSelected = selectedTab == tab.first

            val itemColor = if (isSelected) {
                if (tab.first == "Favorites") {
                    Color(0xFFFF4F87)
                } else {
                    AppPurple
                }
            } else {
                AppMuted
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onTabSelected(tab.first)
                    }
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tab.second,
                    color = itemColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = tab.third,
                    color = itemColor,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    }
                )
            }
        }
    }
}