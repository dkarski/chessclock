package dev.dkarski.chessclock.ui

import dev.dkarski.chessclock.AppConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationTest {
    // behavior: navigation.home
    @Test fun `home leaves the app and settings returns home`() {
        assertNull(Screen.Home.parent())
        assertEquals(Screen.Home, Screen.Settings.parent())
    }

    // behavior: navigation.settings
    @Test fun `settings screens return to settings`() {
        listOf(Screen.Language, Screen.About, Screen.GameOptions).forEach { assertEquals(Screen.Settings, it.parent()) }
        listOf(Screen.Mode, Screen.Counter).forEach { assertEquals(Screen.GameOptions, it.parent()) }
    }

    @Test fun `tip jar returns to the screen that contains its row`() {
        val expected = if (AppConfig.TIP_JAR_IN_ABOUT) Screen.About else Screen.Settings
        assertEquals(expected, Screen.TipJar.parent())
    }

    @Test fun `about pages return to about`() {
        listOf(Screen.AboutPrivacy, Screen.AboutTerms, Screen.AboutLicenses).forEach { assertEquals(Screen.About, it.parent()) }
    }

    @Test fun `every screen reaches home`() {
        Screen.entries.forEach { start ->
            var screen = start
            repeat(Screen.entries.size) { screen.parent()?.let { screen = it } }
            assertEquals(Screen.Home, screen)
        }
    }
}
