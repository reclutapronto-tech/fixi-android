package com.techfix.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Preserved preference keys for compatibility with callers outside this
 * UI-only ZIP. All keys resolve to the FIXI official palette; no alternative
 * branding is offered. A full-repository migration can remove legacy keys.
 */
enum class FixiBrand(val label: String) {
    PETROLEUM("FIXI oficial"),
    @Deprecated("FIXI uses one corporate identity") VERMILION("FIXI oficial"),
    @Deprecated("FIXI uses one corporate identity") COPPER("FIXI oficial");

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun fromPreference(value: String?): FixiBrand = PETROLEUM
    }
}

enum class FixiThemeMode(val label: String) {
    SYSTEM("Seguir sistema"), LIGHT("Claro"), DARK("Oscuro");

    companion object {
        fun fromPreference(value: String?): FixiThemeMode = entries.firstOrNull { it.name == value } ?: LIGHT
        fun fromStoredPreference(value: String?): FixiThemeMode = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

data class FixiAppearanceController(
    val brand: FixiBrand,
    val mode: FixiThemeMode,
    val onBrandChange: (FixiBrand) -> Unit,
    val onModeChange: (FixiThemeMode) -> Unit,
)

val LocalFixiAppearance = staticCompositionLocalOf {
    FixiAppearanceController(FixiBrand.PETROLEUM, FixiThemeMode.SYSTEM, {}, {})
}

private val LightExtendedColors = ExtendedColors(
    accent = AccentLight,
    onAccent = OnAccentLight,
    success = SuccessLight,
    onSuccess = OnSuccessLight,
    warning = WarningLight,
    onWarning = OnWarningLight,
    accentOnSurface = AccentOnSurfaceLight,
    successOnSurface = SuccessOnSurfaceLight,
    warningOnSurface = WarningOnSurfaceLight,
    border = BorderLight,
    textSecondary = TextSecondaryLight,
)

private val DarkExtendedColors = ExtendedColors(
    accent = AccentDark,
    onAccent = OnAccentDark,
    success = SuccessDark,
    onSuccess = OnStatusDark,
    warning = WarningDark,
    onWarning = OnStatusDark,
    accentOnSurface = AccentDark,
    successOnSurface = SuccessDark,
    warningOnSurface = WarningDark,
    border = BorderDark,
    textSecondary = TextSecondaryDark,
)

object FixoraTheme {
    val primaryOnSurface: Color
        @Composable
        get() = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) PrimaryOnSurfaceDark else PrimaryOnSurfaceLight

    val extendedColors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}

private data class BrandPair(val light: Color, val lightContainer: Color, val dark: Color, val darkContainer: Color)

// The brand parameter remains for backwards source compatibility with the
// host app. Every legacy preference now uses these same verified FIXI tokens.
private val OfficialBrand = BrandPair(PrimaryLight, PrimaryContainerLight, PrimaryDark, PrimaryContainerDark)

@Composable
@Suppress("UNUSED_PARAMETER")
fun FixoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    brand: FixiBrand = FixiBrand.PETROLEUM,
    appearance: FixiAppearanceController = LocalFixiAppearance.current,
    content: @Composable () -> Unit,
) {
    val brandColors = OfficialBrand
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = brandColors.dark,
            onPrimary = OnPrimaryDark,
            primaryContainer = brandColors.darkContainer,
            onPrimaryContainer = OnPrimaryContainerDark,
            secondary = AccentDark,
            onSecondary = OnAccentDark,
            secondaryContainer = brandColors.darkContainer,
            onSecondaryContainer = OnPrimaryContainerDark,
            tertiary = SuccessDark,
            onTertiary = OnStatusDark,
            tertiaryContainer = Color(0xFF123D32),
            onTertiaryContainer = Color(0xFFBEF7DE),
            background = BackgroundDark,
            onBackground = TextPrimaryDark,
            surface = SurfaceDark,
            surfaceTint = brandColors.dark,
            surfaceContainerLowest = BackgroundDark,
            surfaceContainerLow = SurfaceDark,
            surfaceContainer = SurfaceDark,
            surfaceContainerHigh = SurfaceVariantDark,
            surfaceContainerHighest = SurfaceVariantDark,
            onSurface = TextPrimaryDark,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceVariant = TextSecondaryDark,
            outline = BorderDark,
            outlineVariant = BorderDark,
            error = ErrorDark,
            onError = OnStatusDark,
            errorContainer = Color(0xFF52232D),
            onErrorContainer = Color(0xFFFFDDE1),
        )
    } else {
        lightColorScheme(
            primary = brandColors.light,
            onPrimary = OnPrimaryLight,
            primaryContainer = brandColors.lightContainer,
            onPrimaryContainer = OnPrimaryContainerLight,
            secondary = AccentLight,
            onSecondary = OnAccentLight,
            secondaryContainer = brandColors.lightContainer,
            onSecondaryContainer = OnPrimaryContainerLight,
            tertiary = SuccessLight,
            onTertiary = OnSuccessLight,
            tertiaryContainer = Color(0xFFEAFBF1),
            onTertiaryContainer = Color(0xFF06301B),
            background = BackgroundLight,
            onBackground = TextPrimaryLight,
            surface = SurfaceLight,
            surfaceTint = brandColors.light,
            surfaceContainerLowest = SurfaceLight,
            surfaceContainerLow = SurfaceLight,
            surfaceContainer = SurfaceVariantLight,
            surfaceContainerHigh = SurfaceVariantLight,
            surfaceContainerHighest = SurfaceVariantLight,
            onSurface = TextPrimaryLight,
            surfaceVariant = SurfaceVariantLight,
            onSurfaceVariant = TextSecondaryLight,
            outline = BorderLight,
            outlineVariant = BorderLight,
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = Color(0xFFFFE8E8),
            onErrorContainer = Color(0xFF7F1D1D),
        )
    }
    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
        LocalFixiAppearance provides appearance,
    ) {
        MaterialTheme(colorScheme = colorScheme, typography = FixoraTypography, shapes = FixoraShapes, content = content)
    }
}
