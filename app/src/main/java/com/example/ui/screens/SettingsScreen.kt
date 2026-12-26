package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.OutputFormat
import com.example.data.model.ThemeMode
import com.example.data.model.formatBytes
import com.example.ui.state.FrameShiftUiState

@Composable
fun SettingsScreen(
    uiState: FrameShiftUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHardwareAccelChange: (Boolean) -> Unit,
    onPreserveMetadataChange: (Boolean) -> Unit,
    onAutoSaveGalleryChange: (Boolean) -> Unit,
    onRemoveAudioDefaultChange: (Boolean) -> Unit,
    onDefaultVideoFormatChange: (OutputFormat) -> Unit,
    onDefaultImageFormatChange: (OutputFormat) -> Unit,
    onDefaultQualityChange: (Int) -> Unit,
    onWipeAllData: () -> Unit,
) {
    val prefs = uiState.preferences
    var showWipeConfirm by remember { mutableStateOf(false) }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Clear Local Data?") },
            text = {
                Text("Deletes imported copies, converted vault files, and job history from this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        onWipeAllData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Appearance — minimal single group
        item {
            MinimalSettingsGroup(title = "Appearance") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = {
                                Text(
                                    text = mode.label,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_chip_${mode.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Playback & Processing
        item {
            MinimalSettingsGroup(title = "Playback & Conversion") {
                MinimalSwitchRow(
                    title = "Hardware Acceleration",
                    checked = prefs.hardwareAcceleration,
                    onCheckedChange = onHardwareAccelChange,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MinimalSwitchRow(
                    title = "Auto-Save to Gallery",
                    checked = prefs.autoSaveToGallery,
                    onCheckedChange = onAutoSaveGalleryChange,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MinimalSwitchRow(
                    title = "Preserve Photo Metadata",
                    checked = prefs.preserveMetadata,
                    onCheckedChange = onPreserveMetadataChange,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MinimalSwitchRow(
                    title = "Mute Audio by Default",
                    checked = prefs.removeAudioDefault,
                    onCheckedChange = onRemoveAudioDefaultChange,
                )
            }
        }

        // Defaults — clean click-to-cycle rows (zero chip clutter!)
        item {
            MinimalSettingsGroup(title = "Defaults") {
                MinimalValueRow(
                    title = "Video Format",
                    value = prefs.defaultVideoFormat.label,
                    onClick = {
                        val next = if (prefs.defaultVideoFormat == OutputFormat.MP4_H264) {
                            OutputFormat.MP4_HEVC
                        } else {
                            OutputFormat.MP4_H264
                        }
                        onDefaultVideoFormatChange(next)
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MinimalValueRow(
                    title = "Photo Format",
                    value = prefs.defaultImageFormat.label,
                    onClick = {
                        val next = when (prefs.defaultImageFormat) {
                            OutputFormat.JPEG -> OutputFormat.PNG
                            OutputFormat.PNG -> OutputFormat.WEBP
                            else -> OutputFormat.JPEG
                        }
                        onDefaultImageFormatChange(next)
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Default Quality",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${prefs.defaultQuality}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = prefs.defaultQuality.toFloat(),
                        onValueChange = { onDefaultQualityChange(it.toInt()) },
                        valueRange = 50f..100f,
                    )
                }
            }
        }

        // Storage — quiet & simple
        item {
            val totalUsed = uiState.storageSummary.importedBytes + uiState.storageSummary.vaultBytes
            MinimalSettingsGroup(title = "Storage") {
                MinimalValueRow(
                    title = "Local Vault Used",
                    value = formatBytes(totalUsed),
                    onClick = {},
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showWipeConfirm = true }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                        .testTag("wipe_vault_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Clear Local Data",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        // Quiet one-line privacy footer
        item {
            Text(
                text = "100% on-device · Zero uploads · No internet permission",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun MinimalSettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun MinimalSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MinimalValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
