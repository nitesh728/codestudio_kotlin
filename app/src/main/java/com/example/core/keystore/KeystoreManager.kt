package com.example.core.keystore

import android.content.Context
import android.net.Uri
import com.example.data.KeystoreGenRequest
import com.example.data.KeystoreInfoResult
import com.example.data.KeystoreMetadataEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.asn1.x500.X500NameBuilder
import org.bouncycastle.asn1.x500.style.BCStyle
import org.bouncycastle.asn1.x509.BasicConstraints
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.asn1.x509.KeyUsage
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509ExtensionUtils
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Arrays
import java.util.Date
import java.util.Locale

/**
 * Independent local Android signing keystore generator & inspector.
 * Works completely offline without Android SDK, Flutter SDK, Gradle, or terminal.
 * NEVER persists or logs keystore/key passwords.
 */
class KeystoreManager(private val context: Context) {

    private val bcProvider = BouncyCastleProvider()

    val keystoresDir: File
        get() = File(context.filesDir, "keystores").apply { mkdirs() }

    suspend fun generateKeystore(request: KeystoreGenRequest): Result<Pair<KeystoreMetadataEntity, KeystoreInfoResult>> =
        withContext(Dispatchers.IO) {
            val storePwdChars = request.storePassword.toCharArray()
            val keyPwdChars = request.keyPassword.ifEmpty { request.storePassword }.toCharArray()
            try {
                runCatching {
                    validateRequest(request)
                    val format = request.format.uppercase(Locale.ROOT).let { if (it == "PKCS12") "PKCS12" else "JKS" }
                    val ext = if (format == "PKCS12") ".p12" else ".jks"
                    val baseName = request.fileName.trim()
                        .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                        .let { n ->
                            if (n.endsWith(".jks", true) || n.endsWith(".keystore", true) || n.endsWith(".p12", true)) n
                            else "$n$ext"
                        }
                    val targetFile = uniqueFile(keystoresDir, baseName)

                    val keyPairGen = KeyPairGenerator.getInstance("RSA")
                    keyPairGen.initialize(request.keySizeBits.coerceIn(2048, 4096), SecureRandom())
                    val keyPair = keyPairGen.generateKeyPair()

                    val x500 = X500NameBuilder(BCStyle.INSTANCE).apply {
                        addRDN(BCStyle.CN, request.commonName.trim())
                        if (request.organizationalUnit.isNotBlank()) addRDN(BCStyle.OU, request.organizationalUnit.trim())
                        if (request.organization.isNotBlank()) addRDN(BCStyle.O, request.organization.trim())
                        if (request.city.isNotBlank()) addRDN(BCStyle.L, request.city.trim())
                        if (request.state.isNotBlank()) addRDN(BCStyle.ST, request.state.trim())
                        if (request.country.isNotBlank()) addRDN(BCStyle.C, request.country.trim().uppercase(Locale.ROOT).take(2))
                    }.build()

                    val now = System.currentTimeMillis()
                    val notBefore = Date(now - 60_000L)
                    val validMillis = request.validityYears.coerceIn(1, 100).toLong() * 365L * 24L * 3600L * 1000L
                    val notAfter = Date(now + validMillis)
                    val serial = BigInteger(128, SecureRandom()).abs()

                    val builder = JcaX509v3CertificateBuilder(
                        x500,
                        serial,
                        notBefore,
                        notAfter,
                        x500,
                        keyPair.public,
                    )
                    val extUtils = JcaX509ExtensionUtils()
                    builder.addExtension(Extension.basicConstraints, false, BasicConstraints(false))
                    builder.addExtension(
                        Extension.keyUsage,
                        true,
                        KeyUsage(KeyUsage.digitalSignature or KeyUsage.keyEncipherment),
                    )
                    builder.addExtension(
                        Extension.subjectKeyIdentifier,
                        false,
                        extUtils.createSubjectKeyIdentifier(keyPair.public),
                    )

                    val signer = JcaContentSignerBuilder("SHA256withRSA")
                        .setProvider(bcProvider)
                        .build(keyPair.private)
                    val holder = builder.build(signer)
                    val cert: X509Certificate = JcaX509CertificateConverter()
                        .setProvider(bcProvider)
                        .getCertificate(holder)

                    val alias = request.alias.trim().lowercase(Locale.ROOT)
                    val bytes = if (format == "PKCS12") {
                        val ks = KeyStore.getInstance("PKCS12", bcProvider)
                        ks.load(null, storePwdChars)
                        ks.setKeyEntry(alias, keyPair.private, keyPwdChars, arrayOf(cert))
                        ByteArrayOutputStream().also { ks.store(it, storePwdChars) }.toByteArray()
                    } else {
                        JksKeystoreCodec.encode(
                            entries = listOf(
                                JksKeystoreCodec.JksEntry(
                                    alias = alias,
                                    timestampMs = now,
                                    privateKey = keyPair.private,
                                    certificateChain = listOf(cert),
                                )
                            ),
                            storePassword = storePwdChars,
                            keyPassword = keyPwdChars,
                        )
                    }

                    targetFile.writeBytes(bytes)

                    val sha1 = fingerprint(cert.encoded, "SHA-1")
                    val sha256 = fingerprint(cert.encoded, "SHA-256")
                    val metadata = KeystoreMetadataEntity(
                        fileName = targetFile.name,
                        filePath = targetFile.absolutePath,
                        format = format,
                        alias = alias,
                        subjectDn = cert.subjectX500Principal.name,
                        sha1 = sha1,
                        sha256 = sha256,
                        validFrom = cert.notBefore.time,
                        validUntil = cert.notAfter.time,
                    )
                    val info = KeystoreInfoResult(
                        filePath = targetFile.absolutePath,
                        fileName = targetFile.name,
                        format = format,
                        aliases = listOf(alias),
                        selectedAlias = alias,
                        subjectDn = cert.subjectX500Principal.name,
                        issuerDn = cert.issuerX500Principal.name,
                        serialHex = cert.serialNumber.toString(16).uppercase(Locale.ROOT).chunked(2).joinToString(":"),
                        signatureAlgorithm = cert.sigAlgName,
                        publicKeyAlgorithm = "${cert.publicKey.algorithm} (${request.keySizeBits} bit)",
                        validFrom = cert.notBefore.time,
                        validUntil = cert.notAfter.time,
                        sha1 = sha1,
                        sha256 = sha256,
                        verifiedKeyPassword = true,
                    )
                    metadata to info
                }
            } finally {
                Arrays.fill(storePwdChars, '\u0000')
                Arrays.fill(keyPwdChars, '\u0000')
            }
        }

