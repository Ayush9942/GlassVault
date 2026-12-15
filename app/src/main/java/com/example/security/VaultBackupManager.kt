package com.example.security

import com.example.data.BrandLogo
import com.example.data.GroupColorPalette
import com.example.data.GroupIconOption
import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import com.example.data.PasswordGroup
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class ImportedEntryRecord(
    val entry: PasswordEntry,
    val groupName: String? = null
)

data class BackupBundle(
    val groups: List<PasswordGroup> = emptyList(),
    val entries: List<ImportedEntryRecord> = emptyList()
)

sealed interface BackupImportResult {
    data class Success(val bundle: BackupBundle) : BackupImportResult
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
 * Backward-compatible with v1 backups (without custom groups or brandLogoId).
 */
object VaultBackupManager {

    private const val FORMAT_APP = "GlassVault"
    private const val FORMAT_VERSION = 2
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

    fun createBackupJson(
        entries: List<PasswordEntry>,
        groups: List<PasswordGroup> = emptyList(),
        passphrase: String? = null
    ): String {
        val groupNameById = groups.associate { it.id to it.name }

        val groupsArray = JSONArray()
        groups.forEach { group ->
            groupsArray.put(
                JSONObject().apply {
                    put("name", group.name)
                    put("iconKey", group.icon.key)
                    put("colorHex", group.colorHex)
                }
            )
        }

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
                    put("brandLogoId", entry.brandLogoId)
                    if (entry.packageName.isNotBlank()) {
                        put("packageName", entry.packageName)
                    }
                    val gName = entry.groupId?.let { groupNameById[it] }
                    if (!gName.isNullOrBlank()) {
                        put("groupName", gName)
                    }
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
            val innerPayload = JSONObject().apply {
                put("groups", groupsArray)
                put("entries", entriesArray)
            }
            val envelope = encryptPayload(innerPayload.toString(), trimmedPassphrase)
            root.put("encrypted", true)
            root.put("salt", envelope.saltBase64)
            root.put("iv", envelope.ivBase64)
            root.put("payload", envelope.payloadBase64)
        } else {
            root.put("encrypted", false)
            root.put("groups", groupsArray)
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
            val groupsArray: JSONArray
            val entriesArray: JSONArray

            if (isEncrypted) {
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
                val trimmedDecrypted = decrypted.trim()
                if (trimmedDecrypted.startsWith("[")) {
                    // Backward compatibility with v1 encrypted array payloads
                    groupsArray = JSONArray()
                    entriesArray = JSONArray(trimmedDecrypted)
                } else {
                    val obj = JSONObject(trimmedDecrypted)
                    groupsArray = obj.optJSONArray("groups") ?: JSONArray()
                    entriesArray = obj.optJSONArray("entries") ?: JSONArray()
                }
            } else {
                groupsArray = root.optJSONArray("groups") ?: JSONArray()
                entriesArray = root.optJSONArray("entries") ?: JSONArray()
            }

            val parsedGroups = buildList {
                for (i in 0 until groupsArray.length()) {
                    val g = groupsArray.getJSONObject(i)
                    val gName = g.optString("name").trim()
                    if (gName.isNotEmpty()) {
                        add(
                            PasswordGroup(
                                id = 0L,
                                name = gName,
                                icon = GroupIconOption.fromKey(g.optString("iconKey")),
                                colorHex = g.optLong("colorHex", GroupColorPalette.options.first())
                            )
                        )
                    }
                }
            }

            val parsedEntries = buildList {
                for (i in 0 until entriesArray.length()) {
                    val item = entriesArray.getJSONObject(i)
                    val title = item.optString("title").trim()
                    val password = item.optString("password")
                    if (title.isNotEmpty() && password.isNotEmpty()) {
                        val groupName = item.optString("groupName").trim().ifEmpty { null }
                        add(
                            ImportedEntryRecord(
                                entry = PasswordEntry(
                                    id = 0L,
                                    title = title,
                                    category = PasswordCategory.fromName(item.optString("category")),
                                    username = item.optString("username").trim(),
                                    password = password,
                                    websiteOrContext = item.optString("websiteOrContext").trim(),
                                    notes = item.optString("notes").trim(),
                                    isFavorite = item.optBoolean("isFavorite", false),
                                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                                    updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
                                    brandLogoId = item.optString("brandLogoId", BrandLogo.AUTO).ifBlank { BrandLogo.AUTO },
                                    packageName = item.optString("packageName").trim()
                                ),
                                groupName = groupName
                            )
                        )
                    }
                }
            }

            BackupImportResult.Success(BackupBundle(groups = parsedGroups, entries = parsedEntries))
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
