package com.turni.app

import android.app.Application
import com.turni.app.data.AppDatabase
import com.turni.app.data.TurniRepository
import com.turni.app.gcal.CalendarSync
import com.turni.app.reminders.Reminders
import com.turni.app.widget.TurniWidget

class TurniApp : Application() {
    val settings: Settings by lazy { Settings(this) }

    val repository: TurniRepository by lazy {
        TurniRepository(AppDatabase.create(this)) {
            // Dopo ogni modifica: aggiorna widget e promemoria.
            runCatching { TurniWidget.refresh(this) }
            runCatching { Reminders.reschedule(this) }
            runCatching { CalendarSync.sync(this) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
    }
}
