package com.example

import com.example.ui.theme.ZenThemePreset
import com.example.ui.theme.getZenColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeTest {

    @Test
    fun `verify all theme presets have valid color schemes`() {
        ZenThemePreset.entries.forEach { preset ->
            val scheme = getZenColorScheme(preset)
            assertNotNull(scheme.primary)
            assertNotNull(scheme.background)
            assertNotNull(scheme.surface)
            assertEquals(4, preset.previewPalette.size)
        }
    }

    @Test
    fun `verify fallback preset lookup`() {
        val preset = ZenThemePreset.fromId("NON_EXISTENT")
        assertEquals(ZenThemePreset.OATMEAL_STONE, preset)

        val obsidian = ZenThemePreset.fromId("MIDNIGHT_OBSIDIAN")
        assertEquals(ZenThemePreset.MIDNIGHT_OBSIDIAN, obsidian)
    }
}
