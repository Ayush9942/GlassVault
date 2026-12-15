package com.example.autofill

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.data.BrandLogo
import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import com.example.data.VaultDatabase
import com.example.data.VaultPreferences
import com.example.data.VaultRepository
import com.example.security.PasswordStrengthAnalyzer
import com.example.security.VaultCryptoManager
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.PasswordStrengthBar
import com.example.ui.theme.GlassVaultTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Native-style Material 3 Save / Update confirmation dialog triggered after a user
 * submits a login or registration form. Lets the user review and edit every detail
 * before encrypting into the existing GlassVault database. Never saves without user action.
 */
class AutofillSaveActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        val initialUsername = intent.getStringExtra(EXTRA_USERNAME).orEmpty()
        val initialPassword = intent.getStringExtra(EXTRA_PASSWORD).orEmpty()
        val webDomain = intent.getStringExtra(EXTRA_WEB_DOMAIN)
        val targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        val appLabel = intent.getStringExtra(EXTRA_APP_LABEL)
        val isRegistration = intent.getBooleanExtra(EXTRA_IS_REGISTRATION, false)

        if (initialPassword.isBlank()) {
            finish()
            return
        }

        val db = VaultDatabase.getInstance(applicationContext)
        val repository = VaultRepository(
            dao = db.passwordDao(),
            groupDao = db.passwordGroupDao(),
            crypto = VaultCryptoManager()
        )
        val preferences = VaultPreferences(applicationContext)

        lifecycleScope.launch {
            val settings = preferences.settingsFlow.first()
            val existingEntries = repository.getAllEntriesOnce()
            val duplicate = CredentialMatcher.findDuplicateForUpdate(
                entries = existingEntries,
                username = initialUsername,
                webDomain = webDomain,
                packageName = targetPackage
            )
            val suggestedTitle = duplicate?.title ?: CredentialMatcher.suggestTitle(
                webDomain = webDomain,
                packageName = targetPackage,
                appLabel = appLabel
            )
            val initialWebsite = duplicate?.websiteOrContext?.ifBlank { null }
                ?: webDomain?.takeIf { it.isNotBlank() }
                ?: if (!CredentialMatcher.isBrowserPackage(targetPackage)) targetPackage else ""

            setContent {
                GlassVaultTheme(themeMode = settings.themeMode) {
                    SaveCredentialPromptContent(
                        suggestedTitle = suggestedTitle,
                        initialUsername = initialUsername.ifBlank { duplicate?.username.orEmpty() },
                        initialPassword = initialPassword,
                        initialWebsite = initialWebsite,
                        targetPackage = if (CredentialMatcher.isBrowserPackage(targetPackage)) "" else targetPackage,
                        existingDuplicate = duplicate,
                        isRegistration = isRegistration,
                        onConfirmSave = { entryToSave ->
                            lifecycleScope.launch {
                                repository.saveEntry(entryToSave)
                                Toast.makeText(
                                    applicationContext,
                                    if (entryToSave.id == 0L) "Saved to GlassVault" else "Updated in GlassVault",
                                    Toast.LENGTH_SHORT
                                ).show()
                                setResult(RESULT_OK)
                                finish()
                            }
                        },
                        onCancel = {
                            setResult(RESULT_CANCELED)
                            finish()
                        }
                    )
                }
            }
        }
    }

    companion object {
        private const val EXTRA_USERNAME = "extra_username"
        private const val EXTRA_PASSWORD = "extra_password"
        private const val EXTRA_WEB_DOMAIN = "extra_web_domain"
        private const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        private const val EXTRA_APP_LABEL = "extra_app_label"
        private const val EXTRA_IS_REGISTRATION = "extra_is_registration"

        fun createIntent(
            context: Context,
            username: String,
            password: String,
            webDomain: String?,
            targetPackage: String?,
            appLabel: String?,
            isRegistration: Boolean
        ): Intent = Intent(context, AutofillSaveActivity::class.java).apply {
            putExtra(EXTRA_USERNAME, username)
            putExtra(EXTRA_PASSWORD, password)
            putExtra(EXTRA_WEB_DOMAIN, webDomain)
            putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
            putExtra(EXTRA_APP_LABEL, appLabel)
            putExtra(EXTRA_IS_REGISTRATION, isRegistration)
        }
    }
}

@Composable
fun SaveCredentialPromptContent(
    suggestedTitle: String,
    initialUsername: String,
    initialPassword: String,
    initialWebsite: String,
    targetPackage: String,
    existingDuplicate: PasswordEntry?,
    isRegistration: Boolean,
    onConfirmSave: (PasswordEntry) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf(suggestedTitle) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }
    var website by remember { mutableStateOf(initialWebsite) }
    var updateExisting by remember { mutableStateOf(existingDuplicate != null) }
    var showPassword by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }

    val strength = remember(password) { PasswordStrengthAnalyzer.analyze(password) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconBadge(
                        icon = Icons.Rounded.Key,
                        tint = MaterialTheme.colorScheme.primary,
                        contentDescription = "Save password"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                updateExisting && existingDuplicate != null -> "Update Saved Password?"
                                isRegistration -> "Save New Account?"
                                else -> "Save Password to GlassVault?"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Encrypted offline with Android Keystore AES-256",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("autofill_save_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel save"
                        )
                    }
                }

                if (existingDuplicate != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = updateExisting,
                            onClick = { updateExisting = true },
                            label = { Text("Update \"${existingDuplicate.title}\"") }
                        )
                        FilterChip(
                            selected = !updateExisting,
                            onClick = { updateExisting = false },
                            label = { Text("Save as New") }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text("Title *") },
                    isError = titleError,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autofill_save_title")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username or Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autofill_save_username")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        passwordError = false
                    },
                    label = { Text("Password *") },
                    isError = passwordError,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autofill_save_password")
                )

                if (password.isNotEmpty()) {
                    PasswordStrengthBar(
                        level = strength.level,
                        entropyBits = strength.entropyBits,
                        tip = strength.tip
                    )
                }

                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Website or App") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autofill_save_website")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("autofill_save_cancel")
                    ) {
                        Text("Not Now")
                    }
                    Button(
                        onClick = {
                            val validTitle = title.isNotBlank()
                            val validPass = password.isNotBlank()
                            titleError = !validTitle
                            passwordError = !validPass
                            if (validTitle && validPass) {
                                val base = if (updateExisting) existingDuplicate else null
                                val entry = PasswordEntry(
                                    id = base?.id ?: 0L,
                                    title = title.trim(),
                                    category = base?.category ?: PasswordCategory.LOGIN,
                                    username = username.trim(),
                                    password = password,
                                    websiteOrContext = website.trim(),
                                    notes = base?.notes.orEmpty(),
                                    isFavorite = base?.isFavorite ?: false,
                                    createdAt = base?.createdAt ?: System.currentTimeMillis(),
                                    brandLogoId = base?.brandLogoId ?: BrandLogo.AUTO,
                                    groupId = base?.groupId,
                                    packageName = targetPackage.ifBlank { base?.packageName.orEmpty() }
                                )
                                onConfirmSave(entry)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("autofill_save_confirm")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (updateExisting && existingDuplicate != null) "Update" else "Save")
                    }
                }
            }
        }
    }
}
