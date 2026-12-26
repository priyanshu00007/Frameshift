package com.example.ui.state

import com.example.data.local.ConversionJobEntity
import com.example.data.local.ExportPresetEntity
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.OutputFormat
import com.example.data.model.StorageSummary
import com.example.data.model.UserPreferences

data class PreviewTarget(
    val title: String,
    val filePath: String,
    val mediaKind: MediaKind,
    val formatTag: String,
    val codecInfo: String,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val frameRate: Float = 0f,
    val bitRateBps: Long = 0L,
    val colorSpace: String = "SDR",
    val isConvertedExport: Boolean = false,
    val mimeType: String = "",
    val sourceMediaId: Long? = null,
)

data class BatchDraftConfig(
    val videoFormat: OutputFormat = OutputFormat.MP4_H264,
    val imageFormat: OutputFormat = OutputFormat.JPEG,
    val targetWidth: Int = 0, // 0 = original
    val targetHeight: Int = 0,
    val quality: Int = 92,
    val videoBitrateMbps: Float = 0f,
    val removeAudio: Boolean = false,
    val preserveMetadata: Boolean = true,
    val useHardwareAccel: Boolean = true,
    val selectedPresetName: String = "Original 4K/Source",
)

data class FrameShiftUiState(
    val mediaItems: List<MediaItemEntity> = emptyList(),
    val jobs: List<ConversionJobEntity> = emptyList(),
    val completedJobs: List<ConversionJobEntity> = emptyList(),
    val presets: List<ExportPresetEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val storageSummary: StorageSummary = StorageSummary(),
    val selectedMediaIds: Set<Long> = emptySet(),
    val batchConfig: BatchDraftConfig = BatchDraftConfig(),
    val isImporting: Boolean = false,
    val isQueueRunning: Boolean = false,
    val activeJobId: Long? = null,
    val previewTarget: PreviewTarget? = null,
    val snackbarMessage: String? = null,
    val studioFilter: MediaKind? = null, // null = All
    val vaultFilter: MediaKind? = null,
)
