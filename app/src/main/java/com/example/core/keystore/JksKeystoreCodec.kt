package com.example.core.keystore

import org.bouncycastle.asn1.ASN1ObjectIdentifier
import org.bouncycastle.asn1.DERNull
import org.bouncycastle.asn1.DEROctetString
import org.bouncycastle.asn1.DERSequence
import org.bouncycastle.asn1.pkcs.EncryptedPrivateKeyInfo
import org.bouncycastle.asn1.x509.AlgorithmIdentifier
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Arrays
import java.util.Locale

/**
 * Pure-Kotlin implementation of the OpenJDK Java KeyStore (JKS) version 2 binary format
 * and Sun KeyProtector (OID 1.3.6.1.4.1.42.2.17.1.1).
 *
 * Necessary on Android because the platform security providers include PKCS12 and BKS,
 * but do not register a "JKS" KeyStore provider. Files emitted here are 100% compatible
 * with Java `keytool`, Android Studio, Gradle signingConfigs, and Google Play upload keys.
 */
object JksKeystoreCodec {

    private const val MAGIC = 0xFEEDFEED.toInt()
    private const val VERSION_2 = 2
    private const val TAG_PRIVATE_KEY = 1
    private const val TAG_TRUSTED_CERT = 2
    private const val KEY_PROTECTOR_OID = "1.3.6.1.4.1.42.2.17.1.1"
    private const val SALT_LEN = 20
    private const val DIGEST_LEN = 20
    private val WHITEN_MESSAGE = "Mighty Aphrodite".toByteArray(Charsets.UTF_8)

    data class JksEntry(
        val alias: String,
        val timestampMs: Long,
        val privateKey: PrivateKey?,
        val certificateChain: List<X509Certificate>,
    )

    data class ParsedJksEntry(
        val alias: String,
        val timestampMs: Long,
        val encryptedKeyDer: ByteArray?,
        val certificateChain: List<X509Certificate>,
    )

    fun encode(
        entries: List<JksEntry>,
        storePassword: CharArray,
        keyPassword: CharArray,
    ): ByteArray {
        val bodyOut = ByteArrayOutputStream()
        val dos = DataOutputStream(bodyOut)
        dos.writeInt(MAGIC)
        dos.writeInt(VERSION_2)
        dos.writeInt(entries.size)

        for (entry in entries) {
            if (entry.privateKey != null) {
                dos.writeInt(TAG_PRIVATE_KEY)
                dos.writeUTF(entry.alias.lowercase(Locale.ROOT))
                dos.writeLong(entry.timestampMs)

                val pkcs8 = entry.privateKey.encoded
                val protectedBytes = protectPrivateKey(pkcs8, keyPassword)
                Arrays.fill(pkcs8, 0.toByte())

                val algId = AlgorithmIdentifier(ASN1ObjectIdentifier(KEY_PROTECTOR_OID), DERNull.INSTANCE)
                val encInfo = EncryptedPrivateKeyInfo(algId, protectedBytes).encoded
                dos.writeInt(encInfo.size)
                dos.write(encInfo)

                dos.writeInt(entry.certificateChain.size)
                for (cert in entry.certificateChain) {
                    val certBytes = cert.encoded
                    dos.writeUTF("X.509")
                    dos.writeInt(certBytes.size)
                    dos.write(certBytes)
                }
            } else if (entry.certificateChain.isNotEmpty()) {
                val cert = entry.certificateChain.first()
                dos.writeInt(TAG_TRUSTED_CERT)
                dos.writeUTF(entry.alias.lowercase(Locale.ROOT))
                dos.writeLong(entry.timestampMs)
                val certBytes = cert.encoded
                dos.writeUTF("X.509")
                dos.writeInt(certBytes.size)
                dos.write(certBytes)
            }
        }
        dos.flush()

        val bodyBytes = bodyOut.toByteArray()
        val signature = computeStoreDigest(bodyBytes, storePassword)

        val finalOut = ByteArrayOutputStream(bodyBytes.size + signature.size)
        finalOut.write(bodyBytes)
        finalOut.write(signature)
        return finalOut.toByteArray()
    }

    fun decodeAndVerify(bytes: ByteArray, storePassword: CharArray): List<ParsedJksEntry> {
        require(bytes.size >= 12 + DIGEST_LEN) { "File is too small to be a valid JKS keystore." }
        val bodyLen = bytes.size - DIGEST_LEN
        val body = bytes.copyOfRange(0, bodyLen)
        val storedDigest = bytes.copyOfRange(bodyLen, bytes.size)
        val computedDigest = computeStoreDigest(body, storePassword)
        if (!MessageDigest.isEqual(storedDigest, computedDigest)) {
            throw SecurityException("Keystore was tampered with, or password was incorrect.")
        }

        val dis = DataInputStream(ByteArrayInputStream(body))
        val magic = dis.readInt()
        if (magic != MAGIC) error("Invalid JKS magic header.")
        val version = dis.readInt()
        if (version != 1 && version != VERSION_2) error("Unsupported JKS version: $version")

        val count = dis.readInt()
        val certFactory = CertificateFactory.getInstance("X.509")
        val parsed = mutableListOf<ParsedJksEntry>()

        repeat(count) {
            when (val tag = dis.readInt()) {
                TAG_PRIVATE_KEY -> {
                    val alias = dis.readUTF()
                    val timestamp = dis.readLong()
                    val keyLen = dis.readInt()
                    val encKey = ByteArray(keyLen).also { dis.readFully(it) }
                    val chainLen = dis.readInt()
                    val chain = ArrayList<X509Certificate>(chainLen)
                    repeat(chainLen) {
                        if (version == VERSION_2) dis.readUTF() // cert type
                        val certLen = dis.readInt()
                        val certBytes = ByteArray(certLen).also { dis.readFully(it) }
                        chain += certFactory.generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
                    }
                    parsed += ParsedJksEntry(alias, timestamp, encKey, chain)
                }
                TAG_TRUSTED_CERT -> {
                    val alias = dis.readUTF()
                    val timestamp = dis.readLong()
                    if (version == VERSION_2) dis.readUTF()
                    val certLen = dis.readInt()
                    val certBytes = ByteArray(certLen).also { dis.readFully(it) }
                    val cert = certFactory.generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
                    parsed += ParsedJksEntry(alias, timestamp, null, listOf(cert))
                }
                else -> error("Unrecognized JKS entry tag: $tag")
            }
        }
        return parsed
    }

