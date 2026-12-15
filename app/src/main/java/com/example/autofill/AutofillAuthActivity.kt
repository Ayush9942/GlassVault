package com.example.autofill

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.data.PasswordEntry
import com.example.data.VaultDatabase
import com.example.data.VaultPreferences
import com.example.data.VaultRepository
import com.example.data.VaultSettings
import com.example.security.VaultCryptoManager
import com.example.ui.components.GlassCard
import com.example.ui.components.PasswordEntryAvatar
import com.example.ui.screens.PinLockScreen
import com.example.ui.theme.GlassVaultTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Translucent secure activity invoked by [GlassVaultAutofillService] when:
 * 1. Biometric or Master PIN verification is required before filling a credential, OR
 * 2. The user taps "Choose from GlassVault…" to pick any account from the encrypted vault.
 */
@RequiresApi(Build.VERSION_CODES.O)
class AutofillAuthActivity : ComponentActivity() {

    private val crypto = VaultCryptoManager()
    private lateinit var repository: VaultRepository
    private lateinit var preferences: VaultPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        val db = VaultDatabase.getInstance(applicationContext)
        repository = VaultRepository(db.passwordDao(), db.passwordGroupDao(), crypto)
        preferences = VaultPreferences(applicationContext)

        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_PICKER
        val entryId = intent.getLongExtra(EXTRA_ENTRY_ID, -1L)
        val usernameIds = readAutofillIds(EXTRA_USERNAME_IDS)
        val passwordIds = readAutofillIds(EXTRA_PASSWORD_IDS)
        val webDomain = intent.getStringExtra(EXTRA_WEB_DOMAIN)
        val targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)

        lifecycleScope.launch {
            val settings = preferences.settingsFlow.first()
            val needsBiometric = settings.autofillRequireBiometric &&
                BiometricAuthHelper.checkAvailability(this@AutofillAuthActivity) == BiometricAvailability.AVAILABLE
            val needsPin = settings.isPinEnabled

            setContent {
                GlassVaultTheme(themeMode = settings.themeMode) {
                    AutofillAuthContent(
                        mode = mode,
                        entryId = entryId,
                        settings = settings,
                        needsBiometric = needsBiometric,
                        needsPin = needsPin,
                        webDomain = webDomain,
                        targetPackage = targetPackage,
                        onVerifyPin = { pin -> crypto.verifyPin(pin, settings.pinHash) },
                        onLoadEntries = { repository.getAllEntriesOnce() },
                        onLoadSingleEntry = { id -> repository.getEntryById(id) },
                        onEntrySelected = { entry ->
                            completeAutofillWithEntry(
                                entry = entry,
                                usernameIds = usernameIds,
                                passwordIds = passwordIds
                            )
                        },
                        onCancel = {
                            setResult(RESULT_CANCELED)
                            finish()
                        },
                        onTriggerBiometric = { onSuccess, onError, onCancel ->
                            BiometricAuthHelper.authenticate(
                                context = this@AutofillAuthActivity,
                                title = "Unlock GlassVault Autofill",
                                subtitle = webDomain ?: targetPackage ?: "Authenticate to autofill your password",
                                onSuccess = onSuccess,
                                onError = onError,
                                onCancel = onCancel
                            )
                        }
                    )
                }
            }
        }
    }

    private fun completeAutofillWithEntry(
        entry: PasswordEntry,
        usernameIds: List<AutofillId>,
        passwordIds: List<AutofillId>
    ) {
        val presentation = GlassVaultAutofillService.createSuggestionRemoteViews(
            context = applicationContext,
            title = entry.title,
            subtitle = entry.username.ifBlank { "Autofill" }
        )
        val dataset = GlassVaultAutofillService.buildFilledDataset(
            username = entry.username,
            password = entry.password,
            usernameIds = usernameIds,
            passwordIds = passwordIds,
            presentation = presentation
        )
        if (dataset != null) {
            val reply = Intent().apply {
                putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, dataset)
            }
            setResult(RESULT_OK, reply)
        } else {
            setResult(RESULT_CANCELED)
        }
        finish()
    }

    @Suppress("DEPRECATION")
    private fun readAutofillIds(key: String): List<AutofillId> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(key, AutofillId::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<AutofillId>(key).orEmpty()
        }
    }

    companion object {
        private const val EXTRA_MODE = "extra_mode"
        private const val MODE_SINGLE = "single"
        private const val MODE_PICKER = "picker"
        private const val EXTRA_ENTRY_ID = "extra_entry_id"
        private const val EXTRA_USERNAME_IDS = "extra_username_ids"
        private const val EXTRA_PASSWORD_IDS = "extra_password_ids"
        private const val EXTRA_WEB_DOMAIN = "extra_web_domain"
        private const val EXTRA_TARGET_PACKAGE = "extra_target_package"

        fun createSingleEntryIntent(
            context: Context,
            entryId: Long,
            usernameIds: List<AutofillId>,
            passwordIds: List<AutofillId>,
            webDomain: String?,
            targetPackage: String?
        ): Intent = Intent(context, AutofillAuthActivity::class.java).apply {
            putExtra(EXTRA_MODE, MODE_SINGLE)
            putExtra(EXTRA_ENTRY_ID, entryId)
            putParcelableArrayListExtra(EXTRA_USERNAME_IDS, ArrayList(usernameIds))
            putParcelableArrayListExtra(EXTRA_PASSWORD_IDS, ArrayList(passwordIds))
            putExtra(EXTRA_WEB_DOMAIN, webDomain)
            putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
        }

        fun createPickerIntent(
            context: Context,
            usernameIds: List<AutofillId>,
            passwordIds: List<AutofillId>,
            webDomain: String?,
            targetPackage: String?
        ): Intent = Intent(context, AutofillAuthActivity::class.java).apply {
            putExtra(EXTRA_MODE, MODE_PICKER)
            putParcelableArrayListExtra(EXTRA_USERNAME_IDS, ArrayList(usernameIds))
            putParcelableArrayListExtra(EXTRA_PASSWORD_IDS, ArrayList(passwordIds))
            putExtra(EXTRA_WEB_DOMAIN, webDomain)
            putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
        }
    }
}

