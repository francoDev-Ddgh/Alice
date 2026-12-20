package com.alice.api.shell

import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/** Cliente de alice_server. Solo sirve para saber si el servidor shell está activo. */
object AliceServerClient {

    private const val PORT = 47391
    private const val TIMEOUT_MS = 2000

    /** Devuelve la respuesta del servidor (por ejemplo "pong uid=2000") o null si no responde. */
    fun ping(): String? = try {
        Socket().use { socket ->
            socket.soTimeout = TIMEOUT_MS
            socket.connect(InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT), TIMEOUT_MS)
            val out = socket.getOutputStream().bufferedWriter()
            out.write("ping\n")
            out.flush()
            socket.getInputStream().bufferedReader().readLine()
        }
    } catch (e: IOException) {
        null
    }
}
