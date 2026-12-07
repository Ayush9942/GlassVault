package com.example.security

import kotlin.math.log2

enum class StrengthLevel(val score: Int, val label: String) {
    VERY_WEAK(0, "Very Weak"),
    WEAK(1, "Weak"),
    FAIR(2, "Fair"),
    STRONG(3, "Strong"),
    EXCELLENT(4, "Excellent");

    companion object {
        fun fromScore(score: Int): StrengthLevel =
            entries.firstOrNull { it.score == score.coerceIn(0, 4) } ?: FAIR
    }
}

data class PasswordStrengthReport(
    val level: StrengthLevel,
    val entropyBits: Int,
    val hasLowercase: Boolean,
    val hasUppercase: Boolean,
    val hasDigits: Boolean,
    val hasSymbols: Boolean,
    val tip: String
)

object PasswordStrengthAnalyzer {

    private val commonWeakTokens = setOf(
        "password", "123456", "12345678", "qwerty", "admin", "letmein",
        "welcome", "111111", "000000", "abc123", "iloveyou", "pass123"
    )

    fun analyze(password: String): PasswordStrengthReport {
        if (password.isEmpty()) {
            return PasswordStrengthReport(
                level = StrengthLevel.VERY_WEAK,
                entropyBits = 0,
                hasLowercase = false,
                hasUppercase = false,
                hasDigits = false,
                hasSymbols = false,
                tip = "Enter or generate a password"
            )
        }

        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        var poolSize = 0
        if (hasLower) poolSize += 26
        if (hasUpper) poolSize += 26
        if (hasDigit) poolSize += 10
        if (hasSymbol) poolSize += 32

        val rawEntropy = if (poolSize > 0) (password.length * log2(poolSize.toDouble())).toInt() else 0
        val lower = password.lowercase()
        val containsCommon = commonWeakTokens.any { lower.contains(it) }
        val uniqueRatio = password.toSet().size.toFloat() / password.length.toFloat()

        val adjustedEntropy = when {
            containsCommon -> (rawEntropy * 0.35).toInt()
            uniqueRatio < 0.45f -> (rawEntropy * 0.6).toInt()
            else -> rawEntropy
        }

        val level = when {
            password.length < 6 || adjustedEntropy < 24 -> StrengthLevel.VERY_WEAK
            password.length < 8 || adjustedEntropy < 40 -> StrengthLevel.WEAK
            adjustedEntropy < 60 -> StrengthLevel.FAIR
            adjustedEntropy < 82 -> StrengthLevel.STRONG
            else -> StrengthLevel.EXCELLENT
        }

        val tip = when {
            containsCommon -> "Avoid common words or sequences"
            password.length < 10 -> "Use at least 12 characters for stronger protection"
            !hasSymbol && !hasDigit -> "Add numbers or symbols to increase entropy"
            level == StrengthLevel.STRONG -> "Great resistance against offline cracking"
            level == StrengthLevel.EXCELLENT -> "Maximum strength — ideal for critical accounts"
            else -> "Mix uppercase, numbers, and symbols"
        }

        return PasswordStrengthReport(
            level = level,
            entropyBits = adjustedEntropy,
            hasLowercase = hasLower,
            hasUppercase = hasUpper,
            hasDigits = hasDigit,
            hasSymbols = hasSymbol,
            tip = tip
        )
    }
}
