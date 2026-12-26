package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val localPath: String,
    val sourceUri: String,
    val thumbnailPath: String?,
    val mediaKind: String, // VIDEO or IMAGE
    val sourceFormat: String, // e.g., MOV, HEIC, HEIF, MP4, JPG
    val mimeType: String,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val codecInfo: String,
    val frameRate: Float,
    val bitRateBps: Long,
    val rotationDegrees: Int,
    val colorSpace: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "conversion_jobs")
data class ConversionJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceMediaId: Long,
    val sourceName: String,
    val sourcePath: String,
    val sourceFormat: String,
    val sourceSizeBytes: Long,
    val mediaKind: String, // VIDEO or IMAGE
    val outputFormat: String, // OutputFormat enum name
    val outputPath: String?,
    val outputName: String?,
    val outputSizeBytes: Long,
    val targetWidth: Int,
    val targetHeight: Int,
    val quality: Int,
    val videoBitrateMbps: Float,
    val removeAudio: Boolean,
    val preserveMetadata: Boolean,
    val useHardwareAccel: Boolean,
    val presetName: String,
    val status: String, // JobStatus enum name
    val progress: Int, // 0..100
    val errorMessage: String?,
    val thumbnailPath: String?,
    val outputDurationMs: Long,
    val outputWidth: Int,
    val outputHeight: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long?,
)

@Entity(tableName = "export_presets")
data class ExportPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String, // PresetCategory enum name
    val mediaKind: String, // VIDEO or IMAGE
    val outputFormat: String, // OutputFormat enum name
    val targetWidth: Int, // 0 = original
    val targetHeight: Int, // 0 = original
    val quality: Int, // 50..100
    val videoBitrateMbps: Float, // 0 = auto
    val preserveAspect: Boolean,
    val isBuiltIn: Boolean,
    val platformHint: String,
)
