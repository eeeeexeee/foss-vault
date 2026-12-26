package dev.fossvault.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.fossvault.app.data.model.AccentPreset
import dev.fossvault.app.data.model.ThemeMode

/**
 * Editorial matte design tokens inspired by Swiss utilitarian directories.
 * Strictly flat: zero neon gradients, zero glassmorphism, 1dp hairlines everywhere.
 */
@Immutable
data class VaultColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val elevated: Color,
    val hairline: Color,
    val borderStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val signal: Color,
    val danger: Color,
    val dangerSurface: Color,
    val success: Color,
    val warning: Color
)

private val DarkBase = VaultColors(
    isDark = true,
    canvas = Color(0xFF0E0E10),
    surface = Color(0xFF161618),
    elevated = Color(0xFF1E1E22),
    hairline = Color(0xFF262629),
    borderStrong = Color(0xFF3A3A40),
    inkPrimary = Color(0xFFF2F0EB),
    inkSecondary = Color(0xFF9C9A94),
    inkTertiary = Color(0xFF6B6A66),
    accent = Color(0xFFECEAE4),
    onAccent = Color(0xFF0E0E10),
    signal = Color(0xFFD95F43),
    danger = Color(0xFFE0645C),
    dangerSurface = Color(0xFF2A1918),
    success = Color(0xFF7CA886),
    warning = Color(0xFFD4A74F)
)

private val LightBase = VaultColors(
    isDark = false,
    canvas = Color(0xFFF4F2ED),
    surface = Color(0xFFFFFFFF),
    elevated = Color(0xFFEAE7E0),
    hairline = Color(0xFFDCD8CE),
    borderStrong = Color(0xFFB9B4A7),
    inkPrimary = Color(0xFF141416),
    inkSecondary = Color(0xFF56544E),
    inkTertiary = Color(0xFF817E76),
    accent = Color(0xFF141416),
    onAccent = Color(0xFFF4F2ED),
    signal = Color(0xFFC24C31),
    danger = Color(0xFFB93B32),
    dangerSurface = Color(0xFFFBECEB),
    success = Color(0xFF3E6B4B),
    warning = Color(0xFF9A7120)
)

val LocalVaultColors = staticCompositionLocalOf { DarkBase }

object VaultType {
    val Display = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.6).sp
    )
    val Headline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.3).sp
    )
    val Title = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp
    )
    val Body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    )
    val Label = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 16.sp
    )
    // Tabular monospace styles so counters, index numbers, stars, dates never jitter
    val MonoStat = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    )
    val MonoMeta = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
    val MonoMicro = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.5.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.8.sp,
        fontFeatureSettings = "tnum"
    )
}

private val VaultMaterialTypography = Typography(
    displaySmall = VaultType.Display,
    headlineSmall = VaultType.Headline,
    titleMedium = VaultType.Title,
    bodyMedium = VaultType.Body,
    labelMedium = VaultType.Label,
    labelSmall = VaultType.MonoMeta
)

@Composable
fun FossVaultTheme(
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val vaultColors = if (isDark) {
        DarkBase.copy(
            accent = Color(accentPreset.darkPrimaryHex),
            onAccent = Color(accentPreset.darkOnPrimaryHex),
            signal = Color(accentPreset.signalHex)
        )
    } else {
        LightBase.copy(
            accent = Color(accentPreset.lightPrimaryHex),
            onAccent = Color(accentPreset.lightOnPrimaryHex),
            signal = Color(accentPreset.signalHex)
        )
    }

    val materialScheme = if (isDark) {
        darkColorScheme(
            primary = vaultColors.accent,
            onPrimary = vaultColors.onAccent,
            background = vaultColors.canvas,
            onBackground = vaultColors.inkPrimary,
            surface = vaultColors.surface,
            onSurface = vaultColors.inkPrimary,
            surfaceVariant = vaultColors.elevated,
            onSurfaceVariant = vaultColors.inkSecondary,
            outline = vaultColors.hairline,
            outlineVariant = vaultColors.borderStrong,
            error = vaultColors.danger
        )
    } else {
        lightColorScheme(
            primary = vaultColors.accent,
            onPrimary = vaultColors.onAccent,
            background = vaultColors.canvas,
            onBackground = vaultColors.inkPrimary,
            surface = vaultColors.surface,
            onSurface = vaultColors.inkPrimary,
            surfaceVariant = vaultColors.elevated,
            onSurfaceVariant = vaultColors.inkSecondary,
            outline = vaultColors.hairline,
            outlineVariant = vaultColors.borderStrong,
            error = vaultColors.danger
        )
    }

    CompositionLocalProvider(LocalVaultColors provides vaultColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = VaultMaterialTypography,
            content = content
        )
    }
}

object VaultTheme {
    val colors: VaultColors
        @Composable get() = LocalVaultColors.current
}
