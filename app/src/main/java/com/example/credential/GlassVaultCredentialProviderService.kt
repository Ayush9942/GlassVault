package com.example.credential

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialUnsupportedException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.provider.AuthenticationAction
import androidx.credentials.provider.BeginCreateCredentialRequest
import androidx.credentials.provider.BeginCreateCredentialResponse
import androidx.credentials.provider.BeginCreatePasswordCredentialRequest
import androidx.credentials.provider.BeginCreatePublicKeyCredentialRequest
import androidx.credentials.provider.BeginGetCredentialRequest
import androidx.credentials.provider.BeginGetCredentialResponse
import androidx.credentials.provider.BeginGetPasswordOption
import androidx.credentials.provider.BeginGetPublicKeyCredentialOption
import androidx.credentials.provider.CreateEntry
import androidx.credentials.provider.CredentialEntry
import androidx.credentials.provider.CredentialProviderService
import androidx.credentials.provider.PasswordCredentialEntry
import androidx.credentials.provider.ProviderClearCredentialStateRequest
import com.example.autofill.CredentialMatcher
import com.example.data.PasswordEntry
import com.example.data.VaultDatabase
import com.example.data.VaultPreferences
import com.example.data.VaultRepository
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

/**
 * Official Android 14+ (API 34+) Jetpack CredentialProviderService for GlassVault.
 *
 * - Serves password credentials via [BeginGetPasswordOption] & [PasswordCredentialEntry].
 * - Supports user-confirmed saving via [BeginCreatePasswordCredentialRequest] & [CreateEntry].
 * - Prepares clean routing for future passkeys via [PasskeyProviderDelegate].
 * - Never includes plaintext passwords inside PendingIntents or Begin responses; secrets are
 *   decrypted only inside [CredentialProviderActivity] after user selection and authentication.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class GlassVaultCredentialProviderService : CredentialProviderService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requestCodeCounter = AtomicInteger(5000)
    private val passkeyDelegate: PasskeyProviderDelegate = PendingPasskeyProviderDelegate

    override fun onBeginGetCredentialRequest(
        request: BeginGetCredentialRequest,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<BeginGetCredentialResponse, GetCredentialException>
    ) {
        val job = serviceScope.launch {
            runCatching {
                val settings = VaultPreferences(applicationContext).settingsFlow.first()
                if (!settings.autofillEnabled) {
                    callback.onResult(BeginGetCredentialResponse())
                    return@launch
                }

                val callingAppInfo = request.callingAppInfo
                val callingPackage = callingAppInfo?.packageName.orEmpty()
                val appLabel = resolveAppLabel(callingPackage)

                val database = VaultDatabase.getInstance(applicationContext)
                val repository = VaultRepository(
                    dao = database.passwordDao(),
                    groupDao = database.passwordGroupDao(),
                    crypto = VaultCryptoManager()
                )
                // Query metadata only during the Begin phase (zero secret decryption)
                val allMetadata = repository.getAllMetadataOnce()

                val credentialEntries = mutableListOf<CredentialEntry>()
                var hasPasswordOption = false

                for (option in request.beginGetCredentialOptions) {
                    when (option) {
                        is BeginGetPasswordOption -> {
                            hasPasswordOption = true
                            val matched = CredentialMatcher.matchEntries(
                                entries = allMetadata,
                                packageName = callingPackage,
                                webDomain = null,
                                appLabel = appLabel
                            )
                            val allowedUserIds = option.allowedUserIds
                            val filtered = if (allowedUserIds.isNotEmpty()) {
                                matched.filter { it.username in allowedUserIds }
                            } else {
                                matched
                            }
                            filtered.take(MAX_CREDENTIAL_ENTRIES).forEach { entry ->
                                buildPasswordEntry(entry, option, callingPackage)?.let {
                                    credentialEntries.add(it)
                                }
                            }
                        }

                        is BeginGetPublicKeyCredentialOption -> {
                            credentialEntries.addAll(
                                passkeyDelegate.queryPasskeyEntries(option, callingAppInfo)
                            )
                        }
                    }
                }

                val authActions = mutableListOf<AuthenticationAction>()
                if (hasPasswordOption && credentialEntries.isEmpty() && allMetadata.isNotEmpty()) {
                    // Offer an explicit unlock/picker action if vault has saved passwords
                    val pickerPendingIntent = createMutableActivityPendingIntent(
                        CredentialProviderActivity.createUnlockPickerIntent(
                            context = applicationContext,
                            callingPackage = callingPackage
                        )
                    )
                    authActions.add(
                        AuthenticationAction(
                            title = "Choose from GlassVault",
                            pendingIntent = pickerPendingIntent
                        )
                    )
                }

                if (credentialEntries.isEmpty() && authActions.isEmpty()) {
                    callback.onError(NoCredentialException("No matching GlassVault credentials"))
                } else {
                    callback.onResult(
                        BeginGetCredentialResponse(
                            credentialEntries = credentialEntries,
                            authenticationActions = authActions
                        )
                    )
                }
            }.onFailure {
                callback.onError(NoCredentialException("Unable to query GlassVault credentials"))
            }
        }

        cancellationSignal.setOnCancelListener { job.cancel() }
    }

    override fun onBeginCreateCredentialRequest(
        request: BeginCreateCredentialRequest,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<BeginCreateCredentialResponse, CreateCredentialException>
    ) {
        val job = serviceScope.launch {
            runCatching {
                val settings = VaultPreferences(applicationContext).settingsFlow.first()
                if (!settings.autofillEnabled || !settings.autofillAutoSaveEnabled) {
                    callback.onError(CreateCredentialUnsupportedException("GlassVault saving is disabled"))
                    return@launch
                }

                when (request) {
                    is BeginCreatePasswordCredentialRequest -> {
                        val database = VaultDatabase.getInstance(applicationContext)
                        val repository = VaultRepository(
                            dao = database.passwordDao(),
                            groupDao = database.passwordGroupDao(),
                            crypto = VaultCryptoManager()
                        )
                        val count = repository.getAllMetadataOnce().size
                        val createIntent = CredentialProviderActivity.createSavePasswordIntent(
                            context = applicationContext,
                            callingPackage = request.callingAppInfo?.packageName.orEmpty()
                        )
                        val pendingIntent = createMutableActivityPendingIntent(createIntent)
                        val entry = CreateEntry.Builder(
                            accountName = "GlassVault Offline Vault",
                            pendingIntent = pendingIntent
                        )
                            .setDescription("Encrypted on this device")
                            .setPasswordCredentialCount(count)
                            .build()

                        callback.onResult(
                            BeginCreateCredentialResponse(createEntries = listOf(entry))
                        )
                    }

                    is BeginCreatePublicKeyCredentialRequest -> {
                        val passkeyEntries = passkeyDelegate.buildPasskeyCreateEntries(request)
                        if (passkeyEntries.isNotEmpty()) {
                            callback.onResult(BeginCreateCredentialResponse(createEntries = passkeyEntries))
                        } else {
                            callback.onError(
                                CreateCredentialUnsupportedException("Passkeys are not enabled yet in GlassVault")
                            )
                        }
                    }

                    else -> {
                        callback.onError(CreateCredentialUnsupportedException("Unsupported credential type"))
                    }
                }
            }.onFailure {
                callback.onError(CreateCredentialUnsupportedException("Could not prepare save entry"))
            }
        }

        cancellationSignal.setOnCancelListener { job.cancel() }
    }

    override fun onClearCredentialStateRequest(
        request: ProviderClearCredentialStateRequest,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<Void?, ClearCredentialException>
    ) {
        callback.onResult(null)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildPasswordEntry(
        entry: PasswordEntry,
        option: BeginGetPasswordOption,
        callingPackage: String
    ): PasswordCredentialEntry? {
        val username = entry.username.ifBlank { entry.title }
        if (username.isBlank()) return null

        val intent = CredentialProviderActivity.createGetPasswordIntent(
            context = applicationContext,
            entryId = entry.id,
            callingPackage = callingPackage
        )
        val pendingIntent = createMutableActivityPendingIntent(intent)

        return PasswordCredentialEntry.Builder(
            context = applicationContext,
            username = username,
            pendingIntent = pendingIntent,
            beginGetPasswordOption = option
        )
            .setDisplayName(entry.title)
            .setLastUsedTime(Instant.ofEpochMilli(entry.updatedAt))
            .build()
    }

    private fun createMutableActivityPendingIntent(intent: Intent): PendingIntent {
        // Android Credential Manager requires FLAG_MUTABLE so the system can append the final request
        return PendingIntent.getActivity(
            applicationContext,
            requestCodeCounter.incrementAndGet(),
            intent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun resolveAppLabel(packageName: String): String? {
        if (packageName.isBlank()) return null
        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info)?.toString()
        }.getOrNull()
    }

    companion object {
        private const val MAX_CREDENTIAL_ENTRIES = 6
    }
}
