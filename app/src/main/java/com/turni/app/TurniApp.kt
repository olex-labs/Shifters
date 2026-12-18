package com.turni.app

import android.app.Application
import com.turni.app.data.AppDatabase
import com.turni.app.data.TurniRepository
import com.turni.app.gcal.CalendarSync
import com.turni.app.island.IslandSignals
import com.turni.app.reminders.Reminders
import com.turni.app.widget.TurniWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TurniApp : Application() {
    val settings: Settings by lazy { Settings(this) }

    /** Lavori in sottofondo dell'app (non legati a una schermata). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Richieste di aggiornare widget, promemoria e calendario: più richieste vicine diventano una sola. */
    private val refreshRequests = Channel<Unit>(Channel.CONFLATED)

    val repository: TurniRepository by lazy {
        // Dopo ogni modifica non si aspetta il lavoro pesante: lo si chiede e basta.
        TurniRepository(AppDatabase.create(this)) { requestRefresh() }
    }

    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
        appScope.launch {
            for (request in refreshRequests) {
                // Mentre si "dipingono" i giorni arrivano tanti tocchi: si aspetta un attimo
                // e si aggiorna tutto una volta sola.
                delay(REFRESH_DELAY_MS)
                refreshRequests.tryReceive()
                runCatching { TurniWidget.refresh(this@TurniApp) }
                runCatching { Reminders.reschedule(this@TurniApp) }
                runCatching { CalendarSync.sync(this@TurniApp) }
                IslandSignals.changed.tryEmit(Unit)
            }
        }
    }

    /** Aggiorna widget, promemoria e calendario in sottofondo, appena possibile. */
    fun requestRefresh() {
        refreshRequests.trySend(Unit)
    }

    private companion object {
        const val REFRESH_DELAY_MS = 800L
    }
}
