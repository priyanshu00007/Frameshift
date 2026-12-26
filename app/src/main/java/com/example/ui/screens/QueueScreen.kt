package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ConversionJobEntity
import com.example.data.model.JobStatus
import com.example.data.model.MediaKind
import com.example.data.model.OutputFormat
import com.example.data.model.formatBytes
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.FormatBadge
import com.example.ui.components.MediaThumbnailBox
import com.example.ui.state.FrameShiftUiState

@Composable
fun QueueScreen(
    uiState: FrameShiftUiState,
    onStartQueue: () -> Unit,
    onCancelActive: () -> Unit,
    onClearFinished: () -> Unit,
    onRetryJob: (ConversionJobEntity) -> Unit,
    onDeleteJob: (ConversionJobEntity) -> Unit,
    onPreviewExport: (ConversionJobEntity) -> Unit,
    onSaveToGallery: (ConversionJobEntity) -> Unit,
    onShareExport: (ConversionJobEntity) -> Unit,
    onGoToConvert: () -> Unit,
) {
    val queuedCount = uiState.jobs.count { it.status == JobStatus.QUEUED.name }
    val processingCount = uiState.jobs.count { it.status == JobStatus.PROCESSING.name }
    val doneCount = uiState.jobs.count { it.status == JobStatus.COMPLETED.name }
    val failedCount = uiState.jobs.count { it.status == JobStatus.FAILED.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Batch Queue",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "$processingCount active · $queuedCount queued · $doneCount done${if (failedCount > 0) " · $failedCount failed" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (uiState.jobs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (uiState.isQueueRunning) {
                        Button(
                            onClick = onCancelActive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cancel_batch_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cancel Active")
                        }
                    } else if (queuedCount > 0) {
                        Button(
                            onClick = onStartQueue,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("resume_batch_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start ($queuedCount)")
                        }
                    }
                    if (doneCount > 0 || uiState.jobs.any { it.status == JobStatus.CANCELLED.name }) {
                        OutlinedButton(
                            onClick = onClearFinished,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clear_finished_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Done")
                        }
                    }
                }
            }
        }

        if (uiState.jobs.isEmpty()) {
            item {
                EmptyVaultState(
                    title = "No Batch Jobs Yet",
                    body = "Select one or more MOV videos or HEIC images and launch a hardware-accelerated conversion queue.",
                    ctaLabel = "Go to Converter",
                    onCtaClick = onGoToConvert,
                )
            }
        } else {
            items(uiState.jobs, key = { it.id }) { job ->
                JobProgressCard(
                    job = job,
                    onRetry = { onRetryJob(job) },
                    onDelete = { onDeleteJob(job) },
                    onPreview = { onPreviewExport(job) },
                    onSave = { onSaveToGallery(job) },
                    onShare = { onShareExport(job) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun JobProgressCard(
    job: ConversionJobEntity,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onPreview: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    val status = JobStatus.entries.firstOrNull { it.name == job.status } ?: JobStatus.QUEUED
    val outFmt = OutputFormat.fromName(job.outputFormat)
    val kind = if (job.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE

    val statusColor = when (status) {
        JobStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
        JobStatus.PROCESSING -> MaterialTheme.colorScheme.primary
        JobStatus.FAILED -> MaterialTheme.colorScheme.error
        JobStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
        JobStatus.QUEUED -> MaterialTheme.colorScheme.secondary
    }

    val statusIcon = when (status) {
        JobStatus.COMPLETED -> Icons.Rounded.CheckCircle
        JobStatus.FAILED -> Icons.Rounded.ErrorOutline
        JobStatus.CANCELLED -> Icons.Rounded.Cancel
        else -> Icons.Rounded.HourglassTop
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("job_card_${job.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (status == JobStatus.PROCESSING) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MediaThumbnailBox(
                    thumbnailPath = job.thumbnailPath,
                    mediaKind = kind,
                    modifier = Modifier.size(56.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = job.sourceName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FormatBadge(job.sourceFormat, MaterialTheme.colorScheme.secondary)
                        Text(
                            text = "→",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FormatBadge(outFmt.badge, MaterialTheme.colorScheme.primary)
                        Text(
                            text = job.presetName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = status.label,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = when (status) {
                                JobStatus.PROCESSING -> "Converting · ${job.progress}%"
                                JobStatus.COMPLETED -> "Done · ${formatBytes(job.sourceSizeBytes)} → ${formatBytes(job.outputSizeBytes)}"
                                JobStatus.FAILED -> job.errorMessage ?: "Failed"
                                else -> status.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (status == JobStatus.PROCESSING || status == JobStatus.QUEUED) {
                LinearProgressIndicator(
                    progress = { (job.progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.small),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (status == JobStatus.COMPLETED) {
                    IconButton(onClick = onPreview) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Preview converted file",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onSave) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Save to Gallery",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share converted file",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (status == JobStatus.FAILED || status == JobStatus.CANCELLED) {
                    IconButton(onClick = onRetry) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retry conversion",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete job",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
