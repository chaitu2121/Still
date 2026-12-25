package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class ZenThemePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val isDark: Boolean,
    val focusColor: Color,
    val shortBreakColor: Color,
    val longBreakColor: Color,
    val accentGlow: Color,
    val previewPalette: List<Color>
) {
    OATMEAL_STONE(
        id = "OATMEAL_STONE",
        title = "Oatmeal & Zen Stone",
        subtitle = "Warm linen, slate & calm earth",
        isDark = false,
        focusColor = Color(0xFFC86D51), // Warm Japanese terracotta
        shortBreakColor = Color(0xFF6E8B7E), // Kyoto moss sage
        longBreakColor = Color(0xFF5B8296), // Mineral mountain sky
        accentGlow = Color(0xFFE29578),
        previewPalette = listOf(Color(0xFFFBF9F5), Color(0xFFC86D51), Color(0xFF6E8B7E), Color(0xFF2C2825))
    ),

    MIDNIGHT_OBSIDIAN(
        id = "MIDNIGHT_OBSIDIAN",
        title = "Midnight Obsidian",
        subtitle = "Pure OLED deep distraction-free",
        isDark = true,
        focusColor = Color(0xFFFF6B4A), // Electric ember
        shortBreakColor = Color(0xFF34D399), // Mint auroral
        longBreakColor = Color(0xFF38BDF8), // Starlight cyan
        accentGlow = Color(0xFFFF8F75),
        previewPalette = listOf(Color(0xFF07090E), Color(0xFFFF6B4A), Color(0xFF34D399), Color(0xFF1E2536))
    ),

    KYOTO_SAGE(
        id = "KYOTO_SAGE",
        title = "Kyoto Misty Bamboo",
        subtitle = "Deep cedar pine & foggy jade",
        isDark = true,
        focusColor = Color(0xFF4EBA87), // Matcha green
        shortBreakColor = Color(0xFFE3A857), // Sandalwood gold
        longBreakColor = Color(0xFF72C2B3), // River mist
        accentGlow = Color(0xFF68D39E),
        previewPalette = listOf(Color(0xFF0B1512), Color(0xFF4EBA87), Color(0xFFE3A857), Color(0xFF1B3029))
    ),

    COSMIC_TWILIGHT(
        id = "COSMIC_TWILIGHT",
        title = "Cosmic Twilight",
        subtitle = "Deep astral flow & ethereal violet",
        isDark = true,
        focusColor = Color(0xFFA78BFA), // Nebula lavender
        shortBreakColor = Color(0xFF2DD4BF), // Quantum teal
        longBreakColor = Color(0xFFF472B6), // Starlight rose
        accentGlow = Color(0xFFC4B5FD),
        previewPalette = listOf(Color(0xFF0A0B1E), Color(0xFFA78BFA), Color(0xFF2DD4BF), Color(0xFF1F234A))
    ),

    DUNE_TERRACOTTA(
        id = "DUNE_TERRACOTTA",
        title = "Dune & Clay",
        subtitle = "Golden hour sands & warm stillness",
        isDark = true,
        focusColor = Color(0xFFF59E0B), // Desert amber
        shortBreakColor = Color(0xFFE07A5F), // Sedona clay
        longBreakColor = Color(0xFF84A98C), // Desert agave
        accentGlow = Color(0xFFFBBF24),
        previewPalette = listOf(Color(0xFF181310), Color(0xFFF59E0B), Color(0xFFE07A5F), Color(0xFF2E221C))
    );

    companion object {
        fun fromId(id: String): ZenThemePreset {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OATMEAL_STONE
        }
    }
}

