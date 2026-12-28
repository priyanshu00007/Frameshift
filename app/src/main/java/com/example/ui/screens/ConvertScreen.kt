package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExportPresetEntity
import com.example.data.model.MediaKind
import com.example.data.model.OutputFormat
import com.example.ui.components.CreatePresetSheet
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.FormatBadge
import com.example.ui.state.BatchDraftConfig
import com.example.ui.state.FrameShiftUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConvertScreen(
    uiState: FrameShiftUiState,
    onPickDocuments: () -> Unit,
    onPickGallery: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onApplyPreset: (ExportPresetEntity) -> Unit,
    onUpdateConfig: ((BatchDraftConfig) -> BatchDraftConfig) -> Unit,
    onSaveCustomPreset: (
        name: String,
        kind: MediaKind,
        format: OutputFormat,
        width: Int,
        height: Int,
        quality: Int,
        bitrateMbps: Float,
    ) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onStartConversion: () -> Unit,
) {
    var showCreatePreset by remember { mutableStateOf(false) }

    val selectedItems = uiState.mediaItems.filter { it.id in uiState.selectedMediaIds }
    val selectedVideos = selectedItems.count { it.mediaKind == MediaKind.VIDEO.name }
    val selectedImages = selectedItems.count { it.mediaKind == MediaKind.IMAGE.name }
    val hasVideos = selectedVideos > 0
    val hasImages = selectedImages > 0
    val cfg = uiState.batchConfig

    if (showCreatePreset) {
        CreatePresetSheet(
            onDismiss = { showCreatePreset = false },
            onSave = onSaveCustomPreset,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Convert",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = when {
                        selectedItems.isEmpty() -> "Select videos or photos to see relevant options"
                        hasVideos && !hasImages -> "$selectedVideos video${if (selectedVideos == 1) "" else "s"} selected"
                        hasImages && !hasVideos -> "$selectedImages photo${if (selectedImages == 1) "" else "s"} selected"
                        else -> "$selectedVideos video(s) · $selectedImages photo(s) selected"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Compact Selection Bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onPickDocuments,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("convert_add_files_button"),
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Files")
                        }
                        OutlinedButton(
                            onClick = onPickGallery,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("convert_add_gallery_button"),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }

                    if (uiState.mediaItems.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onSelectAll) {
                                Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Select All (${uiState.mediaItems.size})")
                            }
                            if (selectedItems.isNotEmpty()) {
                                TextButton(onClick = onClearSelection) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean empty state when nothing selected — NO overwhelming options wall!
        if (selectedItems.isEmpty()) {
            item {
                EmptyVaultState(
                    title = "Pick Media to Convert",
                    body = "Options automatically adapt to your selection — video controls for MOV, MKV, WebM and MP4; photo controls for HEIC/HEIF.",
                    ctaLabel = "Open Gallery",
                    onCtaClick = onPickGallery,
                    showIllustration = false,
                )
            }
        }

        // VIDEO-ONLY Options (shown ONLY when at least one video is selected!)
        if (hasVideos) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Video Output",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutputFormat.forKind(MediaKind.VIDEO).forEach { fmt ->
                                FilterChip(
                                    selected = cfg.videoFormat == fmt,
                                    onClick = {
                                        onUpdateConfig { it.copy(videoFormat = fmt, selectedPresetName = "Custom") }
                                    },
                                    label = {
                                        Text(
                                            if (fmt == OutputFormat.MP4_H264) "MP4 H.264 (Universal)"
                                            else "MP4 H.265 (Compact)",
                                        )
                                    },
                                )
                            }
                        }
                        Text(
                            text = if (cfg.videoFormat == OutputFormat.MP4_H264) {
                                "Recommended: plays smoothly in every Android Gallery, WhatsApp, and Instagram."
                            } else {
                                "Smaller file size. HDR/Dolby Vision MOV clips convert safely to standard SDR if needed."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Target Bitrate",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (cfg.videoBitrateMbps <= 0.5f) "Auto (Best)" else "${cfg.videoBitrateMbps.toInt()} Mbps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = cfg.videoBitrateMbps,
                                onValueChange = { b ->
                                    onUpdateConfig { it.copy(videoBitrateMbps = if (b <= 0.5f) 0f else b) }
                                },
                                valueRange = 0f..40f,
                            )
                        }

                        CompactSwitchRow(
                            label = "Remove Audio Track",
                            checked = cfg.removeAudio,
                            onCheckedChange = { on -> onUpdateConfig { it.copy(removeAudio = on) } },
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Video Presets",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        TextButton(
                            onClick = { showCreatePreset = true },
                            modifier = Modifier.testTag("new_preset_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Custom")
                        }
                    }
                    uiState.presets
                        .filter { it.mediaKind == MediaKind.VIDEO.name }
                        .forEach { preset ->
                            PresetRowCard(
                                preset = preset,
                                selected = cfg.selectedPresetName == preset.name,
                                onClick = { onApplyPreset(preset) },
                                onDelete = if (!preset.isBuiltIn) {
                                    { onDeleteCustomPreset(preset.id) }
                                } else {
                                    null
                                },
                            )
                        }
                }
            }
        }

        // IMAGE-ONLY Options (shown ONLY when at least one image is selected!)
        if (hasImages) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Photo Output",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutputFormat.forKind(MediaKind.IMAGE).forEach { fmt ->
                                FilterChip(
                                    selected = cfg.imageFormat == fmt,
                                    onClick = {
                                        onUpdateConfig { it.copy(imageFormat = fmt, selectedPresetName = "Custom") }
                                    },
                                    label = { Text(fmt.label) },
                                )
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Image Quality",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${cfg.quality}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = cfg.quality.toFloat(),
                                onValueChange = { q -> onUpdateConfig { it.copy(quality = q.toInt()) } },
                                valueRange = 50f..100f,
                            )
                        }

                        CompactSwitchRow(
                            label = "Preserve EXIF Metadata",
                            checked = cfg.preserveMetadata,
                            onCheckedChange = { on -> onUpdateConfig { it.copy(preserveMetadata = on) } },
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Photo Presets",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (!hasVideos) {
                            TextButton(
                                onClick = { showCreatePreset = true },
                                modifier = Modifier.testTag("new_preset_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Custom")
                            }
                        }
                    }
                    uiState.presets
                        .filter { it.mediaKind == MediaKind.IMAGE.name }
                        .forEach { preset ->
                            PresetRowCard(
                                preset = preset,
                                selected = cfg.selectedPresetName == preset.name,
                                onClick = { onApplyPreset(preset) },
                                onDelete = if (!preset.isBuiltIn) {
                                    { onDeleteCustomPreset(preset.id) }
                                } else {
                                    null
                                },
                            )
                        }
                }
            }
        }

        // Convert Button
        if (selectedItems.isNotEmpty()) {
            item {
                Button(
                    onClick = onStartConversion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_batch_convert_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = if (selectedItems.size > 1) Icons.Rounded.Bolt else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedItems.size == 1) {
                            "Convert Now"
                        } else {
                            "Convert Batch (${selectedItems.size} Files)"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PresetRowCard(
    preset: ExportPresetEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val fmt = OutputFormat.fromName(preset.outputFormat)
    val dimLabel = if (preset.targetWidth > 0 && preset.targetHeight > 0) {
        "${preset.targetWidth}×${preset.targetHeight}"
    } else {
        "Original"
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = preset.platformHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FormatBadge(fmt.badge, MaterialTheme.colorScheme.primary)
                Text(
                    text = dimLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete preset",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
