package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BrandLogo
import com.example.data.PasswordCategory
import com.example.data.PasswordEntry
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Renders either the resolved popular app brand logo or falls back cleanly
 * to the category's GlassIconBadge.
 */
@Composable
fun PasswordEntryAvatar(
    entry: PasswordEntry,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    PasswordAvatar(
        brandLogo = entry.resolvedBrandLogo,
        fallbackCategory = entry.category,
        modifier = modifier,
        size = size
    )
}

@Composable
fun PasswordAvatar(
    brandLogo: BrandLogo?,
    fallbackCategory: PasswordCategory,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    if (brandLogo != null) {
        BrandLogoBadge(
            logo = brandLogo,
            modifier = modifier,
            size = size
        )
    } else {
        GlassIconBadge(
            icon = fallbackCategory.icon,
            tint = fallbackCategory.accentColor,
            contentDescription = fallbackCategory.displayName,
            modifier = modifier,
            size = size,
            iconSize = size * 0.48f
        )
    }
}

/**
 * Crisp offline vector-drawn popular app logo inside a rounded frosted container.
 * Uses pure Compose Canvas geometry for zero raster APK bloat.
 */
@Composable
fun BrandLogoBadge(
    logo: BrandLogo,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val tokens = LocalGlassTokens.current
    val cornerRadius = (size.value * 0.31f).dp
    val bgTint = logo.brandColor.copy(alpha = if (tokens.isDark) 0.16f else 0.12f)
    val borderTint = logo.brandColor.copy(alpha = if (tokens.isDark) 0.30f else 0.24f)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgTint)
            .border(1.dp, borderTint, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        when (logo) {
            BrandLogo.GOOGLE -> GoogleMark(Modifier.size(size * 0.56f))
            BrandLogo.GMAIL -> GmailMark(Modifier.size(size * 0.58f))
            BrandLogo.YOUTUBE -> YouTubeMark(Modifier.size(size * 0.58f))
            BrandLogo.INSTAGRAM -> InstagramMark(Modifier.size(size * 0.56f))
            BrandLogo.WHATSAPP -> WhatsAppMark(Modifier.size(size * 0.56f))
            BrandLogo.TELEGRAM -> TelegramMark(Modifier.size(size * 0.56f))
            BrandLogo.MICROSOFT -> MicrosoftMark(Modifier.size(size * 0.52f))
            BrandLogo.SPOTIFY -> SpotifyMark(Modifier.size(size * 0.56f))
            BrandLogo.NETFLIX -> BrandMonogram("N", Color(0xFFE50914), size)
            BrandLogo.FACEBOOK -> BrandMonogram("f", Color(0xFF1877F2), size)
            BrandLogo.X_TWITTER -> XTwitterMark(
                color = if (tokens.isDark) Color(0xFFF2F4F7) else Color(0xFF14171C),
                modifier = Modifier.size(size * 0.50f)
            )
            BrandLogo.GITHUB -> GitHubMark(
                color = if (tokens.isDark) Color(0xFFF2F4F7) else Color(0xFF1B1F24),
                modifier = Modifier.size(size * 0.56f)
            )
            BrandLogo.DISCORD -> DiscordMark(Modifier.size(size * 0.58f))
            BrandLogo.AMAZON -> AmazonMark(
                textColor = if (tokens.isDark) Color(0xFFF2F4F7) else Color(0xFF14171C),
                size = size
            )
            BrandLogo.APPLE -> AppleMark(
                color = if (tokens.isDark) Color(0xFFF2F4F7) else Color(0xFF1A1D22),
                modifier = Modifier.size(size * 0.54f)
            )
            BrandLogo.LINKEDIN -> BrandMonogram("in", Color(0xFF0A66C2), size, scale = 0.42f)
            BrandLogo.REDDIT -> RedditMark(Modifier.size(size * 0.58f))
            BrandLogo.SNAPCHAT -> SnapchatMark(Modifier.size(size * 0.56f))
            BrandLogo.TIKTOK -> TikTokMark(Modifier.size(size * 0.54f))
            BrandLogo.PAYPAL -> PayPalMark(size)
            BrandLogo.STRIPE -> BrandMonogram("S", Color(0xFF635BFF), size)
            BrandLogo.STEAM -> SteamMark(
                color = if (tokens.isDark) Color(0xFFC5D5E8) else Color(0xFF1B3A5C),
                modifier = Modifier.size(size * 0.56f)
            )
            BrandLogo.PLAYSTATION -> BrandMonogram("PS", Color(0xFF006FCD), size, scale = 0.36f)
            BrandLogo.DROPBOX -> DropboxMark(Modifier.size(size * 0.58f))
            BrandLogo.NOTION -> NotionMark(
                color = if (tokens.isDark) Color(0xFFF2F4F7) else Color(0xFF14171C),
                size = size
            )
            BrandLogo.OPENAI -> OpenAIMark(Modifier.size(size * 0.56f))
            BrandLogo.FIGMA -> FigmaMark(Modifier.size(size * 0.56f))
            BrandLogo.PINTEREST -> BrandMonogram("P", Color(0xFFE60023), size)
        }
    }
}

