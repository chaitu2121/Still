package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun MyApplicationTheme(
    themePreset: ZenThemePreset = ZenThemePreset.OATMEAL_STONE,
    content: @Composable () -> Unit,
) {
    val colorScheme = getZenColorScheme(themePreset)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

