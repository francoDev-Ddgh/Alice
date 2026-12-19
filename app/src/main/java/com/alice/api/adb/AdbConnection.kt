package com.alice.api.adb

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.math.BigInteger
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Estado de la conexión de la app con los puertos ADB. */
sealed interface AdbConnectionState {
    data object Disconnected : AdbConnectionState
    data object Scanning : AdbConnectionState
    data class Connected(val port: Int) : AdbConnectionState
    data object NotFound : AdbConnectionState
    data class Error(val message: String) : AdbConnectionState
}

/** Host local: la app se conecta al ADB del propio dispositivo. */
private const val ADB_HOST = "127.0.0.1"

/** Puerto ADB por defecto y puerto alternativo que se prueban al conectar. */
private val DEFAULT_PORTS = listOf(5555, 5554)

private const val CONNECT_TIMEOUT_MS = 500
private const val AUTH_READ_TIMEOUT_MS = 10_000
private const val AUTH_APPROVAL_TIMEOUT_MS = 120_000

private const val MAX_PAYLOAD = 256 * 1024

// Comandos y versiones del protocolo ADB.
private const val A_VERSION = 0x01000000
private const val A_CNXN = 0x4E584E43
private const val A_AUTH = 0x48545541
private const val AUTH_TOKEN = 1
private const val AUTH_SIGNATURE = 2
private const val AUTH_RSAPUBLICKEY = 3

/**
 * Administra la conexión de la app con adbd (no con el servidor adb).
 *
 * Hace el mismo handshake que una PC con ADB: envía CNXN, recibe el token de
 * AUTH, lo firma con la clave RSA de la app y, si la clave todavía no está
 * autorizada, envía la clave pública para que el usuario apruebe el diálogo
 * "¿Permitir depuración USB?" en el dispositivo.
 *
 * Por defecto prueba el puerto 5555 y, si no responde, el 5554.
 */
class AdbConnectionManager(context: Context) {

    private val keyStore = AdbKeyStore(context.applicationContext)
    private var socket: Socket? = null
    private var requestId = 0

    var state by mutableStateOf<AdbConnectionState>(AdbConnectionState.Disconnected)
        private set

    suspend fun connect(ports: List<Int> = DEFAULT_PORTS) {
        closeSocket()
        val id = ++requestId
        state = AdbConnectionState.Scanning

        val result = withContext(Dispatchers.IO) {
            openConnection(ports)
        }

        // Si se pidió desconectar mientras se autenticaba, se descarta el resultado.
        if (id != requestId) {
            (result as? ConnectResult.Success)?.socket?.let { runCatching { it.close() } }
            return
        }

        when (result) {
            is ConnectResult.Success -> {
                socket = result.socket
                state = AdbConnectionState.Connected(result.port)
            }
            is ConnectResult.Failure -> state = result.error
        }
    }

    fun disconnect() {
        requestId++
        closeSocket()
        state = AdbConnectionState.Disconnected
    }

    private fun closeSocket() {
        runCatching { socket?.close() }
        socket = null
    }

    private fun openConnection(ports: List<Int>): ConnectResult {
        var lastError: String? = null

        for (port in ports) {
            val candidate = Socket()
            try {
                candidate.connect(InetSocketAddress(ADB_HOST, port), CONNECT_TIMEOUT_MS)
                candidate.tcpNoDelay = true
                authenticate(candidate, keyStore.loadOrCreate())
                return ConnectResult.Success(candidate, port)
            } catch (e: ConnectException) {
                // No hay nadie escuchando en este puerto: se prueba el siguiente.
                runCatching { candidate.close() }
            } catch (e: SocketTimeoutException) {
                runCatching { candidate.close() }
                lastError = "Sin respuesta de ADB en el puerto $port"
            } catch (e: Exception) {
                runCatching { candidate.close() }
                lastError = e.message ?: e::class.java.simpleName
            }
        }

        return ConnectResult.Failure(
            if (lastError == null) AdbConnectionState.NotFound
            else AdbConnectionState.Error(lastError)
        )
    }
}

private sealed interface ConnectResult {
    data class Success(val socket: Socket, val port: Int) : ConnectResult
    data class Failure(val error: AdbConnectionState) : ConnectResult
}

/** Handshake ADB (CNXN + AUTH) hasta recibir el CNXN de confirmación. */
private fun authenticate(socket: Socket, keyPair: KeyPair) {
    socket.soTimeout = AUTH_READ_TIMEOUT_MS

    val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
    val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))

    output.writeAdbPacket(
        command = A_CNXN,
        arg0 = A_VERSION,
        arg1 = MAX_PAYLOAD,
        payload = "host::\u0000".toByteArray(Charsets.UTF_8)
    )

    var sentSignature = false
    var sentPublicKey = false

    while (true) {
        val packet = input.readAdbPacket()

        when (packet.command) {
            A_CNXN -> {
                // Autenticado: adbd aceptó la conexión.
                socket.soTimeout = 0
                return
            }

            A_AUTH -> {
                if (packet.arg0 != AUTH_TOKEN) continue

                when {
                    !sentSignature -> {
                        output.writeAdbPacket(
                            command = A_AUTH,
                            arg0 = AUTH_SIGNATURE,
                            arg1 = 0,
                            payload = signToken(keyPair, packet.payload)
                        )
                        sentSignature = true
                    }

                    !sentPublicKey -> {
                        val publicKey = (adbPublicKey(keyPair.public as RSAPublicKey) + "\u0000")
                            .toByteArray(Charsets.UTF_8)
                        output.writeAdbPacket(
                            command = A_AUTH,
                            arg0 = AUTH_RSAPUBLICKEY,
                            arg1 = 0,
                            payload = publicKey
                        )
                        sentPublicKey = true
                        // El usuario debe aprobar el diálogo en el dispositivo.
                        socket.soTimeout = AUTH_APPROVAL_TIMEOUT_MS
                    }

                    // Ya se enviaron firma y clave: solo queda esperar la aprobación.
                }
            }
        }
    }
}

