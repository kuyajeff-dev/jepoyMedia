package com.jepoyd.jepoymedia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

import com.jepoyd.jepoymedia.AppPurple
import com.jepoyd.jepoymedia.AppWhite
import com.jepoyd.jepoymedia.AppMuted
import com.jepoyd.jepoymedia.AppSurface

// empty library screen
@Composable
fun EmptyLibraryScreen(
    title: String
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = title,
            color = AppWhite,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(25.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    AppSurface,
                    RoundedCornerShape(20.dp)
                )
                .padding(30.dp),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = "$title will appear here.",
                color = AppMuted,
                fontSize = 14.sp
            )
        }
    }
}
