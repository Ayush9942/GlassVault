package com.example

import android.text.InputType
import com.example.autofill.AutofillFieldClassifier
import com.example.autofill.AutofillFieldKind
import com.example.autofill.CredentialMatcher
import com.example.data.BrandLogo
import com.example.data.GroupIconOption
import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import com.example.data.ThemeMode
import com.example.data.VaultMigrations
import com.example.data.VaultViewMode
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
    fun `category, theme, group icon, and view mode parsers gracefully handle unknown future values`() {
        assertEquals(PasswordCategory.LOGIN, PasswordCategory.fromName("login"))
        assertEquals(PasswordCategory.OTHER, PasswordCategory.fromName("FUTURE_CATEGORY_V9"))

        assertEquals(ThemeMode.LIGHT, ThemeMode.fromName("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("UNKNOWN_FUTURE_THEME"))

        assertEquals(GroupIconOption.WORK, GroupIconOption.fromKey("work"))
        assertEquals(GroupIconOption.FOLDER, GroupIconOption.fromKey("UNKNOWN_ICON_V9"))

        assertEquals(VaultViewMode.GROUPED, VaultViewMode.fromName("GROUPED"))
        assertEquals(VaultViewMode.LIST, VaultViewMode.fromName("UNKNOWN_MODE_V9"))
    }

    @Test
    fun `brand logo detection matches Google, Gmail, and popular services and honors manual overrides`() {
        // Gmail takes priority over Google even when both words appear
        assertEquals(BrandLogo.GMAIL, BrandLogo.detectFromText("Personal Gmail", "mail.google.com"))
        assertEquals(BrandLogo.GOOGLE, BrandLogo.detectFromText("Google Account", "accounts.google.com"))
        assertEquals(BrandLogo.GITHUB, BrandLogo.detectFromText("My Code", "https://github.com/ayush9942"))
        assertEquals(BrandLogo.INSTAGRAM, BrandLogo.detectFromText("Instagram"))
        assertEquals(BrandLogo.TELEGRAM, BrandLogo.detectFromText("Telegram"))
        assertNull(BrandLogo.detectFromText("Apartment Gate Code", "Building B"))

        // Explicit manual override wins over title detection
        assertEquals(BrandLogo.NETFLIX, BrandLogo.resolve(BrandLogo.NETFLIX.id, "Family TV"))
        // NONE disables brand logo even for Google
        assertNull(BrandLogo.resolve(BrandLogo.NONE, "Google Account"))
        // AUTO falls back to title/website detection
        assertEquals(BrandLogo.GMAIL, BrandLogo.resolve(BrandLogo.AUTO, "Work Gmail"))
    }

    @Test
    fun `non-destructive room migrations cover schema upgrades from v1 to v3`() {
        assertTrue(
            VaultMigrations.ALL_MIGRATIONS.any { it.startVersion == 1 && it.endVersion == 2 }
        )
        assertTrue(
            VaultMigrations.ALL_MIGRATIONS.any { it.startVersion == 2 && it.endVersion == 3 }
        )
    }

    @Test
    fun `credential matcher normalizes domains and matches by package and URL safely`() {
        assertEquals("accounts.google.com", CredentialMatcher.extractHost("https://www.Accounts.Google.com:443/signin"))
        assertEquals("google.com", CredentialMatcher.extractRegistrableDomain("https://mail.google.com/mail"))
        assertEquals("mybank.co.uk", CredentialMatcher.extractRegistrableDomain("https://login.mybank.co.uk/auth"))
        assertNull(CredentialMatcher.extractHost("Home Wi-Fi Router"))

        val githubEntry = PasswordEntry(
            id = 1L,
            title = "GitHub",
            username = "ayush9942",
            password = "secret",
            websiteOrContext = "https://github.com/login",
            packageName = "com.github.android"
        )
        val instaEntry = PasswordEntry(
            id = 2L,
            title = "Instagram",
            username = "ayush",
            password = "secret",
            websiteOrContext = "instagram.com"
        )
        val bankEntry = PasswordEntry(
            id = 3L,
            title = "UK Bank",
            username = "user@bank.co.uk",
            password = "secret",
            websiteOrContext = "https://online.mybank.co.uk"
        )
        val entries = listOf(githubEntry, instaEntry, bankEntry)

        // Exact package match for native Android app
        val pkgMatches = CredentialMatcher.matchEntries(entries, "com.github.android", null)
        assertEquals(listOf(githubEntry), pkgMatches)

        // Chrome website match by registrable domain
        val webMatches = CredentialMatcher.matchEntries(entries, "com.android.chrome", "login.mybank.co.uk")
        assertEquals(listOf(bankEntry), webMatches)

        // Strict browser isolation: never return unrelated passwords when Chrome has no webDomain
        val emptyBrowserMatches = CredentialMatcher.matchEntries(entries, "com.android.chrome", null)
        assertTrue(emptyBrowserMatches.isEmpty())

        // Duplicate detection for save-vs-update prompt
        val dup = CredentialMatcher.findDuplicateForUpdate(entries, "ayush9942", "github.com", "com.android.chrome")
        assertEquals(githubEntry.id, dup?.id)
        assertEquals("GitHub", CredentialMatcher.suggestTitle("github.com", "com.android.chrome"))
    }

    @Test
    fun `autofill field classifier detects login and registration inputs while ignoring search and OTP`() {
        assertEquals(
            AutofillFieldKind.EMAIL,
            AutofillFieldClassifier.classify(
                autofillHints = arrayOf("emailAddress"),
                inputType = 0,
                htmlTag = null,
                htmlType = null,
                htmlAutocomplete = null,
                htmlName = null,
                idEntry = null,
                hint = null
            )
        )
        assertEquals(
            AutofillFieldKind.NEW_PASSWORD,
            AutofillFieldClassifier.classify(
                autofillHints = null,
                inputType = 0,
                htmlTag = "input",
                htmlType = "password",
                htmlAutocomplete = "new-password",
                htmlName = "pwd",
                idEntry = null,
                hint = null
            )
        )
        assertEquals(
            AutofillFieldKind.PASSWORD,
            AutofillFieldClassifier.classify(
                autofillHints = null,
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
                htmlTag = null,
                htmlType = null,
                htmlAutocomplete = null,
                htmlName = null,
                idEntry = "login_pass",
                hint = null
            )
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(
                autofillHints = null,
                inputType = InputType.TYPE_CLASS_TEXT,
                htmlTag = "input",
                htmlType = "search",
                htmlAutocomplete = null,
                htmlName = "search_query",
                idEntry = "search_box",
                hint = "Search"
            )
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(
                autofillHints = null,
                inputType = InputType.TYPE_CLASS_NUMBER,
                htmlTag = "input",
                htmlType = "text",
                htmlAutocomplete = "one-time-code",
                htmlName = "otp",
                idEntry = "otp_input",
                hint = "Enter 6-digit OTP"
            )
        )
    }
}

