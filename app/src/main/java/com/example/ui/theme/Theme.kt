package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppFontOption
import com.example.data.prefs.AppThemePalette
import com.example.data.prefs.ThemeMode

@Immutable
data class AppAccentTokens(
    val heroGradient: List<Color>,
    val isDark: Boolean,
    val palette: AppThemePalette
)

val LocalAppAccents = staticCompositionLocalOf {
    AppAccentTokens(
        heroGradient = listOf(Color(0xFF0F766E), Color(0xFF0D9488), Color(0xFF0EA5E9)),
        isDark = false,
        palette = AppThemePalette.MINT_TEAL
    )
}

private fun buildLightScheme(
    primary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color,
    background: Color,
    surfaceLow: Color,
    surfaceMid: Color,
    surfaceHigh: Color,
    surfaceHighest: Color,
    outlineVariant: Color,
    onSurface: Color,
    onSurfaceVariant: Color
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = Color.White,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    error = OverdueRed,
    onError = Color.White,
    errorContainer = OverdueRedContainer,
    onErrorContainer = Color(0xFF450A0A),
    background = background,
    onBackground = onSurface,
    surface = background,
    onSurface = onSurface,
    surfaceVariant = surfaceHigh,
    onSurfaceVariant = onSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = surfaceLow,
    surfaceContainer = surfaceMid,
    surfaceContainerHigh = surfaceHigh,
    surfaceContainerHighest = surfaceHighest,
    outline = onSurfaceVariant.copy(alpha = 0.6f),
    outlineVariant = outlineVariant
)

private fun buildDarkScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    primaryContainerText: Color,
    secondary: Color,
    secondaryContainer: Color,
    secondaryContainerText: Color,
    tertiary: Color,
    tertiaryContainer: Color,
    tertiaryContainerText: Color,
    background: Color,
    surfaceLowest: Color,
    surfaceLow: Color,
    surfaceMid: Color,
    surfaceHigh: Color,
    surfaceHighest: Color,
    outlineVariant: Color
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = primaryContainerText,
    secondary = secondary,
    onSecondary = Color(0xFF1F1604),
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = secondaryContainerText,
    tertiary = tertiary,
    onTertiary = Color(0xFF062530),
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = tertiaryContainerText,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = background,
    onBackground = Color(0xFFE6EFF0),
    surface = background,
    onSurface = Color(0xFFE6EFF0),
    surfaceVariant = surfaceHigh,
    onSurfaceVariant = Color(0xFFB3C5C7),
    surfaceContainerLowest = surfaceLowest,
    surfaceContainerLow = surfaceLow,
    surfaceContainer = surfaceMid,
    surfaceContainerHigh = surfaceHigh,
    surfaceContainerHighest = surfaceHighest,
    outline = Color(0xFF7B9094),
    outlineVariant = outlineVariant
)