@Composable
private fun AutofillAuthContent(
    mode: String,
    entryId: Long,
    settings: VaultSettings,
    needsBiometric: Boolean,
    needsPin: Boolean,
    webDomain: String?,
    targetPackage: String?,
    onVerifyPin: (String) -> Boolean,
    onLoadEntries: suspend () -> List<PasswordEntry>,
    onLoadSingleEntry: suspend (Long) -> PasswordEntry?,
    onEntrySelected: (PasswordEntry) -> Unit,
    onCancel: () -> Unit,
    onTriggerBiometric: (onSuccess: () -> Unit, onError: (String) -> Unit, onCancel: () -> Unit) -> Unit
) {
    var unlocked by remember { mutableStateOf(!needsBiometric && !needsPin) }
    var usePinFallback by remember { mutableStateOf(!needsBiometric && needsPin) }
    var authError by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf<List<PasswordEntry>>(emptyList()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(needsBiometric) {
        if (needsBiometric && !unlocked) {
            onTriggerBiometric(
                { unlocked = true },
                { err ->
                    authError = err
                    if (needsPin) usePinFallback = true
                },
                { onCancel() }
            )
        }
    }

    LaunchedEffect(unlocked) {
        if (!unlocked) return@LaunchedEffect
        if (mode == "single" && entryId > 0L) {
            val found = onLoadSingleEntry(entryId)
            if (found != null) {
                onEntrySelected(found)
            } else {
                onCancel()
            }
        } else {
            entries = onLoadEntries()
        }
    }

    if (!unlocked) {
        if (usePinFallback && needsPin) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                PinLockScreen(onVerifyPin = { pin ->
                    val ok = onVerifyPin(pin)
                    if (ok) unlocked = true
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
                            contentDescription = "Biometric authentication",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Verify to Autofill",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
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
                                        { unlocked = true },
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
        return
    }

    if (mode == "single") {
        // Completing immediately via LaunchedEffect
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    // Searchable GlassVault account picker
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
                            text = "Choose Password",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val contextHint = webDomain ?: targetPackage
                        if (!contextHint.isNullOrBlank()) {
                            Text(
                                text = contextHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("autofill_picker_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel autofill"
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search vault…") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autofill_picker_search")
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
                                .clickable { onEntrySelected(entry) },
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
