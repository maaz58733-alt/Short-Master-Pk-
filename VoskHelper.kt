package com.shortsmaster.ai.util

import android.content.Context
import android.net.Uri
import com.shortsmaster.ai.viewmodel.Caption
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File

class VoskHelper(private val context: Context) {

    fun transcribeVideo(videoUri: Uri, modelName: String): List<Caption> {
        val modelDir = File(context.filesDir, "models/$modelName")
        if (!modelDir.exists()) return emptyList()

        return try {
            val model = Model(modelDir.absolutePath)
            val rec = Recognizer(model, 16000.0f)
            rec.setMaxAlternatives(0)
            rec.setWords(true)

            val captions = mutableListOf<Caption>()

            // Extract audio from video using FFmpeg, then feed PCM to Vosk
            val audioFile = File(context.cacheDir, "vosk_audio_${System.currentTimeMillis()}.wav")
            val cmd = "-y -i \"${getRealPath(videoUri)}\" -ar 16000 -ac 1 -f wav \"${audioFile.absolutePath}\""
            com.arthenica.ffmpegkit.FFmpegKit.execute(cmd)

            if (audioFile.exists()) {
                val stream = audioFile.inputStream()
                // Skip WAV header (44 bytes)
                stream.skip(44)

                val buffer = ByteArray(4096)
                var read: Int
                var timeOffsetSec = 0.0

                while (stream.read(buffer).also { read = it } > 0) {
                    if (rec.acceptWaveForm(buffer, read)) {
                        val result = JSONObject(rec.result)
                        val text = result.optString("text")
                        if (text.isNotBlank()) {
                            val words = result.optJSONArray("result")
                            if (words != null && words.length() > 0) {
                                val first = words.getJSONObject(0)
                                val last = words.getJSONObject(words.length() - 1)
                                captions.add(
                                    Caption(
                                        text = text,
                                        startMs = (first.optDouble("start", timeOffsetSec) * 1000).toLong(),
                                        endMs = (last.optDouble("end", timeOffsetSec + 3) * 1000).toLong()
                                    )
                                )
                            }
                        }
                        timeOffsetSec += buffer.size / 32000.0 // 16000 samples/sec * 2 bytes
                    }
                }

                // Final result
                val finalResult = JSONObject(rec.finalResult)
                val finalText = finalResult.optString("text")
                if (finalText.isNotBlank()) {
                    captions.add(Caption(text = finalText, startMs = (timeOffsetSec * 1000).toLong(), endMs = ((timeOffsetSec + 3) * 1000).toLong()))
                }

                stream.close()
                audioFile.delete()
            }

            rec.close()
            model.close()
            captions
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun getRealPath(uri: Uri): String? {
        return if (uri.scheme == "file") uri.path
        else {
            try {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
                "/proc/self/fd/${pfd.fd}"
            } catch (e: Exception) { null }
        }
    }
}
