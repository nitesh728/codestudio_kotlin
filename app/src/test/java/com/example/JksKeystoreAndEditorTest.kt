package com.example

import com.example.core.editor.CodeUtilities
import com.example.core.keystore.JksKeystoreCodec
import com.example.data.ProblemSeverity
import com.example.data.SyntaxLanguage
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Date

class JksKeystoreAndEditorTest {

    @Test
    fun jksCodec_emitsValidOpenJdkJksFormat() {
        val bc = BouncyCastleProvider()
        val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048, SecureRandom()) }.generateKeyPair()
        val now = System.currentTimeMillis()
        val name = X500Name("CN=Test User,O=Code Studio,C=IN")
        val certBuilder = JcaX509v3CertificateBuilder(
            name,
            BigInteger(64, SecureRandom()).abs(),
            Date(now - 60_000),
            Date(now + 365L * 24 * 3600 * 1000),
            name,
            kp.public,
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA").setProvider(bc).build(kp.private)
        val cert = JcaX509CertificateConverter().setProvider(bc).getCertificate(certBuilder.build(signer))

        val storePwd = "storeSecret123".toCharArray()
        val keyPwd = "keySecret456".toCharArray()
        val jksBytes = JksKeystoreCodec.encode(
            entries = listOf(JksKeystoreCodec.JksEntry("upload", now, kp.private, listOf(cert))),
            storePassword = storePwd,
            keyPassword = keyPwd,
        )

        // Verify with real OpenJDK java.security.KeyStore("JKS")!
        val stdKs = KeyStore.getInstance("JKS")
        stdKs.load(ByteArrayInputStream(jksBytes), storePwd)
        assertTrue(stdKs.containsAlias("upload"))
        val recoveredKey = stdKs.getKey("upload", keyPwd)
        assertNotNull(recoveredKey)
        assertEquals("RSA", recoveredKey.algorithm)

        // Verify with our own Android-side decoder too!
        val decoded = JksKeystoreCodec.decodeAndVerify(jksBytes, storePwd)
        assertEquals(1, decoded.size)
        assertEquals("upload", decoded[0].alias)
        assertTrue(JksKeystoreCodec.verifyKeyPassword(decoded[0].encryptedKeyDer!!, keyPwd))
        assertFalse(JksKeystoreCodec.verifyKeyPassword(decoded[0].encryptedKeyDer!!, "wrongPassword".toCharArray()))
    }

    @Test
    fun codeUtilities_detectsBracketsFormattingAndConflicts() {
        val sample = "class App {\n  void run() {\n    print('hi');\n  }\n}"
        val match = CodeUtilities.findMatchingBracket(sample, 10)
        assertNotNull(match)
        assertEquals(sample.lastIndex, match!!.second)

        val folds = CodeUtilities.detectFoldRanges(sample)
        assertTrue(folds.containsKey(1))

        val formattedDart = CodeUtilities.formatCode("class A{\nvoid b(){\nprint(1);\n}\n}", SyntaxLanguage.DART, 2).getOrThrow()
        assertTrue(formattedDart.contains("  void b()"))

        val formattedXml = CodeUtilities.formatCode("<root>\n<item/>\n</root>", SyntaxLanguage.XML, 2).getOrThrow()
        assertTrue(formattedXml.contains("  <item/>"))

        val conflict = "<<<<<<< HEAD\nfoo\n=======\nbar\n>>>>>>> main"
        val problems = CodeUtilities.analyzeProblems("/p/a.dart", "a.dart", conflict, SyntaxLanguage.DART)
        assertTrue(problems.any { it.severity == ProblemSeverity.ERROR })
    }
}
