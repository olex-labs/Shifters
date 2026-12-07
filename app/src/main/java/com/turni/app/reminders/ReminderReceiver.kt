package com.turni.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.turni.app.gcal.CalendarSync
import com.turni.app.widget.TurniWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Scatta all'ora del promemoria: mostra la notifica e prepara il prossimo. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(Reminders.EXTRA_TITLE)
        val text = intent.getStringExtra(Reminders.EXTRA_TEXT).orEmpty()
        if (title != null) Reminders.show(context, title, text)
        runAsync { Reminders.reschedule(context) }
    }

    private fun runAsync(block: suspend () -> Unit) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }
}

/** Dopo il riavvio del telefono, un aggiornamento dell'app o il cambio di ora, rimette il promemoria. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                Reminders.reschedule(context)
                runCatching { TurniWidget.refresh(context) }
                runCatching { CalendarSync.sync(context) }
            } finally {
                pending.finish()
            }
        }
    }
}
