package com.matrice.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.matrice.domain.model.HistorySource
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.QrPayload
import com.matrice.domain.model.Symbology
import com.matrice.domain.parser.QrPayloadCodec
import com.matrice.domain.repository.QrRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanResult(val raw: String, val payload: QrPayload, val symbology: Symbology = Symbology.QR)

data class ScannerUiState(
    val result: ScanResult? = null,
    val torchOn: Boolean = false,
    val readingImage: Boolean = false,
    /** The last picked image had no readable code. */
    val imageFailed: Boolean = false,
    /** A code was just found, and the user hasn't felt or heard it yet. */
    val feedbackDue: Boolean = false,
)

/** Call all functions on the main thread. */
class ScannerViewModel(
    private val readImage: suspend (uri: String) -> ScannedCode?,
    private val repository: QrRepository,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
) : ViewModel() {
    private val _state = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    private var dismissed: ScannedCode? = null
    private var dismissedSeenAt = 0L

    fun onCodeSeen(code: ScannedCode) {
        val current = _state.value
        if (current.result != null || current.readingImage) return
        // A closed result must not reopen while the camera still points at the same code
        if (code == dismissed) {
            val seenAt = now()
            val stillInView = seenAt - dismissedSeenAt < REPEAT_PAUSE_MS
            dismissedSeenAt = seenAt
            if (stillInView) return
        }
        show(code)
    }

    fun onImagePicked(uri: String) {
        _state.update { it.copy(readingImage = true, imageFailed = false) }
        viewModelScope.launch {
            val code = readImage(uri)
            _state.update { it.copy(readingImage = false, imageFailed = code == null) }
            if (code != null) show(code)
        }
    }

    fun onResultDismissed() {
        dismissed = _state.value.result?.let { ScannedCode(it.raw, it.symbology) }
        dismissedSeenAt = now()
        _state.update { it.copy(result = null) }
    }

    fun onImageFailureShown() = _state.update { it.copy(imageFailed = false) }

    fun onFeedbackGiven() = _state.update { it.copy(feedbackDue = false) }

    fun onTorchToggled() = _state.update { it.copy(torchOn = !it.torchOn) }

    private fun show(code: ScannedCode) {
        val (raw, symbology) = code
        val result = ScanResult(raw, QrPayloadCodec.decodeCode(raw, symbology), symbology)
        _state.update { it.copy(result = result, feedbackDue = true) }
        viewModelScope.launch {
            repository.addToHistory(
                QrHistoryItem(raw, HistorySource.SCANNED, System.currentTimeMillis(), symbology = symbology),
            )
        }
    }

    private companion object {
        const val REPEAT_PAUSE_MS = 1500L
    }
}
