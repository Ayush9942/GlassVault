package com.example.credential

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.credentials.provider.BeginCreatePublicKeyCredentialRequest
import androidx.credentials.provider.BeginGetPublicKeyCredentialOption
import androidx.credentials.provider.CallingAppInfo
import androidx.credentials.provider.CreateEntry
import androidx.credentials.provider.CredentialEntry

/**
 * Forward-compatible domain model & delegate boundary for future WebAuthn / FIDO2 passkeys.
 *
 * Separating passkey handling behind [PasskeyProviderDelegate] lets [GlassVaultCredentialProviderService]
 * cleanly route `BeginGetPublicKeyCredentialOption` and `BeginCreatePublicKeyCredentialRequest`
 * once encrypted EC private-key storage & attestation are added in a future release—without
 * refactoring the password credential provider pipeline.
 */
data class PasskeyCredentialMetadata(
    val credentialIdBase64: String,
    val rpId: String,
    val rpName: String,
    val username: String,
    val displayName: String,
    val createdAt: Long = System.currentTimeMillis()
)

interface PasskeyProviderDelegate {
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    suspend fun queryPasskeyEntries(
        option: BeginGetPublicKeyCredentialOption,
        callingAppInfo: CallingAppInfo?
    ): List<CredentialEntry>

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    suspend fun buildPasskeyCreateEntries(
        request: BeginCreatePublicKeyCredentialRequest
    ): List<CreateEntry>
}

/**
 * Default passkey delegate until FIDO2/WebAuthn passkey storage is enabled.
 * Returns empty results cleanly so Android Credential Manager delegates passkeys
 * to other installed providers while GlassVault serves password credentials.
 */
object PendingPasskeyProviderDelegate : PasskeyProviderDelegate {
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    override suspend fun queryPasskeyEntries(
        option: BeginGetPublicKeyCredentialOption,
        callingAppInfo: CallingAppInfo?
    ): List<CredentialEntry> = emptyList()

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    override suspend fun buildPasskeyCreateEntries(
        request: BeginCreatePublicKeyCredentialRequest
    ): List<CreateEntry> = emptyList()
}