fun getZenColorScheme(preset: ZenThemePreset): ColorScheme {
    return when (preset) {
        ZenThemePreset.OATMEAL_STONE -> lightColorScheme(
            primary = preset.focusColor,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF8E7E2),
            onPrimaryContainer = Color(0xFF4F1E12),
            secondary = preset.shortBreakColor,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE2EDE7),
            onSecondaryContainer = Color(0xFF1B3329),
            tertiary = preset.longBreakColor,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFDEEBF1),
            onTertiaryContainer = Color(0xFF122F3C),
            background = Color(0xFFFBF9F5), // Ultra clean oatmeal linen
            onBackground = Color(0xFF23201E),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF23201E),
            surfaceVariant = Color(0xFFF1EDE6),
            onSurfaceVariant = Color(0xFF6B655E),
            outline = Color(0xFFDFD8CC),
            outlineVariant = Color(0xFFECE6DB)
        )

        ZenThemePreset.MIDNIGHT_OBSIDIAN -> darkColorScheme(
            primary = preset.focusColor,
            onPrimary = Color.Black,
            primaryContainer = Color(0xFF38150E),
            onPrimaryContainer = Color(0xFFFFDCD4),
            secondary = preset.shortBreakColor,
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF0E3827),
            onSecondaryContainer = Color(0xFFBAF7D8),
            tertiary = preset.longBreakColor,
            onTertiary = Color.Black,
            tertiaryContainer = Color(0xFF0C3044),
            onTertiaryContainer = Color(0xFFC7EBFF),
            background = Color(0xFF07090E), // Pure OLED dark
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF10141D),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF181F2C),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF2C374D),
            outlineVariant = Color(0xFF1F2736)
        )

        ZenThemePreset.KYOTO_SAGE -> darkColorScheme(
            primary = preset.focusColor,
            onPrimary = Color.Black,
            primaryContainer = Color(0xFF123324),
            onPrimaryContainer = Color(0xFFBCECD6),
            secondary = preset.shortBreakColor,
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF3B280E),
            onSecondaryContainer = Color(0xFFFCE6C7),
            tertiary = preset.longBreakColor,
            onTertiary = Color.Black,
            tertiaryContainer = Color(0xFF143530),
            onTertiaryContainer = Color(0xFFC8F3EC),
            background = Color(0xFF0B1512), // Deep cedar forest
            onBackground = Color(0xFFE9F3EE),
            surface = Color(0xFF13231E),
            onSurface = Color(0xFFE9F3EE),
            surfaceVariant = Color(0xFF1B3029),
            onSurfaceVariant = Color(0xFF8DAA9F),
            outline = Color(0xFF2C4A40),
            outlineVariant = Color(0xFF1F352E)
        )

        ZenThemePreset.COSMIC_TWILIGHT -> darkColorScheme(
            primary = preset.focusColor,
            onPrimary = Color.Black,
            primaryContainer = Color(0xFF2A1C4E),
            onPrimaryContainer = Color(0xFFE9DDFE),
            secondary = preset.shortBreakColor,
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF0B3631),
            onSecondaryContainer = Color(0xFFB5F6EE),
            tertiary = preset.longBreakColor,
            onTertiary = Color.Black,
            tertiaryContainer = Color(0xFF3D152A),
            onTertiaryContainer = Color(0xFFFFD4E8),
            background = Color(0xFF0A0B1E), // Deep astral indigo
            onBackground = Color(0xFFECEEF8),
            surface = Color(0xFF131530),
            onSurface = Color(0xFFECEEF8),
            surfaceVariant = Color(0xFF1D2146),
            onSurfaceVariant = Color(0xFF9EA3C7),
            outline = Color(0xFF33396B),
            outlineVariant = Color(0xFF23274D)
        )

        ZenThemePreset.DUNE_TERRACOTTA -> darkColorScheme(
            primary = preset.focusColor,
            onPrimary = Color.Black,
            primaryContainer = Color(0xFF3E2805),
            onPrimaryContainer = Color(0xFFFEE6B8),
            secondary = preset.shortBreakColor,
            onSecondary = Color.Black,
            secondaryContainer = Color(0xFF3D1C14),
            onSecondaryContainer = Color(0xFFFFD8D0),
            tertiary = preset.longBreakColor,
            onTertiary = Color.Black,
            tertiaryContainer = Color(0xFF1E2E23),
            onTertiaryContainer = Color(0xFFD4E7D9),
            background = Color(0xFF181310), // Warm baked clay dark
            onBackground = Color(0xFFF7EFEA),
            surface = Color(0xFF231B17),
            onSurface = Color(0xFFF7EFEA),
            surfaceVariant = Color(0xFF302621),
            onSurfaceVariant = Color(0xFFA8988F),
            outline = Color(0xFF4C3C34),
            outlineVariant = Color(0xFF392D27)
        )
    }
}
