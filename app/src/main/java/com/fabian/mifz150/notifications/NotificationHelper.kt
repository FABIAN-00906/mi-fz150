package com.fabian.mifz150.notifications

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
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.fabian.mifz150.MainActivity
import com.fabian.mifz150.R

object NotificationHelper {
    const val CHANNEL_REMINDERS = "reminders"

    fun createChannels(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Avisos de la moto",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Mantenimientos, papeles por vencer y kilometraje" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Reemplaza un aviso por una confirmación corta (o lo quita si no hay permiso). */
    fun showConfirmation(context: Context, id: Int, text: String) {
        if (!canNotify(context)) return
        val built = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand_blue))
            .setContentTitle(text)
            .setTimeoutAfter(CONFIRMATION_TIMEOUT_MS)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, built)
        } catch (_: SecurityException) {
            // Sin permiso no hay nada que mostrar.
        }
    }

    private const val CONFIRMATION_TIMEOUT_MS = 4_000L

    fun canNotify(context: Context): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun show(context: Context, notification: PlannedNotification) {
        if (!canNotify(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            notification.id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand_blue))
            .setContentTitle(notification.title)
            .setContentText(notification.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.text))
            .setContentIntent(pending)
            .setAutoCancel(true)
        notification.doneType?.let { type ->
            val done = Intent(context, NotificationActionReceiver::class.java)
                .setAction(NotificationActionReceiver.ACTION_DONE)
                .putExtra(NotificationActionReceiver.EXTRA_TYPE, type.name)
            builder.addAction(
                R.drawable.ic_notification,
                "Ya lo hice",
                PendingIntent.getBroadcast(context, notification.id, done, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        }
        if (notification.asksOdometer) {
            val input = RemoteInput.Builder(NotificationActionReceiver.KEY_KM).setLabel("Kilometraje").build()
            val reply = Intent(context, NotificationActionReceiver::class.java).setAction(NotificationActionReceiver.ACTION_ODOMETER)
            val action = NotificationCompat.Action.Builder(
                R.drawable.ic_notification,
                "Escribir km",
                // RemoteInput necesita un PendingIntent mutable para recibir el texto.
                PendingIntent.getBroadcast(context, notification.id, reply, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            ).addRemoteInput(input).build()
            builder.addAction(action)
        }
        val built = builder.build()
        try {
            NotificationManagerCompat.from(context).notify(notification.id, built)
        } catch (_: SecurityException) {
            // El permiso se revocó entre la verificación y el aviso: no hay nada que hacer.
        }
    }
}
