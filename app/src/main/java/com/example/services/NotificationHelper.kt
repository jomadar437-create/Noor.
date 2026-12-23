package com.example.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    private const val CHANNEL_ALERTS = "noor_alerts_channel"
    private const val CHANNEL_PRAYER = "noor_prayer_channel"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS,
                context.getString(R.string.alerts_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PRAYER,
                context.getString(R.string.prayer_notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
    }

    fun showNotification(context: Context, id: Int, title: String, body: String, isPrayer: Boolean = false) {
        ensureChannels(context)
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(context, if (isPrayer) CHANNEL_PRAYER else CHANNEL_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            mgr.notify(id, notif)
        } catch (_: SecurityException) {
            // Permission not granted on Android 13+; handled gracefully in UI
        }
    }
}
