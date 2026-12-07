package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.StrengthLevel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.StrengthExcellentColor
import com.example.ui.theme.StrengthFairColor
import com.example.ui.theme.StrengthStrongColor
import com.example.ui.theme.StrengthVeryWeakColor
import com.example.ui.theme.StrengthWeakColor

/**
 * Clean, plain background behind subtle frosted glass Material 3 surfaces.
 */
@Composable
fun GlassAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.backdropColor),
        content = content
    )
}

/**
 * Clean frosted glass card with subtle translucent fill and hairline border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val fillColors = if (elevated) {
        listOf(tokens.cardFillElevatedStart, tokens.cardFillElevatedEnd)
    } else if (accentTint != null) {
        listOf(
            accentTint.copy(alpha = if (tokens.isDark) 0.10f else 0.08f),
            tokens.cardFillEnd
        )
    } else {
        listOf(tokens.cardFillStart, tokens.cardFillEnd)
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentTint?.copy(alpha = 0.28f) ?: tokens.borderHighlight,
            tokens.borderSubtle
        )
    )

    val interactiveModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(fillColors))
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(interactiveModifier),
        content = content
    )
}

@Composable
fun GlassIconBadge(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 21.dp
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = if (tokens.isDark) 0.14f else 0.11f))
            .border(
                width = 1.dp,
                color = tint.copy(alpha = if (tokens.isDark) 0.22f else 0.18f),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassStatusPill(
    text: String,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = if (tokens.isDark) 0.18f else 0.14f))
            .border(1.dp, tint.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val tokens = LocalGlassTokens.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = tokens.borderSubtle
    )
}

/**
 * Renders passwords in JetBrains Mono with syntax-like color differentiation
 * between letters, digits, and symbols for zero-ambiguity readability.
 */
@Composable
fun StyledPasswordText(
    password: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    maxLines: Int = Int.MAX_VALUE
) {
    val tokens = LocalGlassTokens.current
    val letterColor = MaterialTheme.colorScheme.onSurface
    val annotated = buildAnnotatedString {
        password.forEach { ch ->
            val color = when {
                ch.isDigit() -> tokens.digitHighlight
                !ch.isLetterOrDigit() -> tokens.symbolHighlight
                else -> letterColor
            }
            withStyle(SpanStyle(color = color)) {
                append(ch)
            }
        }
    }
    Text(
        text = annotated,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = fontSize,
        lineHeight = (fontSize.value + 7f).sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

fun StrengthLevel.color(): Color = when (this) {
    StrengthLevel.VERY_WEAK -> StrengthVeryWeakColor
    StrengthLevel.WEAK -> StrengthWeakColor
    StrengthLevel.FAIR -> StrengthFairColor
    StrengthLevel.STRONG -> StrengthStrongColor
    StrengthLevel.EXCELLENT -> StrengthExcellentColor
}

@Composable
fun PasswordStrengthBar(
    level: StrengthLevel,
    entropyBits: Int? = null,
    tip: String? = null,
    modifier: Modifier = Modifier
) {
    val activeColor by animateColorAsState(
        targetValue = level.color(),
        animationSpec = tween(260),
        label = "strength_color"
    )
    val tokens = LocalGlassTokens.current
    val filledSegments = (level.score + 1).coerceIn(1, 5)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Strength: ${level.label}",
                style = MaterialTheme.typography.labelMedium,
                color = activeColor,
                fontWeight = FontWeight.SemiBold
            )
            if (entropyBits != null && entropyBits > 0) {
                Text(
                    text = "$entropyBits-bit entropy",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(5) { idx ->
                val isFilled = idx < filledSegments
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (isFilled) activeColor
                            else tokens.borderSubtle.copy(alpha = if (tokens.isDark) 0.16f else 0.35f)
                        )
                )
            }
        }
        if (!tip.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
