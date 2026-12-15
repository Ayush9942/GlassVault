package com.example.autofill

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.autofill.AutofillManager

data class AutofillSystemStatus(
    val isAutofillSupported: Boolean,
    val isDefaultAutofillService: Boolean,
    val isCredentialProviderSupported: Boolean,
    val biometricAvailability: BiometricAvailability
)

/**
 * Queries official Android AutofillManager / Credential Provider capabilities and builds
 * safe system settings intents across Android 8 through Android 16+.
 */
object AutofillSystemHelper {

    fun getStatus(context: Context): AutofillSystemStatus {
        val supported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val manager = context.getSystemService(AutofillManager::class.java)
                manager?.isAutofillSupported == true
            }.getOrDefault(false)
        } else {
            false
        }

        val isDefault = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val manager = context.getSystemService(AutofillManager::class.java)
                manager?.hasEnabledAutofillServices() == true
            }.getOrDefault(false)
        } else {
            false
        }

        return AutofillSystemStatus(
            isAutofillSupported = supported,
            isDefaultAutofillService = isDefault,
            isCredentialProviderSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            biometricAvailability = BiometricAuthHelper.checkAvailability(context)
        )
    }

    /**
     * Opens the official Android prompt to set GlassVault as the default Autofill / Password provider.
     * On Android 14+, prefers the Credential Provider settings screen with fallback to Autofill settings.
     */
    fun openSetDefaultProvider(context: Context): Boolean {
        val packageUri = Uri.parse("package:${context.packageName}")
        val intents = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                add(
                    Intent(Settings.ACTION_CREDENTIAL_PROVIDER).apply {
                        data = packageUri
                    }
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(
                    Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                        data = packageUri
                    }
                )
            }
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstResolvable(context, intents)
    }

    /**
     * Opens Android's system Autofill / Passwords & Accounts settings page.
     */
    fun openAndroidAutofillSettings(context: Context): Boolean {
        val packageUri = Uri.parse("package:${context.packageName}")
        val intents = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(
                    Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                        data = packageUri
                    }
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                add(
                    Intent(Settings.ACTION_CREDENTIAL_PROVIDER).apply {
                        data = packageUri
                    }
                )
            }
            add(Intent(Settings.ACTION_SYNC_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstResolvable(context, intents)
    }

    private fun launchFirstResolvable(context: Context, intents: List<Intent>): Boolean {
        val pm = context.packageManager
        for (intent in intents) {
            if (intent.resolveActivity(pm) != null) {
                return runCatching {
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
            }
        }
        return false
    }
}
