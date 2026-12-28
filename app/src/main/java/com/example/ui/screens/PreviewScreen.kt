package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaKind
import com.example.data.model.formatBytes
import com.example.data.model.formatDuration
import com.example.ui.components.CinemaVideoPlayer
import com.example.ui.components.FormatBadge
import com.example.ui.components.ZoomableImageViewer
import com.example.ui.state.PreviewTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    target: PreviewTarget,
    useHardwareAccel: Boolean,
    onToggleHardwareAccel: (Boolean) -> Unit,
    onClose: () -> Unit,
    onConvertNow: (Long) -> Unit,
    onSaveToGallery: (PreviewTarget) -> Unit,
    onShare: (PreviewTarget) -> Unit,
    onCaptureFrame: (PreviewTarget, Long) -> Unit,
    onPlaybackError: (String) -> Unit,
) {
    BackHandler { onClose() }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlayerSheetOpen by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showInspectorSheet by remember { mutableStateOf(false) }

    if (showInspectorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInspectorSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Media Inspector",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                InspectorDetailCard {
                    InspectorRow("File", target.title)
                    InspectorRow("Container", target.formatTag)
                    InspectorRow("Codec", target.codecInfo)
                    InspectorRow(
                        "Native Resolution",
                        if (target.width > 0) "${target.width} × ${target.height} px" else "Original",
                    )
                    InspectorRow("File Size", formatBytes(target.sizeBytes))
                    if (target.mediaKind == MediaKind.VIDEO) {
                        InspectorRow("Duration", formatDuration(target.durationMs))
                        if (target.frameRate > 0f) {
                            InspectorRow("Frame Rate", String.format("%.2f fps", target.frameRate))
                        }
                        if (target.bitRateBps > 0L) {
                            InspectorRow("Bitrate", String.format("%.1f Mbps", target.bitRateBps / 1_000_000f))
                        }
                    }
                    InspectorRow("Color Profile", target.colorSpace)
                    InspectorRow("Decode Mode", if (useHardwareAccel) "Hardware GPU" else "Software Safe")
                }
            }
        }
    }

    // True full-bleed stage — NO permanent bottom Convert/Share bar!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (target.mediaKind == MediaKind.VIDEO) {
            CinemaVideoPlayer(
                filePath = target.filePath,
                useHardwareAccel = useHardwareAccel,
                controlsVisible = controlsVisible,
                onControlsVisibilityChange = { controlsVisible = it },
                onLockedChange = { isLocked = it },
                onCaptureFrame = { posMs -> onCaptureFrame(target, posMs) },
                onAutoSwitchSoftwareDecode = {
                    onToggleHardwareAccel(false)
                    onPlaybackError("Switched to Software Safe Decode for smooth playback")
                },
                onPlaybackError = onPlaybackError,
                onSettingsSheetVisibilityChange = { isPlayerSheetOpen = it },
            )
        } else {
            ZoomableImageViewer(
                filePath = target.filePath,
                controlsVisible = controlsVisible,
                onToggleControls = { controlsVisible = !controlsVisible },
            )
        }

        // Translucent auto-hiding Top Overlay Bar
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isPlayerSheetOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xD805070B), Color(0x8805070B), Color.Transparent),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("preview_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FormatBadge(
                            label = target.formatTag,
                            accentColor = if (target.isConvertedExport) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                        )
                        if (target.width > 0 && target.height > 0) {
                            Text(
                                text = "${target.width}×${target.height}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD0DAE8),
                            )
                        }
                        if (target.mediaKind == MediaKind.VIDEO && target.frameRate > 0f) {
                            Text(
                                text = "${target.frameRate.toInt()}fps",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD0DAE8),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = if (useHardwareAccel) Icons.Rounded.Bolt else Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp),
                                )
                                Text(
                                    text = if (useHardwareAccel) "HW" else "SW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Quick Inspector Icon
                IconButton(
                    onClick = { showInspectorSheet = true },
                    modifier = Modifier.testTag("preview_inspector_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Media info",
                        tint = Color.White,
                    )
                }

                // Clean Overflow Menu — tucks Convert / Save / Share / Decode Mode neatly out of the way!
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("preview_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White,
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                    ) {
                        if (!target.isConvertedExport && target.sourceMediaId != null) {
                            DropdownMenuItem(
                                text = { Text("Convert Format") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onConvertNow(target.sourceMediaId)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Save to Gallery") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                            },
                            onClick = {
                                showOverflowMenu = false
                                onSaveToGallery(target)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Share") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Share, contentDescription = null)
                            },
                            onClick = {
                                showOverflowMenu = false
                                onShare(target)
                            },
                        )
                        if (target.mediaKind == MediaKind.VIDEO) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (useHardwareAccel) "Switch to Software Decode (Fix Glitches)"
                                        else "Switch to Hardware GPU Decode",
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (useHardwareAccel) Icons.Rounded.Memory else Icons.Rounded.Bolt,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onToggleHardwareAccel(!useHardwareAccel)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Media Inspector") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Info, contentDescription = null)
                            },
                            onClick = {
                                showOverflowMenu = false
                                showInspectorSheet = true
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorDetailCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}