    suspend fun inspectKeystore(
        file: File,
        storePassword: String,
        aliasToVerify: String? = null,
        keyPassword: String? = null,
    ): Result<KeystoreInfoResult> = withContext(Dispatchers.IO) {
        val storePwd = storePassword.toCharArray()
        val keyPwd = keyPassword?.toCharArray()
        try {
            runCatching {
                if (!file.exists()) error("Keystore file not found.")
                val bytes = file.readBytes()
                val isJks = isJksMagic(bytes)

                if (isJks) {
                    val entries = JksKeystoreCodec.decodeAndVerify(bytes, storePwd)
                    if (entries.isEmpty()) error("Keystore contains no entries.")
                    val aliases = entries.map { it.alias }
                    val target = if (!aliasToVerify.isNullOrBlank()) {
                        entries.find { it.alias.equals(aliasToVerify.trim(), ignoreCase = true) }
                            ?: error("Alias '$aliasToVerify' not found. Available: ${aliases.joinToString(", ")}")
                    } else {
                        entries.first()
                    }
                    val cert = target.certificateChain.firstOrNull()
                        ?: error("Entry '${target.alias}' has no X.509 certificate.")
                    val keyOk = if (keyPwd != null && target.encryptedKeyDer != null) {
                        JksKeystoreCodec.verifyKeyPassword(target.encryptedKeyDer, keyPwd)
                    } else null

                    KeystoreInfoResult(
                        filePath = file.absolutePath,
                        fileName = file.name,
                        format = "JKS",
                        aliases = aliases,
                        selectedAlias = target.alias,
                        subjectDn = cert.subjectX500Principal.name,
                        issuerDn = cert.issuerX500Principal.name,
                        serialHex = cert.serialNumber.toString(16).uppercase(Locale.ROOT).chunked(2).joinToString(":"),
                        signatureAlgorithm = cert.sigAlgName,
                        publicKeyAlgorithm = cert.publicKey.algorithm,
                        validFrom = cert.notBefore.time,
                        validUntil = cert.notAfter.time,
                        sha1 = fingerprint(cert.encoded, "SHA-1"),
                        sha256 = fingerprint(cert.encoded, "SHA-256"),
                        verifiedKeyPassword = keyOk,
                    )
                } else {
                    val ks = KeyStore.getInstance("PKCS12", bcProvider)
                    ks.load(ByteArrayInputStream(bytes), storePwd)
                    val aliases = ks.aliases().toList()
                    if (aliases.isEmpty()) error("PKCS12 keystore contains no entries.")
                    val chosen = if (!aliasToVerify.isNullOrBlank()) {
                        aliases.find { it.equals(aliasToVerify.trim(), ignoreCase = true) }
                            ?: error("Alias '$aliasToVerify' not found. Available: ${aliases.joinToString(", ")}")
                    } else aliases.first()
                    val cert = ks.getCertificate(chosen) as? X509Certificate
                        ?: error("No X.509 certificate for alias '$chosen'.")
                    val keyOk = if (keyPwd != null) {
                        runCatching { ks.getKey(chosen, keyPwd) != null }.getOrDefault(false)
                    } else null

                    KeystoreInfoResult(
                        filePath = file.absolutePath,
                        fileName = file.name,
                        format = "PKCS12",
                        aliases = aliases,
                        selectedAlias = chosen,
                        subjectDn = cert.subjectX500Principal.name,
                        issuerDn = cert.issuerX500Principal.name,
                        serialHex = cert.serialNumber.toString(16).uppercase(Locale.ROOT).chunked(2).joinToString(":"),
                        signatureAlgorithm = cert.sigAlgName,
                        publicKeyAlgorithm = cert.publicKey.algorithm,
                        validFrom = cert.notBefore.time,
                        validUntil = cert.notAfter.time,
                        sha1 = fingerprint(cert.encoded, "SHA-1"),
                        sha256 = fingerprint(cert.encoded, "SHA-256"),
                        verifiedKeyPassword = keyOk,
                    )
                }
            }
        } finally {
            Arrays.fill(storePwd, '\u0000')
            if (keyPwd != null) Arrays.fill(keyPwd, '\u0000')
        }
    }

