package com.matrice.ui.editor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.matrice.core.qr.QrContrast
import com.matrice.core.qr.QrContrastValidator
import com.matrice.core.qr.QrMatrix
import com.matrice.core.qr.QrMatrixGenerator
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.parser.QrPayloadCodec
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything needed to draw one finished code. */
data class QrDesign(val matrix: QrMatrix, val style: QrStyleConfig, val logo: ImageBitmap?)

enum class ExportFormat(val mimeType: String, val fileName: String) {
    PNG("image/png", "qr-code.png"),
    SVG("image/svg+xml", "qr-code.svg"),
}

enum class EditorMessage { SAVED, SAVE_FAILED, SHARE_FAILED, LOGO_FAILED }

data class EditorUiState(
    val form: QrForm,
    val style: QrStyleConfig = QrStyleConfig(),
    val logo: ImageBitmap? = null,
    /** The text in the code, or `null` while the form is incomplete. */
    val content: String? = null,
    /** `null` without [content] or if it doesn't fit into a code. */
    val matrix: QrMatrix? = null,
    val exporting: Boolean = false,
    val message: EditorMessage? = null,
    /** An image that is ready to be handed to another app. */
    val shareUri: String? = null,
) {
    val tooLong: Boolean get() = content != null && matrix == null
    val contrast: QrContrast get() = QrContrastValidator.validate(style)
    val design: QrDesign? get() = matrix?.let { QrDesign(it, style, logo) }
}

/** Call all functions on the main thread. */
class EditorViewModel(
    private val loadLogo: suspend (uri: String) -> ImageBitmap?,
    private val saveDesign: suspend (uri: String, format: ExportFormat, design: QrDesign) -> Boolean,
    private val createShareFile: suspend (design: QrDesign) -> String?,
    now: LocalDateTime = LocalDateTime.now(),
) : ViewModel() {
    private val _state = MutableStateFlow(EditorUiState(form = QrForm.empty(now)))
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    fun onFormChange(change: (QrForm) -> QrForm) = updateCode { it.copy(form = change(it.form)) }

    fun onStyleChange(change: (QrStyleConfig) -> QrStyleConfig) = updateCode { it.copy(style = change(it.style)) }

    fun onLogoPicked(uri: String) {
        viewModelScope.launch {
            val logo = loadLogo(uri)
            if (logo == null) {
                _state.update { it.copy(message = EditorMessage.LOGO_FAILED) }
            } else {
                updateCode {
                    val scale = if (it.style.logoScale > 0f) it.style.logoScale else DEFAULT_LOGO_SCALE
                    it.copy(logo = logo, style = it.style.copy(logoScale = scale))
                }
            }
        }
    }

    fun onLogoRemoved() = updateCode { it.copy(logo = null, style = it.style.copy(logoScale = 0f)) }

    fun onSave(uri: String, format: ExportFormat) = export { design ->
        val message = if (saveDesign(uri, format, design)) EditorMessage.SAVED else EditorMessage.SAVE_FAILED
        _state.update { it.copy(message = message) }
    }

    fun onShare() = export { design ->
        val uri = createShareFile(design)
        _state.update { if (uri == null) it.copy(message = EditorMessage.SHARE_FAILED) else it.copy(shareUri = uri) }
    }

    fun onShareStarted() = _state.update { it.copy(shareUri = null) }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    private fun export(action: suspend (QrDesign) -> Unit) {
        val design = _state.value.design ?: return
        if (_state.value.exporting) return
        _state.update { it.copy(exporting = true) }
        viewModelScope.launch {
            action(design)
            _state.update { it.copy(exporting = false) }
        }
    }

    /** Applies [change] and builds a new matrix, but only if the change affects it. */
    private fun updateCode(change: (EditorUiState) -> EditorUiState) = _state.update { old ->
        val new = change(old)
        val content = new.form.toPayload()?.let(QrPayloadCodec::encode)
        val correction = new.style.effectiveErrorCorrection
        if (content == old.content && correction == old.style.effectiveErrorCorrection) {
            new
        } else {
            new.copy(content = content, matrix = content?.let { QrMatrixGenerator.generate(it, correction) })
        }
    }

    private companion object {
        const val DEFAULT_LOGO_SCALE = 0.2f
    }
}
