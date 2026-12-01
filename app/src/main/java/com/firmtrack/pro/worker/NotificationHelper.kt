package com.firmtrack.pro.worker

import android.Manifest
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
import com.firmtrack.pro.MainActivity
import com.firmtrack.pro.R
import com.firmtrack.pro.data.TrackedDevice
import com.firmtrack.pro.data.UpdateKind

object NotificationHelper {
    const val CHANNEL_OTA_ALERTS = "firmtrack_ota_alerts"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_OTA_ALERTS,
                "Instant Firmware Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Get notified the second a new Samsung OTA firmware build is detected."
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showOtaAlert(context: Context, device: TrackedDevice, newBuild: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("device_id", device.id)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            device.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (device.updateKind == UpdateKind.MAJOR_ONE_UI) {
            "Major One UI update available"
        } else {
            "New OTA update available"
        }

        val body = "A new firmware update is available for ${device.modelCode} (${device.csc}). " +
            "Version: $newBuild. Check your device for the update."

        val notification = NotificationCompat.Builder(context, CHANNEL_OTA_ALERTS)
            .setSmallIcon(R.drawable.ic_notification_radar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(device.id.hashCode(), notification)
    }
}
