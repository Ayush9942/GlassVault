package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.GeneratorConfig
import com.example.security.GeneratorMode
import com.example.security.PasswordGenerator
import com.example.security.PasswordStrengthAnalyzer
import com.example.security.StrengthLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("GlassVault", appName)
    }

    @Test
    fun `password generator produces requested length and mode`() {
        val strong = PasswordGenerator.generate(GeneratorConfig(mode = GeneratorMode.PASSWORD, length = 20))
        assertEquals(20, strong.length)
        assertTrue(PasswordStrengthAnalyzer.analyze(strong).level.score >= StrengthLevel.STRONG.score)

        val pin = PasswordGenerator.generate(GeneratorConfig(mode = GeneratorMode.PIN, pinLength = 6))
        assertEquals(6, pin.length)
        assertTrue(pin.all { it.isDigit() })
    }

    @Test
    fun `strength analyzer detects weak common passwords`() {
        val weak = PasswordStrengthAnalyzer.analyze("password123")
        assertTrue(weak.level.score <= StrengthLevel.WEAK.score)
    }
}
