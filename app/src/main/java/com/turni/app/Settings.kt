package com.turni.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReminderSettings(val enabled: Boolean = false, val leadMinutes: Int = 60)

/** Preferenze semplici salvate sul telefono. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _reminders = MutableStateFlow(
        ReminderSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            leadMinutes = prefs.getInt(KEY_LEAD, 60),
        ),
    )
    val reminders: StateFlow<ReminderSettings> = _reminders.asStateFlow()

    fun setReminders(value: ReminderSettings) {
        prefs.edit().putBoolean(KEY_ENABLED, value.enabled).putInt(KEY_LEAD, value.leadMinutes).apply()
        _reminders.value = value
    }

    private companion object {
        const val KEY_ENABLED = "reminders_enabled"
        const val KEY_LEAD = "reminders_lead"
    }
}
