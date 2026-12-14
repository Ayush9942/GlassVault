package com.example.data

import androidx.compose.ui.graphics.Color

/**
 * Built-in catalog of popular app & service logos with offline brand matching.
 * Supports explicit selection, automatic matching ("AUTO"), or category fallback ("NONE").
 */
enum class BrandLogo(
    val id: String,
    val displayName: String,
    val brandColor: Color,
    val keywords: List<String>
) {
    GOOGLE("GOOGLE", "Google", Color(0xFF4285F4), listOf("google", "gpay", "google.com")),
    GMAIL("GMAIL", "Gmail", Color(0xFFEA4335), listOf("gmail", "google mail", "mail.google")),
    YOUTUBE("YOUTUBE", "YouTube", Color(0xFFFF0000), listOf("youtube", "youtu.be", "yt")),
    INSTAGRAM("INSTAGRAM", "Instagram", Color(0xFFE1306C), listOf("instagram", "insta")),
    WHATSAPP("WHATSAPP", "WhatsApp", Color(0xFF25D366), listOf("whatsapp")),
    TELEGRAM("TELEGRAM", "Telegram", Color(0xFF26A5E4), listOf("telegram", "t.me")),
    GITHUB("GITHUB", "GitHub", Color(0xFF6E7681), listOf("github")),
    X_TWITTER("X_TWITTER", "X / Twitter", Color(0xFF8B949E), listOf("twitter", "x.com")),
    FACEBOOK("FACEBOOK", "Facebook", Color(0xFF1877F2), listOf("facebook", "fb.com", "meta")),
    DISCORD("DISCORD", "Discord", Color(0xFF5865F2), listOf("discord")),
    SPOTIFY("SPOTIFY", "Spotify", Color(0xFF1DB954), listOf("spotify")),
    NETFLIX("NETFLIX", "Netflix", Color(0xFFE50914), listOf("netflix")),
    AMAZON("AMAZON", "Amazon", Color(0xFFFF9900), listOf("amazon", "aws", "prime")),
    APPLE("APPLE", "Apple", Color(0xFF8E96A0), listOf("apple", "icloud")),
    MICROSOFT("MICROSOFT", "Microsoft", Color(0xFF00A4EF), listOf("microsoft", "outlook", "hotmail", "live.com", "office", "xbox")),
    LINKEDIN("LINKEDIN", "LinkedIn", Color(0xFF0A66C2), listOf("linkedin")),
    REDDIT("REDDIT", "Reddit", Color(0xFFFF4500), listOf("reddit")),
    SNAPCHAT("SNAPCHAT", "Snapchat", Color(0xFFD6B800), listOf("snapchat")),
    TIKTOK("TIKTOK", "TikTok", Color(0xFFFE2C55), listOf("tiktok")),
    PAYPAL("PAYPAL", "PayPal", Color(0xFF0070BA), listOf("paypal")),
    STRIPE("STRIPE", "Stripe", Color(0xFF635BFF), listOf("stripe")),
    STEAM("STEAM", "Steam", Color(0xFF4C6B8A), listOf("steam", "steampowered")),
    PLAYSTATION("PLAYSTATION", "PlayStation", Color(0xFF006FCD), listOf("playstation", "psn")),
    DROPBOX("DROPBOX", "Dropbox", Color(0xFF0061FF), listOf("dropbox")),
    NOTION("NOTION", "Notion", Color(0xFF7D8590), listOf("notion")),
    OPENAI("OPENAI", "ChatGPT", Color(0xFF10A37F), listOf("openai", "chatgpt")),
    FIGMA("FIGMA", "Figma", Color(0xFFA259FF), listOf("figma")),
    PINTEREST("PINTEREST", "Pinterest", Color(0xFFE60023), listOf("pinterest"));

    companion object {
        const val AUTO = "AUTO"
        const val NONE = "NONE"

        fun fromId(id: String?): BrandLogo? {
            if (id.isNullOrBlank() || id == AUTO || id == NONE) return null
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
        }

        /**
         * Detects a matching popular brand logo from title and website/context.
         * Checks Gmail before Google so "Gmail" always gets the Gmail logo.
         */
        fun detectFromText(title: String, websiteOrContext: String = ""): BrandLogo? {
            val haystack = "$title $websiteOrContext".lowercase()
            if (haystack.isBlank()) return null

            // Check Gmail explicitly before Google
            if (GMAIL.keywords.any { haystack.contains(it) }) return GMAIL

            return entries.firstOrNull { logo ->
                logo != GMAIL && logo.keywords.any { keyword ->
                    if (keyword.length <= 2) {
                        Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(haystack)
                    } else {
                        haystack.contains(keyword)
                    }
                }
            }
        }

        /**
         * Resolves which brand logo should be rendered for a password entry.
         */
        fun resolve(brandLogoId: String?, title: String, websiteOrContext: String = ""): BrandLogo? {
            return when {
                brandLogoId == NONE -> null
                brandLogoId.isNullOrBlank() || brandLogoId == AUTO -> detectFromText(title, websiteOrContext)
                else -> fromId(brandLogoId) ?: detectFromText(title, websiteOrContext)
            }
        }
    }
}
