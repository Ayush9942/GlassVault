package com.example

import com.example.data.PasswordCategory
import com.example.data.ThemeMode
import com.example.security.Base64Codec
import com.example.security.GeneratorConfig
import com.example.security.GeneratorMode
import com.example.security.PasswordGenerator
import com.example.security.PasswordStrengthAnalyzer
import com.example.security.StrengthLevel
import com.example.security.VaultBackupManager
import com.example.security.VaultCryptoManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM regression test suite protecting all core GlassVault features
 * whenever new features are added. Runs fast locally and in GitHub Actions CI.
 */
class VaultRegressionTest {

    @Test
    fun `base64 codec round-trips empty, binary, and utf8 payloads`() {
        val samples = listOf(
            ByteArray(0),
            byteArrayOf(0),
            byteArrayOf(0, 1, 2, 127, -128, -1),
            "GlassVault-AES256-Key!".toByteArray(Charsets.UTF_8)
        )
        samples.forEach { raw ->
            val encoded = Base64Codec.encode(raw)
            val decoded = Base64Codec.decode(encoded)
            assertArrayEquals(raw, decoded)
        }
    }

    @Test
    fun `master PIN hashing verifies valid PIN and rejects wrong or tampered values`() {
        val crypto = VaultCryptoManager()
        val hash1 = crypto.hashPin("4829")
        val hash2 = crypto.hashPin("4829")

        // Each PIN hash must use a unique random salt
        assertNotEquals(hash1, hash2)
        assertTrue(crypto.verifyPin("4829", hash1))
        assertTrue(crypto.verifyPin("4829", hash2))
        assertFalse(crypto.verifyPin("0000", hash1))
        assertFalse(crypto.verifyPin("48291", hash1))
        assertFalse(crypto.verifyPin("4829", "malformed-hash"))
    }

    @Test
    fun `backup AES-256-GCM encryption round-trips and rejects wrong passphrase or tampering`() {
        val samplePayload = """[{"title":"Home Wi-Fi","password":"S3cur3#Pass!€"}]"""
        val envelope1 = VaultBackupManager.encryptPayload(samplePayload, "my-secret-pass")
        val envelope2 = VaultBackupManager.encryptPayload(samplePayload, "my-secret-pass")

        // Unique salt and IV per export
        assertNotEquals(envelope1.saltBase64, envelope2.saltBase64)
        assertNotEquals(envelope1.ivBase64, envelope2.ivBase64)
        assertNotEquals(envelope1.payloadBase64, envelope2.payloadBase64)

        // Valid passphrase restores exact UTF-8 payload
        assertEquals(samplePayload, VaultBackupManager.decryptPayload(envelope1, "my-secret-pass"))

        // Wrong passphrase fails authentication cleanly
        assertNull(VaultBackupManager.decryptPayload(envelope1, "wrong-pass"))

        // Tampered ciphertext fails GCM integrity tag
        val tampered = envelope1.copy(payloadBase64 = envelope1.payloadBase64.reversed())
        assertNull(VaultBackupManager.decryptPayload(tampered, "my-secret-pass"))
    }

    @Test
    fun `password generator honors password, passphrase, and PIN modes`() {
        val strongPassword = PasswordGenerator.generate(
            GeneratorConfig(
                mode = GeneratorMode.PASSWORD,
                length = 24,
                includeUppercase = true,
                includeLowercase = true,
                includeDigits = true,
                includeSymbols = true,
                excludeAmbiguous = true
            )
        )
        assertEquals(24, strongPassword.length)
        assertFalse(strongPassword.any { it in "0O1lI" })
        assertTrue(PasswordStrengthAnalyzer.analyze(strongPassword).level.score >= StrengthLevel.STRONG.score)

        val passphrase = PasswordGenerator.generate(
            GeneratorConfig(
                mode = GeneratorMode.PASSPHRASE,
                wordCount = 5,
                passphraseSeparator = "-",
                capitalizeWords = true,
                appendNumberToPassphrase = true
            )
        )
        assertEquals(5, passphrase.split("-").size)
        assertTrue(passphrase.any { it.isDigit() })

        val pin = PasswordGenerator.generate(GeneratorConfig(mode = GeneratorMode.PIN, pinLength = 6))
        assertEquals(6, pin.length)
        assertTrue(pin.all { it.isDigit() })
    }

    @Test
    fun `strength analyzer flags common weak passwords and rewards strong entropy`() {
        val weak = PasswordStrengthAnalyzer.analyze("password123")
        val strong = PasswordStrengthAnalyzer.analyze("K9#mP2!vX7@qR4\$nL8")

        assertTrue(weak.level.score <= StrengthLevel.WEAK.score)
        assertTrue(strong.level.score >= StrengthLevel.STRONG.score)
        assertTrue(strong.entropyBits > weak.entropyBits)
    }

    @Test
    fun `category and theme parsers gracefully handle unknown future values`() {
        assertEquals(PasswordCategory.LOGIN, PasswordCategory.fromName("login"))
        assertEquals(PasswordCategory.OTHER, PasswordCategory.fromName("FUTURE_CATEGORY_V9"))

        assertEquals(ThemeMode.LIGHT, ThemeMode.fromName("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("UNKNOWN_FUTURE_THEME"))
    }
}
