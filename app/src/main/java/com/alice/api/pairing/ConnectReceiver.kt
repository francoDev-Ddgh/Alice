package com.alice.api.pairing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

const val ACTION_CONNECT = "com.alice.api.action.CONNECT"

/**
 * Permite arrancar la conexión ADB inalámbrica desde una PC:
 *   adb shell am broadcast -a com.alice.api.action.CONNECT
 * Requiere que el dispositivo ya esté emparejado con la clave de libadb.
 */
class ConnectReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CONNECT) return

        val pending = goAsync()
        Thread {
            try {
                val ok = AlicePairingManager.getInstance(context)
                    .connectTls(context, 15_000L)
                if (ok) {
                    postPairingStatus(context, "Alice conectada", "Depuración inalámbrica activa.")
                } else {
                    postPairingStatus(
                        context,
                        "No se pudo conectar",
                        "Revisa que la depuración inalámbrica esté encendida y emparejada."
                    )
                }
            } catch (e: Exception) {
                postPairingStatus(context, "Error al conectar", e.message ?: "Error desconocido")
            } finally {
                pending.finish()
            }
        }.start()
    }
}
