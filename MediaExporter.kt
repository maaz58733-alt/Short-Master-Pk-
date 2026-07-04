package com.shortsmaster.ai.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.ReturnCode
import com.arthenica.ffmpegkit.StatisticsCallback
import java.io.File

class MediaExporter(private val context: Context) {

    fun exportTo1080x1920(
        inputPath: String,
        onProgress: (Float) -> Unit,
        onComplete: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val outputFile = File(context.cacheDir, "export_${System.currentTimeMillis()}.mp4")

        // Get total duration first for progress calculation
        var totalDurationMs = 0L

        // FFmpeg command: scale to 1080x1920 with padding, 30fps, H.264 (baseline for max compat)
        // Uses libx264 baseline profile which is available in ffmpeg-kit-min-gpl
        val cmd = buildString {
            append("-y ")
            append("-i \"$inputPath\" ")
            // Scale with letterbox/pillarbox to fit 1080x1920 (9:16)
            append("-vf \"scale=1080:1920:force_original_aspect_ratio=decrease,")
            append("pad=1080:1920:(ow-iw)/2:(oh-ih)/2:black\" ")
            append("-r 30 ")
            append("-c:v mpeg4 ")       // mpeg4 is available in min-gpl; swap to libx264 with full-gpl
            append("-b:v 8M ")
            append("-c:a aac ")
            append("-b:a 192k ")
            append("\"${outputFile.absolutePath}\"")
        }

        FFmpegKitConfig.enableStatisticsCallback { stats ->
            if (totalDurationMs > 0) {
                val progressMs = stats.time
                onProgress((progressMs.toFloat() / totalDurationMs).coerceIn(0f, 1f))
            }
        }

        // Probe total duration
        val probeSession = com.arthenica.ffmpegkit.FFprobeKit.execute(
            "-v quiet -print_format json -show_format \"$inputPath\""
        )
        val probeOutput = probeSession.allLogsAsString ?: ""
        val durMatch = Regex("\"duration\"\\s*:\\s*\"([\\d.]+)\"").find(probeOutput)
        if (durMatch != null) {
            totalDurationMs = (durMatch.groupValues[1].toDoubleOrNull() ?: 0.0).times(1000).toLong()
        }

        val session = FFmpegKit.execute(cmd)
        FFmpegKitConfig.enableStatisticsCallback(null)

        if (ReturnCode.isSuccess(session.returnCode)) {
            val savedPath = saveToGallery(outputFile)
            outputFile.delete()
            if (savedPath != null) {
                onComplete(savedPath)
            } else {
                onError("Export succeeded but gallery save failed")
            }
        } else {
            onError(session.failStackTrace ?: "Export failed with code ${session.returnCode}")
        }
    }

    private fun saveToGallery(file: File): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ShortsMasterAI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = context.contentResolver.insert(collection, values) ?: return null

                context.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }

                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri.toString()
            } else {
                val destDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                    "ShortsMasterAI"
                )
                destDir.mkdirs()
                val dest = File(destDir, file.name)
                file.copyTo(dest, overwrite = true)

                // Notify gallery
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DATA, dest.absolutePath)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                }
                context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                dest.absolutePath
            }
        } catch (e: Exception) {
            null
        }
    }
}
