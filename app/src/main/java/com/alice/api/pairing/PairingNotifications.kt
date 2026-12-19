package com.alice.api.pairing

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.alice.api.MainActivity
import com.alice.api.R

const val ACTION_PAIRING_CODE = "com.alice.api.action.PAIRING_CODE"
const val EXTRA_PAIRING_CODE = "com.alice.api.extra.PAIRING_CODE"

private const val CHANNEL_ID = "pairing"
private const val NOTIFICATION_ID = 1001
private const val PREFS_NAME = "pairing"
private const val PREF_LAST_CODE = "last_code"

/** Comprueba si la app puede publicar notificaciones en esta versión de Android. */
fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

/**
 * Publica (o actualiza) la notificación que queda esperando el código de
 * emparejamiento. Al tocar la acción "Emparejar con código" el sistema
 * despliega el campo de texto asociado a [EXTRA_PAIRING_CODE].
 */
fun showPairingCodeNotification(context: Context, receivedCode: String? = null) {
    if (!hasNotificationPermission(context)) return

    val manager = context.getSystemService(NotificationManager::class.java) ?: return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Emparejamiento",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Código de emparejamiento de la depuración inalámbrica"
        }
        manager.createNotificationChannel(channel)
    }

    val remoteInput = RemoteInput.Builder(EXTRA_PAIRING_CODE)
        .setLabel("Código de emparejamiento")
        .build()

    val replyIntent = Intent(context, PairingCodeReceiver::class.java)
        .setAction(ACTION_PAIRING_CODE)
    val replyFlags = PendingIntent.FLAG_UPDATE_CURRENT or
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
    val replyPendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        replyIntent,
        replyFlags
    )

    val replyAction = NotificationCompat.Action.Builder(
        R.drawable.ic_settings,
        "Emparejar con código",
        replyPendingIntent
    )
        .addRemoteInput(remoteInput)
        .build()

    val openAppIntent = PendingIntent.getActivity(
        context,
        1,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_sun_glowing)
        .setContentTitle(
            if (receivedCode == null) "Alice esperando código"
            else "Código recibido: $receivedCode"
        )
        .setContentText(
            if (receivedCode == null) {
                "Depuración inalámbrica: ingresa el código de emparejamiento"
            } else {
                "Toca la acción para ingresar otro código"
            }
        )
        .setContentIntent(openAppIntent)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setAutoCancel(false)
        .addAction(replyAction)
        .build()

    manager.notify(NOTIFICATION_ID, notification)
}

/** Abre la depuración inalámbrica; si el fabricante no expone esa pantalla, abre las opciones de desarrollador. */
fun openWirelessDebuggingSettings(context: Context) {
    val direct = Intent().apply {
        setClassName(
            "com.android.settings",
            "com.android.settings.Settings\$WirelessDebuggingActivity"
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val fallback = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    runCatching { context.startActivity(direct) }
        .recoverCatching { context.startActivity(fallback) }
}

/** Recibe el código que el usuario escribe en la notificación. */
class PairingCodeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val code = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(EXTRA_PAIRING_CODE)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_LAST_CODE, code)
            .apply()

        // Refresca la notificación confirmando el código capturado.
        showPairingCodeNotification(context, receivedCode = code)
    }
}
