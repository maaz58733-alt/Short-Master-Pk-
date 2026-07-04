package com.shortsmaster.ai.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.shortsmaster.ai.util.MediaExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class TimelineClip(
    val id: Int,
    val uri: Uri,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
    val isSelected: Boolean = false
)

data class EditorUiState(
    val videoUri: Uri? = null,
    val clips: List<TimelineClip> = emptyList(),
    val playheadMs: Long = 0L,
    val totalDurationMs: Long = 135_000L,
    val isPlaying: Boolean = false,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportDone: Boolean = false,
    val errorMessage: String? = null,
    val selectedClipId: Int? = null,
    val activeTool: String = "split"
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val context: Context get() = getApplication()
    private val exporter = MediaExporter(context)

    fun setVideoUri(uri: Uri) {
        val clip = TimelineClip(
            id = 0,
            uri = uri,
            startMs = 0L,
            endMs = 135_000L,
            durationMs = 135_000L
        )
        _uiState.value = _uiState.value.copy(
            videoUri = uri,
            clips = listOf(clip),
            totalDurationMs = 135_000L
        )
    }

    fun setPlayhead(ms: Long) {
        _uiState.value = _uiState.value.copy(playheadMs = ms.coerceIn(0, _uiState.value.totalDurationMs))
    }

    fun selectClip(id: Int?) {
        _uiState.value = _uiState.value.copy(selectedClipId = id)
    }

    fun setActiveTool(tool: String) {
        _uiState.value = _uiState.value.copy(activeTool = tool)
    }

    fun setPlaying(playing: Boolean) {
        _uiState.value = _uiState.value.copy(isPlaying = playing)
    }

    fun trimClip(clipId: Int, newStartMs: Long, newEndMs: Long) {
        val clips = _uiState.value.clips.toMutableList()
        val idx = clips.indexOfFirst { it.id == clipId }
        if (idx < 0) return
        val clip = clips[idx]

        viewModelScope.launch(Dispatchers.IO) {
            val inputPath = getRealPath(clip.uri) ?: return@launch
            val outputFile = File(context.cacheDir, "trim_${System.currentTimeMillis()}.mp4")
            val startSec = newStartMs / 1000.0
            val endSec = newEndMs / 1000.0
            val cmd = "-y -i \"$inputPath\" -ss $startSec -to $endSec -c copy \"${outputFile.absolutePath}\""
            val session = FFmpegKit.execute(cmd)
            if (ReturnCode.isSuccess(session.returnCode)) {
                val newUri = Uri.fromFile(outputFile)
                clips[idx] = clip.copy(uri = newUri, startMs = 0, endMs = newEndMs - newStartMs, durationMs = newEndMs - newStartMs)
                _uiState.value = _uiState.value.copy(clips = clips)
            } else {
                _uiState.value = _uiState.value.copy(errorMessage = "Trim failed: ${session.failStackTrace}")
            }
        }
    }

    fun splitAtPlayhead() {
        val playhead = _uiState.value.playheadMs
        val clips = _uiState.value.clips.toMutableList()
        val clipIdx = clips.indexOfFirst { clip -> playhead in clip.startMs..clip.endMs }
        if (clipIdx < 0) return
        val clip = clips[clipIdx]
        val splitPoint = playhead - clip.startMs

        if (splitPoint <= 0 || splitPoint >= clip.durationMs) return

        viewModelScope.launch(Dispatchers.IO) {
            val inputPath = getRealPath(clip.uri) ?: return@launch
            val ts = System.currentTimeMillis()
            val outA = File(context.cacheDir, "split_a_$ts.mp4")
            val outB = File(context.cacheDir, "split_b_$ts.mp4")
            val splitSec = splitPoint / 1000.0

            val cmdA = "-y -i \"$inputPath\" -ss 0 -to $splitSec -c copy \"${outA.absolutePath}\""
            val cmdB = "-y -i \"$inputPath\" -ss $splitSec -c copy \"${outB.absolutePath}\""

            val sessionA = FFmpegKit.execute(cmdA)
            if (!ReturnCode.isSuccess(sessionA.returnCode)) {
                _uiState.value = _uiState.value.copy(errorMessage = "Split A failed")
                return@launch
            }
            val sessionB = FFmpegKit.execute(cmdB)
            if (!ReturnCode.isSuccess(sessionB.returnCode)) {
                _uiState.value = _uiState.value.copy(errorMessage = "Split B failed")
                return@launch
            }

            val clipA = TimelineClip(
                id = clip.id,
                uri = Uri.fromFile(outA),
                startMs = clip.startMs,
                endMs = clip.startMs + splitPoint,
                durationMs = splitPoint
            )
            val clipB = TimelineClip(
                id = clips.maxOf { it.id } + 1,
                uri = Uri.fromFile(outB),
                startMs = clip.startMs + splitPoint,
                endMs = clip.endMs,
                durationMs = clip.durationMs - splitPoint
            )
            clips.removeAt(clipIdx)
            clips.add(clipIdx, clipA)
            clips.add(clipIdx + 1, clipB)
            _uiState.value = _uiState.value.copy(clips = clips)
        }
    }

    fun exportVideo() {
        val uri = _uiState.value.videoUri ?: return
        _uiState.value = _uiState.value.copy(isExporting = true, exportProgress = 0f, exportDone = false)
        viewModelScope.launch(Dispatchers.IO) {
            val inputPath = getRealPath(uri)
            if (inputPath == null) {
                _uiState.value = _uiState.value.copy(isExporting = false, errorMessage = "Cannot read video file")
                return@launch
            }
            exporter.exportTo1080x1920(
                inputPath = inputPath,
                onProgress = { p -> _uiState.value = _uiState.value.copy(exportProgress = p) },
                onComplete = { saved ->
                    _uiState.value = _uiState.value.copy(
                        isExporting = false,
                        exportDone = true,
                        exportProgress = 1f
                    )
                },
                onError = { err ->
                    _uiState.value = _uiState.value.copy(isExporting = false, errorMessage = err)
                }
            )
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun dismissExportDone() {
        _uiState.value = _uiState.value.copy(exportDone = false)
    }

    private fun getRealPath(uri: Uri): String? {
        return try {
            if (uri.scheme == "file") uri.path
            else {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
                "/proc/self/fd/${pfd.fd}"
            }
        } catch (e: Exception) {
            Log.e("EditorViewModel", "getRealPath failed", e)
            null
        }
    }
}
