package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore by preferencesDataStore(name = "glassvault_preferences")

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark Glass"),
    LIGHT("Light Glass");

    companion object {
        fun fromName(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: DARK
    }
}

enum class VaultViewMode(val label: String) {
    LIST("All"),
    GROUPED("Groups");

    companion object {
        fun fromName(value: String?): VaultViewMode =
            entries.firstOrNull { it.name == value } ?: LIST
    }
}

data class VaultSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val vaultViewMode: VaultViewMode = VaultViewMode.LIST,
    val pinHash: String? = null,
    val screenPrivacyEnabled: Boolean = false,
    val autoClearClipboard: Boolean = true,
    val autoLockOnBackground: Boolean = true,
    val autofillEnabled: Boolean = true,
    val autofillAutoSaveEnabled: Boolean = true,
    val autofillRequireBiometric: Boolean = false
) {
    val isPinEnabled: Boolean get() = !pinHash.isNullOrBlank()
}

class VaultPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VAULT_VIEW_MODE = stringPreferencesKey("vault_view_mode")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val SCREEN_PRIVACY = booleanPreferencesKey("screen_privacy")
        val AUTO_CLEAR_CLIPBOARD = booleanPreferencesKey("auto_clear_clipboard")
        val AUTO_LOCK_BACKGROUND = booleanPreferencesKey("auto_lock_background")
        val AUTOFILL_ENABLED = booleanPreferencesKey("autofill_enabled")
        val AUTOFILL_AUTO_SAVE = booleanPreferencesKey("autofill_auto_save")
        val AUTOFILL_REQUIRE_BIOMETRIC = booleanPreferencesKey("autofill_require_biometric")
    }

    val settingsFlow: Flow<VaultSettings> = context.vaultDataStore.data.map { prefs ->
        VaultSettings(
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            vaultViewMode = VaultViewMode.fromName(prefs[Keys.VAULT_VIEW_MODE]),
            pinHash = prefs[Keys.PIN_HASH],
            screenPrivacyEnabled = prefs[Keys.SCREEN_PRIVACY] ?: false,
            autoClearClipboard = prefs[Keys.AUTO_CLEAR_CLIPBOARD] ?: true,
            autoLockOnBackground = prefs[Keys.AUTO_LOCK_BACKGROUND] ?: true,
            autofillEnabled = prefs[Keys.AUTOFILL_ENABLED] ?: true,
            autofillAutoSaveEnabled = prefs[Keys.AUTOFILL_AUTO_SAVE] ?: true,
            autofillRequireBiometric = prefs[Keys.AUTOFILL_REQUIRE_BIOMETRIC] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaultDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setVaultViewMode(mode: VaultViewMode) {
        context.vaultDataStore.edit { it[Keys.VAULT_VIEW_MODE] = mode.name }
    }

    suspend fun setPinHash(hash: String?) {
        context.vaultDataStore.edit { prefs ->
            if (hash == null) prefs.remove(Keys.PIN_HASH) else prefs[Keys.PIN_HASH] = hash
        }
    }

    suspend fun setScreenPrivacy(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.SCREEN_PRIVACY] = enabled }
    }

    suspend fun setAutoClearClipboard(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTO_CLEAR_CLIPBOARD] = enabled }
    }

    suspend fun setAutoLockOnBackground(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTO_LOCK_BACKGROUND] = enabled }
    }

    suspend fun setAutofillEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTOFILL_ENABLED] = enabled }
    }

    suspend fun setAutofillAutoSaveEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTOFILL_AUTO_SAVE] = enabled }
    }

    suspend fun setAutofillRequireBiometric(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTOFILL_REQUIRE_BIOMETRIC] = enabled }
    }
}
