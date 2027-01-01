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

/**
 * Identitas visual tunggal Aplikasi Kramat Inget: Hijau Kramat dan emas.
 *
 * Satu palet terang dan satu palet gelap, permukaan solid, tanpa kaca
 * transparan, glow, atau gradasi dekoratif. Warna dipilih agar teks kecil
 * tetap terbaca di luar ruangan (kontras minimal 4,5:1 untuk teks normal).
 * Parameter palet, gaya, dan font lama dipertahankan pada tanda tangan
 * fungsi agar setelan tersimpan versi sebelumnya tetap terbaca, tetapi
 * tidak lagi mengubah tampilan.
 */
@Immutable
data class AppAccentTokens(
    val heroGradient: List<Color>,
    val isDark: Boolean,
    val palette: AppThemePalette,
    val isGlass: Boolean = false,
    val backdropColors: List<Color> = heroGradient
)

val KramatGreen = Color(0xFF14532D)
val KramatGreenDeep = Color(0xFF0B3D2E)
val KramatGold = Color(0xFFC9A227)
val KramatGoldBright = Color(0xFFFACC15)

val LocalAppAccents = staticCompositionLocalOf {
    AppAccentTokens(
        heroGradient = listOf(KramatGreenDeep, KramatGreenDeep, KramatGreenDeep),
        isDark = false,
        palette = AppThemePalette.MINT_TEAL,
        isGlass = false,
        backdropColors = listOf(Color(0xFFF7F5EF), Color(0xFFF7F5EF), Color(0xFFF7F5EF))
    )
}

private val KramatLightScheme: ColorScheme = lightColorScheme(
    primary = KramatGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBE0),
    onPrimaryContainer = KramatGreenDeep,
    secondary = Color(0xFF7A5C00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF0C2),
    onSecondaryContainer = Color(0xFF4A3A00),
    tertiary = Color(0xFF33665A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEBE6),
    onTertiaryContainer = Color(0xFF123B33),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF7F5EF),
    onBackground = Color(0xFF17211C),
    surface = Color.White,
    onSurface = Color(0xFF17211C),
    surfaceVariant = Color(0xFFE9EDE8),
    onSurfaceVariant = Color(0xFF46564D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F3EF),
    surfaceContainer = Color(0xFFE9EDE8),
    surfaceContainerHigh = Color(0xFFDFE6DF),
    surfaceContainerHighest = Color(0xFFD3DDD4),
    outline = Color(0xFF6E7F74),
    outlineVariant = Color(0xFFD5DDD6)
)

private val KramatDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFA7D7B5),
    onPrimary = KramatGreenDeep,
    primaryContainer = Color(0xFF1E4633),
    onPrimaryContainer = Color(0xFFDCEBE0),
    secondary = Color(0xFFF5D67B),
    onSecondary = Color(0xFF3A2E00),
    secondaryContainer = Color(0xFF4A3E14),
    onSecondaryContainer = Color(0xFFF5E3A8),
    tertiary = Color(0xFFA9CFC2),
    onTertiary = Color(0xFF123B33),
    tertiaryContainer = Color(0xFF23483F),
    onTertiaryContainer = Color(0xFFDCEBE6),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF0E1512),
    onBackground = Color(0xFFEBF2ED),
    surface = Color(0xFF131C17),
    onSurface = Color(0xFFEBF2ED),
    surfaceVariant = Color(0xFF22302A),
    onSurfaceVariant = Color(0xFFB7C4BB),
    surfaceContainerLowest = Color(0xFF0B100E),
    surfaceContainerLow = Color(0xFF161F1A),
    surfaceContainer = Color(0xFF1B2620),
    surfaceContainerHigh = Color(0xFF22302A),
    surfaceContainerHighest = Color(0xFF2A3A31),
    outline = Color(0xFF7E9186),
    outlineVariant = Color(0xFF2E3E35)
)

val TagihKuShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun TagihKuTheme(
    palette: AppThemePalette = AppThemePalette.MINT_TEAL,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeStyle: AppThemeStyle = AppThemeStyle.CLASSIC_3D,
    fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val isDark = darkTheme ?: when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) KramatDarkScheme else KramatLightScheme
    val accents = AppAccentTokens(
        heroGradient = listOf(KramatGreenDeep, KramatGreenDeep, KramatGreenDeep),
        isDark = isDark,
        palette = palette,
        isGlass = false,
        backdropColors = listOf(
            colorScheme.background,
            colorScheme.background,
            colorScheme.background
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
