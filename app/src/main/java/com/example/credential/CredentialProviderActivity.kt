package com.example.credential

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CreatePasswordResponse
import androidx.credentials.GetCredentialResponse
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.provider.PendingIntentHandler
import androidx.lifecycle.lifecycleScope
import com.example.autofill.BiometricAuthHelper
import com.example.autofill.BiometricAvailability
import com.example.autofill.CredentialMatcher
import com.example.autofill.SaveCredentialPromptContent
import com.example.data.PasswordEntry
import com.example.data.VaultDatabase
import com.example.data.VaultPreferences
import com.example.data.VaultRepository
import com.example.security.VaultCryptoManager
import com.example.ui.components.GlassCard
import com.example.ui.components.PasswordEntryAvatar
import com.example.ui.screens.PinLockScreen
import com.example.ui.theme.GlassVaultTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles the selection phase for Android 14+ Credential Manager requests:
 * - Get Password (with biometric / Master PIN verification when enabled)
 * - Unlock & Pick Password (when user taps "Choose from GlassVault")
 * - Create / Save Password (always shows editable Save/Update confirmation before storing)
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class CredentialProviderActivity : ComponentActivity() {

    private val crypto = VaultCryptoManager()
    private lateinit var repository: VaultRepository
    private lateinit var preferences: VaultPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        val db = VaultDatabase.getInstance(applicationContext)
        repository = VaultRepository(db.passwordDao(), db.passwordGroupDao(), crypto)
        preferences = VaultPreferences(applicationContext)

        when (intent.action) {
            ACTION_GET_PASSWORD -> handleGetPasswordFlow()
            ACTION_UNLOCK_PICKER -> handleUnlockPickerFlow()
            ACTION_CREATE_PASSWORD -> handleCreatePasswordFlow()
            else -> {
                setResult(RESULT_CANCELED)
                finish()
            }
        }
    }

    private fun handleGetPasswordFlow() {
        val providerRequest = PendingIntentHandler.retrieveProviderGetCredentialRequest(intent)
        val entryId = intent.getLongExtra(EXTRA_ENTRY_ID, -1L)
        val callingPackage = providerRequest?.callingAppInfo?.packageName
            ?: intent.getStringExtra(EXTRA_CALLING_PACKAGE).orEmpty()

        if (entryId <= 0L) {
            finishWithGetError(NoCredentialException("Credential not found"))
            return
        }

        lifecycleScope.launch {
            val settings = preferences.settingsFlow.first()
            val needsBiometric = settings.autofillRequireBiometric &&
                BiometricAuthHelper.checkAvailability(this@CredentialProviderActivity) == BiometricAvailability.AVAILABLE
            val needsPin = settings.isPinEnabled

            if (!needsBiometric && !needsPin) {
                deliverPasswordById(entryId)
                return@launch
            }

            setContent {
                GlassVaultTheme(themeMode = settings.themeMode) {
                    CredentialAuthGate(
                        subtitle = callingPackage.ifBlank { "Authenticate to sign in" },
                        needsBiometric = needsBiometric,
                        needsPin = needsPin,
                        onVerifyPin = { pin -> crypto.verifyPin(pin, settings.pinHash) },
                        onTriggerBiometric = { onSuccess, onError, onCancel ->
                            BiometricAuthHelper.authenticate(
                                context = this@CredentialProviderActivity,
                                title = "GlassVault Sign-In",
                                subtitle = callingPackage.ifBlank { "Confirm your identity to share password" },
                                onSuccess = onSuccess,
                                onError = onError,
                                onCancel = onCancel
                            )
                        },
                        onAuthenticated = {
                            lifecycleScope.launch { deliverPasswordById(entryId) }
                        },
                        onCancel = {
                            finishWithGetError(GetCredentialCancellationException("User cancelled"))
                        }
                    )
                }
            }
        }
    }

    private fun handleUnlockPickerFlow() {
        val providerRequest = PendingIntentHandler.retrieveProviderGetCredentialRequest(intent)
        val callingPackage = providerRequest?.callingAppInfo?.packageName
            ?: intent.getStringExtra(EXTRA_CALLING_PACKAGE).orEmpty()

        lifecycleScope.launch {
            val settings = preferences.settingsFlow.first()
            val needsBiometric = settings.autofillRequireBiometric &&
                BiometricAuthHelper.checkAvailability(this@CredentialProviderActivity) == BiometricAvailability.AVAILABLE
            val needsPin = settings.isPinEnabled

            setContent {
                GlassVaultTheme(themeMode = settings.themeMode) {
                    var unlocked by remember { mutableStateOf(!needsBiometric && !needsPin) }
                    var entries by remember { mutableStateOf<List<PasswordEntry>>(emptyList()) }

                    LaunchedEffect(unlocked) {
                        if (unlocked) {
                            entries = repository.getAllEntriesOnce()
                        }
                    }

                    if (!unlocked) {
                        CredentialAuthGate(
                            subtitle = callingPackage.ifBlank { "Unlock GlassVault to choose a password" },
                            needsBiometric = needsBiometric,
                            needsPin = needsPin,
                            onVerifyPin = { pin -> crypto.verifyPin(pin, settings.pinHash) },
                            onTriggerBiometric = { onSuccess, onError, onCancel ->
                                BiometricAuthHelper.authenticate(
                                    context = this@CredentialProviderActivity,
                                    title = "Unlock GlassVault",
                                    subtitle = "Choose a password for ${callingPackage.ifBlank { "this app" }}",
                                    onSuccess = onSuccess,
                                    onError = onError,
                                    onCancel = onCancel
                                )
                            },
                            onAuthenticated = { unlocked = true },
                            onCancel = {
                                finishWithGetError(GetCredentialCancellationException("User cancelled"))
                            }
                        )
                    } else {
                        CredentialPickerSheet(
                            callingPackage = callingPackage,
                            entries = entries,
                            onSelect = { selected ->
                                deliverPasswordEntry(selected)
                            },
                            onCancel = {
                                finishWithGetError(GetCredentialCancellationException("User cancelled"))
                            }
                        )
                    }
                }
            }
        }
    }

    private fun handleCreatePasswordFlow() {
        val providerRequest = PendingIntentHandler.retrieveProviderCreateCredentialRequest(intent)
        val createRequest = providerRequest?.callingRequest as? CreatePasswordRequest
        if (createRequest == null || createRequest.password.isBlank()) {
            finishWithCreateCancel()
            return
        }

        val callingPackage = providerRequest.callingAppInfo.packageName
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(callingPackage, 0)
            packageManager.getApplicationLabel(info)?.toString()
        }.getOrNull()

        lifecycleScope.launch {
            val settings = preferences.settingsFlow.first()
            val existingEntries = repository.getAllEntriesOnce()
            val duplicate = CredentialMatcher.findDuplicateForUpdate(
                entries = existingEntries,
                username = createRequest.id,
                webDomain = null,
                packageName = callingPackage
            )
            val suggestedTitle = duplicate?.title ?: CredentialMatcher.suggestTitle(
                webDomain = null,
                packageName = callingPackage,
                appLabel = appLabel
            )

            setContent {
                GlassVaultTheme(themeMode = settings.themeMode) {
                    SaveCredentialPromptContent(
                        suggestedTitle = suggestedTitle,
                        initialUsername = createRequest.id,
                        initialPassword = createRequest.password,
                        initialWebsite = duplicate?.websiteOrContext?.ifBlank { null } ?: callingPackage,
                        targetPackage = if (CredentialMatcher.isBrowserPackage(callingPackage)) "" else callingPackage,
                        existingDuplicate = duplicate,
                        isRegistration = false,
                        onConfirmSave = { entryToSave ->
                            lifecycleScope.launch {
                                repository.saveEntry(entryToSave)
                                Toast.makeText(
                                    applicationContext,
                                    if (entryToSave.id == 0L) "Saved to GlassVault" else "Updated in GlassVault",
                                    Toast.LENGTH_SHORT
                                ).show()
                                val resultIntent = Intent()
                                PendingIntentHandler.setCreateCredentialResponse(
                                    resultIntent,
                                    CreatePasswordResponse()
                                )
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            }
                        },
                        onCancel = { finishWithCreateCancel() }
                    )
                }
            }
        }
    }

    private suspend fun deliverPasswordById(entryId: Long) {
        val entry = repository.getEntryById(entryId)
        if (entry == null) {
            finishWithGetError(NoCredentialException("Saved password no longer exists"))
            return
        }
        deliverPasswordEntry(entry)
    }

    private fun deliverPasswordEntry(entry: PasswordEntry) {
        val credential = PasswordCredential(
            id = entry.username.ifBlank { entry.title },
            password = entry.password
        )
        val resultIntent = Intent()
        PendingIntentHandler.setGetCredentialResponse(
            resultIntent,
            GetCredentialResponse(credential)
        )
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun finishWithGetError(exception: androidx.credentials.exceptions.GetCredentialException) {
        val resultIntent = Intent()
        PendingIntentHandler.setGetCredentialException(resultIntent, exception)
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun finishWithCreateCancel() {
        val resultIntent = Intent()
        PendingIntentHandler.setCreateCredentialException(
            resultIntent,
            CreateCredentialCancellationException("User cancelled saving password")
        )
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    companion object {
        private const val ACTION_GET_PASSWORD = "com.example.credential.ACTION_GET_PASSWORD"
        private const val ACTION_UNLOCK_PICKER = "com.example.credential.ACTION_UNLOCK_PICKER"
        private const val ACTION_CREATE_PASSWORD = "com.example.credential.ACTION_CREATE_PASSWORD"
        private const val EXTRA_ENTRY_ID = "extra_entry_id"
        private const val EXTRA_CALLING_PACKAGE = "extra_calling_package"

        fun createGetPasswordIntent(
            context: Context,
            entryId: Long,
            callingPackage: String
        ): Intent = Intent(ACTION_GET_PASSWORD).apply {
            setClass(context, CredentialProviderActivity::class.java)
            setPackage(context.packageName)
            putExtra(EXTRA_ENTRY_ID, entryId)
            putExtra(EXTRA_CALLING_PACKAGE, callingPackage)
        }

        fun createUnlockPickerIntent(
            context: Context,
            callingPackage: String
        ): Intent = Intent(ACTION_UNLOCK_PICKER).apply {
            setClass(context, CredentialProviderActivity::class.java)
            setPackage(context.packageName)
            putExtra(EXTRA_CALLING_PACKAGE, callingPackage)
        }

        fun createSavePasswordIntent(
            context: Context,
            callingPackage: String
        ): Intent = Intent(ACTION_CREATE_PASSWORD).apply {
            setClass(context, CredentialProviderActivity::class.java)
            setPackage(context.packageName)
            putExtra(EXTRA_CALLING_PACKAGE, callingPackage)
        }
    }
}

@Composable
private fun CredentialAuthGate(
    subtitle: String,
    needsBiometric: Boolean,
    needsPin: Boolean,
    onVerifyPin: (String) -> Boolean,
    onTriggerBiometric: (onSuccess: () -> Unit, onError: (String) -> Unit, onCancel: () -> Unit) -> Unit,
    onAuthenticated: () -> Unit,
    onCancel: () -> Unit
) {
    var usePinFallback by remember { mutableStateOf(!needsBiometric && needsPin) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(needsBiometric) {
        if (needsBiometric) {
            onTriggerBiometric(
                { onAuthenticated() },
                { err ->
                    authError = err
                    if (needsPin) usePinFallback = true
                },
                { onCancel() }
            )
        }
    }

    if (usePinFallback && needsPin) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            PinLockScreen(onVerifyPin = { pin ->
                val ok = onVerifyPin(pin)
                if (ok) onAuthenticated()
                ok
            })
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "Biometric prompt",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Verify Identity",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (authError != null) {
                        Text(
                            text = authError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = onCancel) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                authError = null
                                onTriggerBiometric(
                                    { onAuthenticated() },
                                    { err -> authError = err },
                                    { onCancel() }
                                )
                            }
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CredentialPickerSheet(
    callingPackage: String,
    entries: List<PasswordEntry>,
    onSelect: (PasswordEntry) -> Unit,
    onCancel: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(entries, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) entries else entries.filter {
            it.title.lowercase().contains(q) ||
                it.username.lowercase().contains(q) ||
                it.websiteOrContext.lowercase().contains(q)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Choose Account",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (callingPackage.isNotBlank()) {
                            Text(
                                text = callingPackage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel"
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search vault…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelect(entry) },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PasswordEntryAvatar(entry = entry, size = 40.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entry.username.isNotBlank()) {
                                        Text(
                                            text = entry.username,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