private fun signToken(keyPair: KeyPair, token: ByteArray): ByteArray =
    Signature.getInstance("SHA1withRSA").run {
        initSign(keyPair.private)
        update(token)
        sign()
    }

private const val RSA_WORDS = 64 // 2048 bits / 32
private const val RSA_BYTES = RSA_WORDS * 4

/**
 * Codifica la clave pública en el formato propio de ADB: una estructura de
 * 524 bytes (len, n0inv, módulo LE, rr, exponente LE) en Base64.
 */
private fun adbPublicKey(publicKey: RSAPublicKey): String {
    val modulus = publicKey.modulus
    val exponent = publicKey.publicExponent

    val two32 = BigInteger.ONE.shiftLeft(32)
    val n0 = modulus.mod(two32)
    val n0inv = two32.subtract(n0.modInverse(two32)).mod(two32)

    val r = BigInteger.ONE.shiftLeft(RSA_BYTES * 8)
    val rr = r.multiply(r).mod(modulus)

    val buffer = ByteBuffer
        .allocate(4 + 4 + RSA_BYTES + RSA_BYTES + 4)
        .order(ByteOrder.LITTLE_ENDIAN)

    buffer.putInt(RSA_WORDS)
    buffer.putInt(n0inv.toInt())
    buffer.put(modulus.toFixedLittleEndian(RSA_BYTES))
    buffer.put(rr.toFixedLittleEndian(RSA_BYTES))
    buffer.putInt(exponent.toInt())

    return Base64.encodeToString(buffer.array(), Base64.NO_WRAP)
}

private fun BigInteger.toFixedLittleEndian(size: Int): ByteArray {
    val bytes = toByteArray()
    val start = if (bytes.size > 1 && bytes[0] == 0.toByte()) 1 else 0
    val length = bytes.size - start
    require(length <= size) { "El entero no cabe en $size bytes" }

    val out = ByteArray(size)
    for (i in 0 until length) {
        out[i] = bytes[bytes.size - 1 - i]
    }
    return out
}

/** Guarda la clave RSA de la app (en su directorio privado) para reutilizarla. */
private class AdbKeyStore(private val context: Context) {

    @Volatile
    private var cached: KeyPair? = null

    @Synchronized
    fun loadOrCreate(): KeyPair {
        cached?.let { return it }

        val keyFile = File(context.filesDir, "adbkey")
        val keyPair = runCatching { readKey(keyFile) }.getOrNull() ?: generateAndStore(keyFile)
        cached = keyPair
        return keyPair
    }

    private fun readKey(file: File): KeyPair {
        val encoded = Base64.decode(file.readText(), Base64.DEFAULT)
        val privateKey = KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(encoded))
        val crt = privateKey as RSAPrivateCrtKey
        val publicKey = KeyFactory.getInstance("RSA")
            .generatePublic(RSAPublicKeySpec(crt.modulus, crt.publicExponent))
        return KeyPair(publicKey, privateKey)
    }

    private fun generateAndStore(file: File): KeyPair {
        val generator = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val pair = generator.generateKeyPair()
        val encoded = requireNotNull(pair.private.encoded) { "Clave RSA sin codificar" }
        file.writeText(Base64.encodeToString(encoded, Base64.NO_WRAP))
        return pair
    }
}

private class AdbPacket(
    val command: Int,
    val arg0: Int,
    val payload: ByteArray
)

private fun DataInputStream.readAdbPacket(): AdbPacket {
    val command = readIntLe()
    val arg0 = readIntLe()
    readIntLe() // arg1
    val length = readIntLe()
    val expectedChecksum = readIntLe()
    val magic = readIntLe()

    if (magic != command.inv()) throw IOException("Paquete ADB inválido")
    if (length < 0 || length > MAX_PAYLOAD) throw IOException("Paquete ADB demasiado grande")

    val payload = ByteArray(length)
    readFully(payload)

    if (checksum(payload) != expectedChecksum) throw IOException("Checksum ADB inválido")

    return AdbPacket(command, arg0, payload)
}

private fun DataOutputStream.writeAdbPacket(
    command: Int,
    arg0: Int,
    arg1: Int,
    payload: ByteArray
) {
    writeIntLe(command)
    writeIntLe(arg0)
    writeIntLe(arg1)
    writeIntLe(payload.size)
    writeIntLe(checksum(payload))
    writeIntLe(command.inv())
    write(payload)
    flush()
}

private fun checksum(payload: ByteArray): Int {
    var sum = 0
    for (byte in payload) sum += byte.toInt() and 0xFF
    return sum
}

private fun DataInputStream.readIntLe(): Int {
    val b0 = readUnsignedByte()
    val b1 = readUnsignedByte()
    val b2 = readUnsignedByte()
    val b3 = readUnsignedByte()
    return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
}

private fun DataOutputStream.writeIntLe(value: Int) {
    writeByte(value and 0xFF)
    writeByte((value shr 8) and 0xFF)
    writeByte((value shr 16) and 0xFF)
    writeByte((value shr 24) and 0xFF)
}
