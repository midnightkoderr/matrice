package com.matrice.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.matrice.domain.model.QrHistoryItem
import com.matrice.domain.model.QrPayload
import com.matrice.domain.parser.QrPayloadCodec
import com.matrice.domain.repository.QrRepository
import com.matrice.ui.editor.QrForm
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [title] holds no secrets and can be empty. */
data class HistoryEntry(val item: QrHistoryItem, val payload: QrPayload, val title: String)

class HistoryViewModel(private val repository: QrRepository) : ViewModel() {
    /** `null` until the history is loaded. */
    val entries: StateFlow<List<HistoryEntry>?> = repository.history
        .map { items ->
            val form = QrForm.empty(LocalDateTime.now())
            items.map { item ->
                val payload = QrPayloadCodec.decodeCode(item.content, item.symbology)
                val title = form.withCode(item.content, item.symbology).summary
                HistoryEntry(item, payload, title.replace('\n', ' '))
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun onDelete(id: Long) {
        viewModelScope.launch { repository.deleteFromHistory(id) }
    }
}