@Composable
private fun BrandMonogram(
    text: String,
    color: Color,
    badgeSize: Dp,
    scale: Float = 0.50f
) {
    Text(
        text = text,
        color = color,
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = (badgeSize.value * scale).sp
    )
}

@Composable
private fun GoogleMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.21f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 135f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue right arc + horizontal bar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -6f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.2f, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun GmailMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.17f
        val topY = h * 0.24f
        val botY = h * 0.78f
        val leftX = w * 0.14f
        val rightX = w * 0.86f
        val midX = w * 0.50f
        val midY = h * 0.54f

        // Left vertical pillar (Blue)
        drawLine(Color(0xFF4285F4), Offset(leftX, botY), Offset(leftX, topY), stroke, StrokeCap.Round)
        // Right vertical pillar (Green)
        drawLine(Color(0xFF34A853), Offset(rightX, botY), Offset(rightX, topY), stroke, StrokeCap.Round)
        // Left diagonal (Red)
        drawLine(Color(0xFFEA4335), Offset(leftX, topY), Offset(midX, midY), stroke, StrokeCap.Round)
        // Right diagonal (Yellow-Red)
        drawLine(Color(0xFFFBBC05), Offset(rightX, topY), Offset(midX, midY), stroke, StrokeCap.Round)
        // Center crimson accent V
        drawLine(Color(0xFFC5221F), Offset(leftX, topY), Offset(midX, midY), stroke * 0.72f, StrokeCap.Round)
    }
}

@Composable
private fun YouTubeMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = Color(0xFFFF0000),
            topLeft = Offset(0f, h * 0.16f),
            size = Size(w, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        val triangle = Path().apply {
            moveTo(w * 0.41f, h * 0.35f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.41f, h * 0.65f)
            close()
        }
        drawPath(triangle, color = Color.White)
    }
}

@Composable
private fun InstagramMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.10f
        val gradient = Brush.linearGradient(
            colors = listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF))
        )
        drawRoundRect(
            brush = gradient,
            topLeft = Offset(stroke, stroke),
            size = Size(w - stroke * 2, h - stroke * 2),
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            brush = gradient,
            radius = w * 0.20f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = Color(0xFFDD2A7B),
            radius = w * 0.06f,
            center = Offset(w * 0.73f, h * 0.27f)
        )
    }
}

@Composable
private fun WhatsAppMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f
        val green = Color(0xFF25D366)
        drawCircle(
            color = green,
            radius = w * 0.40f,
            center = Offset(w * 0.52f, h * 0.48f),
            style = Stroke(width = stroke)
        )
        val tail = Path().apply {
            moveTo(w * 0.24f, h * 0.72f)
            lineTo(w * 0.12f, h * 0.90f)
            lineTo(w * 0.34f, h * 0.82f)
            close()
        }
        drawPath(tail, color = green)
        // Phone handset curve inside
        drawArc(
            color = green,
            startAngle = 35f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.30f),
            size = Size(w * 0.36f, h * 0.36f),
            style = Stroke(width = stroke * 0.95f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun TelegramMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val plane = Path().apply {
            moveTo(w * 0.90f, h * 0.16f)
            lineTo(w * 0.10f, h * 0.48f)
            lineTo(w * 0.42f, h * 0.58f)
            lineTo(w * 0.76f, h * 0.32f)
            lineTo(w * 0.50f, h * 0.64f)
            lineTo(w * 0.74f, h * 0.84f)
            close()
        }
        drawPath(plane, color = Color(0xFF26A5E4))
    }
}

@Composable
private fun MicrosoftMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gap = size.width * 0.08f
        val cell = (size.width - gap) / 2f
        drawRect(Color(0xFFF25022), Offset(0f, 0f), Size(cell, cell))
        drawRect(Color(0xFF7FBA00), Offset(cell + gap, 0f), Size(cell, cell))
        drawRect(Color(0xFF00A4EF), Offset(0f, cell + gap), Size(cell, cell))
        drawRect(Color(0xFFFFB900), Offset(cell + gap, cell + gap), Size(cell, cell))
    }
}

