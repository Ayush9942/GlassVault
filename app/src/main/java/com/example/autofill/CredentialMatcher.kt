package com.example.autofill

import com.example.data.BrandLogo
import com.example.data.PasswordEntry

/**
 * Pure-Kotlin credential matching engine shared by Android AutofillService
 * and Android 14+ CredentialProviderService.
 *
 * Matches saved vault entries against calling app package names and website domains
 * with strict browser isolation so unrelated passwords are never suggested on
 * unrecognized web pages.
 */
object CredentialMatcher {

    val KNOWN_BROWSER_PACKAGES: Set<String> = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "org.mozilla.fenix",
        "org.mozilla.focus",
        "com.microsoft.emmx",
        "com.microsoft.emmx.beta",
        "com.brave.browser",
        "com.brave.browser_beta",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.gx",
        "com.sec.android.app.sbrowser",
        "com.sec.android.app.sbrowser.beta",
        "com.duckduckgo.mobile.android",
        "com.vivaldi.browser",
        "com.kiwibrowser.browser",
        "com.UCMobile.intl",
        "com.ecosia.android",
        "com.yandex.browser",
        "com.android.browser"
    )

    private val MULTI_PART_TLDS: Set<String> = setOf(
        "co.uk", "org.uk", "ac.uk", "gov.uk",
        "co.in", "net.in", "org.in", "ac.in", "gov.in",
        "com.au", "net.au", "org.au", "edu.au",
        "com.br", "net.br", "org.br",
        "co.jp", "ne.jp", "or.jp",
        "co.nz", "co.za", "com.mx", "com.sg", "com.tr", "com.hk"
    )

    private val GENERIC_PACKAGE_SEGMENTS: Set<String> = setOf(
        "com", "org", "net", "io", "app", "android", "mobile", "client",
        "official", "lite", "beta", "dev", "prod", "release", "free", "pro",
        "google", "apps", "ui", "main", "auth", "login"
    )

    private val PACKAGE_BRAND_HINTS: Map<String, BrandLogo> = mapOf(
        "com.google.android.gm" to BrandLogo.GMAIL,
        "com.google.android.gm.lite" to BrandLogo.GMAIL,
        "com.google.android.youtube" to BrandLogo.YOUTUBE,
        "com.instagram.android" to BrandLogo.INSTAGRAM,
        "com.whatsapp" to BrandLogo.WHATSAPP,
        "com.whatsapp.w4b" to BrandLogo.WHATSAPP,
        "org.telegram.messenger" to BrandLogo.TELEGRAM,
        "org.thunderdog.challegram" to BrandLogo.TELEGRAM,
        "com.github.android" to BrandLogo.GITHUB,
        "com.twitter.android" to BrandLogo.X_TWITTER,
        "com.facebook.katana" to BrandLogo.FACEBOOK,
        "com.facebook.lite" to BrandLogo.FACEBOOK,
        "com.discord" to BrandLogo.DISCORD,
        "com.spotify.music" to BrandLogo.SPOTIFY,
        "com.netflix.mediaclient" to BrandLogo.NETFLIX,
        "com.amazon.mShop.android.shopping" to BrandLogo.AMAZON,
        "in.amazon.mShop.android.shopping" to BrandLogo.AMAZON,
        "com.linkedin.android" to BrandLogo.LINKEDIN,
        "com.reddit.frontpage" to BrandLogo.REDDIT,
        "com.snapchat.android" to BrandLogo.SNAPCHAT,
        "com.zhiliaoapp.musically" to BrandLogo.TIKTOK,
        "com.ss.android.ugc.trill" to BrandLogo.TIKTOK,
        "com.paypal.android.p2pmobile" to BrandLogo.PAYPAL,
        "com.valvesoftware.android.steam.community" to BrandLogo.STEAM,
        "com.scee.psxandroid" to BrandLogo.PLAYSTATION,
        "com.dropbox.android" to BrandLogo.DROPBOX,
        "notion.id" to BrandLogo.NOTION,
        "com.openai.chatgpt" to BrandLogo.OPENAI,
        "com.figma.mirror" to BrandLogo.FIGMA,
        "com.pinterest" to BrandLogo.PINTEREST
    )

    fun isBrowserPackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        return KNOWN_BROWSER_PACKAGES.contains(packageName.trim())
    }

    /**
     * Extracts a normalized host from a URL, domain, or free-form context string.
     * Example: "https://www.Accounts.Google.com:443/signin" -> "accounts.google.com"
     */
    fun extractHost(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim().lowercase()
        if (trimmed.contains(" ") && !trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            // Try finding a URL/domain token inside free-form text
            val token = trimmed.split(Regex("\\s+")).firstOrNull { it.contains(".") } ?: return null
            return extractHost(token)
        }
        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("android://")
        val authority = withoutScheme
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringAfterLast("@")
        val host = authority.substringBefore(":").trimEnd('.')
        if (host.isBlank() || !host.contains(".") || host.startsWith(".")) return null
        return host.removePrefix("www.")
    }

    /**
     * Extracts the registrable domain (eTLD+1) from a host or URL.
     * Example: "mail.google.com" -> "google.com", "login.bank.co.uk" -> "bank.co.uk"
     */
    fun extractRegistrableDomain(raw: String?): String? {
        val host = extractHost(raw) ?: return null
        val parts = host.split(".").filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val lastTwo = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
        return if (parts.size >= 3 && MULTI_PART_TLDS.contains(lastTwo)) {
            "${parts[parts.size - 3]}.$lastTwo"
        } else {
            lastTwo
        }
    }

    /**
     * Matches vault entries against the requesting app package and/or web domain.
     * Returns matches ordered by confidence (highest first), then favorites and recency.
     */
    fun matchEntries(
        entries: List<PasswordEntry>,
        packageName: String?,
        webDomain: String?,
        appLabel: String? = null
    ): List<PasswordEntry> {
        val normalizedPackage = packageName?.trim().orEmpty()
        val isBrowser = isBrowserPackage(normalizedPackage)
        val requestHost = extractHost(webDomain)
        val requestDomain = extractRegistrableDomain(webDomain)

        // Never suggest unrelated credentials for a browser when no web domain was exposed
        if (isBrowser && requestHost == null && requestDomain == null) {
            return emptyList()
        }

        val packageTokens = if (!isBrowser && normalizedPackage.isNotEmpty()) {
            extractPackageKeywords(normalizedPackage)
        } else {
            emptySet()
        }
        val packageBrand = if (!isBrowser) PACKAGE_BRAND_HINTS[normalizedPackage] else null
        val normalizedAppLabel = appLabel?.trim()?.lowercase()?.takeIf { it.length >= 3 }

        val scored = entries.mapNotNull { entry ->
            val score = scoreEntry(
                entry = entry,
                normalizedPackage = normalizedPackage,
                isBrowser = isBrowser,
                requestHost = requestHost,
                requestDomain = requestDomain,
                packageTokens = packageTokens,
                packageBrand = packageBrand,
                normalizedAppLabel = normalizedAppLabel
            )
            if (score > 0) entry to score else null
        }

        return scored
            .sortedWith(
                compareByDescending<Pair<PasswordEntry, Int>> { it.second }
                    .thenByDescending { it.first.isFavorite }
                    .thenByDescending { it.first.updatedAt }
            )
            .map { it.first }
    }

    /**
     * Finds an existing saved entry that should be updated rather than duplicated
     * when the user saves credentials from Autofill or Credential Manager.
     */
    fun findDuplicateForUpdate(
        entries: List<PasswordEntry>,
        username: String,
        webDomain: String?,
        packageName: String?
    ): PasswordEntry? {
        val normalizedUser = username.trim().lowercase()
        val matched = matchEntries(
            entries = entries,
            packageName = packageName,
            webDomain = webDomain
        )
        if (matched.isEmpty()) return null
        return if (normalizedUser.isNotEmpty()) {
            matched.firstOrNull { it.username.trim().lowercase() == normalizedUser }
        } else {
            matched.firstOrNull()
        }
    }

    /**
     * Generates a clean, readable entry title for a save/update prompt.
     */
    fun suggestTitle(
        webDomain: String?,
        packageName: String?,
        appLabel: String? = null
    ): String {
        val domainHost = extractHost(webDomain)
        if (domainHost != null) {
            val detected = BrandLogo.detectFromText("", domainHost)
            if (detected != null) return detected.displayName
            val reg = extractRegistrableDomain(domainHost) ?: domainHost
            val primary = reg.substringBefore(".")
            if (primary.isNotBlank()) {
                return primary.replaceFirstChar { it.uppercase() }
            }
        }
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isNotEmpty() && !isBrowserPackage(pkg)) {
            PACKAGE_BRAND_HINTS[pkg]?.let { return it.displayName }
            if (!appLabel.isNullOrBlank()) return appLabel.trim()
            val token = extractPackageKeywords(pkg).firstOrNull()
            if (!token.isNullOrBlank()) {
                return token.replaceFirstChar { it.uppercase() }
            }
            return pkg
        }
        return appLabel?.trim()?.takeIf { it.isNotEmpty() } ?: "Saved Login"
    }

    private fun scoreEntry(
        entry: PasswordEntry,
        normalizedPackage: String,
        isBrowser: Boolean,
        requestHost: String?,
        requestDomain: String?,
        packageTokens: Set<String>,
        packageBrand: BrandLogo?,
        normalizedAppLabel: String?
    ): Int {
        var best = 0

        // 1. Exact Android app package match (non-browser apps)
        if (!isBrowser && normalizedPackage.isNotEmpty() &&
            entry.packageName.equals(normalizedPackage, ignoreCase = true)
        ) {
            best = maxOf(best, 100)
        }

        // 2. Website host / registrable domain match
        if (requestHost != null || requestDomain != null) {
            val entryHost = extractHost(entry.websiteOrContext)
            val entryDomain = extractRegistrableDomain(entry.websiteOrContext)
            if (requestHost != null && entryHost != null && requestHost == entryHost) {
                best = maxOf(best, 95)
            } else if (requestDomain != null && entryDomain != null && requestDomain == entryDomain) {
                best = maxOf(best, 85)
            } else if (requestDomain != null) {
                val brandFromDomain = BrandLogo.detectFromText("", requestHost ?: requestDomain)
                val primaryLabel = requestDomain.substringBefore(".")
                if (brandFromDomain != null && entry.resolvedBrandLogo == brandFromDomain) {
                    best = maxOf(best, 72)
                } else if (primaryLabel.length >= 3 &&
                    (entry.title.lowercase().contains(primaryLabel) ||
                        entry.websiteOrContext.lowercase().contains(primaryLabel))
                ) {
                    best = maxOf(best, 65)
                }
            }
        }

        // 3. Native app brand & package keyword matching
        if (!isBrowser && normalizedPackage.isNotEmpty()) {
            if (packageBrand != null && entry.resolvedBrandLogo == packageBrand) {
                best = maxOf(best, 78)
            }
            val entryTitleLower = entry.title.lowercase()
            val entrySiteLower = entry.websiteOrContext.lowercase()
            val entryHost = extractHost(entry.websiteOrContext)
            if (packageTokens.any { token ->
                    entryTitleLower == token ||
                        entryHost?.startsWith("$token.") == true ||
                        entrySiteLower.contains(token)
                }
            ) {
                best = maxOf(best, 70)
            } else if (normalizedAppLabel != null &&
                (entryTitleLower.contains(normalizedAppLabel) || normalizedAppLabel.contains(entryTitleLower).and(entryTitleLower.length >= 3))
            ) {
                best = maxOf(best, 62)
            }
        }

        return best
    }

    private fun extractPackageKeywords(packageName: String): Set<String> {
        return packageName.lowercase()
            .split(".")
            .filter { it.length >= 3 && it !in GENERIC_PACKAGE_SEGMENTS }
            .toSet()
    }
}
