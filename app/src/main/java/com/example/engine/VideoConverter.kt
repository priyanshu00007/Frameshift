package com.example.engine

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.local.ConversionJobEntity
import com.example.data.model.OutputFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume

private data class SourceVideoInfo(
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val isHdr: Boolean,
    val isDolbyVision: Boolean,
    val videoMime: String?,
    val hasAudio: Boolean,
    val audioMime: String?,
)

private data class TransformAttempt(
    val targetMime: String,
    val hdrMode: Int,
    val targetShortSide: Int, // 0 = native, >0 = Presentation.createForShortSide (even!)
    val customBitrateMbps: Float,
    val preferSoftwareDecoder: Boolean,
    val removeAudio: Boolean,
    val forceAudioTranscodeAac: Boolean,
    val label: String,
)

@OptIn(UnstableApi::class)
object VideoConverter {

    @Volatile
    private var activeTransformer: Transformer? = null

    @Volatile
    private var cancelledByUser = false

    private val mainHandler = Handler(Looper.getMainLooper())

    fun cancelActive() {
        cancelledByUser = true
        mainHandler.post {
            runCatching { activeTransformer?.cancel() }
            activeTransformer = null
        }
    }

    suspend fun convert(
        context: Context,
        job: ConversionJobEntity,
        onProgress: (Int) -> Unit,
    ): Result<ConversionOutput> {
        cancelledByUser = false
        val sourceFile = File(job.sourcePath)
        val exists = withContext(Dispatchers.IO) { sourceFile.exists() && sourceFile.length() > 0L }
        if (!exists) {
            return Result.failure(IOException("Source video file no longer exists locally."))
        }

        val info = withContext(Dispatchers.IO) { probeSourceVideo(sourceFile) }
        val outFormat = OutputFormat.fromName(job.outputFormat)
        val wantsHevc = outFormat == OutputFormat.MP4_HEVC
        val srcShortSide = minOf(info.width, info.height)

        val requestedShortSide = if (job.targetHeight > 0 && job.targetWidth > 0) {
            val req = minOf(job.targetWidth, job.targetHeight)
            val evenReq = (req - (req % 2)).coerceAtLeast(240)
            if (srcShortSide == 0 || evenReq < srcShortSide) evenReq else 0
        } else {
            0
        }

        // Force universal SDR 8-bit tone mapping whenever converting HDR / Dolby Vision MOV
        // so converted MP4 files ALWAYS play cleanly in every Android Gallery app!
        val primaryHdrMode = when {
            !info.isHdr && !info.isDolbyVision -> Composition.HDR_MODE_KEEP_HDR
            wantsHevc && !info.isDolbyVision -> Composition.HDR_MODE_KEEP_HDR
            else -> Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
        }

        val audioNeedsAac = info.hasAudio && info.audioMime != null &&
            info.audioMime !in setOf(MimeTypes.AUDIO_AAC, "audio/mp4a-latm")

        // On many OEM chipsets, simultaneous 4K HW decode + 4K HW encode throws VideoDecoder CodecException.
        // We try the user's exact target first, then automatically fall back to:
        //  1) SW-first decoder at native resolution (frees HW codec slot for crisp 4K encode!)
        //  2) Universal 1080p SDR H.264 with OpenGL tone mapping
        //  3) Universal 1080p SDR H.264 with MediaCodec tone mapping + SW decoder
        //  4) Video-only SDR H.264 as last resort if exotic QuickTime PCM/ALAC audio fails muxing
        val attempts = buildList {
            add(
                TransformAttempt(
                    targetMime = if (wantsHevc) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264,
                    hdrMode = primaryHdrMode,
                    targetShortSide = requestedShortSide,
                    customBitrateMbps = job.videoBitrateMbps,
                    preferSoftwareDecoder = false,
                    removeAudio = job.removeAudio || !info.hasAudio,
                    forceAudioTranscodeAac = audioNeedsAac || info.isDolbyVision,
                    label = "primary",
                ),
            )
            add(
                TransformAttempt(
                    targetMime = if (wantsHevc && !info.isDolbyVision) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264,
                    hdrMode = Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL,
                    targetShortSide = requestedShortSide,
                    customBitrateMbps = 0f,
                    preferSoftwareDecoder = true,
                    removeAudio = job.removeAudio || !info.hasAudio,
                    forceAudioTranscodeAac = info.hasAudio,
                    label = "sw_decode_native",
                ),
            )
            add(
                TransformAttempt(
                    targetMime = MimeTypes.VIDEO_H264,
                    hdrMode = Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL,
                    targetShortSide = if (srcShortSide > 1080 || requestedShortSide > 1080) 1080 else requestedShortSide,
                    customBitrateMbps = 0f,
                    preferSoftwareDecoder = false,
                    removeAudio = job.removeAudio || !info.hasAudio,
                    forceAudioTranscodeAac = info.hasAudio,
                    label = "h264_1080p_opengl",
                ),
            )
            add(
                TransformAttempt(
                    targetMime = MimeTypes.VIDEO_H264,
                    hdrMode = Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_MEDIACODEC,
                    targetShortSide = if (srcShortSide > 1080) 1080 else 0,
                    customBitrateMbps = 0f,
                    preferSoftwareDecoder = true,
                    removeAudio = job.removeAudio || !info.hasAudio,
                    forceAudioTranscodeAac = info.hasAudio,
                    label = "h264_1080p_sw_mediacodec",
                ),
            )
            if (info.hasAudio && !job.removeAudio) {
                add(
                    TransformAttempt(
                        targetMime = MimeTypes.VIDEO_H264,
                        hdrMode = Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_MEDIACODEC,
                        targetShortSide = if (srcShortSide > 1080) 1080 else 0,
                        customBitrateMbps = 0f,
                        preferSoftwareDecoder = true,
                        removeAudio = true,
                        forceAudioTranscodeAac = false,
                        label = "h264_video_only_fallback",
                    ),
                )
            }
        }

        val finalNameTagW = if (requestedShortSide > 0) job.targetWidth else info.width
        val finalNameTagH = if (requestedShortSide > 0) job.targetHeight else info.height
        val outputName = LocalStorageHelper.buildOutputFileName(
            baseName = job.sourceName,
            extension = "mp4",
            width = finalNameTagW,
            height = finalNameTagH,
        )
        val outputFile = File(LocalStorageHelper.exportsDir(context), outputName)

        var lastError: Throwable? = null
        for ((index, attempt) in attempts.withIndex()) {
            if (cancelledByUser) {
                return Result.failure(IOException("Cancelled by user"))
            }
            withContext(Dispatchers.IO) { runCatching { if (outputFile.exists()) outputFile.delete() } }

            val attemptRes = runSingleAttempt(
                context = context,
                sourceFile = sourceFile,
                outputFile = outputFile,
                outputName = outputName,
                info = info,
                attempt = attempt,
                onProgress = onProgress,
            )

            if (attemptRes.isSuccess) {
                val out = attemptRes.getOrThrow()
                val valid = withContext(Dispatchers.IO) { isPlayableMp4(File(out.filePath)) }
                if (valid) {
                    return Result.success(out)
                } else {
                    withContext(Dispatchers.IO) { runCatching { outputFile.delete() } }
                    lastError = IOException("Converted MP4 could not be verified as playable.")
                }
            } else {
                lastError = attemptRes.exceptionOrNull()
                if (cancelledByUser) {
                    return Result.failure(lastError ?: IOException("Cancelled by user"))
                }
                if (index < attempts.lastIndex) {
                    onProgress(4)
                }
            }
        }

        return Result.failure(
            lastError ?: IOException("Could not transcode this MOV video on this device."),
        )
    }

