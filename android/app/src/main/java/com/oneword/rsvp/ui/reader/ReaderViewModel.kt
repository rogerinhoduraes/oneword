package com.oneword.rsvp.ui.reader

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oneword.rsvp.AppContainer
import com.oneword.rsvp.core.RsvpConfig
import com.oneword.rsvp.core.RsvpCursor
import com.oneword.rsvp.core.TextParser
import com.oneword.rsvp.data.ReaderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderUi(
    val loaded: Boolean = false,
    val title: String = "",
    val word: String = "",
    val index: Int = 0,
    val total: Int = 0,
    val playing: Boolean = false,
    val completed: Boolean = false,
)

class ReaderViewModel(private val c: AppContainer, private val documentId: Long) : ViewModel() {

    private val _ui = MutableStateFlow(ReaderUi())
    val ui: StateFlow<ReaderUi> = _ui.asStateFlow()

    val settings: StateFlow<ReaderSettings> =
        c.settings.reader.stateIn(viewModelScope, SharingStarted.Eagerly, ReaderSettings())

    private var cursor = RsvpCursor(emptyList())
    private var playJob: Job? = null

    // Sessão atual: só conta o tempo em que o leitor está realmente tocando.
    private var sessionStartedAt: Long? = null
    private var activeMillis = 0L
    private var playStartedElapsed = 0L
    private var sessionWords = 0

    init {
        viewModelScope.launch {
            val doc = c.library.get(documentId) ?: return@launch
            val words = withContext(Dispatchers.Default) { TextParser.tokenizeWords(doc.text) }
            val start = if (doc.currentIndex >= words.size) 0 else doc.currentIndex
            cursor = RsvpCursor(words, start)
            _ui.value = ReaderUi(loaded = true, title = doc.title, total = words.size).withCursor()
        }
    }

    fun togglePlay() = if (_ui.value.playing) pause() else play()

    fun play() {
        if (playJob?.isActive == true || !_ui.value.loaded) return
        if (cursor.isCompleted) cursor.seek(0)
        if (sessionStartedAt == null) sessionStartedAt = System.currentTimeMillis()
        playStartedElapsed = SystemClock.elapsedRealtime()
        _ui.value = _ui.value.copy(playing = true).withCursor()
        playJob = viewModelScope.launch {
            while (isActive && !cursor.isCompleted) {
                val config = RsvpConfig(wpm = settings.value.wpm)
                delay(config.durationMillis(cursor.currentWord))
                cursor.stepForward()
                sessionWords++
                _ui.value = _ui.value.withCursor()
            }
            pause()
        }
    }

    fun pause() {
        val wasPlaying = _ui.value.playing
        playJob?.cancel()
        playJob = null
        if (wasPlaying) activeMillis += SystemClock.elapsedRealtime() - playStartedElapsed
        _ui.value = _ui.value.copy(playing = false).withCursor()
        if (wasPlaying) persist()
    }

    fun stepBack() = move { cursor.stepBackward(10) }
    fun stepForward() = move { cursor.stepForward(10) }
    fun previousSentence() = move { cursor.rewindSentence() }
    fun nextSentence() = move { cursor.advanceSentence() }
    fun seekTo(fraction: Float) = move { cursor.seek((fraction * cursor.words.size).toInt()) }

    fun setWpm(wpm: Int) {
        viewModelScope.launch { c.settings.setWpm(wpm) }
    }

    private fun move(action: () -> Unit) {
        action()
        _ui.value = _ui.value.withCursor()
        if (!_ui.value.playing) persist()
    }

    private fun ReaderUi.withCursor() = copy(word = cursor.currentWord, index = cursor.index, completed = cursor.isCompleted)

    /** Salva a posição e, se houve leitura, registra a sessão. Usa o escopo do app para sobreviver ao fechamento da tela. */
    private fun persist() {
        val index = cursor.index
        val started = sessionStartedAt
        val seconds = activeMillis / 1000.0
        val words = sessionWords
        if (words > 0) {
            sessionStartedAt = null
            activeMillis = 0
            sessionWords = 0
        }
        c.scope.launch {
            c.library.saveProgress(documentId, index)
            if (started != null && words > 0) c.library.recordSession(documentId, started, seconds, words)
        }
    }

    override fun onCleared() {
        pause()
        if (_ui.value.loaded) persist()
    }
}