    fun verifyKeyPassword(encryptedKeyDer: ByteArray, keyPassword: CharArray): Boolean {
        return runCatching {
            val plain = recoverPrivateKeyBytes(encryptedKeyDer, keyPassword)
            val keySpec = PKCS8EncodedKeySpec(plain)
            val key = KeyFactory.getInstance("RSA").generatePrivate(keySpec)
            Arrays.fill(plain, 0.toByte())
            key != null
        }.getOrDefault(false)
    }

    private fun protectPrivateKey(plainKey: ByteArray, password: CharArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-1")
        val passBytes = convertPasswordToBytes(password)
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        try {
            val numRounds = (plainKey.size + DIGEST_LEN - 1) / DIGEST_LEN
            var digest = salt
            val xorKey = ByteArray(plainKey.size)
            var xorOffset = 0
            for (i in 0 until numRounds) {
                md.reset()
                md.update(passBytes)
                md.update(digest)
                digest = md.digest()
                val copyLen = minOf(DIGEST_LEN, xorKey.size - xorOffset)
                System.arraycopy(digest, 0, xorKey, xorOffset, copyLen)
                xorOffset += copyLen
            }

            val encrKey = ByteArray(plainKey.size)
            for (i in plainKey.indices) {
                encrKey[i] = (plainKey[i].toInt() xor xorKey[i].toInt()).toByte()
            }

            md.reset()
            md.update(passBytes)
            md.update(plainKey)
            val integrity = md.digest()

            return ByteArray(SALT_LEN + encrKey.size + DIGEST_LEN).apply {
                System.arraycopy(salt, 0, this, 0, SALT_LEN)
                System.arraycopy(encrKey, 0, this, SALT_LEN, encrKey.size)
                System.arraycopy(integrity, 0, this, SALT_LEN + encrKey.size, DIGEST_LEN)
            }
        } finally {
            Arrays.fill(passBytes, 0.toByte())
        }
    }

    private fun recoverPrivateKeyBytes(encryptedKeyDer: ByteArray, password: CharArray): ByteArray {
        val encInfo = EncryptedPrivateKeyInfo.getInstance(encryptedKeyDer)
        if (encInfo.encryptionAlgorithm.algorithm.id != KEY_PROTECTOR_OID) {
            error("Unsupported JKS key protection OID: ${encInfo.encryptionAlgorithm.algorithm.id}")
        }
        val protectedKey = encInfo.encryptedData
        require(protectedKey.size > SALT_LEN + DIGEST_LEN) { "Corrupt protected key payload." }

        val md = MessageDigest.getInstance("SHA-1")
        val passBytes = convertPasswordToBytes(password)
        val salt = protectedKey.copyOfRange(0, SALT_LEN)
        val encrLen = protectedKey.size - SALT_LEN - DIGEST_LEN
        val encrKey = protectedKey.copyOfRange(SALT_LEN, SALT_LEN + encrLen)
        val storedDigest = protectedKey.copyOfRange(SALT_LEN + encrLen, protectedKey.size)

        try {
            val numRounds = (encrLen + DIGEST_LEN - 1) / DIGEST_LEN
            var digest = salt
            val xorKey = ByteArray(encrLen)
            var xorOffset = 0
            for (i in 0 until numRounds) {
                md.reset()
                md.update(passBytes)
                md.update(digest)
                digest = md.digest()
                val copyLen = minOf(DIGEST_LEN, xorKey.size - xorOffset)
                System.arraycopy(digest, 0, xorKey, xorOffset, copyLen)
                xorOffset += copyLen
            }

            val plainKey = ByteArray(encrLen)
            for (i in 0 until encrLen) {
                plainKey[i] = (encrKey[i].toInt() xor xorKey[i].toInt()).toByte()
            }

            md.reset()
            md.update(passBytes)
            md.update(plainKey)
            val check = md.digest()
            if (!MessageDigest.isEqual(storedDigest, check)) {
                throw SecurityException("Cannot recover key: incorrect key password.")
            }
            return plainKey
        } finally {
            Arrays.fill(passBytes, 0.toByte())
        }
    }

    private fun computeStoreDigest(body: ByteArray, password: CharArray): ByteArray {
        val passBytes = convertPasswordToBytes(password)
        return try {
            val md = MessageDigest.getInstance("SHA-1")
            md.update(passBytes)
            md.update(WHITEN_MESSAGE)
            md.update(body)
            md.digest()
        } finally {
            Arrays.fill(passBytes, 0.toByte())
        }
    }

    private fun convertPasswordToBytes(password: CharArray): ByteArray {
        val out = ByteArray(password.size * 2)
        for (i in password.indices) {
            out[i * 2] = (password[i].code ushr 8).toByte()
            out[i * 2 + 1] = password[i].code.toByte()
        }
        return out
    }

    @Suppress("unused")
    private val _asn1Keep = Pair(DERSequence::class.java, DEROctetString::class.java)
}
