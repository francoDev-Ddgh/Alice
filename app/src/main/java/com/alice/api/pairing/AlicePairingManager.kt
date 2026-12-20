package com.alice.api.pairing

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Base64
import android.sun.security.x509.AlgorithmId
import android.sun.security.x509.CertificateAlgorithmId
import android.sun.security.x509.CertificateExtensions
import android.sun.security.x509.CertificateIssuerName
import android.sun.security.x509.CertificateSerialNumber
import android.sun.security.x509.CertificateSubjectName
import android.sun.security.x509.CertificateValidity
import android.sun.security.x509.CertificateVersion
import android.sun.security.x509.CertificateX509Key
import android.sun.security.x509.KeyIdentifier
import android.sun.security.x509.PrivateKeyUsageExtension
import android.sun.security.x509.SubjectKeyIdentifierExtension
import android.sun.security.x509.X500Name
import android.sun.security.x509.X509CertImpl
import android.sun.security.x509.X509CertInfo
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import java.io.File
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.Random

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
            kpg.initialize(2048, SecureRandom.getInstance("SHA1PRNG"))
            val pair = kpg.generateKeyPair()
            val publicKey: PublicKey = pair.public
            val privateKey: PrivateKey = pair.private

            val subject = "CN=Alice"
            val algorithmName = "SHA512withRSA"
            val notBefore = Date()
            val notAfter = Date(notBefore.time + 10L * 365 * 24 * 60 * 60 * 1000)

            val extensions = CertificateExtensions()
            extensions.set(
                "SubjectKeyIdentifier",
                SubjectKeyIdentifierExtension(KeyIdentifier(publicKey).identifier)
            )
            extensions.set("PrivateKeyUsage", PrivateKeyUsageExtension(notBefore, notAfter))

            val x500 = X500Name(subject)
            val info = X509CertInfo()
            info.set("version", CertificateVersion(2))
            info.set("serialNumber", CertificateSerialNumber(Random().nextInt() and Int.MAX_VALUE))
            info.set("algorithmID", CertificateAlgorithmId(AlgorithmId.get(algorithmName)))
            info.set("subject", CertificateSubjectName(x500))
            info.set("key", CertificateX509Key(publicKey))
            info.set("validity", CertificateValidity(notBefore, notAfter))
            info.set("issuer", CertificateIssuerName(x500))
            info.set("extensions", extensions)

            val x509 = X509CertImpl(info)
            x509.sign(privateKey, algorithmName)
            return Pair(privateKey, x509)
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