@Composable
private fun SpotifyMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val green = Color(0xFF1DB954)
        drawCircle(color = green, radius = w * 0.46f)
        val waveColor = Color(0xFF101412)
        listOf(
            Triple(0.30f, 0.44f, 0.10f),
            Triple(0.45f, 0.36f, 0.085f),
            Triple(0.59f, 0.28f, 0.075f)
        ).forEach { (yFrac, halfSpan, thickness) ->
            val path = Path().apply {
                moveTo(w * (0.50f - halfSpan), h * (yFrac + 0.04f))
                quadraticTo(w * 0.50f, h * (yFrac - 0.07f), w * (0.50f + halfSpan), h * (yFrac + 0.05f))
            }
            drawPath(
                path = path,
                color = waveColor,
                style = Stroke(width = w * thickness, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun XTwitterMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val thick = w * 0.16f
        val thin = w * 0.11f
        drawLine(color, Offset(w * 0.16f, h * 0.14f), Offset(w * 0.84f, h * 0.86f), thick, StrokeCap.Round)
        drawLine(color, Offset(w * 0.82f, h * 0.14f), Offset(w * 0.18f, h * 0.86f), thin, StrokeCap.Round)
    }
}

@Composable
private fun GitHubMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Stylized cat silhouette head + ears
        drawCircle(color = color, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.56f))
        val leftEar = Path().apply {
            moveTo(w * 0.22f, h * 0.44f)
            lineTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.44f, h * 0.30f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.16f)
            lineTo(w * 0.56f, h * 0.30f)
            close()
        }
        drawPath(leftEar, color = color)
        drawPath(rightEar, color = color)
        // Code eyes cutout
        val eyeColor = if (color.red > 0.5f) Color(0xFF181B20) else Color.White
        drawCircle(eyeColor, radius = w * 0.06f, center = Offset(w * 0.38f, h * 0.56f))
        drawCircle(eyeColor, radius = w * 0.06f, center = Offset(w * 0.62f, h * 0.56f))
    }
}

@Composable
private fun DiscordMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val blurple = Color(0xFF5865F2)
        drawRoundRect(
            color = blurple,
            topLeft = Offset(w * 0.08f, h * 0.20f),
            size = Size(w * 0.84f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
        )
        drawCircle(Color.White, radius = w * 0.10f, center = Offset(w * 0.35f, h * 0.50f))
        drawCircle(Color.White, radius = w * 0.10f, center = Offset(w * 0.65f, h * 0.50f))
    }
}

@Composable
private fun AmazonMark(textColor: Color, size: Dp) {
    Box(modifier = Modifier.size(size * 0.62f), contentAlignment = Alignment.Center) {
        Text(
            text = "a",
            color = textColor,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.46f).sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val smile = Path().apply {
                moveTo(w * 0.16f, h * 0.78f)
                quadraticTo(w * 0.50f, h * 0.96f, w * 0.84f, h * 0.76f)
            }
            drawPath(
                path = smile,
                color = Color(0xFFFF9900),
                style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun AppleMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Two overlapping lobes + leaf
        drawCircle(color, radius = w * 0.26f, center = Offset(w * 0.38f, h * 0.58f))
        drawCircle(color, radius = w * 0.26f, center = Offset(w * 0.62f, h * 0.58f))
        drawOval(
            color = color,
            topLeft = Offset(w * 0.22f, h * 0.40f),
            size = Size(w * 0.56f, h * 0.44f)
        )
        // Leaf stem
        drawOval(
            color = color,
            topLeft = Offset(w * 0.48f, h * 0.12f),
            size = Size(w * 0.18f, h * 0.22f)
        )
    }
}

@Composable
private fun RedditMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val orange = Color(0xFFFF4500)
        drawCircle(color = orange, radius = w * 0.44f)
        drawOval(
            color = Color.White,
            topLeft = Offset(w * 0.20f, h * 0.36f),
            size = Size(w * 0.60f, h * 0.42f)
        )
        drawCircle(orange, radius = w * 0.06f, center = Offset(w * 0.38f, h * 0.54f))
        drawCircle(orange, radius = w * 0.06f, center = Offset(w * 0.62f, h * 0.54f))
        drawLine(Color.White, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.62f, h * 0.18f), w * 0.06f, StrokeCap.Round)
        drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.66f, h * 0.18f))
    }
}

