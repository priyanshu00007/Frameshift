package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.example.data.local.ConversionJobEntity
import com.example.data.model.OutputFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.min

data class ConversionOutput(
    val filePath: String,
    val fileName: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
)

object ImageConverter {

    suspend fun convert(
        context: Context,
        job: ConversionJobEntity,
        onProgress: (Int) -> Unit,
    ): Result<ConversionOutput> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(job.sourcePath)
            if (!sourceFile.exists()) {
                throw IOException("Source image file no longer exists locally.")
            }

            onProgress(15)

            val bitmap = decodeFullQualityBitmap(sourceFile, job.targetWidth, job.targetHeight)
                ?: throw IOException("Failed to decode ${job.sourceFormat} image on this device.")

            onProgress(55)

            val outFormat = OutputFormat.fromName(job.outputFormat)
            val scaledBitmap = scalePreservingAspect(bitmap, job.targetWidth, job.targetHeight)
            if (scaledBitmap !== bitmap) {
                bitmap.recycle()
            }

            val outputName = LocalStorageHelper.buildOutputFileName(
                baseName = job.sourceName,
                extension = outFormat.extension,
                width = scaledBitmap.width,
                height = scaledBitmap.height,
            )
            val outputFile = File(LocalStorageHelper.exportsDir(context), outputName)

            val compressFormat = when (outFormat) {
                OutputFormat.PNG -> Bitmap.CompressFormat.PNG
                OutputFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                else -> Bitmap.CompressFormat.JPEG
            }

            onProgress(78)

            FileOutputStream(outputFile).use { out ->
                val ok = scaledBitmap.compress(compressFormat, job.quality.coerceIn(50, 100), out)
                if (!ok) throw IOException("Image encoder returned failure for ${outFormat.label}.")
            }

            val finalWidth = scaledBitmap.width
            val finalHeight = scaledBitmap.height
            scaledBitmap.recycle()

            if (job.preserveMetadata && outFormat == OutputFormat.JPEG) {
                runCatching { copyBasicExif(sourceFile, outputFile) }
            }

            onProgress(100)

            ConversionOutput(
                filePath = outputFile.absolutePath,
                fileName = outputName,
                sizeBytes = outputFile.length(),
                width = finalWidth,
                height = finalHeight,
                durationMs = 0L,
            )
        }
    }

    private fun decodeFullQualityBitmap(
        sourceFile: File,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val source = ImageDecoder.createSource(sourceFile)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    if (targetWidth > 0 && targetHeight > 0) {
                        val srcW = info.size.width
                        val srcH = info.size.height
                        val scale = min(
                            targetWidth.toFloat() / srcW.coerceAtLeast(1),
                            targetHeight.toFloat() / srcH.coerceAtLeast(1),
                        ).coerceAtMost(1f)
                        if (scale < 0.99f) {
                            decoder.setTargetSize(
                                (srcW * scale).toInt().coerceAtLeast(1),
                                (srcH * scale).toInt().coerceAtLeast(1),
                            )
                        }
                    }
                }
            }
        }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath) ?: return null
        val rotation = runCatching { ExifInterface(sourceFile.absolutePath).rotationDegrees }.getOrDefault(0)
        return if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        } else {
            decoded
        }
    }

    private fun scalePreservingAspect(source: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        if (maxWidth <= 0 || maxHeight <= 0) return source
        val srcW = source.width
        val srcH = source.height
        val ratio = min(maxWidth.toFloat() / srcW, maxHeight.toFloat() / srcH)
        if (ratio >= 1f) return source
        val outW = (srcW * ratio).toInt().coerceAtLeast(1)
        val outH = (srcH * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, outW, outH, true)
    }

    private fun copyBasicExif(source: File, destination: File) {
        val src = ExifInterface(source.absolutePath)
        val dst = ExifInterface(destination.absolutePath)
        val tags = listOf(
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
        )
        tags.forEach { tag ->
            src.getAttribute(tag)?.let { dst.setAttribute(tag, it) }
        }
        dst.setAttribute(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL.toString(),
        )
        dst.saveAttributes()
    }
}
