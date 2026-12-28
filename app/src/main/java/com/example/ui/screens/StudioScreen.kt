package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.formatBytes
import com.example.data.model.formatDuration
import com.example.ui.components.CinematicLoader
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.FormatBadge
import com.example.ui.components.MediaThumbnailBox
import com.example.ui.components.PrivacyVaultChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioMetricCard
import com.example.ui.state.FrameShiftUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    uiState: FrameShiftUiState,
    onPickGallery: () -> Unit,
    onPickDocuments: () -> Unit,
    onOpenPreview: (MediaItemEntity) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onQuickConvert: (MediaItemEntity) -> Unit,
    onDeleteMedia: (MediaItemEntity) -> Unit,
    onFilterChange: (MediaKind?) -> Unit,
    onGoToConvert: () -> Unit,
) {
    val filteredItems = when (uiState.studioFilter) {
        MediaKind.VIDEO -> uiState.mediaItems.filter { it.mediaKind == MediaKind.VIDEO.name }
        MediaKind.IMAGE -> uiState.mediaItems.filter { it.mediaKind == MediaKind.IMAGE.name }
        null -> uiState.mediaItems
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "FrameShift",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Universal MOV, MKV & HEIC Studio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PrivacyVaultChip()
            }
        }

        // Studio Hero Card with generated 3D glass lens art
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.large)
                    .background(Color(0xFF0B0D12)),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_studio_hero)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_studio_hero,
                    contentDescription = "FrameShift optical studio banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xEC080A0F),
                                    Color(0xB8080A0F),
                                    Color(0x28080A0F),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FormatBadge("MOV", Color(0xFFF59E0B))
                        FormatBadge("MKV", Color(0xFFF59E0B))
                        FormatBadge("HEIC", Color(0xFFF59E0B))
                        Text(
                            text = "→",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                        FormatBadge("MP4", Color(0xFF38BDF8))
                        FormatBadge("JPG", Color(0xFF34D399))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "View in Full Quality.\nConvert Fast Offline.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = if (uiState.preferences.hardwareAcceleration) {
                                "Hardware-accelerated decoding & batch export"
                            } else {
                                "Software decoding mode active"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                        )
                    }
                }
            }
        }

        // Dual Zero-Permission Import CTAs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPickDocuments,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("import_files_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Files", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("import_gallery_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery Picker", maxLines = 1)
                }
            }
        }

        if (uiState.isImporting) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CinematicLoader(
                            size = 30.dp,
                            accent = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Copying into private local vault & inspecting codecs…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Studio Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StudioMetricCard(
                    label = "Local Media",
                    value = "${uiState.mediaItems.size}",
                    icon = Icons.Rounded.Videocam,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                StudioMetricCard(
                    label = "Converted",
                    value = "${uiState.storageSummary.exportCount}",
                    icon = Icons.Rounded.Bolt,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                StudioMetricCard(
                    label = "Space Used",
                    value = formatBytes(uiState.storageSummary.importedBytes + uiState.storageSummary.vaultBytes),
                    icon = Icons.Rounded.Storage,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Batch Selection Prompt Bar
        if (uiState.selectedMediaIds.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${uiState.selectedMediaIds.size} selected for batch",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Button(
                            onClick = onGoToConvert,
                            modifier = Modifier.testTag("studio_configure_batch_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Convert Batch")
                        }
                    }
                }
            }
        }

        // Filter Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Imported Media",
                    subtitle = "Tap to preview in full quality or check to batch convert",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.studioFilter == null,
                        onClick = { onFilterChange(null) },
                        label = { Text("All (${uiState.mediaItems.size})") },
                    )
                    FilterChip(
                        selected = uiState.studioFilter == MediaKind.VIDEO,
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
                        selected = uiState.studioFilter == MediaKind.IMAGE,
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
        }

        if (filteredItems.isEmpty()) {
            item {
                EmptyVaultState(
                    title = "Your Local Media Vault is Ready",
                    body = "Import MOV, MKV, WebM, MP4, HEIC, HEIF, or JPEG files using zero-permission pickers. Everything stays strictly on your device.",
                    ctaLabel = "Import Files",
                    onCtaClick = onPickDocuments,
                )
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                MediaItemCard(
                    item = item,
                    selected = item.id in uiState.selectedMediaIds,
                    onOpenPreview = { onOpenPreview(item) },
                    onToggleSelect = { onToggleSelect(item.id) },
                    onQuickConvert = { onQuickConvert(item) },
                    onDelete = { onDeleteMedia(item) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MediaItemCard(
    item: MediaItemEntity,
    selected: Boolean,
    onOpenPreview: () -> Unit,
    onToggleSelect: () -> Unit,
    onQuickConvert: () -> Unit,
    onDelete: () -> Unit,
) {
    val kind = if (item.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPreview)
            .testTag("media_item_card_${item.id}"),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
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
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MediaThumbnailBox(
                thumbnailPath = item.thumbnailPath,
                mediaKind = kind,
                modifier = Modifier.size(72.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FormatBadge(
                        label = item.sourceFormat,
                        accentColor = if (item.sourceFormat.uppercase() in setOf("MOV", "MKV", "HEIC", "HEIF")) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                    if (item.width > 0 && item.height > 0) {
                        Text(
                            text = "${item.width}×${item.height}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (kind == MediaKind.VIDEO && item.durationMs > 0L) {
                        Text(
                            text = formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "${item.codecInfo} · ${formatBytes(item.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleSelect,
                    modifier = Modifier.testTag("select_media_${item.id}"),
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (selected) "Deselect for batch" else "Select for batch",
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("more_media_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Item options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play / View Full Quality") },
                            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onOpenPreview()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Convert Format") },
                            leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onQuickConvert()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Remove from Vault") },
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
}
