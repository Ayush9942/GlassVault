package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.theme.LocalGlassTokens

@Composable
fun PinLockScreen(
    onVerifyPin: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    var enteredPin by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val tokens = LocalGlassTokens.current

    fun attemptUnlock(candidate: String) {
        if (candidate.length < 4) return
        val success = onVerifyPin(candidate)
        if (!success) {
            showError = true
            enteredPin = ""
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            GlassIconBadge(
                icon = Icons.Rounded.Lock,
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = "Locked vault",
                size = 68.dp,
                iconSize = 32.dp
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.pin_lock_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.pin_lock_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // PIN Dots Indicator
            GlassCard(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dotCount = maxOf(4, enteredPin.length.coerceAtMost(6))
                    repeat(6) { idx ->
                        val filled = idx < enteredPin.length
                        val visibleSlot = idx < dotCount
                        Box(
                            modifier = Modifier
                                .size(if (filled) 14.dp else 12.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        filled -> MaterialTheme.colorScheme.primary
                                        visibleSlot -> tokens.borderSubtle.copy(alpha = 0.25f)
                                        else -> tokens.borderSubtle.copy(alpha = 0.10f)
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (filled) MaterialTheme.colorScheme.primary else tokens.borderHighlight.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showError) {
                Text(
                    text = stringResource(R.string.pin_wrong_error),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            // Glass Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
                    ) {
                        rowDigits.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                onClick = {
                                    if (enteredPin.length < 6) {
                                        showError = false
                                        val next = enteredPin + digit
                                        enteredPin = next
                                        if (next.length >= 4 && onVerifyPin(next)) {
                                            enteredPin = ""
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Bottom row: Backspace, 0, Unlock Check
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
                ) {
                    GlassCard(
                        shape = CircleShape,
                        onClick = {
                            if (enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                                showError = false
                            }
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("pin_backspace")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    PinKeyButton(
                        label = "0",
                        onClick = {
                            if (enteredPin.length < 6) {
                                showError = false
                                val next = enteredPin + "0"
                                enteredPin = next
                                if (next.length >= 4 && onVerifyPin(next)) {
                                    enteredPin = ""
                                }
                            }
                        }
                    )

                    GlassCard(
                        shape = CircleShape,
                        accentTint = MaterialTheme.colorScheme.primary,
                        onClick = { attemptUnlock(enteredPin) },
                        modifier = Modifier
                            .size(72.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("pin_submit")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Unlock",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    onClick: () -> Unit
) {
    GlassCard(
        shape = CircleShape,
        onClick = onClick,
        modifier = Modifier
            .size(72.dp)
            .minimumInteractiveComponentSize()
            .testTag("pin_digit_$label")
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
