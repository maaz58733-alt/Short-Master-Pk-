package com.shortsmaster.ai.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shortsmaster.ai.util.ModelDownloader
import com.shortsmaster.ai.util.VoskHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class Language(
    val code: String,
    val displayName: String,
    val flag: String,
    val modelName: String,
    val available: Boolean = true
)

data class Caption(val text: String, val startMs: Long, val endMs: Long)

data class CaptionsUiState(
    val selectedLanguage: Language = SupportedLanguages.first { it.code == "en" },
    val captions: List<Caption> = emptyList(),
    val isGenerating: Boolean = false,
    val isDownloadingModel: Boolean = false,
    val downloadProgress: Float = 0f,
    val errorMessage: String? = null,
    val generationDone: Boolean = false
)

val SupportedLanguages = listOf(
    Language("en", "English", "🇺🇸", "vosk-model-small-en-us-0.15"),
    Language("hi", "Hindi", "🇮🇳", "vosk-model-small-hi-0.22"),
    Language("ur", "Urdu", "🇵🇰", "vosk-model-ur-0.22"),
    Language("ar", "Arabic", "🇸🇦", "vosk-model-ar-mgb2-0.4"),
    Language("bn", "Bengali", "🇧🇩", "vosk-model-bn-0.9"),
    Language("ta", "Tamil", "🇮🇳", "vosk-model-small-ta-0.4"),
    Language("pa", "Punjabi", "🇮🇳", "vosk-model-small-en-us-0.15", available = false),
    Language("ps", "Pashto", "🇦🇫", "vosk-model-small-en-us-0.15", available = false),
    Language("fr", "French", "🇫🇷", "vosk-model-small-fr-0.22"),
    Language("de", "German", "🇩🇪", "vosk-model-small-de-0.15"),
    Language("es", "Spanish", "🇪🇸", "vosk-model-small-es-0.42"),
    Language("pt", "Portuguese", "🇧🇷", "vosk-model-small-pt-0.3"),
    Language("ru", "Russian", "🇷🇺", "vosk-model-small-ru-0.22"),
    Language("zh", "Chinese", "🇨🇳", "vosk-model-small-cn-0.22"),
    Language("ja", "Japanese", "🇯🇵", "vosk-model-small-ja-0.22"),
    Language("ko", "Korean", "🇰🇷", "vosk-model-small-ko-0.22"),
    Language("tr", "Turkish", "🇹🇷", "vosk-model-small-tr-0.3"),
    Language("fa", "Persian", "🇮🇷", "vosk-model-fa-0.5"),
    Language("uk", "Ukrainian", "🇺🇦", "vosk-model-small-uk-v3-small"),
    Language("pl", "Polish", "🇵🇱", "vosk-model-small-pl-0.22"),
    Language("nl", "Dutch", "🇳🇱", "vosk-model-small-nl-0.22"),
    Language("it", "Italian", "🇮🇹", "vosk-model-small-it-0.22"),
    Language("vi", "Vietnamese", "🇻🇳", "vosk-model-small-vn-0.4"),
    Language("th", "Thai", "🇹🇭", "vosk-model-small-th-0.15"),
    Language("id", "Indonesian", "🇮🇩", "vosk-model-small-id-0.22"),
    Language("sv", "Swedish", "🇸🇪", "vosk-model-small-sv-rhasspy-0.15"),
    Language("cs", "Czech", "🇨🇿", "vosk-model-small-cs-0.4-rhasspy"),
    Language("ca", "Catalan", "🇪🇸", "vosk-model-small-ca-0.4"),
    Language("eo", "Esperanto", "🌐", "vosk-model-small-eo-0.42"),
    Language("kz", "Kazakh", "🇰🇿", "vosk-model-kz-0.15")
)

class CaptionsViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CaptionsUiState())
    val uiState: StateFlow<CaptionsUiState> = _uiState.asStateFlow()

    private val voskHelper = VoskHelper(application)
    private val downloader = ModelDownloader(application)

    fun selectLanguage(lang: Language) {
        _uiState.value = _uiState.value.copy(selectedLanguage = lang)
    }

    fun generateCaptions(videoUri: Uri) {
        val lang = _uiState.value.selectedLanguage
        viewModelScope.launch(Dispatchers.IO) {
            val modelDir = downloader.getModelDir(lang.modelName)
            if (modelDir == null || !modelDir.exists()) {
                _uiState.value = _uiState.value.copy(isDownloadingModel = true, downloadProgress = 0f)
                val downloaded = downloader.downloadModel(
                    lang.modelName,
                    onProgress = { p -> _uiState.value = _uiState.value.copy(downloadProgress = p) }
                )
                _uiState.value = _uiState.value.copy(isDownloadingModel = false)
                if (!downloaded) {
                    _uiState.value = _uiState.value.copy(errorMessage = "Failed to download ${lang.displayName} model")
                    return@launch
                }
            }

            _uiState.value = _uiState.value.copy(isGenerating = true, captions = emptyList())

            val captions = voskHelper.transcribeVideo(videoUri, lang.modelName)
            _uiState.value = _uiState.value.copy(
                isGenerating = false,
                captions = captions,
                generationDone = true
            )
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun dismissDone() {
        _uiState.value = _uiState.value.copy(generationDone = false)
    }
}
