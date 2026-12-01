
package com.jepoyd.jepoymedia.ui.music

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.material3.ExperimentalMaterial3Api
import com.jepoyd.jepoymedia.player.AudioEqualizerManager

private val EqualizerBackground = Color(0xFF100D18)
private val EqualizerCard = Color(0xFF211B2D)
private val EqualizerAccent = Color(0xFFBB86FC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    onBack: () -> Unit
) {
    val manager = AudioEqualizerManager

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EqualizerBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text(
                    text = "‹ Back",
                    color = EqualizerAccent,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "EQUALIZER",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.weight(1f))

            Spacer(modifier = Modifier.width(55.dp))
        }

        // Equalizer main switch
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = EqualizerCard
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Equalizer",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (manager.isEnabled) {
                            "Sound effects enabled"
                        } else {
                            "Sound effects disabled"
                        },
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }

                Switch(
                    checked = manager.isEnabled,
                    onCheckedChange = {
                        manager.toggleEqualizer(it)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (!manager.isInitialized) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = EqualizerCard
                ),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Equalizer not ready",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Play a song first to initialize the audio effects.",
                        color = Color.LightGray,
                        fontSize = 14.sp
                    )
                }
            }

            manager.errorMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = it,
                    color = Color.Red,
                    fontSize = 13.sp
                )
            }

            return
        }

        // Presets
        SectionTitle("Sound Presets")

        Text(
            text = "Selected: ${manager.selectedPreset}",
            color = EqualizerAccent,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            manager.presets.forEachIndexed { index, preset ->

                FilterChip(
                    selected = manager.selectedPreset == preset,
                    onClick = {
                        manager.applyPreset(index)
                    },
                    label = {
                        Text(preset)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EqualizerAccent,
                        selectedLabelColor = Color.Black,
                        containerColor = EqualizerCard,
                        labelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Frequency bands
        SectionTitle("Frequency Bands")

        Text(
            text = "Adjust each frequency to customize your sound.",
            color = Color.LightGray,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = EqualizerCard
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                manager.bands.forEach { band ->

                    Column(
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${band.frequency} Hz",
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = "%.1f dB".format(
                                    band.level / 100f
                                ),
                                color = EqualizerAccent,
                                fontSize = 13.sp
                            )
                        }

                        Slider(
                            value = band.level.toFloat(),
                            onValueChange = { value ->
                                manager.setBandLevel(
                                    band.index,
                                    value.toInt()
                                )
                            },
                            valueRange = band.minLevel.toFloat()..
                                band.maxLevel.toFloat(),
                            enabled = manager.isEnabled
                        )
                    }
                }

                Text(
                    text = "Lower frequencies affect bass. Higher frequencies affect treble.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Bass Boost
        SectionTitle("Bass Boost")

        EffectCard(
            title = "Bass Boost",
            description = "Enhance low-frequency sound.",
            checked = manager.isBassBoostEnabled,
            onCheckedChange = {
                manager.toggleBassBoost(it)
            },
            strength = manager.bassStrength,
            onStrengthChange = {
                manager.updateBassStrength(it)
            },
            enabled = manager.bassBoostSupported
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Virtualizer
        SectionTitle("Virtualizer")

        EffectCard(
            title = "Virtualizer",
            description = "Create a wider, more spacious sound.",
            checked = manager.isVirtualizerEnabled,
            onCheckedChange = {
                manager.toggleVirtualizer(it)
            },
            strength = manager.virtualizerStrength,
            onStrengthChange = {
                manager.updateVirtualizerStrength(it)
            },
            enabled = manager.virtualizerSupported
        )

        manager.errorMessage?.let {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = it,
                color = Color.Red,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
private fun SectionTitle(
    title: String
) {
    Text(
        text = title,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
private fun EffectCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    strength: Int,
    onStrengthChange: (Int) -> Unit,
    enabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = EqualizerCard
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    Text(
                        text = description,
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }

                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    enabled = enabled
                )
            }

            if (enabled) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Strength",
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "${strength / 10}%",
                        color = EqualizerAccent,
                        fontSize = 13.sp
                    )
                }

                Slider(
                    value = strength.toFloat(),
                    onValueChange = {
                        onStrengthChange(it.toInt())
                    },
                    valueRange = 0f..1000f,
                    enabled = checked
                )
            } else {
                Text(
                    text = "Strength control is not supported on this device.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}
