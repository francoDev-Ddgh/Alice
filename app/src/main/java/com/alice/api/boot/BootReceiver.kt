package com.alice.api.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alice.api.MainActivity

/**
 * Se ejecuta cuando el sistema termina de arrancar (ACTION_BOOT_COMPLETED)
 * y abre la actividad principal.
 *
 * En Android 10+ el bloquea el inicio de actividades desde segundo plano,
 * así que para que funcione la app necesita además el permiso
 * "Mostrar sobre otras apps" (SYSTEM_ALERT_WINDOW) concedido por el usuario.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(launchIntent)
    }
}
