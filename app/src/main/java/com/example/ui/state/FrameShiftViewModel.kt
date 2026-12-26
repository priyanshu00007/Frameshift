package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.FrameShiftApp
import com.example.data.local.ConversionJobEntity
import com.example.data.local.ExportPresetEntity
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.OutputFormat
import com.example.data.model.PresetCategory
import com.example.data.model.ThemeMode
import com.example.engine.LocalStorageHelper
import com.example.engine.MediaInspector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FrameShiftViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FrameShiftApp
    private val repo = app.container.mediaRepository
    private val prefsRepo = app.container.preferencesRepository
    private val manager = app.container.conversionManager

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _batchConfig = MutableStateFlow(BatchDraftConfig())
    private val _isImporting = MutableStateFlow(false)
    private val _previewTarget = MutableStateFlow<PreviewTarget?>(null)
    private val _snackbar = MutableStateFlow<String?>(null)
    private val _studioFilter = MutableStateFlow<MediaKind?>(null)
    private val _vaultFilter = MutableStateFlow<MediaKind?>(null)

    private data class EphemeralState(
        val selectedIds: Set<Long>,
        val batchConfig: BatchDraftConfig,
        val isImporting: Boolean,
        val isQueueRunning: Boolean,
        val activeJobId: Long?,
        val previewTarget: PreviewTarget?,
        val snackbar: String?,
        val studioFilter: MediaKind?,
        val vaultFilter: MediaKind?,
    )

    private val ephemeralFlow = combine(
        combine(_selectedIds, _batchConfig, _isImporting) { a, b, c -> Triple(a, b, c) },
        combine(manager.isRunning, manager.activeJobId, _previewTarget) { a, b, c -> Triple(a, b, c) },
        combine(_snackbar, _studioFilter, _vaultFilter) { a, b, c -> Triple(a, b, c) },
    ) { first, second, third ->
        EphemeralState(
            selectedIds = first.first,
            batchConfig = first.second,
            isImporting = first.third,
            isQueueRunning = second.first,
            activeJobId = second.second,
            previewTarget = second.third,
            snackbar = third.first,
            studioFilter = third.second,
            vaultFilter = third.third,
        )
    }

    val uiState: StateFlow<FrameShiftUiState> = combine(
        combine(repo.mediaItems, repo.jobs, repo.completedJobs) { a, b, c -> Triple(a, b, c) },
        combine(repo.presets, prefsRepo.preferences, repo.storageSummary) { a, b, c -> Triple(a, b, c) },
        ephemeralFlow,
    ) { data, meta, eph ->
        FrameShiftUiState(
            mediaItems = data.first,
            jobs = data.second,
            completedJobs = data.third,
            presets = meta.first,
            preferences = meta.second,
            storageSummary = meta.third,
            selectedMediaIds = eph.selectedIds,
            batchConfig = eph.batchConfig,
            isImporting = eph.isImporting,
            isQueueRunning = eph.isQueueRunning,
            activeJobId = eph.activeJobId,
            previewTarget = eph.previewTarget,
            snackbarMessage = eph.snackbar,
            studioFilter = eph.studioFilter,
            vaultFilter = eph.vaultFilter,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FrameShiftUiState(),
    )

    init {
        viewModelScope.launch {
            repo.ensureDefaultPresets()
        }
        viewModelScope.launch {
            manager.lastEvent.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    _snackbar.value = msg
                    manager.clearLastEvent()
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.preferences.collect { p ->
                _batchConfig.update { current ->
                    current.copy(
                        videoFormat = p.defaultVideoFormat,
                        imageFormat = p.defaultImageFormat,
                        quality = p.defaultQuality,
                        removeAudio = p.removeAudioDefault,
                        preserveMetadata = p.preserveMetadata,
                        useHardwareAccel = p.hardwareAcceleration,
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }

    fun showMessage(message: String) {
        _snackbar.value = message
    }

    fun captureFrame(target: PreviewTarget, positionMs: Long) {
        viewModelScope.launch {
            val res = LocalStorageHelper.captureVideoFrame(
                context = app,
                videoPath = target.filePath,
                positionMs = positionMs,
                baseTitle = target.title,
            )
            res.fold(
                onSuccess = { outFile ->
                    val inspected = MediaInspector.importFromUri(app, Uri.fromFile(outFile))
                    inspected.onSuccess { entity ->
                        repo.insertMedia(entity.copy(displayName = outFile.name))
                    }
                    _snackbar.value = "Captured sharp PNG frame to Vault (${outFile.name})"
                },
                onFailure = { err ->
                    _snackbar.value = err.localizedMessage ?: "Failed to capture video frame"
                },
            )
        }
    }

    fun setStudioFilter(kind: MediaKind?) {
        _studioFilter.value = kind
    }

    fun setVaultFilter(kind: MediaKind?) {
        _vaultFilter.value = kind
    }

    fun importUris(uris: List<Uri>, openFirstInPreview: Boolean = false, autoSelectForBatch: Boolean = true) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            var importedCount = 0
            var failedCount = 0
            var firstItem: MediaItemEntity? = null
            val newIds = mutableSetOf<Long>()

            for (uri in uris) {
                val res = MediaInspector.importFromUri(app, uri)
                res.fold(
                    onSuccess = { entity ->
                        val id = repo.insertMedia(entity)
                        val saved = entity.copy(id = id)
                        if (firstItem == null) firstItem = saved
                        newIds.add(id)
                        importedCount++
                    },
                    onFailure = {
                        failedCount++
                    },
                )
            }

            if (autoSelectForBatch && newIds.isNotEmpty()) {
                _selectedIds.value = newIds
            }

            _isImporting.value = false
            _snackbar.value = when {
                importedCount > 0 && failedCount == 0 -> "Imported $importedCount file${if (importedCount == 1) "" else "s"} locally"
                importedCount > 0 -> "Imported $importedCount, failed $failedCount"
                else -> "Could not read selected file(s)"
            }

            if (openFirstInPreview && firstItem != null) {
                openMediaPreview(firstItem)
            }
        }
    }

    fun openMediaPreview(item: MediaItemEntity) {
        val kind = if (item.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
        _previewTarget.value = PreviewTarget(
            title = item.displayName,
            filePath = item.localPath,
            mediaKind = kind,
            formatTag = item.sourceFormat,
            codecInfo = item.codecInfo,
            width = item.width,
            height = item.height,
            durationMs = item.durationMs,
            sizeBytes = item.sizeBytes,
            frameRate = item.frameRate,
            bitRateBps = item.bitRateBps,
            colorSpace = item.colorSpace,
            isConvertedExport = false,
            mimeType = item.mimeType,
            sourceMediaId = item.id,
        )
    }

    fun openExportPreview(job: ConversionJobEntity) {
        val path = job.outputPath ?: return
        val outFmt = OutputFormat.fromName(job.outputFormat)
        val kind = if (job.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
        _previewTarget.value = PreviewTarget(
            title = job.outputName ?: job.sourceName,
            filePath = path,
            mediaKind = kind,
            formatTag = outFmt.badge,
            codecInfo = outFmt.label,
            width = job.outputWidth,
            height = job.outputHeight,
            durationMs = job.outputDurationMs,
            sizeBytes = job.outputSizeBytes,
            isConvertedExport = true,
            mimeType = outFmt.mimeType,
            sourceMediaId = job.sourceMediaId,
        )
    }

    fun closePreview() {
        _previewTarget.value = null
    }

    fun toggleSelectMedia(id: Long) {
        _selectedIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun selectSingleMedia(id: Long) {
        _selectedIds.value = setOf(id)
    }

    fun selectAllMedia() {
        _selectedIds.value = uiState.value.mediaItems.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun deleteMedia(item: MediaItemEntity) {
        viewModelScope.launch {
            repo.deleteMedia(item)
            _selectedIds.update { it - item.id }
            _snackbar.value = "Removed ${item.displayName} from local storage"
        }
    }

    fun applyPreset(preset: ExportPresetEntity) {
        val format = OutputFormat.fromName(preset.outputFormat)
        _batchConfig.update { current ->
            if (preset.mediaKind == MediaKind.VIDEO.name) {
                current.copy(
                    videoFormat = format,
                    targetWidth = preset.targetWidth,
                    targetHeight = preset.targetHeight,
                    quality = preset.quality,
                    videoBitrateMbps = preset.videoBitrateMbps,
                    selectedPresetName = preset.name,
                )
            } else {
                current.copy(
                    imageFormat = format,
                    targetWidth = preset.targetWidth,
                    targetHeight = preset.targetHeight,
                    quality = preset.quality,
                    selectedPresetName = preset.name,
                )
            }
        }
    }

    fun updateBatchConfig(transform: (BatchDraftConfig) -> BatchDraftConfig) {
        _batchConfig.update(transform)
    }

    fun saveCustomPreset(
        name: String,
        mediaKind: MediaKind,
        format: OutputFormat,
        width: Int,
        height: Int,
        quality: Int,
        bitrateMbps: Float,
    ) {
        viewModelScope.launch {
            val resLabel = if (width > 0 && height > 0) "${width}x${height}" else "Original"
            val preset = ExportPresetEntity(
                name = name.trim().ifBlank { "Custom $resLabel" },
                category = PresetCategory.CUSTOM.name,
                mediaKind = mediaKind.name,
                outputFormat = format.name,
                targetWidth = width.coerceAtLeast(0),
                targetHeight = height.coerceAtLeast(0),
                quality = quality.coerceIn(50, 100),
                videoBitrateMbps = bitrateMbps.coerceAtLeast(0f),
                preserveAspect = true,
                isBuiltIn = false,
                platformHint = "Custom · $resLabel · ${format.badge}",
            )
            repo.saveCustomPreset(preset)
            applyPreset(preset)
            _snackbar.value = "Saved preset '${preset.name}'"
        }
    }

    fun deleteCustomPreset(id: Long) {
        viewModelScope.launch {
            repo.deleteCustomPreset(id)
            _snackbar.value = "Deleted custom preset"
        }
    }

    fun enqueueSelectedAndStart(startImmediately: Boolean = true, onQueued: () -> Unit = {}) {
        val state = uiState.value
        val targets = state.mediaItems.filter { it.id in state.selectedMediaIds }
        if (targets.isEmpty()) {
            _snackbar.value = "Select at least one video or image first"
            return
        }
        val cfg = state.batchConfig
        viewModelScope.launch {
            targets.forEach { item ->
                val isVideo = item.mediaKind == MediaKind.VIDEO.name
                val outFmt = if (isVideo) cfg.videoFormat else cfg.imageFormat
                repo.enqueueJob(
                    item = item,
                    outputFormat = outFmt,
                    targetWidth = cfg.targetWidth,
                    targetHeight = cfg.targetHeight,
                    quality = cfg.quality,
                    videoBitrateMbps = if (isVideo) cfg.videoBitrateMbps else 0f,
                    removeAudio = if (isVideo) cfg.removeAudio else false,
                    preserveMetadata = cfg.preserveMetadata,
                    useHardwareAccel = cfg.useHardwareAccel,
                    presetName = cfg.selectedPresetName,
                )
            }
            if (startImmediately) {
                manager.startQueue()
            }
            _snackbar.value = "Queued ${targets.size} file${if (targets.size == 1) "" else "s"} for conversion"
            onQueued()
        }
    }

    fun startBatchQueue() {
        manager.startQueue()
    }

    fun cancelActiveConversion() {
        manager.cancelActive()
    }

    fun retryJob(job: ConversionJobEntity) {
        manager.retryJob(job)
    }

    fun deleteJob(job: ConversionJobEntity) {
        viewModelScope.launch {
            repo.deleteJob(job)
            _snackbar.value = "Removed conversion item"
        }
    }

    fun clearFinishedJobs() {
        viewModelScope.launch {
            repo.clearFinishedJobs()
            _snackbar.value = "Cleared completed jobs"
        }
    }

    fun saveExportToGallery(filePath: String, displayName: String, mimeType: String, kind: MediaKind) {
        viewModelScope.launch {
            val res = LocalStorageHelper.saveToGallery(app, filePath, displayName, mimeType, kind)
            _snackbar.value = res.fold(
                onSuccess = { "Saved to Gallery (${if (kind == MediaKind.VIDEO) "Movies" else "Pictures"}/FrameShift)" },
                onFailure = { err -> err.localizedMessage ?: "Failed to save to Gallery" },
            )
        }
    }

    fun shareExport(filePath: String, mimeType: String, title: String) {
        LocalStorageHelper.shareFile(app, filePath, mimeType, title)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setHardwareAcceleration(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHardwareAcceleration(enabled) }
    }

    fun setPreserveMetadata(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPreserveMetadata(enabled) }
    }

    fun setAutoSaveToGallery(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoSaveToGallery(enabled) }
    }

    fun setRemoveAudioDefault(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setRemoveAudioDefault(enabled) }
    }

    fun setDefaultVideoFormat(format: OutputFormat) {
        viewModelScope.launch { prefsRepo.setDefaultVideoFormat(format) }
    }

    fun setDefaultImageFormat(format: OutputFormat) {
        viewModelScope.launch { prefsRepo.setDefaultImageFormat(format) }
    }

    fun setDefaultQuality(quality: Int) {
        viewModelScope.launch { prefsRepo.setDefaultQuality(quality) }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            manager.cancelActive()
            LocalStorageHelper.clearAllLocalMediaFiles(app)
            repo.clearAllVaultAndHistory()
            _selectedIds.value = emptySet()
            _snackbar.value = "All local imports and exports wiped"
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FrameShiftViewModel(application) as T
        }
    }
}