private fun lightSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.MINT_TEAL -> buildLightScheme(
        primary = Color(0xFF0E9F6E),
        primaryContainer = Color(0xFFDCF5EA),
        onPrimaryContainer = Color(0xFF053B2C),
        secondary = Color(0xFFF59E0B),
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF451A03),
        tertiary = Color(0xFF0284C7),
        tertiaryContainer = Color(0xFFE0F2FE),
        onTertiaryContainer = Color(0xFF082F49),
        background = Color(0xFFF6F9F8),
        surfaceLow = Color(0xFFF1F6F4),
        surfaceMid = Color(0xFFEAF1EE),
        surfaceHigh = Color(0xFFE1EBE7),
        surfaceHighest = Color(0xFFD7E4DF),
        outlineVariant = Color(0xFFCBDAD4),
        onSurface = Color(0xFF0E1B17),
        onSurfaceVariant = Color(0xFF4A5D57)
    )
    AppThemePalette.OCEAN_BLUE -> buildLightScheme(
        primary = Color(0xFF0284C7),
        primaryContainer = Color(0xFFE0F2FE),
        onPrimaryContainer = Color(0xFF082F49),
        secondary = Color(0xFFEA580C),
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF431407),
        tertiary = Color(0xFF0891B2),
        tertiaryContainer = Color(0xFFCFFAFE),
        onTertiaryContainer = Color(0xFF164E63),
        background = Color(0xFFF2F8FD),
        surfaceLow = Color(0xFFE9F3FB),
        surfaceMid = Color(0xFFDFECF8),
        surfaceHigh = Color(0xFFD3E4F3),
        surfaceHighest = Color(0xFFC6DCEE),
        outlineVariant = Color(0xFFBED3E6),
        onSurface = Color(0xFF0F1E2E),
        onSurfaceVariant = Color(0xFF3E5368)
    )
    AppThemePalette.ROYAL_INDIGO -> buildLightScheme(
        primary = Color(0xFF4F46E5),
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF1E1B4B),
        secondary = Color(0xFF059669),
        secondaryContainer = Color(0xFFD1FAE5),
        onSecondaryContainer = Color(0xFF064E3B),
        tertiary = Color(0xFF7C3AED),
        tertiaryContainer = Color(0xFFEDE9FE),
        onTertiaryContainer = Color(0xFF2E1065),
        background = Color(0xFFF5F6FD),
        surfaceLow = Color(0xFFECEEFA),
        surfaceMid = Color(0xFFE3E6F6),
        surfaceHigh = Color(0xFFD8DCF0),
        surfaceHighest = Color(0xFFCDD2EA),
        outlineVariant = Color(0xFFC5CBE3),
        onSurface = Color(0xFF171A33),
        onSurfaceVariant = Color(0xFF464B6B)
    )
    AppThemePalette.SUNSET_CORAL -> buildLightScheme(
        primary = Color(0xFFEA580C),
        primaryContainer = Color(0xFFFFEDD5),
        onPrimaryContainer = Color(0xFF431407),
        secondary = Color(0xFF0D9488),
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF042F2E),
        tertiary = Color(0xFFD97706),
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF451A03),
        background = Color(0xFFFDF7F3),
        surfaceLow = Color(0xFFF9EFE8),
        surfaceMid = Color(0xFFF4E6DC),
        surfaceHigh = Color(0xFFECDACF),
        surfaceHighest = Color(0xFFE4CFC1),
        outlineVariant = Color(0xFFE0C8B8),
        onSurface = Color(0xFF2A180F),
        onSurfaceVariant = Color(0xFF664B3E)
    )
    AppThemePalette.BERRY_ROSE -> buildLightScheme(
        primary = Color(0xFFE11D48),
        primaryContainer = Color(0xFFFFE4E6),
        onPrimaryContainer = Color(0xFF4C0519),
        secondary = Color(0xFFD97706),
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF451A03),
        tertiary = Color(0xFF9333EA),
        tertiaryContainer = Color(0xFFF3E8FF),
        onTertiaryContainer = Color(0xFF3B0764),
        background = Color(0xFFFDF4F6),
        surfaceLow = Color(0xFFF9EBF0),
        surfaceMid = Color(0xFFF4E0E7),
        surfaceHigh = Color(0xFFEDD4DD),
        surfaceHighest = Color(0xFFE5C7D2),
        outlineVariant = Color(0xFFDFBFC9),
        onSurface = Color(0xFF2B1119),
        onSurfaceVariant = Color(0xFF68414E)
    )
    AppThemePalette.FOREST_LIME -> buildLightScheme(
        primary = Color(0xFF16A34A),
        primaryContainer = Color(0xFFDCFCE7),
        onPrimaryContainer = Color(0xFF052E16),
        secondary = Color(0xFF0284C7),
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF082F49),
        tertiary = Color(0xFF0D9488),
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF042F2E),
        background = Color(0xFFF3FAF5),
        surfaceLow = Color(0xFFEAF6EE),
        surfaceMid = Color(0xFFE0F0E6),
        surfaceHigh = Color(0xFFD4E9DC),
        surfaceHighest = Color(0xFFC8E2D2),
        outlineVariant = Color(0xFFBBD7C5),
        onSurface = Color(0xFF102418),
        onSurfaceVariant = Color(0xFF3D5B49)
    )
}

