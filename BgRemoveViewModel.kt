package com.shortsmaster.ai.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class BgRemoveUiState(
    val originalBitmap: Bitmap? = null,
    val resultBitmap: Bitmap? = null,
    val isProcessing: Boolean = false,
    val edgeFeathering: Int = 12,
    val activeMode: String = "AUTO",
    val errorMessage: String? = null,
    val isDone: Boolean = false
)

class BgRemoveViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(BgRemoveUiState())
    val uiState: StateFlow<BgRemoveUiState> = _uiState.asStateFlow()

    private val segmenter = Segmentation.getClient(
        SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
    )

    fun setImage(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                val bmp = android.graphics.BitmapFactory.decodeStream(stream)
                stream?.close()
                _uiState.value = _uiState.value.copy(originalBitmap = bmp, resultBitmap = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "Cannot load image: ${e.message}")
            }
        }
    }

    fun setEdgeFeathering(value: Int) {
        _uiState.value = _uiState.value.copy(edgeFeathering = value)
    }

    fun setMode(mode: String) {
        _uiState.value = _uiState.value.copy(activeMode = mode)
    }

    fun removeBackground() {
        val bmp = _uiState.value.originalBitmap ?: return
        _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)

        viewModelScope.launch(Dispatchers.Main) {
            try {
                val image = InputImage.fromBitmap(bmp, 0)
                val resultBmp = suspendCancellableCoroutine<Bitmap?> { cont ->
                    segmenter.process(image)
                        .addOnSuccessListener { result ->
                            val maskBuffer = result.buffer
                            val maskWidth = result.width
                            val maskHeight = result.height

                            val scaledBmp = if (bmp.width != maskWidth || bmp.height != maskHeight) {
                                Bitmap.createScaledBitmap(bmp, maskWidth, maskHeight, true)
                            } else {
                                bmp.copy(Bitmap.Config.ARGB_8888, true)
                            }

                            val pixels = IntArray(maskWidth * maskHeight)
                            scaledBmp.getPixels(pixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)
                            maskBuffer.rewind()

                            for (i in pixels.indices) {
                                val confidence = (maskBuffer.get().toInt() and 0xFF) / 255f
                                val alpha = (confidence * 255).toInt()
                                pixels[i] = (alpha shl 24) or (pixels[i] and 0x00FFFFFF)
                            }

                            scaledBmp.setPixels(pixels, 0, maskWidth, 0, 0, maskWidth, maskHeight)
                            cont.resume(scaledBmp)
                        }
                        .addOnFailureListener { cont.resume(null) }
                }
                _uiState.value = _uiState.value.copy(
                    resultBitmap = resultBmp,
                    isProcessing = false,
                    isDone = resultBmp != null,
                    errorMessage = if (resultBmp == null) "Segmentation failed" else null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isProcessing = false, errorMessage = e.message)
            }
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        segmenter.close()
    }
}
