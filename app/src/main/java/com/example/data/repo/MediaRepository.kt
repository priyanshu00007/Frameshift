package com.example.data.repo

import com.example.data.local.ConversionJobDao
import com.example.data.local.ConversionJobEntity
import com.example.data.local.DefaultPresets
import com.example.data.local.ExportPresetDao
import com.example.data.local.ExportPresetEntity
import com.example.data.local.MediaItemDao
import com.example.data.local.MediaItemEntity
import com.example.data.model.JobStatus
import com.example.data.model.OutputFormat
import com.example.data.model.StorageSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File

class MediaRepository(
    private val mediaItemDao: MediaItemDao,
    private val conversionJobDao: ConversionJobDao,
    private val exportPresetDao: ExportPresetDao,
) {
    val mediaItems: Flow<List<MediaItemEntity>> = mediaItemDao.observeAll()
    val jobs: Flow<List<ConversionJobEntity>> = conversionJobDao.observeAll()
    val completedJobs: Flow<List<ConversionJobEntity>> = conversionJobDao.observeCompleted()
    val presets: Flow<List<ExportPresetEntity>> = exportPresetDao.observeAll()

    val storageSummary: Flow<StorageSummary> = combine(mediaItems, completedJobs) { items, done ->
        val importedBytes = items.sumOf { it.sizeBytes }
        val vaultBytes = done.sumOf { it.outputSizeBytes }
        val saved = done.sumOf { (it.sourceSizeBytes - it.outputSizeBytes).coerceAtLeast(0L) }
        StorageSummary(
            vaultBytes = vaultBytes,
            importedBytes = importedBytes,
            exportCount = done.size,
            savedBytes = saved,
        )
    }

    suspend fun ensureDefaultPresets() {
        if (exportPresetDao.count() == 0) {
            exportPresetDao.insertAll(DefaultPresets.builtIn)
        }
    }

    suspend fun insertMedia(item: MediaItemEntity): Long = mediaItemDao.insert(item)

    suspend fun getMediaById(id: Long): MediaItemEntity? = mediaItemDao.getById(id)

    suspend fun deleteMedia(item: MediaItemEntity) {
        runCatching { File(item.localPath).delete() }
        item.thumbnailPath?.let { path -> runCatching { File(path).delete() } }
        mediaItemDao.deleteById(item.id)
    }

    suspend fun enqueueJob(
        item: MediaItemEntity,
        outputFormat: OutputFormat,
        targetWidth: Int,
        targetHeight: Int,
        quality: Int,
        videoBitrateMbps: Float,
        removeAudio: Boolean,
        preserveMetadata: Boolean,
        useHardwareAccel: Boolean,
        presetName: String,
    ): Long {
        val job = ConversionJobEntity(
            sourceMediaId = item.id,
            sourceName = item.displayName,
            sourcePath = item.localPath,
            sourceFormat = item.sourceFormat,
            sourceSizeBytes = item.sizeBytes,
            mediaKind = item.mediaKind,
            outputFormat = outputFormat.name,
            outputPath = null,
            outputName = null,
            outputSizeBytes = 0L,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
            quality = quality,
            videoBitrateMbps = videoBitrateMbps,
            removeAudio = removeAudio,
            preserveMetadata = preserveMetadata,
            useHardwareAccel = useHardwareAccel,
            presetName = presetName,
            status = JobStatus.QUEUED.name,
            progress = 0,
            errorMessage = null,
            thumbnailPath = item.thumbnailPath,
            outputDurationMs = item.durationMs,
            outputWidth = targetWidth,
            outputHeight = targetHeight,
            completedAt = null,
        )
        return conversionJobDao.insert(job)
    }

    suspend fun getQueuedJobs(): List<ConversionJobEntity> = conversionJobDao.getQueuedJobs()

    suspend fun getJobById(id: Long): ConversionJobEntity? = conversionJobDao.getById(id)

    suspend fun updateJobStatus(id: Long, status: JobStatus, progress: Int, error: String? = null) {
        conversionJobDao.updateStatus(id, status.name, progress, error)
    }

    suspend fun updateJobProgress(id: Long, progress: Int) {
        conversionJobDao.updateProgress(id, progress.coerceIn(0, 100))
    }

    suspend fun markJobCompleted(
        id: Long,
        outputPath: String,
        outputName: String,
        outputSizeBytes: Long,
        outputWidth: Int,
        outputHeight: Int,
        outputDurationMs: Long,
    ) {
        conversionJobDao.markCompleted(
            id = id,
            outputPath = outputPath,
            outputName = outputName,
            outputSizeBytes = outputSizeBytes,
            outputWidth = outputWidth,
            outputHeight = outputHeight,
            outputDurationMs = outputDurationMs,
            completedAt = System.currentTimeMillis(),
        )
    }

    suspend fun deleteJob(job: ConversionJobEntity) {
        job.outputPath?.let { path -> runCatching { File(path).delete() } }
        conversionJobDao.deleteById(job.id)
    }

    suspend fun clearFinishedJobs() {
        conversionJobDao.clearFinished()
    }

    suspend fun clearAllVaultAndHistory() {
        mediaItemDao.clearAll()
        conversionJobDao.clearAll()
    }

    suspend fun saveCustomPreset(preset: ExportPresetEntity): Long = exportPresetDao.insert(preset)

    suspend fun deleteCustomPreset(id: Long) = exportPresetDao.deleteCustomById(id)
}