@Composable
private fun SnapchatMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val yellow = Color(0xFFE6C800)
        drawCircle(color = yellow, radius = w * 0.26f, center = Offset(w * 0.50f, h * 0.38f))
        drawRoundRect(
            color = yellow,
            topLeft = Offset(w * 0.24f, h * 0.38f),
            size = Size(w * 0.52f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
    }
}

@Composable
private fun TikTokMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.13f
        // Cyan offset
        drawLine(Color(0xFF25F4EE), Offset(w * 0.54f, h * 0.16f), Offset(w * 0.54f, h * 0.70f), stroke, StrokeCap.Round)
        drawCircle(Color(0xFF25F4EE), radius = w * 0.17f, center = Offset(w * 0.38f, h * 0.70f), style = Stroke(stroke))
        // Magenta overlay
        drawLine(Color(0xFFFE2C55), Offset(w * 0.58f, h * 0.20f), Offset(w * 0.58f, h * 0.74f), stroke, StrokeCap.Round)
        drawArc(
            color = Color(0xFFFE2C55),
            startAngle = 90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.56f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.30f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawCircle(Color(0xFFFE2C55), radius = w * 0.17f, center = Offset(w * 0.42f, h * 0.74f), style = Stroke(stroke))
    }
}

@Composable
private fun PayPalMark(size: Dp) {
    Box(contentAlignment = Alignment.Center) {
        Text(
            text = "P",
            color = Color(0xFF003087),
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.48f).sp,
            modifier = Modifier.padding(end = 5.dp, bottom = 3.dp)
        )
        Text(
            text = "P",
            color = Color(0xFF009CDE),
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.44f).sp,
            modifier = Modifier.padding(start = 5.dp, top = 3.dp)
        )
    }
}

@Composable
private fun SteamMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.10f
        drawCircle(color, radius = w * 0.42f, style = Stroke(stroke))
        drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.62f, h * 0.38f))
        drawCircle(color, radius = w * 0.10f, center = Offset(w * 0.38f, h * 0.64f))
        drawLine(color, Offset(w * 0.38f, h * 0.64f), Offset(w * 0.62f, h * 0.38f), stroke, StrokeCap.Round)
    }
}

@Composable
private fun DropboxMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val blue = Color(0xFF0061FF)
        fun diamond(cx: Float, cy: Float) {
            val path = Path().apply {
                moveTo(cx, cy - h * 0.18f)
                lineTo(cx + w * 0.24f, cy)
                lineTo(cx, cy + h * 0.18f)
                lineTo(cx - w * 0.24f, cy)
                close()
            }
            drawPath(path, color = blue)
        }
        diamond(w * 0.28f, h * 0.34f)
        diamond(w * 0.72f, h * 0.34f)
        diamond(w * 0.28f, h * 0.66f)
        diamond(w * 0.72f, h * 0.66f)
    }
}

@Composable
private fun NotionMark(color: Color, size: Dp) {
    Box(
        modifier = Modifier
            .size(size * 0.56f)
            .border(1.5.dp, color, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "N",
            color = color,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp
        )
    }
}

@Composable
private fun OpenAIMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        val emerald = Color(0xFF10A37F)
        val cx = w * 0.50f
        val cy = h * 0.50f
        val r = w * 0.22f
        val offsets = listOf(
            Offset(cx, cy - r * 0.9f),
            Offset(cx + r * 0.8f, cy - r * 0.45f),
            Offset(cx + r * 0.8f, cy + r * 0.45f),
            Offset(cx, cy + r * 0.9f),
            Offset(cx - r * 0.8f, cy + r * 0.45f),
            Offset(cx - r * 0.8f, cy - r * 0.45f)
        )
        offsets.forEach { center ->
            drawCircle(
                color = emerald,
                radius = r * 0.72f,
                center = center,
                style = Stroke(width = stroke, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun FigmaMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = h / 6f
        val leftX = w * 0.37f
        val rightX = w * 0.63f
        drawCircle(Color(0xFFF24E1E), r, Offset(leftX, r * 1.2f))
        drawCircle(Color(0xFFFF7262), r, Offset(rightX, r * 1.2f))
        drawCircle(Color(0xFFA259FF), r, Offset(leftX, r * 3.0f))
        drawCircle(Color(0xFF1ABCFE), r, Offset(rightX, r * 3.0f))
        drawCircle(Color(0xFF0ACF83), r, Offset(leftX, r * 4.8f))
    }
}