private fun darkSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.MINT_TEAL -> buildDarkScheme(
        primary = Color(0xFF5EEAD4), onPrimary = Color(0xFF003733),
        primaryContainer = Color(0xFF0F766E), primaryContainerText = Color(0xFFCCFBF1),
        secondary = Color(0xFFFCD34D), secondaryContainer = Color(0xFF78350F), secondaryContainerText = Color(0xFFFEF3C7),
        tertiary = Color(0xFF7DD3FC), tertiaryContainer = Color(0xFF075985), tertiaryContainerText = Color(0xFFE0F2FE),
        background = Color(0xFF0B1413), surfaceLowest = Color(0xFF070D0C), surfaceLow = Color(0xFF101C1B),
        surfaceMid = Color(0xFF152422), surfaceHigh = Color(0xFF1C2E2B), surfaceHighest = Color(0xFF243A36),
        outlineVariant = Color(0xFF2D4742)
    )
    AppThemePalette.OCEAN_BLUE -> buildDarkScheme(
        primary = Color(0xFF7DD3FC), onPrimary = Color(0xFF00344F),
        primaryContainer = Color(0xFF0369A1), primaryContainerText = Color(0xFFE0F2FE),
        secondary = Color(0xFFFDBA74), secondaryContainer = Color(0xFF7C2D12), secondaryContainerText = Color(0xFFFFEDD5),
        tertiary = Color(0xFF67E8F9), tertiaryContainer = Color(0xFF155E75), tertiaryContainerText = Color(0xFFCFFAFE),
        background = Color(0xFF0B1218), surfaceLowest = Color(0xFF070C11), surfaceLow = Color(0xFF101B23),
        surfaceMid = Color(0xFF15232E), surfaceHigh = Color(0xFF1D2E3C), surfaceHighest = Color(0xFF25394A),
        outlineVariant = Color(0xFF2D4559)
    )
    AppThemePalette.ROYAL_INDIGO -> buildDarkScheme(
        primary = Color(0xFFA5B4FC), onPrimary = Color(0xFF1E1B4B),
        primaryContainer = Color(0xFF3730A3), primaryContainerText = Color(0xFFE0E7FF),
        secondary = Color(0xFF6EE7B7), secondaryContainer = Color(0xFF065F46), secondaryContainerText = Color(0xFFD1FAE5),
        tertiary = Color(0xFFC4B5FD), tertiaryContainer = Color(0xFF5B21B6), tertiaryContainerText = Color(0xFFEDE9FE),
        background = Color(0xFF0D0E19), surfaceLowest = Color(0xFF080911), surfaceLow = Color(0xFF141625),
        surfaceMid = Color(0xFF1A1D30), surfaceHigh = Color(0xFF23263E), surfaceHighest = Color(0xFF2C304D),
        outlineVariant = Color(0xFF353B5E)
    )
    AppThemePalette.SUNSET_CORAL -> buildDarkScheme(
        primary = Color(0xFFFDBA74), onPrimary = Color(0xFF431407),
        primaryContainer = Color(0xFFC2410C), primaryContainerText = Color(0xFFFFEDD5),
        secondary = Color(0xFF5EEAD4), secondaryContainer = Color(0xFF115E59), secondaryContainerText = Color(0xFFCCFBF1),
        tertiary = Color(0xFFFCD34D), tertiaryContainer = Color(0xFF78350F), tertiaryContainerText = Color(0xFFFEF3C7),
        background = Color(0xFF16100D), surfaceLowest = Color(0xFF0F0B09), surfaceLow = Color(0xFF201713),
        surfaceMid = Color(0xFF281D18), surfaceHigh = Color(0xFF33251F), surfaceHighest = Color(0xFF3E2E26),
        outlineVariant = Color(0xFF4D392F)
    )
    AppThemePalette.BERRY_ROSE -> buildDarkScheme(
        primary = Color(0xFFFDA4AF), onPrimary = Color(0xFF4C0519),
        primaryContainer = Color(0xFFBE123C), primaryContainerText = Color(0xFFFFE4E6),
        secondary = Color(0xFFFCD34D), secondaryContainer = Color(0xFF78350F), secondaryContainerText = Color(0xFFFEF3C7),
        tertiary = Color(0xFFD8B4FE), tertiaryContainer = Color(0xFF6B21A8), tertiaryContainerText = Color(0xFFF3E8FF),
        background = Color(0xFF160D11), surfaceLowest = Color(0xFF0F080C), surfaceLow = Color(0xFF201318),
        surfaceMid = Color(0xFF28191F), surfaceHigh = Color(0xFF332028), surfaceHighest = Color(0xFF3F2832),
        outlineVariant = Color(0xFF4F313E)
    )
    AppThemePalette.FOREST_LIME -> buildDarkScheme(
        primary = Color(0xFF86EFAC), onPrimary = Color(0xFF052E16),
        primaryContainer = Color(0xFF15803D), primaryContainerText = Color(0xFFDCFCE7),
        secondary = Color(0xFF7DD3FC), secondaryContainer = Color(0xFF075985), secondaryContainerText = Color(0xFFE0F2FE),
        tertiary = Color(0xFF5EEAD4), tertiaryContainer = Color(0xFF115E59), tertiaryContainerText = Color(0xFFCCFBF1),
        background = Color(0xFF0C150F), surfaceLowest = Color(0xFF080E0A), surfaceLow = Color(0xFF121E16),
        surfaceMid = Color(0xFF18271D), surfaceHigh = Color(0xFF203226), surfaceHighest = Color(0xFF293F30),
        outlineVariant = Color(0xFF314D3A)
    )
}

val TagihKuShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TagihKuTheme(
    palette: AppThemePalette = AppThemePalette.MINT_TEAL,
    themeMode: ThemeMode = ThemeMode.LIGHT,
    fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val isDark = darkTheme ?: when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) darkSchemeFor(palette) else lightSchemeFor(palette)
    val accents = AppAccentTokens(
        heroGradient = listOf(
            Color(palette.gradientStartHex),
            Color(palette.gradientMidHex),
            Color(palette.gradientEndHex)
        ),
        isDark = isDark,
        palette = palette
    )

    CompositionLocalProvider(LocalAppAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyFor(fontOption),
            shapes = TagihKuShapes,
            content = content
        )
    }
}
