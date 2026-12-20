package com.alice.api.pairing

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Base64
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.bouncycastle.asn1.x500.X500Name
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date

/**
 * Gestor de emparejamiento inalámbrico (SPAKE2 + TLS) con libadb-android.
 * Usa su propia clave y certificado, guardados en filesDir.
 * Debe llamarse desde un hilo de fondo: la primera vez genera una clave RSA.
 */
class AlicePairingManager private constructor(context: Context) : AbsAdbConnectionManager() {

    private val key: PrivateKey
    private val cert: Certificate

    init {
        setApi(Build.VERSION.SDK_INT)
        val keyFile = File(context.filesDir, "pair_private.key")
        val certFile = File(context.filesDir, "pair_cert.pem")
        if (keyFile.exists() && certFile.exists()) {
            key = KeyFactory.getInstance("RSA")
                .generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
            cert = certFile.inputStream().use {
                CertificateFactory.getInstance("X.509").generateCertificate(it)
            }
        } else {
            val generated = generateKeyAndCert()
            key = generated.first
            cert = generated.second
            keyFile.writeBytes(key.encoded)
            certFile.writeText(toPem(cert))
        }
    }

    override fun getPrivateKey(): PrivateKey = key

    override fun getCertificate(): Certificate = cert

    override fun getDeviceName(): String = "Alice"

    companion object {
        @Volatile
        private var instance: AlicePairingManager? = null

        @Synchronized
        fun getInstance(context: Context): AlicePairingManager =
            instance ?: AlicePairingManager(context.applicationContext).also { instance = it }

        private fun generateKeyAndCert(): Pair<PrivateKey, Certificate> {
            val kpg = KeyPairGenerator.getInstance("RSA")
            kpg.initialize(2048, SecureRandom())
            val pair = kpg.generateKeyPair()

            val notBefore = Date()
            val notAfter = Date(notBefore.time + 10L * 365 * 24 * 60 * 60 * 1000)
            val subject = X500Name("CN=Alice")
            val serial = BigInteger.valueOf(SecureRandom().nextLong() and Long.MAX_VALUE)

            val builder = JcaX509v3CertificateBuilder(
                subject, serial, notBefore, notAfter, subject, pair.public
            )
            val signer = JcaContentSignerBuilder("SHA512withRSA").build(pair.private)
            val cert = JcaX509CertificateConverter().getCertificate(builder.build(signer))
            return Pair(pair.private, cert)
        }

        private fun toPem(certificate: Certificate): String =
            "-----BEGIN CERTIFICATE-----\n" +
                Base64.encodeToString(certificate.encoded, Base64.NO_WRAP) +
                "\n-----END CERTIFICATE-----\n"
    }
}

/**
 * Busca el servicio de emparejamiento que Android anuncia mientras la pantalla
 * "Emparejar dispositivo con código" está abierta. Devuelve host y puerto.
 */
object PairingDiscovery {

    private const val SERVICE_TYPE = "_adb-tls-pairing._tcp."
    private var listener: NsdManager.DiscoveryListener? = null

    fun start(context: Context, onFound: (host: String, port: Int) -> Unit) {
        val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
        stop(context)

        val discovery = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String?) {}
            override fun onDiscoveryStopped(serviceType: String?) {}
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                listener = null
            }
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {}
            override fun onServiceLost(serviceInfo: NsdServiceInfo?) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                if (serviceInfo == null || !serviceInfo.serviceType.contains("_adb-tls-pairing")) return
                @Suppress("DEPRECATION")
                nsd.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo?, errorCode: Int) {}

                    override fun onServiceResolved(resolved: NsdServiceInfo?) {
                        val host = resolved?.host?.hostAddress ?: return
                        onFound(host, resolved.port)
                        stop(context)
                    }
                })
            }
        }
        listener = discovery
        nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discovery)
    }

    fun stop(context: Context) {
        val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
        listener?.let { runCatching { nsd.stopServiceDiscovery(it) } }
        listener = null
    }
}
