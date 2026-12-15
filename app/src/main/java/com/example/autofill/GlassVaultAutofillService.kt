package com.example.autofill

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.SaveRequest
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.example.R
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
import java.util.concurrent.atomic.AtomicInteger

/**
 * Official Android AutofillService implementation for GlassVault.
 *
 * - Reuses the existing Room + Android Keystore AES-256-GCM vault.
 * - Matches credentials by website URL/domain (Chrome & compatible browsers) and app package name.
 * - Never exposes plaintext passwords in FillResponse when biometric or Master PIN lock is active.
 * - Always routes save requests through an explicit user-confirmed native-style Save/Update prompt.
 */
@RequiresApi(Build.VERSION_CODES.O)
class GlassVaultAutofillService : AutofillService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requestCodeCounter = AtomicInteger(1000)

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val job = serviceScope.launch {
            runCatching {
                val preferences = VaultPreferences(applicationContext)
                val settings = preferences.settingsFlow.first()
                if (!settings.autofillEnabled) {
                    callback.onSuccess(null)
                    return@launch
                }

                val structure = request.fillContexts.lastOrNull()?.structure
                if (structure == null) {
                    callback.onSuccess(null)
                    return@launch
                }

                val parsed = AutofillStructureParser.parse(structure)
                // Ignore our own app and screens without fillable login/password fields
                if (parsed.packageName == applicationContext.packageName || !parsed.hasFillableFields) {
                    callback.onSuccess(null)
                    return@launch
                }

                val database = VaultDatabase.getInstance(applicationContext)
                val repository = VaultRepository(
                    dao = database.passwordDao(),
                    groupDao = database.passwordGroupDao(),
                    crypto = VaultCryptoManager()
                )

                val requireAuth = settings.autofillRequireBiometric || settings.isPinEnabled
                // Never decrypt secrets in memory during FillResponse when authentication is required
                val entries = if (requireAuth) {
                    repository.getAllMetadataOnce()
                } else {
                    repository.getAllEntriesOnce()
                }

                val appLabel = resolveAppLabel(parsed.packageName)
                val matched = CredentialMatcher.matchEntries(
                    entries = entries,
                    packageName = parsed.packageName,
                    webDomain = parsed.webDomain,
                    appLabel = appLabel
                ).take(MAX_SUGGESTIONS)

                val responseBuilder = FillResponse.Builder()
                var datasetCount = 0

                for (entry in matched) {
                    val dataset = if (requireAuth) {
                        buildAuthenticatedDataset(
                            entry = entry,
                            parsed = parsed,
                            requestCode = requestCodeCounter.incrementAndGet()
                        )
                    } else {
                        buildDirectDataset(entry = entry, parsed = parsed)
                    }
                    if (dataset != null) {
                        responseBuilder.addDataset(dataset)
                        datasetCount++
                    }
                }

                // Always provide a "Choose from GlassVault…" option when vault is non-empty
                if (entries.isNotEmpty()) {
                    buildVaultPickerDataset(
                        parsed = parsed,
                        requestCode = requestCodeCounter.incrementAndGet()
                    )?.let {
                        responseBuilder.addDataset(it)
                        datasetCount++
                    }
                }

                var hasSaveInfo = false
                if (settings.autofillAutoSaveEnabled && parsed.passwordIds.isNotEmpty()) {
                    val saveInfo = buildSaveInfo(parsed)
                    if (saveInfo != null) {
                        responseBuilder.setSaveInfo(saveInfo)
                        hasSaveInfo = true
                    }
                }

                if (datasetCount == 0 && !hasSaveInfo) {
                    callback.onSuccess(null)
                } else {
                    callback.onSuccess(responseBuilder.build())
                }
            }.onFailure {
                callback.onSuccess(null)
            }
        }

        cancellationSignal.setOnCancelListener { job.cancel() }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        serviceScope.launch {
            runCatching {
                val preferences = VaultPreferences(applicationContext)
                val settings = preferences.settingsFlow.first()
                if (!settings.autofillEnabled || !settings.autofillAutoSaveEnabled) {
                    callback.onSuccess()
                    return@launch
                }

                val structure = request.fillContexts.lastOrNull()?.structure
                if (structure == null) {
                    callback.onSuccess()
                    return@launch
                }

                val parsed = AutofillStructureParser.parse(structure)
                if (parsed.packageName == applicationContext.packageName ||
                    parsed.extractedPassword.isBlank()
                ) {
                    callback.onSuccess()
                    return@launch
                }

                val appLabel = resolveAppLabel(parsed.packageName)
                val saveIntent = AutofillSaveActivity.createIntent(
                    context = applicationContext,
                    username = parsed.extractedUsername,
                    password = parsed.extractedPassword,
                    webDomain = parsed.webDomain,
                    targetPackage = parsed.packageName,
                    appLabel = appLabel,
                    isRegistration = parsed.isRegistrationForm
                )

                // Never save silently; launch the editable confirmation dialog for explicit user consent
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val pendingIntent = PendingIntent.getActivity(
                        applicationContext,
                        requestCodeCounter.incrementAndGet(),
                        saveIntent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    callback.onSuccess(pendingIntent.intentSender)
                } else {
                    saveIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(saveIntent)
                    callback.onSuccess()
                }
            }.onFailure {
                callback.onFailure("Could not prepare GlassVault save prompt")
            }
        }
    }

    override fun onDisconnected() {
        super.onDisconnected()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildDirectDataset(
        entry: PasswordEntry,
        parsed: ParsedAutofillStructure
    ): Dataset? {
        val presentation = createSuggestionRemoteViews(
            context = applicationContext,
            title = entry.title,
            subtitle = entry.username.ifBlank { "Tap to autofill password" }
        )
        return buildFilledDataset(
            username = entry.username,
            password = entry.password,
            usernameIds = parsed.allUsernameLikeIds,
            passwordIds = parsed.passwordIds,
            presentation = presentation
        )
    }

    private fun buildAuthenticatedDataset(
        entry: PasswordEntry,
        parsed: ParsedAutofillStructure,
        requestCode: Int
    ): Dataset? {
        val presentation = createSuggestionRemoteViews(
            context = applicationContext,
            title = entry.title,
            subtitle = if (entry.username.isNotBlank()) {
                "${entry.username} • Unlock"
            } else {
                "Unlock to autofill"
            }
        )
        val authIntent = AutofillAuthActivity.createSingleEntryIntent(
            context = applicationContext,
            entryId = entry.id,
            usernameIds = parsed.allUsernameLikeIds,
            passwordIds = parsed.passwordIds,
            webDomain = parsed.webDomain,
            targetPackage = parsed.packageName
        )
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            requestCode,
            authIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = Dataset.Builder(presentation)
        var added = false
        parsed.allUsernameLikeIds.forEach { id ->
            builder.setValue(id, AutofillValue.forText(""))
            added = true
        }
        parsed.passwordIds.forEach { id ->
            builder.setValue(id, AutofillValue.forText(""))
            added = true
        }
        if (!added) return null
        builder.setAuthentication(pendingIntent.intentSender)
        return builder.build()
    }

    private fun buildVaultPickerDataset(
        parsed: ParsedAutofillStructure,
        requestCode: Int
    ): Dataset? {
        val presentation = createSuggestionRemoteViews(
            context = applicationContext,
            title = "GlassVault",
            subtitle = "Choose a saved password…"
        )
        val pickerIntent = AutofillAuthActivity.createPickerIntent(
            context = applicationContext,
            usernameIds = parsed.allUsernameLikeIds,
            passwordIds = parsed.passwordIds,
            webDomain = parsed.webDomain,
            targetPackage = parsed.packageName
        )
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            requestCode,
            pickerIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = Dataset.Builder(presentation)
        var added = false
        parsed.allUsernameLikeIds.forEach { id ->
            builder.setValue(id, AutofillValue.forText(""))
            added = true
        }
        parsed.passwordIds.forEach { id ->
            builder.setValue(id, AutofillValue.forText(""))
            added = true
        }
        if (!added) return null
        builder.setAuthentication(pendingIntent.intentSender)
        return builder.build()
    }

    private fun buildSaveInfo(parsed: ParsedAutofillStructure): SaveInfo? {
        val requiredPasswordIds = parsed.passwordIds.toTypedArray()
        if (requiredPasswordIds.isEmpty()) return null

        var saveTypes = SaveInfo.SAVE_DATA_TYPE_PASSWORD
        if (parsed.usernameIds.isNotEmpty()) {
            saveTypes = saveTypes or SaveInfo.SAVE_DATA_TYPE_USERNAME
        }
        if (parsed.emailIds.isNotEmpty()) {
            saveTypes = saveTypes or SaveInfo.SAVE_DATA_TYPE_EMAIL_ADDRESS
        }

        val builder = SaveInfo.Builder(saveTypes, requiredPasswordIds)
            .setFlags(SaveInfo.FLAG_SAVE_ON_ALL_VIEWS_INVISIBLE)

        val optionalIds = parsed.allUsernameLikeIds.toTypedArray()
        if (optionalIds.isNotEmpty()) {
            builder.setOptionalIds(optionalIds)
        }
        return builder.build()
    }

    private fun resolveAppLabel(packageName: String): String? {
        if (packageName.isBlank()) return null
        return runCatching {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo)?.toString()
        }.getOrNull()
    }

    companion object {
        private const val MAX_SUGGESTIONS = 6

        fun createSuggestionRemoteViews(
            context: Context,
            title: String,
            subtitle: String
        ): RemoteViews {
            return RemoteViews(context.packageName, R.layout.item_autofill_suggestion).apply {
                setTextViewText(R.id.autofill_title, title)
                setTextViewText(R.id.autofill_subtitle, subtitle)
            }
        }

        fun buildFilledDataset(
            username: String,
            password: String,
            usernameIds: List<AutofillId>,
            passwordIds: List<AutofillId>,
            presentation: RemoteViews
        ): Dataset? {
            val builder = Dataset.Builder(presentation)
            var populated = false
            if (username.isNotBlank()) {
                usernameIds.forEach { id ->
                    builder.setValue(id, AutofillValue.forText(username))
                    populated = true
                }
            }
            if (password.isNotEmpty()) {
                passwordIds.forEach { id ->
                    builder.setValue(id, AutofillValue.forText(password))
                    populated = true
                }
            }
            return if (populated) builder.build() else null
        }
    }
}
