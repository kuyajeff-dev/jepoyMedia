package com.jepoyd.jepoymedia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

import com.jepoyd.jepoymedia.AppPurple
import com.jepoyd.jepoymedia.AppWhite
import com.jepoyd.jepoymedia.AppMuted
import com.jepoyd.jepoymedia.AppSurface
import com.jepoyd.jepoymedia.AppSurfaceLight

// featured music card
@Composable
fun FeaturedMusicCard() {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                AppSurface,
                RoundedCornerShape(24.dp)
            )
            .padding(22.dp)
    ) {

        Column {

            Text(
                text = "YOUR MUSIC LIBRARY",
                color = AppPurple,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Every beat.\nEvery moment.",
                color = AppWhite,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 34.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Your favorite music, all in one place.",
                color = AppMuted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .background(
                        AppPurple,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(
                        horizontal = 18.dp,
                        vertical = 11.dp
                    )
            ) {

                Text(
    text = "♫  MUSIC PLAYER",
    color = AppWhite,
    fontSize = 12.sp,
    fontWeight = FontWeight.Bold
)
            }
        }
    }
}

// recently played card
@Composable
fun EmptyRecentCard(
    onClick: () -> Unit
) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                AppSurface,
                RoundedCornerShape(18.dp)
            )
            .clickable {
                onClick()
            }
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "♫",
                color = AppPurple,
                fontSize = 32.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Recently Played",
                color = AppWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Tap to view your listening history.",
                color = AppMuted,
                fontSize = 12.sp
            )
        }
    }
}

// reusable library card
@Composable
fun LibraryCard(
    icon: String,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    iconColor: Color = AppPurple
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                AppSurface,
                RoundedCornerShape(16.dp)
            )
            .clickable(
                enabled = onClick != null
            ) {
                onClick?.invoke()
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(45.dp)
                .background(
                    AppSurfaceLight,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = icon,
                color = iconColor,
                fontSize = 23.sp
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = title,
                color = AppWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = subtitle,
                color = AppMuted,
                fontSize = 12.sp
            )
        }
    }
}
