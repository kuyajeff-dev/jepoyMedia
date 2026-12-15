
package com.jepoyd.jepoymedia.ui.video

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.jepoyd.jepoymedia.data.model.Video

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoLibraryDialogs(
    renameVideo: Video?,
    renameText: String,
    onRenameTextChange: (String) -> Unit,
    onRenameDismiss: () -> Unit,
    onRenameConfirm: (Video, String) -> Unit,
    deleteVideo: Video?,
    onDeleteDismiss: () -> Unit,
    onDeleteConfirm: (Video) -> Unit
) {

    renameVideo?.let { video ->

        AlertDialog(
            onDismissRequest = onRenameDismiss,
            containerColor = VideoSurface,
            title = {
                Text(
                    text = "Rename video",
                    color = VideoWhite
                )
            },
            text = {
                Column {

                    Text(
                        text = "Enter the new filename:",
                        color = VideoMuted,
                        fontSize = 13.sp
                    )

                    Spacer(
                        modifier = androidx.compose.ui.Modifier
                            .height(12.dp)
                    )

                    OutlinedTextField(
                        value = renameText,
                        onValueChange = onRenameTextChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = VideoWhite
                        ),
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            focusedBorderColor = VideoPurple,
                            unfocusedBorderColor = VideoMuted,
                            cursorColor = VideoPurple,
                            textColor = VideoWhite
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameConfirm(video, renameText)
                    },
                    enabled = renameText.isNotBlank()
                ) {
                    Text(
                        text = "Rename",
                        color = VideoPurple
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onRenameDismiss
                ) {
                    Text(
                        text = "Cancel",
                        color = VideoMuted
                    )
                }
            }
        )
    }

    deleteVideo?.let { video ->

        AlertDialog(
            onDismissRequest = onDeleteDismiss,
            containerColor = VideoSurface,
            title = {
                Text(
                    text = "Delete video?",
                    color = VideoWhite
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${video.displayName}\" from your device?",
                    color = VideoMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteConfirm(video)
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = Color(0xFFFF6B6B)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDeleteDismiss
                ) {
                    Text(
                        text = "Cancel",
                        color = VideoMuted
                    )
                }
            }
        )
    }
}
