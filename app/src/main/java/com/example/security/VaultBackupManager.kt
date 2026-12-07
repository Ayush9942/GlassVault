package com.example.security

import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

sealed interface BackupImportResult {
    data class Success(val entries: List<PasswordEntry>) : BackupImportResult
    data class NeedsPassphrase(val rawContent: String) : BackupImportResult
    data class Error(val message: String) : BackupImportResult
}

data class EncryptedBackupEnvelope(
    val saltBase64: String,
    val ivBase64: String,
    val payloadBase64: String
)

/**
 * Portable offline backup serializer supporting both one-click JSON restore
 * and passphrase-encrypted AES-256-GCM backups across devices and reinstalls.
 */
object VaultBackupManager {

    private const val FORMAT_APP = "GlassVault"
    private const val FORMAT_VERSION = 1
    private const val PBKDF2_ITERATIONS = 65_536
    private const val GCM_TAG_BITS = 128
    private val secureRandom = SecureRandom()

    fun encryptPayload(plaintext: String, passphrase: String): EncryptedBackupEnvelope {
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val encryptedBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedBackupEnvelope(
            saltBase64 = Base64Codec.encode(salt),
            ivBase64 = Base64Codec.encode(iv),
            payloadBase64 = Base64Codec.encode(encryptedBytes)
        )
    }

    fun decryptPayload(envelope: EncryptedBackupEnvelope, passphrase: String): String? {
        return try {
            val salt = Base64Codec.decode(envelope.saltBase64)
            val iv = Base64Codec.decode(envelope.ivBase64)
            val payload = Base64Codec.decode(envelope.payloadBase64)
            val key = deriveAesKey(passphrase, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(payload), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun createBackupJson(entries: List<PasswordEntry>, passphrase: String? = null): String {
        val entriesArray = JSONArray()
        entries.forEach { entry ->
            entriesArray.put(
                JSONObject().apply {
                    put("title", entry.title)
                    put("category", entry.category.name)
                    put("username", entry.username)
                    put("password", entry.password)
                    put("websiteOrContext", entry.websiteOrContext)
                    put("notes", entry.notes)
                    put("isFavorite", entry.isFavorite)
                    put("createdAt", entry.createdAt)
                    put("updatedAt", entry.updatedAt)
                }
            )
        }

        val root = JSONObject().apply {
            put("app", FORMAT_APP)
            put("version", FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())
        }

        val trimmedPassphrase = passphrase?.trim().orEmpty()
        if (trimmedPassphrase.isNotEmpty()) {
            val envelope = encryptPayload(entriesArray.toString(), trimmedPassphrase)
            root.put("encrypted", true)
            root.put("salt", envelope.saltBase64)
            root.put("iv", envelope.ivBase64)
            root.put("payload", envelope.payloadBase64)
        } else {
            root.put("encrypted", false)
            root.put("entries", entriesArray)
        }

        return root.toString(2)
    }

    fun parseBackupJson(rawContent: String, passphrase: String? = null): BackupImportResult {
        return try {
            val root = JSONObject(rawContent)
            if (root.optString("app") != FORMAT_APP) {
                return BackupImportResult.Error("This file is not a valid GlassVault backup")
            }

            val isEncrypted = root.optBoolean("encrypted", false)
            val entriesArray = if (isEncrypted) {
                val pass = passphrase?.trim().orEmpty()
                if (pass.isEmpty()) {
                    return BackupImportResult.NeedsPassphrase(rawContent)
                }
                val envelope = EncryptedBackupEnvelope(
                    saltBase64 = root.getString("salt"),
                    ivBase64 = root.getString("iv"),
                    payloadBase64 = root.getString("payload")
                )
                val decrypted = decryptPayload(envelope, pass)
                    ?: return BackupImportResult.Error("Incorrect backup passphrase")
                JSONArray(decrypted)
            } else {
                root.getJSONArray("entries")
            }

            val parsed = buildList {
                for (i in 0 until entriesArray.length()) {
                    val item = entriesArray.getJSONObject(i)
                    val title = item.optString("title").trim()
                    val password = item.optString("password")
                    if (title.isNotEmpty() && password.isNotEmpty()) {
                        add(
                            PasswordEntry(
                                id = 0L,
                                title = title,
                                category = PasswordCategory.fromName(item.optString("category")),
                                username = item.optString("username").trim(),
                                password = password,
                                websiteOrContext = item.optString("websiteOrContext").trim(),
                                notes = item.optString("notes").trim(),
                                isFavorite = item.optBoolean("isFavorite", false),
                                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = item.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
            BackupImportResult.Success(parsed)
        } catch (_: Exception) {
            BackupImportResult.Error("Could not read backup file. Please choose a valid GlassVault backup.")
        }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
