
package com.jepoyd.jepoymedia.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DisplayPanelBackground = Color(0xFF211A30)
private val DisplayPanelSurface = Color(0xFF2B223D)
private val DisplayPurple = Color(0xFF9B6DFF)
private val DisplayText = Color(0xFFF8F5FF)
private val DisplayMuted = Color(0xFFAAA2B8)

@Composable
fun VideoDisplaySettings(
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
    onResetBrightness: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                DisplayPanelBackground,
                RoundedCornerShape(22.dp)
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "DISPLAY SETTINGS",
                    color = DisplayText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "Adjust your viewing experience",
                    color = DisplayMuted,
                    fontSize = 11.sp
                )
            }

            Text(
                text = "✕",
                color = DisplayMuted,
                fontSize = 20.sp,
                modifier = Modifier
                    .clickable(onClick = onClose)
                    .padding(6.dp)
            )
        }

        Spacer(modifier = Modifier.size(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "☀",
                color = DisplayPurple,
                fontSize = 22.sp
            )

            Text(
                text = "Brightness",
                color = DisplayText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            )

            Text(
                text = "${(brightness * 100).toInt()}%",
                color = DisplayPurple,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Slider(
            value = brightness.coerceIn(0f, 1f),
            onValueChange = onBrightnessChange,
            valueRange = 0f..1f
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dim",
                color = DisplayMuted,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Bright",
                color = DisplayMuted,
                fontSize = 11.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Reset",
                color = DisplayText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .background(
                        DisplayPanelSurface,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onResetBrightness)
                    .padding(vertical = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Text(
                text = "Done",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .background(
                        DisplayPurple,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onClose)
                    .padding(vertical = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
