package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException

object LocalStorageHelper {

    fun importsDir(context: Context): File =
        File(context.filesDir, "imports").apply { mkdirs() }

    fun exportsDir(context: Context): File =
        File(context.filesDir, "exports").apply { mkdirs() }

    fun thumbsDir(context: Context): File =
        File(context.cacheDir, "thumbs").apply { mkdirs() }

    fun clearAllLocalMediaFiles(context: Context) {
        runCatching { importsDir(context).deleteRecursively() }
        runCatching { exportsDir(context).deleteRecursively() }
        runCatching { thumbsDir(context).deleteRecursively() }
        importsDir(context)
        exportsDir(context)
        thumbsDir(context)
    }

    suspend fun saveToGallery(
        context: Context,
        filePath: String,
        displayName: String,
        mimeType: String,
        mediaKind: MediaKind,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(filePath)
            if (!source.exists()) throw IOException("Local converted file not found.")

            val resolver = context.contentResolver
            val collection = if (mediaKind == MediaKind.VIDEO) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }
            }

            val relativeDir = if (mediaKind == MediaKind.VIDEO) {
                "${Environment.DIRECTORY_MOVIES}/FrameShift"
            } else {
                "${Environment.DIRECTORY_PICTURES}/FrameShift"
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val targetUri = resolver.insert(collection, values)
                ?: throw IOException("Could not create MediaStore entry.")

            try {
                resolver.openOutputStream(targetUri)?.use { out ->
                    FileInputStream(source).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IOException("Failed to open Gallery output stream.")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(targetUri, values, null, null)
                }
                targetUri
            } catch (e: Exception) {
                resolver.delete(targetUri, null, null)
                throw e
            }
        }
    }

    fun shareFile(context: Context, filePath: String, mimeType: String, title: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    suspend fun captureVideoFrame(
        context: Context,
        videoPath: String,
        positionMs: Long,
        baseTitle: String,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = android.media.MediaMetadataRetriever()
            val bmp = try {
                retriever.setDataSource(videoPath)
                retriever.getFrameAtTime(
                    (positionMs.coerceAtLeast(0L)) * 1000L,
                    android.media.MediaMetadataRetriever.OPTION_CLOSEST,
                ) ?: retriever.getFrameAtTime(
                    (positionMs.coerceAtLeast(0L)) * 1000L,
                    android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                )
            } finally {
                runCatching { retriever.release() }
            } ?: throw IOException("Could not capture frame at current timestamp.")

            val fileName = buildOutputFileName("${baseTitle}_frame", "png", bmp.width, bmp.height)
            val outFile = File(exportsDir(context), fileName)
            java.io.FileOutputStream(outFile).use { out ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
            bmp.recycle()
            outFile
        }
    }

    fun buildOutputFileName(baseName: String, extension: String, width: Int, height: Int): String {
        val stem = baseName.substringBeforeLast(".")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "frameshift_media" }
        val resTag = if (width > 0 && height > 0) "_${width}x${height}" else ""
        val stamp = System.currentTimeMillis() % 100000L
        return "${stem}${resTag}_${stamp}.${extension}"
    }
}
