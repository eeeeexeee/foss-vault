package dev.fossvault.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import dev.fossvault.app.data.model.AccentPreset
import dev.fossvault.app.data.model.ThemeMode

/**
 * Swiss Brutalist Archive Index tokens matching the reference Awwwards aesthetic:
 * pure matte #0C0C0C canvas, #141414 framed thumbnail wells, crisp 1dp #222222 hairlines,
 * inverted #FFFFFF / #0C0C0C actions, and a surgical #D8E800 square index marker.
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
    val monogramInk: Color,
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
    canvas = Color(0xFF0C0C0C),
    surface = Color(0xFF121212),
    elevated = Color(0xFF171717),
    hairline = Color(0xFF222222),
    borderStrong = Color(0xFF333333),
    inkPrimary = Color(0xFFF5F5F5),
    inkSecondary = Color(0xFF8C8C8C),
    inkTertiary = Color(0xFF5A5A5A),
    monogramInk = Color(0xFF2E2E30),
    accent = Color(0xFFFFFFFF),
    onAccent = Color(0xFF0C0C0C),
    signal = Color(0xFFD8E800),
    danger = Color(0xFFE0645C),
    dangerSurface = Color(0xFF221312),
    success = Color(0xFF8AC47A),
    warning = Color(0xFFD8E800)
)

private val LightBase = VaultColors(
    isDark = false,
    canvas = Color(0xFFF4F3EF),
    surface = Color(0xFFFFFFFF),
    elevated = Color(0xFFECEBE6),
    hairline = Color(0xFFD8D6CF),
    borderStrong = Color(0xFFB5B2A8),
    inkPrimary = Color(0xFF0E0E0E),
    inkSecondary = Color(0xFF55544E),
    inkTertiary = Color(0xFF85837C),
    monogramInk = Color(0xFFD2D0C8),
    accent = Color(0xFF0E0E0E),
    onAccent = Color(0xFFFFFFFF),
    signal = Color(0xFF9BAA00),
    danger = Color(0xFFB93B32),
    dangerSurface = Color(0xFFFBECEB),
    success = Color(0xFF3E6B4B),
    warning = Color(0xFF8A7A12)
)

val LocalVaultColors = staticCompositionLocalOf { DarkBase }

object VaultType {
    val Wordmark = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 30.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.8).sp
    )
    val Display = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.4).sp
    )
    val Headline = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp
    )
    val Title = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.2).sp
    )
    val Body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    )
    val Label = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
        fontFeatureSettings = "tnum"
    )
    val MonoStat = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    )
    val MonoMeta = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp,
        fontFeatureSettings = "tnum"
    )
    val MonoMicro = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.0.sp,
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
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
