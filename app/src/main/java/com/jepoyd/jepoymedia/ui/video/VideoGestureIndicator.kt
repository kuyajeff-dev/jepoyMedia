
package com.jepoyd.jepoymedia.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun VideoGestureIndicator(
    gestureType: String,
    value: Float,
    modifier: Modifier = Modifier
) {
    if (gestureType.isEmpty()) return

    val isBrightness =
        gestureType == "brightness"

    Box(
        modifier = modifier
            .width(100.dp)
            .background(
                Color(0xDD1C1727),
                RoundedCornerShape(18.dp)
            )
            .padding(
                horizontal = 12.dp,
                vertical = 18.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment =
                Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isBrightness) "☀" else "🔊",
                color = Color.White
            )

            Text(
                text = "${(value * 100).toInt()}%",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(100.dp)
                    .background(
                        Color(0xFF453957),
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(
                            value.coerceIn(0f, 1f)
                        )
                        .background(
                            Color(0xFF9B6DFF),
                            RoundedCornerShape(8.dp)
                        )
                )
            }
        }
    }
}
