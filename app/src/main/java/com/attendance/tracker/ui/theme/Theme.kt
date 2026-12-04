package com.attendance.tracker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.attendance.tracker.data.model.AppearanceSettings
import com.attendance.tracker.data.model.ThemeMode

private val AppDarkColorScheme = darkColorScheme(
    primary = BrandBlue600,
    onPrimary = Color.White,
    primaryContainer = BrandBlue600.copy(alpha = 0.18f),
    onPrimaryContainer = BrandBlue400,
    secondary = BrandBlue500,
    onSecondary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = DarkBorder,
    outline = DarkBorder,
    outlineVariant = DarkBorderSubtle,
    error = WarningRedDark,
    onError = Color.White,
    errorContainer = WarningRedBar.copy(alpha = 0.14f),
    onErrorContainer = WarningRedDark
)

private val AppLightColorScheme = lightColorScheme(
    primary = BrandBlue600,
    onPrimary = Color.White,
    primaryContainer = BrandBlue600.copy(alpha = 0.12f),
    onPrimaryContainer = BrandBlue600,
    secondary = BrandBlue500,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceElevated,
    surfaceContainerHighest = LightBorder,
    outline = LightBorder,
    outlineVariant = LightBorderSubtle,
    error = WarningRedLight,
    onError = Color.White,
    errorContainer = WarningRedBar.copy(alpha = 0.10f),
    onErrorContainer = WarningRedLight
)

/**
 * Semantic colors tailored for attendance status and frosted/squircle card surfaces.
 */
@Immutable
data class AttendanceSemanticColors(
    val isDark: Boolean,
    val cardBackground: Color,
    val cardBorder: Color,
    val inputBackground: Color,
    val mutedText: Color,
    val safeText: Color,
    val safeContainer: Color,
    val safeBorder: Color,
    val safeBar: Color,
    val warningText: Color,
    val warningContainer: Color,
    val warningBorder: Color,
    val warningBar: Color,
    val neutralText: Color,
    val neutralBar: Color,
    val amberText: Color
)

private val DarkSemanticColors = AttendanceSemanticColors(
    isDark = true,
    cardBackground = DarkSurfaceContainer.copy(alpha = 0.72f),
    cardBorder = DarkBorder,
    inputBackground = Color(0xFF0E0E11),
    mutedText = DarkTextMuted,
    safeText = SafeGreenDark,
    safeContainer = SafeGreenBar.copy(alpha = 0.12f),
    safeBorder = SafeGreenBar.copy(alpha = 0.25f),
    safeBar = SafeGreenBar,
    warningText = WarningRedDark,
    warningContainer = WarningRedBar.copy(alpha = 0.12f),
    warningBorder = WarningRedBar.copy(alpha = 0.25f),
    warningBar = WarningRedBar,
    neutralText = NeutralGrayText,
    neutralBar = NeutralGrayBar,
    amberText = AmberDark
)

private val LightSemanticColors = AttendanceSemanticColors(
    isDark = false,
    cardBackground = LightSurface,
    cardBorder = LightBorder,
    inputBackground = Color(0xFFFAFAFC),
    mutedText = LightTextMuted,
    safeText = SafeGreenLight,
    safeContainer = SafeGreenBar.copy(alpha = 0.10f),
    safeBorder = SafeGreenBar.copy(alpha = 0.28f),
    safeBar = SafeGreenBar,
    warningText = WarningRedLight,
    warningContainer = WarningRedBar.copy(alpha = 0.10f),
    warningBorder = WarningRedBar.copy(alpha = 0.28f),
    warningBar = WarningRedBar,
    neutralText = NeutralGrayText,
    neutralBar = LightBorder,
    amberText = AmberLight
)

@Immutable
data class AppearanceTokens(
    val cornerRadius: Dp = 16.dp,
    val blurAmount: Float = 24f,
    val scale: Float = 1f
) {
    val cardRadius: Dp get() = cornerRadius
    val controlRadius: Dp get() = (cornerRadius.value * 0.75f).dp
    val smallRadius: Dp get() = (cornerRadius.value * 0.5f).dp
}

val LocalAttendanceColors = staticCompositionLocalOf { DarkSemanticColors }
val LocalAppearanceTokens = staticCompositionLocalOf { AppearanceTokens() }

val MaterialTheme.attendanceColors: AttendanceSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAttendanceColors.current

val MaterialTheme.appearanceTokens: AppearanceTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalAppearanceTokens.current

@Composable
fun AttendanceTrackerTheme(
    appearance: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (appearance.theme) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) AppDarkColorScheme else AppLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val tokens = AppearanceTokens(
        cornerRadius = appearance.cornerRadius.dp,
        blurAmount = appearance.blurAmount.toFloat(),
        scale = appearance.scale / 100f
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(activity.window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalAttendanceColors provides semanticColors,
        LocalAppearanceTokens provides tokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