    suspend fun importKeystore(uri: Uri, displayName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "imported.jks" }
            val dest = uniqueFile(keystoresDir, safeName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Could not read selected keystore file.")
            dest
        }
    }

    suspend fun exportKeystore(sourceFile: File, destUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!sourceFile.exists()) error("Keystore file missing on disk.")
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: error("Could not open export destination.")
            Unit
        }
    }

    private fun validateRequest(req: KeystoreGenRequest) {
        if (req.storePassword.length < 6) error("Keystore password must be at least 6 characters.")
        val effectiveKeyPwd = req.keyPassword.ifEmpty { req.storePassword }
        if (effectiveKeyPwd.length < 6) error("Key password must be at least 6 characters.")
        if (req.alias.trim().isEmpty()) error("Key alias is required.")
        if (req.commonName.trim().isEmpty()) error("Certificate owner name (CN) is required.")
        if (req.validityYears < 1 || req.validityYears > 100) error("Validity must be between 1 and 100 years.")
    }

    private fun isJksMagic(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        return (bytes[0].toInt() and 0xFF) == 0xFE &&
            (bytes[1].toInt() and 0xFF) == 0xED &&
            (bytes[2].toInt() and 0xFF) == 0xFE &&
            (bytes[3].toInt() and 0xFF) == 0xED
    }

    private fun fingerprint(certDer: ByteArray, algorithm: String): String {
        val md = MessageDigest.getInstance(algorithm)
        return md.digest(certDer).joinToString(":") { "%02X".format(it) }
    }

    private fun uniqueFile(parent: File, name: String): File {
        var f = File(parent, name)
        if (!f.exists()) return f
        val stem = name.substringBeforeLast('.')
        val ext = if (name.contains('.')) ".${name.substringAfterLast('.')}" else ""
        var i = 1
        while (f.exists()) {
            f = File(parent, "${stem}_$i$ext")
            i++
        }
        return f
    }
}
