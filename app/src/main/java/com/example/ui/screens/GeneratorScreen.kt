package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.GeneratorConfig
import com.example.security.GeneratorMode
import com.example.security.PasswordStrengthAnalyzer
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDivider
import com.example.ui.components.PasswordStrengthBar
import com.example.ui.components.StyledPasswordText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

@Composable
fun GeneratorScreen(
    config: GeneratorConfig,
    generatedPassword: String,
    onConfigChange: ((GeneratorConfig) -> GeneratorConfig) -> Unit,
    onRegenerate: () -> Unit,
    onCopyPassword: (String) -> Unit,
    onSaveToVault: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val report = remember(generatedPassword) { PasswordStrengthAnalyzer.analyze(generatedPassword) }
    val tokens = LocalGlassTokens.current
    var spinDegrees by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = spinDegrees,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "regen_spin"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Column {
                Text(
                    text = "Password Generator",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Cryptographically random · Generated 100% offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Mode Selector Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GeneratorMode.entries.forEach { mode ->
                    val selected = config.mode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onConfigChange { it.copy(mode = mode) } },
                        label = {
                            Text(
                                text = mode.label,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = tokens.cardFillStart,
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(
                                alpha = if (tokens.isDark) 0.30f else 0.18f
                            ),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("generator_mode_${mode.name.lowercase()}")
                    )
                }
            }

            // Output Glass Showcase Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                accentTint = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            StyledPasswordText(
                                password = generatedPassword,
                                fontSize = 21.sp,
                                modifier = Modifier.testTag("generated_password_text")
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                spinDegrees += 360f
                                onRegenerate()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("regenerate_password_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Regenerate password",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.rotate(animatedRotation)
                            )
                        }
                    }

                    PasswordStrengthBar(
                        level = report.level,
                        entropyBits = report.entropyBits,
                        tip = report.tip
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onCopyPassword(generatedPassword) },
                            shape = RoundedCornerShape(15.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generator_copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }

                        Button(
                            onClick = { onSaveToVault(generatedPassword) },
                            shape = RoundedCornerShape(15.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generator_save_to_vault_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to Vault")
                        }
                    }
                }
            }

            // Customization Controls Glass Card
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (config.mode) {
                        GeneratorMode.PASSWORD -> {
                            SliderControlRow(
                                label = "Length",
                                valueLabel = "${config.length} chars",
                                value = config.length.toFloat(),
                                valueRange = 8f..40f,
                                onValueChange = { v -> onConfigChange { it.copy(length = v.roundToInt()) } }
                            )
                            GlassDivider()
                            OptionToggleRow(
                                title = "Uppercase Letters",
                                subtitle = "A – Z",
                                checked = config.includeUppercase,
                                onCheckedChange = { checked ->
                                    onConfigChange { it.copy(includeUppercase = checked) }
                                }
                            )
                            OptionToggleRow(
                                title = "Lowercase Letters",
                                subtitle = "a – z",
                                checked = config.includeLowercase,
                                onCheckedChange = { checked ->
                                    onConfigChange { it.copy(includeLowercase = checked) }
                                }
                            )
                            OptionToggleRow(
                                title = "Numbers",
                                subtitle = "0 – 9",
                                checked = config.includeDigits,
                                onCheckedChange = { checked ->
                                    onConfigChange { it.copy(includeDigits = checked) }
                                }
                            )
                            OptionToggleRow(
                                title = "Special Symbols",
                                subtitle = "!@#\$%^&*()-_=+",
                                checked = config.includeSymbols,
                                onCheckedChange = { checked ->
                                    onConfigChange { it.copy(includeSymbols = checked) }
                                }
                            )
                            GlassDivider()
                            OptionToggleRow(
                                title = "Avoid Ambiguous Characters",
                                subtitle = "Excludes 0, O, 1, l, I for easier typing",
                                checked = config.excludeAmbiguous,
                                onCheckedChange = { checked ->
                                    onConfigChange { it.copy(excludeAmbiguous = checked) }
                                }
                            )
                        }

                        GeneratorMode.PASSPHRASE -> {
                            SliderControlRow(
                                label = "Words",
                                valueLabel = "${config.wordCount} words",
                                value = config.wordCount.toFloat(),
                                valueRange = 3f..7f,
                                onValueChange = { v -> onConfigChange { it.copy(wordCount = v.roundToInt()) } }
                            )
                            GlassDivider()
                            Text(
                                text = "Word Separator",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("-" to "Hyphen", "_" to "Underscore", "." to "Dot", " " to "Space").forEach { (sep, name) ->
                                    FilterChip(
                                        selected = config.passphraseSeparator == sep,
                                        onClick = { onConfigChange { it.copy(passphraseSeparator = sep) } },
                                        label = { Text(name) },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            OptionToggleRow(
                                title = "Capitalize Words",
                                subtitle = "e.g. Alpine-Quartz-Orbit",
                                checked = config.capitalizeWords,
                                onCheckedChange = { checked ->
                                    onConfigChange { it.copy(capitalizeWords = checked) }
                                }
                            )
                            OptionToggleRow(
                                title = "Include Number",
                                subtitle = "Adds a random 2-digit number for extra entropy",
                                checked = config.appendNumberToPassphrase,
                                onCheckedChange = { checked ->
                                    onConfigChange { it.copy(appendNumberToPassphrase = checked) }
                                }
                            )
                        }

                        GeneratorMode.PIN -> {
                            SliderControlRow(
                                label = "PIN Digits",
                                valueLabel = "${config.pinLength} digits",
                                value = config.pinLength.toFloat(),
                                valueRange = 4f..12f,
                                onValueChange = { v -> onConfigChange { it.copy(pinLength = v.roundToInt()) } }
                            )
                            Text(
                                text = "Ideal for bank cards, device passcodes, door locks, and numeric safes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OptionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
