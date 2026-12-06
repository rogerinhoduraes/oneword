package com.oneword.rsvp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import com.oneword.rsvp.core.DeepLink
import com.oneword.rsvp.core.IntakeRequest
import com.oneword.rsvp.ui.OneWordNavHost
import com.oneword.rsvp.ui.theme.OneWordTheme

class MainActivity : ComponentActivity() {

    private val container get() = (application as OneWordApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container.ads.gatherConsent(this)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            OneWordTheme { OneWordNavHost(container) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Converte links `oneword://`, textos e arquivos compartilhados num pedido para a tela principal. */
    private fun handleIntent(intent: Intent?) {
        intent ?: return
        val pending: PendingIntake? = when (intent.action) {
            Intent.ACTION_VIEW -> {
                val data = intent.data
                when {
                    data == null -> null
                    data.scheme.equals("oneword", ignoreCase = true) ->
                        DeepLink.parse(data.toString())?.let { PendingIntake.Request(it) }
                    data.scheme == "content" || data.scheme == "file" -> PendingIntake.File(data, intent.type)
                    else -> null
                }
            }
            Intent.ACTION_SEND -> {
                val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                when {
                    stream != null -> PendingIntake.File(stream, intent.type)
                    text.isNullOrBlank() -> null
                    else -> {
                        // Compartilhar um link é uma escolha explícita do usuário: importa sem perguntar de novo.
                        val url = DeepLink.sharedUrl(text)
                        val request = if (url != null) {
                            IntakeRequest.OpenUrl(url, needsConfirmation = false)
                        } else {
                            IntakeRequest.ReadText(intent.getStringExtra(Intent.EXTRA_SUBJECT), text)
                        }
                        PendingIntake.Request(request)
                    }
                }
            }
            else -> null
        }
        if (pending != null) {
            container.pendingIntake.value = pending
            container.showLibrary.trySend(Unit)
        }
    }
}
