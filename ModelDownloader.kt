package com.shortsmaster.ai.util

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

class ModelDownloader(private val context: Context) {

    private val baseUrl = "https://alphacephei.com/vosk/models/"
    private val modelsDir = File(context.filesDir, "models")

    fun getModelDir(modelName: String): File? {
        val dir = File(modelsDir, modelName)
        return if (dir.exists() && dir.isDirectory) dir else null
    }

    fun downloadModel(modelName: String, onProgress: (Float) -> Unit): Boolean {
        return try {
            modelsDir.mkdirs()
            val zipUrl = URL("$baseUrl$modelName.zip")
            val conn = zipUrl.openConnection() as HttpURLConnection
            conn.connect()
            val totalBytes = conn.contentLength.toLong()
            var downloadedBytes = 0L

            val zipFile = File(modelsDir, "$modelName.zip")
            conn.inputStream.use { input ->
                zipFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0) {
                            onProgress(downloadedBytes.toFloat() / totalBytes * 0.8f)
                        }
                    }
                }
            }
            conn.disconnect()

            // Unzip
            val destDir = File(modelsDir, modelName)
            destDir.mkdirs()
            ZipInputStream(zipFile.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name
                    // Strip top-level directory from zip (vosk models have one top-level folder)
                    val stripped = entryName.substringAfter("/")
                    if (stripped.isNotEmpty()) {
                        val outFile = File(destDir, stripped)
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            outFile.outputStream().use { zis.copyTo(it) }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            zipFile.delete()
            onProgress(1f)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun deleteModel(modelName: String) {
        File(modelsDir, modelName).deleteRecursively()
    }

    fun listDownloadedModels(): List<String> {
        return modelsDir.listFiles()?.filter { it.isDirectory }?.map { it.name } ?: emptyList()
    }
}
