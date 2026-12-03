
package com.jepoyd.jepoymedia.ui.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MenuBackground = Color(0xFF211A30)
private val MenuSurface = Color(0xFF2B223D)
private val MenuPurple = Color(0xFF9B6DFF)
private val MenuText = Color(0xFFF8F5FF)
private val MenuMuted = Color(0xFFAAA2B8)

@Composable
fun VideoPlayerMoreMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onPlaybackSpeed: () -> Unit,
    onNormalSpeed: () -> Unit,
    onAction: (String) -> Unit = {},
    selectedAspectRatio: String = "Fit",
    onAspectRatio: (String) -> Unit = {}
) {
    val moreExpanded = remember { mutableStateOf(false) }
    val aspectExpanded = remember { mutableStateOf(false) }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = {
            moreExpanded.value = false
            aspectExpanded.value = false
            onDismiss()
        },
        modifier = Modifier.background(
            MenuBackground,
            RoundedCornerShape(22.dp)
        )
    ) {
        when {
            aspectExpanded.value -> {
                AspectRatioMenu(
                    selected = selectedAspectRatio,
                    onBack = {
                        aspectExpanded.value = false
                    },
                    onSelect = {
                        onAspectRatio(it)
                        aspectExpanded.value = false
                        onDismiss()
                    }
                )
            }

            moreExpanded.value -> {
                MoreMenuContent(
                    onBack = {
                        moreExpanded.value = false
                    },
                    onAction = {
                        onAction(it)
                        onDismiss()
                    }
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "VIDEO OPTIONS",
                        color = MenuMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(
                            start = 4.dp,
                            bottom = 14.dp
                        )
                    )

                    val items = listOf(
                        MenuItem("Playing Queue", "☷"),
                        MenuItem("Aspect Ratio", "▣"),
                        MenuItem("Display Settings", "☼"),
                        MenuItem("Bookmark", "☆"),
                        MenuItem("Cut", "✂"),
                        MenuItem("Favourite", "♥"),
                        MenuItem("Add to Playlist", "＋"),
                        MenuItem("Information", "ⓘ"),
                        MenuItem("Share", "↗"),
                        MenuItem("Tutorial", "▶"),
                        MenuItem("More", "•••")
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                rowItems.forEach { item ->
                                    MenuIconItem(
                                        item = item,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            when (item.title) {
                                                "More" -> {
                                                    moreExpanded.value = true
                                                }

                                                "Aspect Ratio" -> {
                                                    aspectExpanded.value = true
                                                }

                                                else -> {
                                                    onAction(item.title)
                                                }
                                            }
                                        }
                                    )
                                }

                                repeat(3 - rowItems.size) {
                                    Spacer(
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MenuItem(
    val title: String,
    val icon: String
)

@Composable
private fun MenuIconItem(
    item: MenuItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .background(
                    MenuSurface,
                    RoundedCornerShape(17.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.icon,
////                color = MenuPurple,
                fontSize = 25.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(7.dp))

        Text(
            text = item.title,
            color = MenuText,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun AspectRatioMenu(
    selected: String,
    onBack: () -> Unit,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .width(270.dp)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onBack)
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹",
                color = MenuPurple,
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = "Aspect Ratio",
                    color = MenuText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Choose video display mode",
                    color = MenuMuted,
                    fontSize = 11.sp
                )
            }
        }

        val options = listOf(
            Triple("Fit", "▣", "Show the entire video"),
            Triple("Fill", "▤", "Fill the screen"),
            Triple("Zoom", "⌕", "Enlarge and crop"),
            Triple("Stretch", "↔", "Stretch to screen")
        )

        options.forEach { option ->
            val isSelected = selected == option.first

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isSelected) {
                            Color(0xFF352747)
                        } else {
                            Color.Transparent
                        },
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        onSelect(option.first)
                    }
                    .padding(
                        horizontal = 10.dp,
                        vertical = 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = option.second,
                    color = MenuPurple,
                    fontSize = 21.sp,
                    modifier = Modifier.width(38.dp)
                )

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = option.first,
                        color = MenuText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = option.third,
                        color = MenuMuted,
                        fontSize = 11.sp
                    )
                }

                if (isSelected) {
                    Text(
                        text = "✓",
                        color = MenuPurple,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreMenuContent(
    onBack: () -> Unit,
    onAction: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .width(270.dp)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onBack)
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹",
                color = MenuPurple,
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "More",
                color = MenuText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        MoreSectionTitle("TOOLS")

        MoreMenuItem("Disable", "⚙", enabled = false)
        MoreMenuItem("Delete", "⌫") { onAction("Delete") }
        MoreMenuItem("Rename", "✎") { onAction("Rename") }
        MoreMenuItem("Lock", "▣") { onAction("Lock") }
        MoreMenuItem("Settings", "⚙") { onAction("Settings") }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF443653))
        )

        Spacer(modifier = Modifier.height(12.dp))

        MoreSectionTitle("HELP")

        MoreMenuItem("Disable", "ⓘ", enabled = false)
        MoreMenuItem("FAQ", "?") { onAction("FAQ") }
        MoreMenuItem("Check for updates", "↻") {
            onAction("Check for updates")
        }
        MoreMenuItem("Bug report", "⚑") {
            onAction("Bug report")
        }
        MoreMenuItem("About", "ⓘ") {
            onAction("About")
        }
    }
}

@Composable
private fun MoreSectionTitle(title: String) {
    Text(
        text = title,
        color = MenuMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(
            start = 5.dp,
            bottom = 7.dp
        )
    )
}

@Composable
private fun MoreMenuItem(
    title: String,
    icon: String,
    enabled: Boolean = true,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                onClick = onClick
            )
            .padding(
                horizontal = 5.dp,
                vertical = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = icon,
            color = if (enabled) MenuPurple else MenuMuted,
            fontSize = 19.sp,
            modifier = Modifier.width(32.dp)
        )

        Text(
            text = title,
            color = if (enabled) MenuText else MenuMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        if (!enabled) {
            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Disabled",
                color = MenuMuted,
                fontSize = 10.sp
            )
        }
    }
}
