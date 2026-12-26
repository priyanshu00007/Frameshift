package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ConversionJobEntity
import com.example.data.model.MediaKind
import com.example.data.model.OutputFormat
import com.example.data.model.formatBytes
import com.example.data.model.formatDuration
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.FormatBadge
import com.example.ui.components.MediaThumbnailBox
import com.example.ui.components.PrivacyVaultChip
import com.example.ui.components.StudioMetricCard
import com.example.ui.state.FrameShiftUiState

@Composable
fun VaultScreen(
    uiState: FrameShiftUiState,
    onFilterChange: (MediaKind?) -> Unit,
    onPreviewExport: (ConversionJobEntity) -> Unit,
    onSaveToGallery: (ConversionJobEntity) -> Unit,
    onShareExport: (ConversionJobEntity) -> Unit,
    onDeleteExport: (ConversionJobEntity) -> Unit,
    onGoToStudio: () -> Unit,
) {
    val exports = when (uiState.vaultFilter) {
        MediaKind.VIDEO -> uiState.completedJobs.filter { it.mediaKind == MediaKind.VIDEO.name }
        MediaKind.IMAGE -> uiState.completedJobs.filter { it.mediaKind == MediaKind.IMAGE.name }
        null -> uiState.completedJobs
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Local Vault",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Private on-device converted files",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PrivacyVaultChip()
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StudioMetricCard(
                    label = "Vault Storage",
                    value = formatBytes(uiState.storageSummary.vaultBytes),
                    icon = Icons.Rounded.Storage,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                StudioMetricCard(
                    label = "Space Saved",
                    value = formatBytes(uiState.storageSummary.savedBytes),
                    icon = Icons.Rounded.Savings,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.vaultFilter == null,
                    onClick = { onFilterChange(null) },
                    label = { Text("All (${uiState.completedJobs.size})") },
                )
                FilterChip(
                    selected = uiState.vaultFilter == MediaKind.VIDEO,
                    onClick = { onFilterChange(MediaKind.VIDEO) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Videos") },
                )
                FilterChip(
                    selected = uiState.vaultFilter == MediaKind.IMAGE,
                    onClick = { onFilterChange(MediaKind.IMAGE) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Images") },
                )
            }
        }

        if (exports.isEmpty()) {
            item {
                EmptyVaultState(
                    title = "No Converted Exports Yet",
                    body = "Converted MP4, JPEG, PNG, and WebP files stay securely inside your private device storage.",
                    ctaLabel = "Import Media",
                    onCtaClick = onGoToStudio,
                )
            }
        } else {
            items(exports, key = { it.id }) { job ->
                VaultExportCard(
                    job = job,
                    onPreview = { onPreviewExport(job) },
                    onSave = { onSaveToGallery(job) },
                    onShare = { onShareExport(job) },
                    onDelete = { onDeleteExport(job) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun VaultExportCard(
    job: ConversionJobEntity,
    onPreview: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val outFmt = OutputFormat.fromName(job.outputFormat)
    val kind = if (job.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview)
            .testTag("vault_item_${job.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MediaThumbnailBox(
                thumbnailPath = job.thumbnailPath,
                mediaKind = kind,
                modifier = Modifier.size(68.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = job.outputName ?: job.sourceName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FormatBadge(outFmt.badge, MaterialTheme.colorScheme.tertiary)
                    if (job.outputWidth > 0 && job.outputHeight > 0) {
                        Text(
                            text = "${job.outputWidth}×${job.outputHeight}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (kind == MediaKind.VIDEO && job.outputDurationMs > 0L) {
                        Text(
                            text = formatDuration(job.outputDurationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "${formatBytes(job.outputSizeBytes)} · ${job.presetName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Export options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Play / View") },
                        leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onPreview()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Save to Gallery") },
                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onSave()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onShare()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}
