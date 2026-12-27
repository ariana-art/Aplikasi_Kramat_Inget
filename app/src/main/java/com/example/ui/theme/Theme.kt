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
import com.example.data.prefs.AppThemeStyle
import com.example.data.prefs.ThemeMode

@Immutable
data class AppAccentTokens(
    val heroGradient: List<Color>,
    val isDark: Boolean,
    val palette: AppThemePalette,
    val isGlass: Boolean = true,
    val backdropColors: List<Color> = heroGradient
)

val LocalAppAccents = staticCompositionLocalOf {
    AppAccentTokens(
        heroGradient = listOf(Color(0xFF0F766E), Color(0xFF0D9488), Color(0xFF0EA5E9)),
        isDark = false,
        palette = AppThemePalette.MINT_TEAL,
        isGlass = true,
        backdropColors = listOf(Color(0xFFF6F9F8), Color(0xFFF1F6F4), Color(0xFFF6F9F8))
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
    AppThemePalette.MOCHA_CREAM -> buildLightScheme(
        primary = Color(0xFFC0502A),
        primaryContainer = Color(0xFFF6DCD1),
        onPrimaryContainer = Color(0xFF3A1609),
        secondary = Color(0xFFA47864),
        secondaryContainer = Color(0xFFEFE3DC),
        onSecondaryContainer = Color(0xFF3B2A21),
        tertiary = Color(0xFF7A5C43),
        tertiaryContainer = Color(0xFFF1E7DC),
        onTertiaryContainer = Color(0xFF2E241B),
        background = Color(0xFFF3ECE4),
        surfaceLow = Color(0xFFEFE7DE),
        surfaceMid = Color(0xFFEAE1D6),
        surfaceHigh = Color(0xFFE3D8CB),
        surfaceHighest = Color(0xFFDCCFC0),
        outlineVariant = Color(0xFFD8CABB),
        onSurface = Color(0xFF2B211C),
        onSurfaceVariant = Color(0xFF6B5A4F)
    )
    AppThemePalette.DIGITAL_LAVENDER -> buildLightScheme(
        primary = Color(0xFF7B5CFF),
        primaryContainer = Color(0xFFE4DEFF),
        onPrimaryContainer = Color(0xFF1B1830),
        secondary = Color(0xFFFF7EB3),
        secondaryContainer = Color(0xFFFFE3EF),
        onSecondaryContainer = Color(0xFF4A1027),
        tertiary = Color(0xFF3FA9F5),
        tertiaryContainer = Color(0xFFDCF1FF),
        onTertiaryContainer = Color(0xFF06283D),
        background = Color(0xFFF2F0FA),
        surfaceLow = Color(0xFFEDEAF7),
        surfaceMid = Color(0xFFE7E3F3),
        surfaceHigh = Color(0xFFDFD9EE),
        surfaceHighest = Color(0xFFD6CDE8),
        outlineVariant = Color(0xFFD2C9EA),
        onSurface = Color(0xFF1B1830),
        onSurfaceVariant = Color(0xFF5B5470)
    )
    AppThemePalette.ACID_LIME -> buildLightScheme(
        primary = Color(0xFF57731B),
        primaryContainer = Color(0xFFE2F8C0),
        onPrimaryContainer = Color(0xFF1A2405),
        secondary = Color(0xFF0F766E),
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF042F2E),
        tertiary = Color(0xFF7A5A12),
        tertiaryContainer = Color(0xFFFFF0C7),
        onTertiaryContainer = Color(0xFF2A1D00),
        background = Color(0xFFF6FAF2),
        surfaceLow = Color(0xFFF1F6EC),
        surfaceMid = Color(0xFFEBF2E4),
        surfaceHigh = Color(0xFFE3EDDA),
        surfaceHighest = Color(0xFFDAE6CF),
        outlineVariant = Color(0xFFCFDCC2),
        onSurface = Color(0xFF14201A),
        onSurfaceVariant = Color(0xFF4A5A50)
    )
    AppThemePalette.MOLTEN_AMBER -> buildLightScheme(
        primary = Color(0xFFB26A00),
        primaryContainer = Color(0xFFFFECCF),
        onPrimaryContainer = Color(0xFF3A2000),
        secondary = Color(0xFFC2410C),
        secondaryContainer = Color(0xFFFFE2D8),
        onSecondaryContainer = Color(0xFF431407),
        tertiary = Color(0xFF0E7490),
        tertiaryContainer = Color(0xFFCFFAFE),
        onTertiaryContainer = Color(0xFF164E63),
        background = Color(0xFFFDF8F2),
        surfaceLow = Color(0xFFF8F1E8),
        surfaceMid = Color(0xFFF2E9DD),
        surfaceHigh = Color(0xFFEADDCC),
        surfaceHighest = Color(0xFFE1D2BE),
        outlineVariant = Color(0xFFD8C7B2),
        onSurface = Color(0xFF2A1C10),
        onSurfaceVariant = Color(0xFF6B5847)
    )
    AppThemePalette.VELVET_ORCHID -> buildLightScheme(
        primary = Color(0xFF7A2FE0),
        primaryContainer = Color(0xFFEADBFF),
        onPrimaryContainer = Color(0xFF24103D),
        secondary = Color(0xFFB23A87),
        secondaryContainer = Color(0xFFFFDCEE),
        onSecondaryContainer = Color(0xFF40102D),
        tertiary = Color(0xFF0E7490),
        tertiaryContainer = Color(0xFFCFFAFE),
        onTertiaryContainer = Color(0xFF164E63),
        background = Color(0xFFF8F5FD),
        surfaceLow = Color(0xFFF2EDFA),
        surfaceMid = Color(0xFFECE5F7),
        surfaceHigh = Color(0xFFE3D9F0),
        surfaceHighest = Color(0xFFDACDE9),
        outlineVariant = Color(0xFFD2C4E4),
        onSurface = Color(0xFF1D1230),
        onSurfaceVariant = Color(0xFF5C4A72)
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
    AppThemePalette.MOCHA_CREAM -> buildDarkScheme(
        primary = Color(0xFFF2A98C), onPrimary = Color(0xFF3A1609),
        primaryContainer = Color(0xFF7A3A22), primaryContainerText = Color(0xFFF6DCD1),
        secondary = Color(0xFFE7C3B2), secondaryContainer = Color(0xFF5A4437), secondaryContainerText = Color(0xFFEFE3DC),
        tertiary = Color(0xFFDCC3A6), tertiaryContainer = Color(0xFF4A3A2C), tertiaryContainerText = Color(0xFFF1E7DC),
        background = Color(0xFF14100D), surfaceLowest = Color(0xFF0D0A08), surfaceLow = Color(0xFF1A1512),
        surfaceMid = Color(0xFF221B17), surfaceHigh = Color(0xFF2B211C), surfaceHighest = Color(0xFF372A23),
        outlineVariant = Color(0xFF44352C)
    )
    AppThemePalette.DIGITAL_LAVENDER -> buildDarkScheme(
        primary = Color(0xFFC4B4FF), onPrimary = Color(0xFF1B1830),
        primaryContainer = Color(0xFF4A32B8), primaryContainerText = Color(0xFFE4DEFF),
        secondary = Color(0xFFFF9EC6), secondaryContainer = Color(0xFF5C2440), secondaryContainerText = Color(0xFFFFE3EF),
        tertiary = Color(0xFF9BD8FF), tertiaryContainer = Color(0xFF0E3A56), tertiaryContainerText = Color(0xFFDCF1FF),
        background = Color(0xFF0D0B16), surfaceLowest = Color(0xFF08060F), surfaceLow = Color(0xFF141120),
        surfaceMid = Color(0xFF1B1830), surfaceHigh = Color(0xFF241F3D), surfaceHighest = Color(0xFF2E2749),
        outlineVariant = Color(0xFF3A3260)
    )
    AppThemePalette.ACID_LIME -> buildDarkScheme(
        primary = Color(0xFFC8FF4D), onPrimary = Color(0xFF16200A),
        primaryContainer = Color(0xFF2F4413), primaryContainerText = Color(0xFFE2F8C0),
        secondary = Color(0xFF2DE2C4), secondaryContainer = Color(0xFF0C3B36), secondaryContainerText = Color(0xFFCCFBF1),
        tertiary = Color(0xFFFFD166), tertiaryContainer = Color(0xFF4A3A12), tertiaryContainerText = Color(0xFFFFF0C7),
        background = Color(0xFF000C0A), surfaceLowest = Color(0xFF000807), surfaceLow = Color(0xFF0A1210),
        surfaceMid = Color(0xFF101A17), surfaceHigh = Color(0xFF1C2420), surfaceHighest = Color(0xFF26332C),
        outlineVariant = Color(0xFF2E3D35)
    )
    AppThemePalette.MOLTEN_AMBER -> buildDarkScheme(
        primary = Color(0xFFFFB23F), onPrimary = Color(0xFF2A1600),
        primaryContainer = Color(0xFF6B3F0A), primaryContainerText = Color(0xFFFFECCF),
        secondary = Color(0xFFFF5A36), secondaryContainer = Color(0xFF4A1B12), secondaryContainerText = Color(0xFFFFE2D8),
        tertiary = Color(0xFF7DD3FC), tertiaryContainer = Color(0xFF0C3B44), tertiaryContainerText = Color(0xFFCFFAFE),
        background = Color(0xFF0C0906), surfaceLowest = Color(0xFF060403), surfaceLow = Color(0xFF120D09),
        surfaceMid = Color(0xFF1A1310), surfaceHigh = Color(0xFF231A12), surfaceHighest = Color(0xFF2E231A),
        outlineVariant = Color(0xFF3A2D22)
    )
    AppThemePalette.VELVET_ORCHID -> buildDarkScheme(
        primary = Color(0xFF9D4EFF), onPrimary = Color(0xFF1B0A33),
        primaryContainer = Color(0xFF3A1E63), primaryContainerText = Color(0xFFEADBFF),
        secondary = Color(0xFFE07FC0), secondaryContainer = Color(0xFF4A1F3C), secondaryContainerText = Color(0xFFFFDCEE),
        tertiary = Color(0xFF5BC8FF), tertiaryContainer = Color(0xFF0E3350), tertiaryContainerText = Color(0xFFCFFAFE),
        background = Color(0xFF0B0614), surfaceLowest = Color(0xFF070410), surfaceLow = Color(0xFF120B1E),
        surfaceMid = Color(0xFF191026), surfaceHigh = Color(0xFF1E1430), surfaceHighest = Color(0xFF281C3E),
        outlineVariant = Color(0xFF32254A)
    )
}

val TagihKuShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Mengubah ColorScheme solid menjadi palet kaca Full Glass: latar belakang
 * transparan agar backdrop ambient menyinari seluruh layar, sedangkan seluruh
 * permukaan surfaceContainer* menjadi kaca buram tipis dengan kontras teks terjaga.
 */
private fun ColorScheme.toGlassScheme(isDark: Boolean): ColorScheme {
    // Ambil warna dasar dari skema solid agar rona 11 palet tetap unik.
    val glassLowest = surfaceContainerLowest.copy(
        alpha = if (isDark) 0.58f else 0.72f
    )
    val glassLow = surfaceContainerLow.copy(
        alpha = if (isDark) 0.46f else 0.56f
    )
    val glassMid = surfaceContainer.copy(
        alpha = if (isDark) 0.44f else 0.48f
    )
    val glassHigh = surfaceContainerHigh.copy(
        alpha = if (isDark) 0.80f else 0.86f
    )
    val glassHighest = surfaceContainerHighest.copy(
        alpha = if (isDark) 0.88f else 0.92f
    )
    return copy(
        background = Color.Transparent,
        surface = Color.Transparent,
        surfaceVariant = surfaceContainerHigh.copy(alpha = if (isDark) 0.56f else 0.48f),
        surfaceContainerLowest = glassLowest,
        surfaceContainerLow = glassLow,
        surfaceContainer = glassMid,
        surfaceContainerHigh = glassHigh,
        surfaceContainerHighest = glassHighest,
        outline = outline.copy(alpha = if (isDark) 0.55f else 0.45f),
        outlineVariant = outlineVariant.copy(alpha = if (isDark) 0.42f else 0.44f)
    )
}

@Composable
fun TagihKuTheme(
    palette: AppThemePalette = AppThemePalette.MINT_TEAL,
    themeMode: ThemeMode = ThemeMode.LIGHT,
    themeStyle: AppThemeStyle = AppThemeStyle.FULL_GLASS,
    fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val isDark = darkTheme ?: when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val isGlass = themeStyle == AppThemeStyle.FULL_GLASS
    val baseColorScheme = if (isDark) darkSchemeFor(palette) else lightSchemeFor(palette)
    val colorScheme = if (isGlass) baseColorScheme.toGlassScheme(isDark) else baseColorScheme
    val accents = AppAccentTokens(
        heroGradient = listOf(
            Color(palette.gradientStartHex),
            Color(palette.gradientMidHex),
            Color(palette.gradientEndHex)
        ),
        isDark = isDark,
        palette = palette,
        isGlass = isGlass,
        backdropColors = listOf(
            baseColorScheme.background,
            baseColorScheme.surfaceContainerLow,
            baseColorScheme.background
        )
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
