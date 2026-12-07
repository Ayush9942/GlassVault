package com.example.security

import java.security.SecureRandom

enum class GeneratorMode(val label: String) {
    PASSWORD("Password"),
    PASSPHRASE("Passphrase"),
    PIN("PIN")
}

data class GeneratorConfig(
    val mode: GeneratorMode = GeneratorMode.PASSWORD,
    val length: Int = 16,
    val includeUppercase: Boolean = true,
    val includeLowercase: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSymbols: Boolean = true,
    val excludeAmbiguous: Boolean = true,
    val wordCount: Int = 4,
    val passphraseSeparator: String = "-",
    val capitalizeWords: Boolean = true,
    val appendNumberToPassphrase: Boolean = true,
    val pinLength: Int = 6
)

object PasswordGenerator {
    private val random = SecureRandom()

    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val UPPER_CLEAN = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val LOWER_CLEAN = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGITS = "0123456789"
    private const val DIGITS_CLEAN = "23456789"
    private const val SYMBOLS = "!@#\$%^&*()-_=+[]{}?"

    private val wordList = listOf(
        "alpine", "amber", "anchor", "aurora", "breeze", "canyon", "cedar", "cipher",
        "cobalt", "comet", "coral", "crystal", "delta", "drift", "eclipse", "ember",
        "falcon", "fjord", "flint", "frost", "glacier", "granite", "harbor", "horizon",
        "indigo", "island", "ivory", "jasper", "kelp", "lagoon", "lantern", "lumen",
        "marble", "meadow", "meteor", "mist", "nebula", "nordic", "obsidian", "ocean",
        "onyx", "orbit", "orchid", "osprey", "pebble", "phoenix", "pine", "prism",
        "quartz", "quiver", "raven", "reef", "ridge", "river", "saffron", "sapphire",
        "shadow", "sierra", "silver", "solstice", "spark", "spruce", "stellar", "summit",
        "tempest", "thistle", "timber", "topaz", "tundra", "umbra", "valley", "velvet",
        "veridian", "vortex", "willow", "zephyr"
    )

    fun generate(config: GeneratorConfig): String = when (config.mode) {
        GeneratorMode.PASSWORD -> generatePassword(config)
        GeneratorMode.PASSPHRASE -> generatePassphrase(config)
        GeneratorMode.PIN -> generatePin(config.pinLength)
    }

    private fun generatePassword(config: GeneratorConfig): String {
        val buckets = mutableListOf<String>()
        if (config.includeUppercase) buckets += if (config.excludeAmbiguous) UPPER_CLEAN else UPPER
        if (config.includeLowercase) buckets += if (config.excludeAmbiguous) LOWER_CLEAN else LOWER
        if (config.includeDigits) buckets += if (config.excludeAmbiguous) DIGITS_CLEAN else DIGITS
        if (config.includeSymbols) buckets += SYMBOLS

        if (buckets.isEmpty()) {
            buckets += LOWER_CLEAN
            buckets += DIGITS_CLEAN
        }

        val length = config.length.coerceIn(8, 48)
        val combinedPool = buckets.joinToString("")
        val chars = mutableListOf<Char>()

        // Guarantee at least one character from each enabled bucket
        buckets.forEach { bucket ->
            if (chars.size < length) {
                chars += bucket[random.nextInt(bucket.length)]
            }
        }
        while (chars.size < length) {
            chars += combinedPool[random.nextInt(combinedPool.length)]
        }

        // Cryptographically shuffle via Fisher-Yates
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return chars.joinToString("")
    }

    private fun generatePassphrase(config: GeneratorConfig): String {
        val count = config.wordCount.coerceIn(3, 7)
        val words = List(count) {
            val word = wordList[random.nextInt(wordList.size)]
            if (config.capitalizeWords) word.replaceFirstChar { it.uppercase() } else word
        }.toMutableList()

        if (config.appendNumberToPassphrase) {
            val num = 10 + random.nextInt(90)
            val targetIdx = random.nextInt(words.size)
            words[targetIdx] = "${words[targetIdx]}$num"
        }

        return words.joinToString(config.passphraseSeparator)
    }

    private fun generatePin(length: Int): String {
        val safeLen = length.coerceIn(4, 12)
        return buildString(safeLen) {
            repeat(safeLen) {
                append(DIGITS[random.nextInt(DIGITS.length)])
            }
        }
    }
}
