package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.autofill.AutofillSystemHelper
import com.example.autofill.BiometricAvailability
import com.example.data.VaultSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.GlassStatusPill

@Composable
fun AutofillSettingsCard(
    settings: VaultSettings,
    onAutofillEnabledChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onRequireBiometricChange: (Boolean) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var systemStatus by remember { mutableStateOf(AutofillSystemHelper.getStatus(context)) }

    // Refresh provider status immediately when returning from Android System Settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemStatus = AutofillSystemHelper.getStatus(context)
    }

    val providerBadgeText = when {
        !systemStatus.isAutofillSupported -> "Android 8+ Required"
        systemStatus.isDefaultAutofillService -> "Active"
        else -> "Not Default"
    }
    val providerBadgeTint = if (systemStatus.isDefaultAutofillService) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("autofill_integration_card"),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    GlassIconBadge(
                        icon = Icons.Rounded.AutoFixHigh,
                        tint = MaterialTheme.colorScheme.primary,
                        contentDescription = "Autofill and Integration"
                    )
                    Column {
                        Text(
                            text = "Autofill & Integration",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (systemStatus.isCredentialProviderSupported) {
                                "Autofill Service & Android 14+ Credential Manager"
                            } else {
                                "Android Autofill Service for apps & browsers"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassStatusPill(
                    text = providerBadgeText,
                    icon = if (systemStatus.isDefaultAutofillService) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.SettingsSuggest
                    },
                    tint = providerBadgeTint
                )
            }

            // Primary action: Set as default password provider
            Button(
                onClick = {
                    val opened = AutofillSystemHelper.openSetDefaultProvider(context)
                    if (!opened) {
                        onFeedbackMessage("Open Android Settings → Passwords & Accounts to select GlassVault")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("set_default_provider_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (systemStatus.isDefaultAutofillService) {
                        "Manage Default Password Provider"
                    } else {
                        "Set as Default Password Provider"
                    }
                )
            }

            GlassDivider()

            AutofillToggleRow(
                icon = Icons.Rounded.AutoFixHigh,
                title = "Enable Autofill",
                subtitle = "Suggest and fill saved credentials across supported apps & browsers",
                checked = settings.autofillEnabled,
                onCheckedChange = onAutofillEnabledChange,
                testTag = "toggle_autofill_enabled"
            )

            GlassDivider()

            AutofillToggleRow(
                icon = Icons.Rounded.Save,
                title = "Automatic Save Prompts",
                subtitle = "Offer to save or update credentials after sign-in or signup",
                checked = settings.autofillAutoSaveEnabled,
                enabled = settings.autofillEnabled,
                onCheckedChange = onAutoSaveChange,
                testTag = "toggle_autofill_autosave"
            )

            GlassDivider()

            val biometricSubtitle = when (systemStatus.biometricAvailability) {
                BiometricAvailability.AVAILABLE ->
                    "Verify fingerprint or device lock before autofilling passwords"
                BiometricAvailability.NOT_ENROLLED ->
                    "Set up fingerprint or screen lock in Android Settings to use biometric verification"
                BiometricAvailability.UNAVAILABLE ->
                    "Biometric hardware unavailable on this device (uses Master PIN if enabled)"
            }
            AutofillToggleRow(
                icon = Icons.Rounded.Fingerprint,
                title = "Require Fingerprint Before Autofill",
                subtitle = biometricSubtitle,
                checked = settings.autofillRequireBiometric,
                enabled = settings.autofillEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && systemStatus.biometricAvailability != BiometricAvailability.AVAILABLE) {
                        onFeedbackMessage("Enroll fingerprint or screen lock in Android Settings for biometric autofill")
                    }
                    onRequireBiometricChange(enabled)
                },
                testTag = "toggle_autofill_biometric"
            )

            GlassDivider()

            OutlinedButton(
                onClick = {
                    val opened = AutofillSystemHelper.openAndroidAutofillSettings(context)
                    if (!opened) {
                        onFeedbackMessage("Could not open Android Autofill settings on this device")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_android_autofill_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Android Autofill Settings")
            }
        }
    }
}

@Composable
private fun AutofillToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
    }
}
