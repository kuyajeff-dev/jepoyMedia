
package com.jepoyd.jepoymedia.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val SpeedOptions = listOf(
    0.5f,
    1.0f,
    1.5f,
    2.0f,
    2.5f,
    3.0f,
    3.5f,
    4.0f
)

@Composable
fun PlaybackSpeedOverlay(
    playbackSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth(0.86f)
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xDD17131D))
            .padding(
                horizontal = 20.dp,
                vertical = 16.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            SpeedOptions.forEach { speed ->

                Text(
                    text = "${speed}x",
                    color = if (playbackSpeed == speed) {
                        Color(0xFF9B6DFF)
                    } else {
                        Color.White
                    },
                    fontSize = 12.sp,
                    fontWeight = if (playbackSpeed == speed) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                    modifier = Modifier
                        .clickable {
                            onSpeedSelected(speed)
                        }
                        .padding(
                            horizontal = 2.dp,
                            vertical = 6.dp
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "0.25x",
                color = Color.White,
                fontSize = 12.sp
            )

            Slider(
                value = playbackSpeed,
                onValueChange = { newSpeed ->

                    val roundedSpeed =
                        (newSpeed * 4f).roundToInt() / 4f

                    onSpeedChange(
                        roundedSpeed.coerceIn(0.25f, 4f)
                    )
                },
                valueRange = 0.25f..4f,
                steps = 14,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )

            Text(
                text = "4.0x",
                color = Color.White,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "▶  ${playbackSpeed}x Speed Playing",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
