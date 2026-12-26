package com.example.data.model

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class MediaKind(val label: String) {
    VIDEO("Video"),
    IMAGE("Image"),
}

enum class OutputFormat(
    val extension: String,
    val label: String,
    val mimeType: String,
    val mediaKind: MediaKind,
    val badge: String,
) {
    MP4_H264("mp4", "MP4 (H.264)", "video/mp4", MediaKind.VIDEO, "H.264"),
    MP4_HEVC("mp4", "MP4 (H.265)", "video/mp4", MediaKind.VIDEO, "HEVC"),
    JPEG("jpg", "JPEG", "image/jpeg", MediaKind.IMAGE, "JPG"),
    PNG("png", "PNG", "image/png", MediaKind.IMAGE, "PNG"),
    WEBP("webp", "WebP", "image/webp", MediaKind.IMAGE, "WEBP");

    companion object {
        fun forKind(kind: MediaKind): List<OutputFormat> = entries.filter { it.mediaKind == kind }
        fun fromName(name: String): OutputFormat = entries.firstOrNull { it.name == name }
            ?: MP4_H264
    }
}

enum class JobStatus(val label: String) {
    QUEUED("Queued"),
    PROCESSING("Converting"),
    COMPLETED("Done"),
    FAILED("Failed"),
    CANCELLED("Cancelled"),
}

enum class PresetCategory(val label: String) {
    ORIGINAL("Original"),
    SOCIAL("Social Media"),
    MOBILE("Mobile"),
    ARCHIVE("High Quality"),
    CUSTOM("Custom"),
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hardwareAcceleration: Boolean = true,
    val preserveMetadata: Boolean = true,
    val autoSaveToGallery: Boolean = false,
    val removeAudioDefault: Boolean = false,
    val defaultVideoFormat: OutputFormat = OutputFormat.MP4_H264,
    val defaultImageFormat: OutputFormat = OutputFormat.JPEG,
    val defaultQuality: Int = 92,
)

data class StorageSummary(
    val vaultBytes: Long = 0L,
    val importedBytes: Long = 0L,
    val exportCount: Int = 0,
    val savedBytes: Long = 0L,
)

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}

fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
