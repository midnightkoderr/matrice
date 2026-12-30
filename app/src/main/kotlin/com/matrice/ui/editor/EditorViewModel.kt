package com.matrice.ui.editor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.matrice.core.qr.QrContrast
import com.matrice.core.qr.QrContrastValidator
import com.matrice.core.qr.QrMatrix
import com.matrice.core.qr.QrMatrixGenerator
import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.StyleTemplate
import com.matrice.domain.model.Symbology
import com.matrice.domain.parser.QrPayloadCodec
import com.matrice.domain.repository.QrRepository
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
    /** Whether the finished design was drawn, scanned and not recognized. Follows changes with a short delay. */
    val unreadable: Boolean = false,
    val exporting: Boolean = false,
    val message: EditorMessage? = null,
    /** An image that is ready to be handed to another app. */
    val shareUri: String? = null,
    /** The text of a code that was just saved or shared, for feedback and the clipboard. */
    val exportedContent: String? = null,
    /** The user's own templates. */
    val templates: List<StyleTemplate> = emptyList(),
) {
    val tooLong: Boolean get() = content != null && matrix == null
    val contrast: QrContrast
        get() = QrContrastValidator.validate(
            // Only QR codes have eyes
            if (form.symbology == Symbology.QR) style else style.copy(eyeColor = null, pupilColor = null),
        )
    /** The look without the logo, which templates and the history leave out. */
    val plainStyle: QrStyleConfig get() = style.copy(logoScale = 0f)
    /** The look of a template, which also leaves the error correction alone. */
    val templateStyle: QrStyleConfig get() = plainStyle.copy(errorCorrection = QrStyleConfig().errorCorrection)
    val design: QrDesign? get() = matrix?.let { QrDesign(it, style, logo) }
}

/** Call all functions on the main thread. */
class EditorViewModel(
    private val loadLogo: suspend (uri: String) -> ImageBitmap?,
    private val saveDesign: suspend (uri: String, format: ExportFormat, design: QrDesign) -> Boolean,
    private val createShareFile: suspend (design: QrDesign) -> String?,
    /** Whether a scanner finds exactly this content in the design. */
    private val canScan: suspend (design: QrDesign, content: String) -> Boolean,
    private val repository: QrRepository,
    now: LocalDateTime = LocalDateTime.now(),
) : ViewModel() {
    private val _state = MutableStateFlow(EditorUiState(form = QrForm.empty(now)))
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.templates.collect { templates -> _state.update { it.copy(templates = templates) } }
        }
        viewModelScope.launch {
            _state.map { it.design to it.content }.distinctUntilChanged().collectLatest { (design, content) ->
                val unreadable = if (design == null || content == null) {
                    false
                } else {
                    // Waits for a pause in typing or dragging; a newer design cancels this check
                    delay(SCAN_CHECK_DELAY)
                    !canScan(design, content)
                }
                _state.update { it.copy(unreadable = unreadable) }
            }
        }
    }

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

    /** Changes everything but the logo and the error correction. */
    fun onTemplatePicked(template: QrStyleConfig) =
        onStyleChange { template.copy(logoScale = it.logoScale, errorCorrection = it.errorCorrection) }

    fun onTemplateSaved(name: String) {
        val template = StyleTemplate(name.trim(), _state.value.templateStyle)
        viewModelScope.launch { repository.saveTemplate(template) }
    }

    fun onTemplateDeleted(id: Long) {
        viewModelScope.launch { repository.deleteTemplate(id) }
    }

    /** Continues with a code from the history. Scanned codes get the current look. */
    fun onHistoryItemOpened(item: QrHistoryItem) = updateCode {
        val new = it.copy(form = it.form.withCode(item.content, item.symbology))
        if (item.style == null) new else new.copy(style = item.style, logo = null)
    }

    fun onSave(uri: String, format: ExportFormat) = export { design ->
        val saved = saveDesign(uri, format, design)
        _state.update { it.copy(message = if (saved) EditorMessage.SAVED else EditorMessage.SAVE_FAILED) }
        saved
    }

    fun onShare() = export { design ->
        val uri = createShareFile(design)
        _state.update { if (uri == null) it.copy(message = EditorMessage.SHARE_FAILED) else it.copy(shareUri = uri) }
        uri != null
    }

    fun onShareStarted() = _state.update { it.copy(shareUri = null) }

    fun onExportHandled() = _state.update { it.copy(exportedContent = null) }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    /** Runs [action], which returns whether it worked, and then remembers the code in the history. */
    private fun export(action: suspend (QrDesign) -> Boolean) {
        val current = _state.value
        val design = current.design ?: return
        val content = current.content ?: return
        if (current.exporting) return
        _state.update { it.copy(exporting = true) }
        viewModelScope.launch {
            val done = action(design)
            _state.update { it.copy(exporting = false, exportedContent = if (done) content else it.exportedContent) }
            if (done) {
                repository.addToHistory(
                    QrHistoryItem(
                        content,
                        HistorySource.CREATED,
                        System.currentTimeMillis(),
                        current.plainStyle,
                        symbology = design.matrix.symbology,
                    ),
                )
            }
        }
    }

    /** Applies [change] and builds a new matrix, but only if the change affects it. */
    private fun updateCode(change: (EditorUiState) -> EditorUiState) = _state.update { old ->
        val new = change(old)
        val content = new.form.toPayload()?.let(QrPayloadCodec::encode)
        val correction = new.style.effectiveErrorCorrection
        val symbology = new.form.symbology
        if (content == old.content && symbology == old.form.symbology && correction == old.style.effectiveErrorCorrection) {
            new
        } else {
            new.copy(content = content, matrix = content?.let { QrMatrixGenerator.generate(it, correction, symbology) })
        }
    }

    private companion object {
        const val DEFAULT_LOGO_SCALE = 0.2f
        const val SCAN_CHECK_DELAY = 300L
    }
}
