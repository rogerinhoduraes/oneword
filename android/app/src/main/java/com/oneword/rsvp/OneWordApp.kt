package com.oneword.rsvp

import android.app.Application
import com.oneword.rsvp.core.IntakeRequest
import com.oneword.rsvp.data.LibraryRepository
import com.oneword.rsvp.data.OneWordDatabase
import com.oneword.rsvp.data.SettingsStore
import com.oneword.rsvp.importer.DocumentImporter
import com.oneword.rsvp.monetization.AdsManager
import com.oneword.rsvp.monetization.BillingManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow

/** Dependências do app num lugar só (sem framework de injeção: o app é pequeno). */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val settings = SettingsStore(app)
    val library = LibraryRepository(OneWordDatabase.create(app))
    val importer = DocumentImporter(app)
    val ads = AdsManager(app)
    val billing = BillingManager(app, scope, settings)

    /** Link ou compartilhamento recebido que a tela principal ainda vai tratar. */
    val pendingIntake = MutableStateFlow<PendingIntake?>(null)

    /** Avisa a navegação para mostrar a Biblioteca quando chega algo de outro app. */
    val showLibrary = Channel<Unit>(Channel.CONFLATED)
}

/** Pedido vindo de fora: um link/texto, ou um arquivo compartilhado. */
sealed interface PendingIntake {
    data class Request(val request: IntakeRequest) : PendingIntake
    data class File(val uri: android.net.Uri, val mimeType: String?) : PendingIntake
}

class OneWordApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.billing.start()
    }
}
