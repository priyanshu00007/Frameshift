package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object MediaInspector {

    suspend fun importFromUri(context: Context, uri: Uri): Result<MediaItemEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val (rawName, reportedSize) = queryDisplayNameAndSize(context, uri)
                val rawMime = resolver.getType(uri) ?: ""
                val detectedExt = detectExtension(rawName, rawMime)
                val safeStem = rawName.substringBeforeLast(".")
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .trim('_')
                    .ifBlank { "media_${System.currentTimeMillis()}" }
                val uniqueName = "${safeStem}_${System.currentTimeMillis() % 100000}.$detectedExt"
                val destFile = File(LocalStorageHelper.importsDir(context), uniqueName)

                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: throw IOException("Unable to read selected file.")

                val finalExt = detectExtensionFromMagic(destFile, detectedExt)
                val finalFile = if (finalExt != detectedExt) {
                    val renamed = File(
                        destFile.parentFile,
                        destFile.nameWithoutExtension + "." + finalExt,
                    )
                    if (destFile.renameTo(renamed)) renamed else destFile
                } else {
                    destFile
                }

                val isVideo = isVideoExtension(finalExt) || rawMime.startsWith("video/")
                val mediaKind = if (isVideo) MediaKind.VIDEO else MediaKind.IMAGE
                val finalMime = resolveMimeType(finalExt, rawMime, mediaKind)
                val actualSize = finalFile.length().takeIf { it > 0L } ?: reportedSize

                if (mediaKind == MediaKind.VIDEO) {
                    inspectVideo(
                        context = context,
                        file = finalFile,
                        displayName = rawName.ifBlank { finalFile.name },
                        sourceUri = uri.toString(),
                        formatTag = finalExt.uppercase(),
                        mimeType = finalMime,
                        sizeBytes = actualSize,
                    )
                } else {
                    inspectImage(
                        context = context,
                        file = finalFile,
                        displayName = rawName.ifBlank { finalFile.name },
                        sourceUri = uri.toString(),
                        formatTag = finalExt.uppercase(),
                        mimeType = finalMime,
                        sizeBytes = actualSize,
                    )
                }
            }
        }

    private fun inspectVideo(
        context: Context,
        file: File,
        displayName: String,
        sourceUri: String,
        formatTag: String,
        mimeType: String,
        sizeBytes: Long,
    ): MediaItemEntity {
        val retriever = MediaMetadataRetriever()
        var width = 0
        var height = 0
        var durationMs = 0L
        var rotation = 0
        var bitRate = 0L
        var frameRate = 0f
        var codecInfo = formatTag
        var colorSpace = "SDR"
        var thumbPath: String? = null

        try {
            retriever.setDataSource(file.absolutePath)
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            bitRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val colorStandard = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COLOR_STANDARD)?.toIntOrNull()
                val colorTransfer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER)?.toIntOrNull()
                colorSpace = when {
                    colorTransfer == MediaFormat.COLOR_TRANSFER_ST2084 -> "HDR10 (PQ)"
                    colorTransfer == MediaFormat.COLOR_TRANSFER_HLG -> "HLG HDR"
                    colorStandard == MediaFormat.COLOR_STANDARD_BT2020 -> "BT.2020"
                    colorStandard == MediaFormat.COLOR_STANDARD_BT709 -> "Rec.709"
                    else -> "SDR"
                }
            }
            val thumbBitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        (durationMs.coerceAtLeast(1000L) * 1000L) / 4L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        480,
                        480,
                    ) ?: retriever.getScaledFrameAtTime(
                        0L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        480,
                        480,
                    )
                } else {
                    retriever.getFrameAtTime(
                        (durationMs.coerceAtLeast(1000L) * 1000L) / 4L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    ) ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
            }.getOrNull() ?: runCatching {
                retriever.getFrameAtTime(0L)
            }.getOrNull()
            thumbBitmap?.let { bmp ->
                thumbPath = saveThumbnail(context, bmp, file.nameWithoutExtension)
                bmp.recycle()
            }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        // Extract codec and fps with MediaExtractor
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val trackMime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (trackMime.startsWith("video/")) {
                    codecInfo = when (trackMime) {
                        MediaFormat.MIMETYPE_VIDEO_HEVC -> "HEVC (H.265)"
                        MediaFormat.MIMETYPE_VIDEO_AVC -> "AVC (H.264)"
                        MediaFormat.MIMETYPE_VIDEO_VP9 -> "VP9"
                        MediaFormat.MIMETYPE_VIDEO_VP8 -> "VP8"
                        MediaFormat.MIMETYPE_VIDEO_AV1 -> "AV1"
                        MediaFormat.MIMETYPE_VIDEO_MPEG4 -> "MPEG-4"
                        MediaFormat.MIMETYPE_VIDEO_MPEG2 -> "MPEG-2"
                        MediaFormat.MIMETYPE_VIDEO_H263 -> "H.263"
                        else -> trackMime.removePrefix("video/").uppercase()
                    }
                    if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                        frameRate = runCatching {
                            format.getInteger(MediaFormat.KEY_FRAME_RATE).toFloat()
                        }.getOrElse {
                            runCatching { format.getFloat(MediaFormat.KEY_FRAME_RATE) }.getOrDefault(0f)
                        }
                    }
                    if (width == 0 && format.containsKey(MediaFormat.KEY_WIDTH)) {
                        width = format.getInteger(MediaFormat.KEY_WIDTH)
                    }
                    if (height == 0 && format.containsKey(MediaFormat.KEY_HEIGHT)) {
                        height = format.getInteger(MediaFormat.KEY_HEIGHT)
                    }
                    break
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

        return MediaItemEntity(
            displayName = displayName,
            localPath = file.absolutePath,
            sourceUri = sourceUri,
            thumbnailPath = thumbPath,
            mediaKind = MediaKind.VIDEO.name,
            sourceFormat = formatTag,
            mimeType = mimeType,
            width = width,
            height = height,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            codecInfo = codecInfo,
            frameRate = frameRate,
            bitRateBps = bitRate,
            rotationDegrees = rotation,
            colorSpace = colorSpace,
        )
    }

    private fun inspectImage(
        context: Context,
        file: File,
        displayName: String,
        sourceUri: String,
        formatTag: String,
        mimeType: String,
        sizeBytes: Long,
    ): MediaItemEntity {
        var width = 0
        var height = 0
        var rotation = 0
        var colorSpace = "sRGB"

        runCatching {
            val exif = ExifInterface(file.absolutePath)
            rotation = exif.rotationDegrees
            width = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
            height = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
            val cs = exif.getAttributeInt(ExifInterface.TAG_COLOR_SPACE, -1)
            if (cs == 65535) colorSpace = "Display P3 / Wide"
        }

        val thumbBitmap = decodeThumbnail(file, 480)
        if (width == 0 || height == 0) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            width = bounds.outWidth.coerceAtLeast(0)
            height = bounds.outHeight.coerceAtLeast(0)
        }
        if ((width == 0 || height == 0) && thumbBitmap != null) {
            width = thumbBitmap.width
            height = thumbBitmap.height
        }

        val thumbPath = thumbBitmap?.let { bmp ->
            val path = saveThumbnail(context, bmp, file.nameWithoutExtension)
            bmp.recycle()
            path
        }

        val codecLabel = when (formatTag.uppercase()) {
            "HEIC", "HEIF" -> "HEVC Still"
            "PNG" -> "Lossless DEFLATE"
            "WEBP" -> "VP8/VP8L"
            else -> "JPEG DCT"
        }

        return MediaItemEntity(
            displayName = displayName,
            localPath = file.absolutePath,
            sourceUri = sourceUri,
            thumbnailPath = thumbPath,
            mediaKind = MediaKind.IMAGE.name,
            sourceFormat = formatTag,
            mimeType = mimeType,
            width = width,
            height = height,
            durationMs = 0L,
            sizeBytes = sizeBytes,
            codecInfo = codecLabel,
            frameRate = 0f,
            bitRateBps = 0L,
            rotationDegrees = rotation,
            colorSpace = colorSpace,
        )
    }

    fun decodeThumbnail(file: File, maxDim: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val source = ImageDecoder.createSource(file)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = maxOf(w, h)
                    if (largest > maxDim) {
                        val scale = maxDim.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
            }
        }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
            val exifRotation = runCatching { ExifInterface(file.absolutePath).rotationDegrees }.getOrDefault(0)
            if (exifRotation != 0) {
                val matrix = Matrix().apply { postRotate(exifRotation.toFloat()) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (rotated !== decoded) decoded.recycle()
                rotated
            } else {
                decoded
            }
        }.getOrNull()
    }

    private fun saveThumbnail(context: Context, bitmap: Bitmap, nameStem: String): String {
        val file = File(LocalStorageHelper.thumbsDir(context), "${nameStem}_thumb.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        return file.absolutePath
    }

    private fun queryDisplayNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "media"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        return name to size
    }

    private fun detectExtension(fileName: String, mimeType: String): String {
        val fromName = fileName.substringAfterLast('.', "").lowercase()
        if (fromName in KNOWN_EXTENSIONS) return fromName
        return when (mimeType.lowercase()) {
            "video/quicktime" -> "mov"
            "video/mp4" -> "mp4"
            "video/x-matroska" -> "mkv"
            "video/webm" -> "webm"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> if (mimeType.startsWith("video/")) "mp4" else "jpg"
        }
    }

    private fun detectExtensionFromMagic(file: File, fallback: String): String {
        val cleanFallback = fallback.lowercase()
        if (cleanFallback in setOf("mov", "mkv", "webm", "heic", "heif", "avi", "m4v")) {
            return cleanFallback
        }
        return runCatching {
            val header = ByteArray(16)
            file.inputStream().use { it.read(header) }
            when {
                header.size >= 4 &&
                    header[0] == 0x1A.toByte() &&
                    header[1] == 0x45.toByte() &&
                    header[2] == 0xDF.toByte() &&
                    header[3] == 0xA3.toByte() -> "mkv"
                header.size >= 12 &&
                    header[4] == 'f'.code.toByte() &&
                    header[5] == 't'.code.toByte() &&
                    header[6] == 'y'.code.toByte() &&
                    header[7] == 'p'.code.toByte() -> {
                    val brand = String(header, 8, 4, Charsets.US_ASCII).lowercase()
                    when (brand) {
                        "heic", "heix", "hevc", "hevx" -> "heic"
                        "mif1", "msf1", "heif" -> "heif"
                        "qt  " -> "mov"
                        else -> cleanFallback
                    }
                }
                else -> cleanFallback
            }
        }.getOrDefault(cleanFallback)
    }

    private fun isVideoExtension(ext: String): Boolean = ext.lowercase() in VIDEO_EXTENSIONS

    private fun resolveMimeType(ext: String, rawMime: String, kind: MediaKind): String {
        return when (ext.lowercase()) {
            "mov" -> "video/quicktime"
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "heic" -> "image/heic"
            "heif" -> "image/heif"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> rawMime.ifBlank { if (kind == MediaKind.VIDEO) "video/mp4" else "image/jpeg" }
        }
    }

    private val VIDEO_EXTENSIONS = setOf("mov", "mp4", "m4v", "mkv", "webm", "3gp", "avi")
    private val KNOWN_EXTENSIONS = VIDEO_EXTENSIONS + setOf("heic", "heif", "jpg", "jpeg", "png", "webp")
}
