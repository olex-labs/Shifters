package com.turni.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.turni.app.R
import com.turni.app.TurniApp
import com.turni.app.domain.ReminderMath
import com.turni.app.domain.ShiftMath
import com.turni.app.ui.MainActivity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Promemoria prima dell'inizio del turno: c'è sempre al massimo un allarme in attesa, il prossimo. */
object Reminders {
    const val CHANNEL_ID = "turni_promemoria"
    private const val REQUEST_ALARM = 1
    private const val NOTIFICATION_ID = 1
    private const val LOOKAHEAD_DAYS = 60L

    const val EXTRA_TITLE = "title"
    const val EXTRA_TEXT = "text"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Promemoria turni", NotificationManager.IMPORTANCE_HIGH)
        channel.description = "Avviso prima dell'inizio di ogni turno"
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Ricalcola il prossimo promemoria (o lo cancella se disattivati). */
    suspend fun reschedule(context: Context) {
        val app = context.applicationContext as TurniApp
        val alarms = context.getSystemService(AlarmManager::class.java)
        val settings = app.settings.reminders.value
        val intent = Intent(context, ReminderReceiver::class.java)

        if (!settings.enabled) {
            alarms.cancel(pendingIntent(context, intent))
            return
        }

        val today = LocalDate.now()
        val types = app.repository.allShiftTypes().associateBy { it.id }
        val shifts = app.repository.schedule(today, today.plusDays(LOOKAHEAD_DAYS))
            .mapNotNull { (date, entry) ->
                val type = entry?.shiftTypeId?.let { types[it] } ?: return@mapNotNull null
                if (type.isOff) null else Triple(date, type, entry.note)
            }
        val next = ReminderMath.next(shifts.map { it.first to it.second.startMinute }, settings.leadMinutes, LocalDateTime.now())
        if (next == null) {
            alarms.cancel(pendingIntent(context, intent))
            return
        }
        val (index, trigger) = next
        val (date, type, note) = shifts[index]
        val whenText = if (date == today) "oggi" else if (date == today.plusDays(1)) "domani" else "il ${date.dayOfMonth}/${date.monthValue}"
        intent.putExtra(EXTRA_TITLE, "${type.name} $whenText alle ${ShiftMath.formatTime(type.startMinute)}")
        intent.putExtra(
            EXTRA_TEXT,
            "${ShiftMath.formatTime(type.startMinute)} – ${ShiftMath.formatTime(type.endMinute)}" +
                if (note.isNotBlank()) " · $note" else "",
        )

        val millis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = pendingIntent(context, intent)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (exactAllowed) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    fun show(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun pendingIntent(context: Context, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQUEST_ALARM, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
