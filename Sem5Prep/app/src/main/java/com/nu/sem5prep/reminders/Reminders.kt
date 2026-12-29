package com.nu.sem5prep.reminders

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nu.sem5prep.MainActivity
import com.nu.sem5prep.data.Datesheet
import java.time.ZoneId

object Reminders {
    // 7 pm the evening before every paper
    fun schedule(c: Context) {
        val alarms = c.getSystemService(AlarmManager::class.java)
        Datesheet.all.forEachIndexed { i, e ->
            val at = e.date.minusDays(1).atTime(19, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (at > System.currentTimeMillis()) {
                val intent = Intent(c, ReminderReceiver::class.java)
                    .putExtra("title", "Tomorrow: ${e.code}${if (e.lab) " lab" else ""}")
                    .putExtra("text", e.whenText())
                val pending = PendingIntent.getBroadcast(c, i, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Reminders.schedule(c)
            return
        }
        val title = intent.getStringExtra("title") ?: return
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("exams", "Exam reminders", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(title.hashCode(), Notification.Builder(c, "exams")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(intent.getStringExtra("text"))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build())
    }
}
