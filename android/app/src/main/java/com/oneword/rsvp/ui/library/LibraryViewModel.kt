package com.oneword.rsvp.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.PendingIntake
import com.oneword.rsvp.core.IntakeRequest
import com.oneword.rsvp.importer.ImportException
import com.oneword.rsvp.importer.ImportedText
import com.oneword.rsvp.importer.WebArticleExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface LibraryEvent {
    data class Open(val id: Long) : LibraryEvent
    data class Failed(val reason: ImportException.Reason) : LibraryEvent
}

class LibraryViewModel(private val c: AppContainer) : ViewModel() {

    val documents = c.library.documents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val wpm = c.settings.reader.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val showAds = combine(c.ads.canShowAds, c.billing.state) { can, s -> can && !s.purchased }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    /** Link `oneword://open` aguardando o usuário confirmar antes de acessar a rede. */
    private val _confirmUrl = MutableStateFlow<String?>(null)
    val confirmUrl = _confirmUrl.asStateFlow()

    private val _events = Channel<LibraryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            c.pendingIntake.collect { pending ->
                if (pending != null) {
                    c.pendingIntake.value = null
                    handle(pending)
                }
            }
        }
    }

    private fun handle(pending: PendingIntake) {
        when (pending) {
            is PendingIntake.File -> importFile(pending.uri, pending.mimeType)
            is PendingIntake.Request -> when (val r = pending.request) {
                is IntakeRequest.ReadText -> addText(r.title.orEmpty(), r.text)
                is IntakeRequest.OpenUrl -> if (r.needsConfirmation) _confirmUrl.value = r.url else importUrl(r.url)
            }
        }
    }

    fun confirmPendingUrl() {
        val url = _confirmUrl.value ?: return
        _confirmUrl.value = null
        importUrl(url)
    }

    fun dismissPendingUrl() {
        _confirmUrl.value = null
    }

    fun importFile(uri: Uri, mimeType: String?) = importWith { c.importer.import(uri, mimeType) }

    fun importUrl(url: String) = importWith { WebArticleExtractor.fetch(url, fallbackTitle = url) }

    fun addText(title: String, text: String) = importWith { ImportedText(title.trim(), text) }

    fun delete(id: Long) = viewModelScope.launch { c.library.delete(id) }

    private fun importWith(load: () -> ImportedText) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                val imported = withContext(Dispatchers.IO) { load() }
                _events.send(LibraryEvent.Open(c.library.add(imported)))
            } catch (e: ImportException) {
                _events.send(LibraryEvent.Failed(e.reason))
            } catch (e: Exception) {
                _events.send(LibraryEvent.Failed(ImportException.Reason.CORRUPT))
            } finally {
                _busy.value = false
            }
        }
    }
}
