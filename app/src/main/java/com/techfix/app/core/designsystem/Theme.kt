package com.techfix.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class FixiBrand(val label: String) {
    PETROLEUM("Azul petróleo"), VERMILION("Bermellón"), COPPER("Cobrizo");

    companion object {
        fun fromPreference(value: String?): FixiBrand = entries.firstOrNull { it.name == value } ?: PETROLEUM
    }
}

enum class FixiThemeMode(val label: String) {
    SYSTEM("Seguir sistema"), LIGHT("Claro"), DARK("Oscuro");

    companion object {
        fun fromPreference(value: String?): FixiThemeMode = entries.firstOrNull { it.name == value } ?: SYSTEM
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
    val extendedColors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}

private data class BrandPair(val light: Color, val lightContainer: Color, val dark: Color, val darkContainer: Color)

private fun FixiBrand.colors() = when (this) {
    FixiBrand.PETROLEUM -> BrandPair(Color(0xFF075B67), Color(0xFFD5E9EB), Color(0xFF79C7D0), Color(0xFF17454C))
    FixiBrand.VERMILION -> BrandPair(Color(0xFFAE3F32), Color(0xFFF8DED8), Color(0xFFFF9A88), Color(0xFF5A241D))
    FixiBrand.COPPER -> BrandPair(Color(0xFF8C501E), Color(0xFFF3E1D0), Color(0xFFE9AA70), Color(0xFF50331F))
}

@Composable
fun FixoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    brand: FixiBrand = FixiBrand.PETROLEUM,
    appearance: FixiAppearanceController = LocalFixiAppearance.current,
    content: @Composable () -> Unit,
) {
    val brandColors = brand.colors()
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = brandColors.dark,
            onPrimary = Color(0xFF102124),
            primaryContainer = brandColors.darkContainer,
            onPrimaryContainer = Color(0xFFF1FAFA),
            secondary = AccentDark,
            onSecondary = OnAccentDark,
            secondaryContainer = brandColors.darkContainer,
            onSecondaryContainer = Color(0xFFF1FAFA),
            tertiary = SuccessDark,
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
        )
    } else {
        lightColorScheme(
            primary = brandColors.light,
            onPrimary = Color.White,
            primaryContainer = brandColors.lightContainer,
            onPrimaryContainer = Color(0xFF172528),
            secondary = AccentLight,
            onSecondary = OnAccentLight,
            secondaryContainer = brandColors.lightContainer,
            onSecondaryContainer = Color(0xFF172528),
            tertiary = SuccessLight,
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
        )
    }
    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
        LocalFixiAppearance provides appearance,
    ) {
        MaterialTheme(colorScheme = colorScheme, typography = FixoraTypography, shapes = FixoraShapes, content = content)
    }
}
