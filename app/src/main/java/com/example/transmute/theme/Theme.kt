package com.example.transmute.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private fun createDarkColorScheme(accentTheme: String): ColorScheme {
    return when (accentTheme) {
        "cyan" -> darkColorScheme(
            primary = CyanPrimaryDark,
            secondary = CyanSecondary,
            tertiary = VioletSecondary,
            background = CyanBgDark,
            surface = CyanSurfaceDark,
            onBackground = Color(0xFFE1E2E5),
            onSurface = Color(0xFFE1E2E5),
            primaryContainer = Color(0xFF004E57),
            onPrimaryContainer = Color(0xFF80F3FF)
        )
        "gold" -> darkColorScheme(
            primary = GoldPrimaryDark,
            secondary = GoldSecondary,
            tertiary = CyanPrimaryDark,
            background = GoldBgDark,
            surface = GoldSurfaceDark,
            onBackground = Color(0xFFE6E2DB),
            onSurface = Color(0xFFE6E2DB),
            primaryContainer = Color(0xFF624500),
            onPrimaryContainer = Color(0xFFFFDF9E)
        )
        "emerald" -> darkColorScheme(
            primary = EmeraldPrimaryDark,
            secondary = EmeraldSecondary,
            tertiary = GoldPrimaryDark,
            background = EmeraldBgDark,
            surface = EmeraldSurfaceDark,
            onBackground = Color(0xFFE0E3E0),
            onSurface = Color(0xFFE0E3E0),
            primaryContainer = Color(0xFF005227),
            onPrimaryContainer = Color(0xFF6CFF9D)
        )
        else -> darkColorScheme( // "violet" default
            primary = VioletPrimaryDark,
            secondary = VioletSecondary,
            tertiary = CyanPrimaryDark,
            background = VioletBgDark,
            surface = VioletSurfaceDark,
            onBackground = Color(0xFFE5E1E6),
            onSurface = Color(0xFFE5E1E6),
            primaryContainer = Color(0xFF4C00D2),
            onPrimaryContainer = Color(0xFFE8DDFF)
        )
    }
}

private fun createLightColorScheme(accentTheme: String): ColorScheme {
    return when (accentTheme) {
        "cyan" -> lightColorScheme(
            primary = CyanPrimaryLight,
            secondary = CyanSecondary,
            tertiary = VioletSecondary,
            background = Color(0xFFF2F7F8),
            surface = Color(0xFFFFFFFF),
            onBackground = Color(0xFF191C1E),
            onSurface = Color(0xFF191C1E),
            primaryContainer = Color(0xFF80F3FF),
            onPrimaryContainer = Color(0xFF002024)
        )
        "gold" -> lightColorScheme(
            primary = GoldPrimaryLight,
            secondary = GoldSecondary,
            tertiary = CyanPrimaryLight,
            background = Color(0xFFF9F7F2),
            surface = Color(0xFFFFFFFF),
            onBackground = Color(0xFF1D1B16),
            onSurface = Color(0xFF1D1B16),
            primaryContainer = Color(0xFFFFDF9E),
            onPrimaryContainer = Color(0xFF291B00)
        )
        "emerald" -> lightColorScheme(
            primary = EmeraldPrimaryLight,
            secondary = EmeraldSecondary,
            tertiary = GoldPrimaryLight,
            background = Color(0xFFF2F8F4),
            surface = Color(0xFFFFFFFF),
            onBackground = Color(0xFF191C1A),
            onSurface = Color(0xFF191C1A),
            primaryContainer = Color(0xFF6CFF9D),
            onPrimaryContainer = Color(0xFF00210B)
        )
        else -> lightColorScheme( // "violet" default
            primary = VioletPrimaryLight,
            secondary = VioletSecondary,
            tertiary = CyanPrimaryLight,
            background = Color(0xFFF6F5FA),
            surface = Color(0xFFFFFFFF),
            onBackground = Color(0xFF1C1A22),
            onSurface = Color(0xFF1C1A22),
            primaryContainer = Color(0xFFE8DDFF),
            onPrimaryContainer = Color(0xFF21005D)
        )
    }
}

@Composable
fun TransmuteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentTheme: String = "violet",
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        createDarkColorScheme(accentTheme)
    } else {
        createLightColorScheme(accentTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
