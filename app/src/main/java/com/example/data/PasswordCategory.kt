package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class PasswordCategory(
    val displayName: String,
    val usernameHint: String,
    val websiteHint: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    LOGIN(
        displayName = "Login",
        usernameHint = "Email or username",
        websiteHint = "Website or app (e.g. github.com)",
        icon = Icons.Rounded.Language,
        accentColor = Color(0xFF5B8FD9)
    ),
    WIFI(
        displayName = "Wi-Fi",
        usernameHint = "Network name (SSID)",
        websiteHint = "Location or router IP (optional)",
        icon = Icons.Rounded.Wifi,
        accentColor = Color(0xFF4FA886)
    ),
    FINANCE(
        displayName = "Bank & Card",
        usernameHint = "Account ID or card last 4",
        websiteHint = "Bank name or portal (optional)",
        icon = Icons.Rounded.AccountBalance,
        accentColor = Color(0xFFC99846)
    ),
    DEVICE(
        displayName = "Device & PIN",
        usernameHint = "Device or profile name",
        websiteHint = "Model or location (optional)",
        icon = Icons.Rounded.Smartphone,
        accentColor = Color(0xFF8389C7)
    ),
    LICENSE(
        displayName = "Software",
        usernameHint = "Registered email or ID",
        websiteHint = "Vendor or product name",
        icon = Icons.Rounded.Apps,
        accentColor = Color(0xFFB57A96)
    ),
    OTHER(
        displayName = "Other",
        usernameHint = "Identifier or label (optional)",
        websiteHint = "Context or link (optional)",
        icon = Icons.Rounded.Key,
        accentColor = Color(0xFF7B8798)
    );

    companion object {
        fun fromName(name: String): PasswordCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }
}
