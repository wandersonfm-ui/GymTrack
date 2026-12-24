package br.com.tobem.app.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.tobem.app.MainActivity
import br.com.tobem.app.R

/** O nome "avisos" também é usado pelo servidor (functions/src/index.ts). */
const val CHANNEL_ALERTS = "avisos"
const val CHANNEL_REMINDERS = "lembretes"
const val REMINDER_ID = 1

fun createChannels(context: Context) = context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
    NotificationChannel(CHANNEL_ALERTS, "Avisos da família", NotificationManager.IMPORTANCE_HIGH),
    NotificationChannel(CHANNEL_REMINDERS, "Lembretes para tocar", NotificationManager.IMPORTANCE_HIGH),
))

fun canNotify(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

fun showNotification(context: Context, channel: String, id: Int, text: String) {
    if (!canNotify(context)) return
    val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    context.getSystemService(NotificationManager::class.java).notify(id,
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.verde))
            .setContentTitle("Tô bem")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build())
}