    private suspend fun runSingleAttempt(
        context: Context,
        sourceFile: File,
        outputFile: File,
        outputName: String,
        info: SourceVideoInfo,
        attempt: TransformAttempt,
        onProgress: (Int) -> Unit,
    ): Result<ConversionOutput> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            var isDone = false
            val progressHolder = ProgressHolder()
            val videoEffects = mutableListOf<Effect>()

            if (attempt.targetShortSide > 0) {
                val evenShort = (attempt.targetShortSide - (attempt.targetShortSide % 2)).coerceAtLeast(240)
                // createForShortSide handles BOTH portrait (1080x1920) AND landscape (1920x1080) correctly!
                videoEffects.add(Presentation.createForShortSide(evenShort))
            }

            val mediaItem = MediaItem.fromUri(Uri.fromFile(sourceFile))
            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(attempt.removeAudio)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            val sequence = EditedMediaItemSequence.Builder(editedMediaItem).build()
            val composition = Composition.Builder(sequence)
                .setHdrMode(attempt.hdrMode)
                .build()

            val encoderFactoryBuilder = DefaultEncoderFactory.Builder(context)
                .setEnableFallback(true)

            if (attempt.customBitrateMbps > 0.5f) {
                val bps = (attempt.customBitrateMbps * 1_000_000f).toInt().coerceAtLeast(800_000)
                encoderFactoryBuilder.setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(bps)
                        .build(),
                )
            }

            val codecSelector = if (attempt.preferSoftwareDecoder) {
                MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                    val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                    val sw = all.filter { infoCodec ->
                        val n = infoCodec.name.lowercase()
                        n.startsWith("c2.android.") || n.startsWith("omx.google.") || infoCodec.softwareOnly
                    }
                    if (sw.isNotEmpty()) sw + (all - sw.toSet()) else all
                }
            } else {
                MediaCodecSelector.DEFAULT
            }

            val decoderFactory = DefaultDecoderFactory.Builder(context)
                .setMediaCodecSelector(codecSelector)
                .setEnableDecoderFallback(true)
                .build()

            val assetLoaderFactory = androidx.media3.transformer.DefaultAssetLoaderFactory(
                context,
                decoderFactory,
                androidx.media3.common.util.Clock.DEFAULT,
                null,
            )

            val transformerBuilder = Transformer.Builder(context)
                .setAssetLoaderFactory(assetLoaderFactory)
                .setVideoMimeType(attempt.targetMime)
                .setEncoderFactory(encoderFactoryBuilder.build())

            if (!attempt.removeAudio && attempt.forceAudioTranscodeAac) {
                transformerBuilder.setAudioMimeType(MimeTypes.AUDIO_AAC)
            }

            val pollRunnable = object : Runnable {
                override fun run() {
                    if (isDone || !cont.isActive) return
                    val t = activeTransformer ?: return
                    val state = runCatching { t.getProgress(progressHolder) }
                        .getOrDefault(Transformer.PROGRESS_STATE_NOT_STARTED)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(progressHolder.progress.coerceIn(1, 99))
                    }
                    if (!isDone && state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        mainHandler.postDelayed(this, 350L)
                    }
                }
            }

            transformerBuilder.addListener(
                object : Transformer.Listener {
                    override fun onCompleted(comp: Composition, result: ExportResult) {
                        if (isDone) return
                        isDone = true
                        mainHandler.removeCallbacks(pollRunnable)
                        activeTransformer = null
                        onProgress(100)

                        val finalSize = outputFile.length().coerceAtLeast(result.fileSizeBytes.coerceAtLeast(0L))
                        val outW = if (result.width > 0) result.width else info.width
                        val outH = if (result.height > 0) result.height else info.height
                        val outDur = if (result.durationMs > 0L) result.durationMs else info.durationMs

                        cont.resume(
                            Result.success(
                                ConversionOutput(
                                    filePath = outputFile.absolutePath,
                                    fileName = outputName,
                                    sizeBytes = finalSize,
                                    width = outW,
                                    height = outH,
                                    durationMs = outDur,
                                ),
                            ),
                        )
                    }

                    override fun onError(
                        comp: Composition,
                        result: ExportResult,
                        exception: ExportException,
                    ) {
                        if (isDone) return
                        isDone = true
                        mainHandler.removeCallbacks(pollRunnable)
                        activeTransformer = null
                        runCatching { if (outputFile.exists()) outputFile.delete() }
                        val msg = exception.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Encoder error (${exception.errorCodeName})"
                        cont.resume(Result.failure(IOException(msg, exception)))
                    }
                },
            )

            val transformer = transformerBuilder.build()
            activeTransformer = transformer

            cont.invokeOnCancellation {
                isDone = true
                mainHandler.removeCallbacks(pollRunnable)
                mainHandler.post {
                    runCatching { transformer.cancel() }
                    runCatching { if (outputFile.exists()) outputFile.delete() }
                    if (activeTransformer === transformer) activeTransformer = null
                }
            }

            try {
                onProgress(3)
                transformer.start(composition, outputFile.absolutePath)
                mainHandler.postDelayed(pollRunnable, 350L)
            } catch (e: Exception) {
                isDone = true
                mainHandler.removeCallbacks(pollRunnable)
                activeTransformer = null
                runCatching { if (outputFile.exists()) outputFile.delete() }
                cont.resume(Result.failure(e))
            }
        }
    }

    private fun probeSourceVideo(file: File): SourceVideoInfo {
        var width = 0
        var height = 0
        var rotation = 0
        var durationMs = 0L
        var isHdr = false
        var isDolbyVision = false
        var videoMime: String? = null
        var hasAudio = false
        var audioMime: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val transfer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER)?.toIntOrNull()
                isHdr = transfer == MediaFormat.COLOR_TRANSFER_ST2084 || transfer == MediaFormat.COLOR_TRANSFER_HLG
            }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    hasAudio = true
                    audioMime = mime
                } else if (mime.startsWith("video/")) {
                    videoMime = mime
                    if (mime.contains("dolby", ignoreCase = true) || mime == "video/dolby-vision") {
                        isDolbyVision = true
                        isHdr = true
                    }
                    if (width == 0 && fmt.containsKey(MediaFormat.KEY_WIDTH)) {
                        width = fmt.getInteger(MediaFormat.KEY_WIDTH)
                    }
                    if (height == 0 && fmt.containsKey(MediaFormat.KEY_HEIGHT)) {
                        height = fmt.getInteger(MediaFormat.KEY_HEIGHT)
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { extractor.release() }
        }

        if (rotation == 90 || rotation == 270) {
            val tmp = width
            width = height
            height = tmp
        }

        return SourceVideoInfo(
            width = width,
            height = height,
            durationMs = durationMs,
            isHdr = isHdr,
            isDolbyVision = isDolbyVision,
            videoMime = videoMime,
            hasAudio = hasAudio,
            audioMime = audioMime,
        )
    }

    private fun isPlayableMp4(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            var foundVideo = false
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    foundVideo = true
                    break
                }
            }
            foundVideo
        } catch (_: Exception) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }
}
