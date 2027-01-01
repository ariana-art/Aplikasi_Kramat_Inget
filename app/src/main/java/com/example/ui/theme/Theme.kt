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
import androidx.compose.ui.graphics.lerp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppFontOption
import com.example.data.prefs.AppThemePalette
import com.example.data.prefs.AppThemeStyle
import com.example.data.prefs.ThemeMode

/**
 * Identitas visual tunggal Aplikasi Kramat Inget: Hijau Kramat dan emas.
 *
 * Warna dasar berasal dari palet rekomendasi terkurasi atau warna pilihan
 * sendiri. Apa pun warnanya, permukaan tetap solid tanpa kaca transparan,
 * glow, atau gradasi dekoratif, dan warna otomatis digelapkan atau
 * diterangkan secukupnya agar teks tetap terbaca di luar ruangan
 * (kontras minimal 4,5:1 untuk teks normal, kartu sapaan 9:1).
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

private fun channelLuminance(c: Float): Float =
    if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

private fun relativeLuminance(color: Color): Float =
    0.2126f * channelLuminance(color.red) +
        0.7152f * channelLuminance(color.green) +
        0.0722f * channelLuminance(color.blue)

private fun contrastRatio(a: Color, b: Color): Float {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

/** Gelapkan warna secukupnya sampai teks putih di atasnya mencapai target kontras. */
private fun darkenForWhiteText(seed: Color, target: Float): Color {
    var color = seed
    var step = 0
    while (contrastRatio(color, Color.White) < target && step < 40) {
        color = lerp(color, Color.Black, 0.08f)
        step++
    }
    return color
}

/** Terangkan warna secukupnya sampai terbaca di atas latar gelap. */
private fun lightenForDark(seed: Color, background: Color, target: Float): Color {
    var color = seed
    var step = 0
    while (contrastRatio(color, background) < target && step < 40) {
        color = lerp(color, Color.White, 0.08f)
        step++
    }
    return color
}

private fun lightSchemeFor(seed: Color): ColorScheme {
    val primary = darkenForWhiteText(seed, 4.6f)
    val deep = darkenForWhiteText(seed, 9f)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = lerp(seed, Color.White, 0.86f),
        onPrimaryContainer = deep,
        secondary = Color(0xFF7A5C00),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFF0C2),
        onSecondaryContainer = Color(0xFF4A3A00),
        tertiary = darkenForWhiteText(lerp(seed, Color(0xFF33665A), 0.45f), 4.6f),
        onTertiary = Color.White,
        tertiaryContainer = lerp(seed, Color.White, 0.88f),
        onTertiaryContainer = deep,
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        background = lerp(Color(0xFFF7F5EF), seed, 0.04f),
        onBackground = Color(0xFF17211C),
        surface = Color.White,
        onSurface = Color(0xFF17211C),
        surfaceVariant = lerp(Color(0xFFE9EDE8), seed, 0.05f),
        onSurfaceVariant = Color(0xFF46564D),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = lerp(Color(0xFFF1F3EF), seed, 0.04f),
        surfaceContainer = lerp(Color(0xFFE9EDE8), seed, 0.05f),
        surfaceContainerHigh = lerp(Color(0xFFDFE6DF), seed, 0.06f),
        surfaceContainerHighest = lerp(Color(0xFFD3DDD4), seed, 0.07f),
        outline = Color(0xFF6E7F74),
        outlineVariant = lerp(Color(0xFFD5DDD6), seed, 0.06f)
    )
}

private fun darkSchemeFor(seed: Color): ColorScheme {
    val background = lerp(Color(0xFF0E1512), seed, 0.07f)
    val primary = lightenForDark(seed, background, 7f)
    val deep = darkenForWhiteText(seed, 9f)
    return darkColorScheme(
        primary = primary,
        onPrimary = deep,
        primaryContainer = lerp(seed, Color.Black, 0.35f),
        onPrimaryContainer = lerp(seed, Color.White, 0.82f),
        secondary = Color(0xFFF5D67B),
        onSecondary = Color(0xFF3A2E00),
        secondaryContainer = Color(0xFF4A3E14),
        onSecondaryContainer = Color(0xFFF5E3A8),
        tertiary = lightenForDark(lerp(seed, Color(0xFFA9CFC2), 0.4f), background, 7f),
        onTertiary = deep,
        tertiaryContainer = lerp(seed, Color.Black, 0.45f),
        onTertiaryContainer = lerp(seed, Color.White, 0.85f),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        background = background,
        onBackground = Color(0xFFEBF2ED),
        surface = lerp(Color(0xFF131C17), seed, 0.07f),
        onSurface = Color(0xFFEBF2ED),
        surfaceVariant = lerp(Color(0xFF22302A), seed, 0.08f),
        onSurfaceVariant = Color(0xFFB7C4BB),
        surfaceContainerLowest = lerp(Color(0xFF18211C), seed, 0.08f),
        surfaceContainerLow = lerp(Color(0xFF1B2620), seed, 0.08f),
        surfaceContainer = lerp(Color(0xFF22302A), seed, 0.08f),
        surfaceContainerHigh = lerp(Color(0xFF2A3A31), seed, 0.08f),
        surfaceContainerHighest = lerp(Color(0xFF33463A), seed, 0.08f),
        outline = Color(0xFF7E9186),
        outlineVariant = lerp(Color(0xFF2E3E35), seed, 0.08f)
    )
}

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
    customColorHex: Long = 0xFF14532D,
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
    val seed = if (palette == AppThemePalette.CUSTOM) {
        Color(customColorHex)
    } else {
        Color(palette.seedHex)
    }
    val colorScheme = if (isDark) darkSchemeFor(seed) else lightSchemeFor(seed)
    val heroDeep = darkenForWhiteText(seed, 9f)
    val accents = AppAccentTokens(
        heroGradient = listOf(heroDeep, heroDeep, heroDeep),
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
