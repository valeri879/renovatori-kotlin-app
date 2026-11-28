package ge.renovatori.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePreferenceTest {

    @Test
    fun parsesStoredValues() {
        assertEquals(ThemePreference.Light, ThemePreference.fromStorage("light"))
        assertEquals(ThemePreference.Dark, ThemePreference.fromStorage("dark"))
        assertEquals(ThemePreference.System, ThemePreference.fromStorage("system"))
        assertEquals(ThemePreference.System, ThemePreference.fromStorage(null))
        assertEquals(ThemePreference.System, ThemePreference.fromStorage("sepia"))
    }

    @Test
    fun darkness() {
        assertFalse(ThemePreference.Light.isDark(systemDark = true))
        assertTrue(ThemePreference.Dark.isDark(systemDark = false))
        assertTrue(ThemePreference.System.isDark(systemDark = true))
        assertFalse(ThemePreference.System.isDark(systemDark = false))
    }

    @Test
    fun uiOrderMatchesIos() {
        assertEquals(listOf("ღია", "სისტემური", "მუქი"), ThemePreference.entries.map { it.title })
    }
}
