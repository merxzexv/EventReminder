package com.example.birthdayreminder.ui.components

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.example.birthdayreminder.notifications.NotificationSound
import com.example.birthdayreminder.notifications.SoundPreviewPlayer

@Composable
fun SoundPickerDialog(
    selectedSoundId: String?,
    allowDefaultOption: Boolean = false,
    defaultSoundLabel: String = "Default",
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val player = remember { SoundPreviewPlayer() }
    var currentSelection by remember(selectedSoundId) { mutableStateOf(selectedSoundId) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.let {
                IntentCompat.getParcelableExtra(
                    it,
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    Uri::class.java
                )
            }
            if (uri != null) {
                val customId = NotificationSound.toCustomSoundId(uri)
                currentSelection = customId
                player.playUri(context, uri)
            }
        }
    }

    fun launchPhoneSoundPicker() {
        player.stop()
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Notification Sound")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            NotificationSound.extractCustomUri(currentSelection)?.let {
                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, it)
            }
        }
        ringtonePickerLauncher.launch(intent)
    }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    AlertDialog(
        onDismissRequest = {
            player.stop()
            onDismiss()
        },
        title = { Text("Notification Sound") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (allowDefaultOption) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { currentSelection = null }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentSelection == null,
                                onClick = { currentSelection = null }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Use default ($defaultSoundLabel)",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }

                items(NotificationSound.entries) { sound ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                currentSelection = sound.id
                                if (sound != NotificationSound.SILENT) {
                                    player.play(context, sound)
                                } else {
                                    player.stop()
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentSelection == sound.id,
                            onClick = {
                                currentSelection = sound.id
                                if (sound != NotificationSound.SILENT) {
                                    player.play(context, sound)
                                } else {
                                    player.stop()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = sound.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (sound == NotificationSound.SILENT) {
                            Icon(
                                imageVector = Icons.Default.VolumeOff,
                                contentDescription = "Silent",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        } else {
                            IconButton(onClick = { player.play(context, sound) }) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Preview ${sound.displayName}"
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    val isCustomSelected = NotificationSound.isCustomUri(currentSelection)
                    val customLabel = if (isCustomSelected) {
                        NotificationSound.getDisplayName(context, currentSelection)
                    } else {
                        "Use Custom Sound"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { launchPhoneSoundPicker() }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isCustomSelected,
                            onClick = { launchPhoneSoundPicker() }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isCustomSelected) "Tap to choose another phone sound" else "Pick any sound from your device",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isCustomSelected) {
                            IconButton(onClick = { player.playSoundId(context, currentSelection) }) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Preview custom sound"
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                player.stop()
                onSelect(currentSelection)
            }) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                player.stop()
                onDismiss()
            }) {
                Text("Cancel")
            }
        }
    )
}
