package com.example.engine

import android.content.Context
import com.example.data.local.ConversionJobEntity
import com.example.data.local.PreferencesRepository
import com.example.data.model.JobStatus
import com.example.data.model.MediaKind
import com.example.data.model.OutputFormat
import com.example.data.repo.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ConversionManager(
    private val context: Context,
    private val repository: MediaRepository,
    private val preferencesRepository: PreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _activeJobId = MutableStateFlow<Long?>(null)
    val activeJobId: StateFlow<Long?> = _activeJobId.asStateFlow()

    private val _lastEvent = MutableStateFlow<String?>(null)
    val lastEvent: StateFlow<String?> = _lastEvent.asStateFlow()

    private var batchCoroutineJob: Job? = null

    fun clearLastEvent() {
        _lastEvent.value = null
    }

    fun startQueue() {
        if (batchCoroutineJob?.isActive == true) return
        batchCoroutineJob = scope.launch {
            _isRunning.value = true
            try {
                while (true) {
                    val queued = repository.getQueuedJobs()
                    if (queued.isEmpty()) break
                    val next = queued.first()
                    processSingleJob(next)
                }
            } finally {
                _activeJobId.value = null
                _isRunning.value = false
            }
        }
    }

    fun cancelActive() {
        VideoConverter.cancelActive()
        batchCoroutineJob?.cancel()
        val id = _activeJobId.value
        scope.launch {
            if (id != null) {
                repository.updateJobStatus(id, JobStatus.CANCELLED, 0, "Cancelled by user")
            }
            _activeJobId.value = null
            _isRunning.value = false
            _lastEvent.value = "Conversion cancelled"
        }
    }

    fun retryJob(job: ConversionJobEntity) {
        scope.launch {
            repository.updateJobStatus(job.id, JobStatus.QUEUED, 0, null)
            startQueue()
        }
    }

    private suspend fun processSingleJob(job: ConversionJobEntity) {
        _activeJobId.value = job.id
        repository.updateJobStatus(job.id, JobStatus.PROCESSING, 2, null)

        val result = try {
            if (job.mediaKind == MediaKind.VIDEO.name) {
                VideoConverter.convert(context, job) { progress ->
                    scope.launch { repository.updateJobProgress(job.id, progress) }
                }
            } else {
                ImageConverter.convert(context, job) { progress ->
                    scope.launch { repository.updateJobProgress(job.id, progress) }
                }
            }
        } catch (ce: CancellationException) {
            repository.updateJobStatus(job.id, JobStatus.CANCELLED, 0, "Cancelled by user")
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }

        result.fold(
            onSuccess = { output ->
                repository.markJobCompleted(
                    id = job.id,
                    outputPath = output.filePath,
                    outputName = output.fileName,
                    outputSizeBytes = output.sizeBytes,
                    outputWidth = output.width,
                    outputHeight = output.height,
                    outputDurationMs = output.durationMs,
                )
                val prefs = preferencesRepository.preferences.first()
                if (prefs.autoSaveToGallery) {
                    val outFmt = OutputFormat.fromName(job.outputFormat)
                    val kind = if (job.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
                    LocalStorageHelper.saveToGallery(
                        context = context,
                        filePath = output.filePath,
                        displayName = output.fileName,
                        mimeType = outFmt.mimeType,
                        mediaKind = kind,
                    )
                }
                _lastEvent.value = "Converted ${job.sourceName} → ${OutputFormat.fromName(job.outputFormat).badge}"
            },
            onFailure = { err ->
                repository.updateJobStatus(
                    id = job.id,
                    status = JobStatus.FAILED,
                    progress = 0,
                    error = err.localizedMessage ?: "Conversion failed on this device.",
                )
                _lastEvent.value = "Failed: ${job.sourceName}"
            },
        )
    }
}
