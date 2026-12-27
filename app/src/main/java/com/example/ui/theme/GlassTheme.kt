package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/**
 * Latar belakang ambient global untuk mode Full Glass.
 *
 * Menyusun gradasi vertikal lembut dan beberapa "glow orb" radial dari palet
 * aktif sehingga panel kaca transparan di atasnya menampilkan kedalaman dan
 * efek buram (blur) yang khas. Pada Android 12+ (API 31+) orb lembut diblur
 * secara nyata; di versi lama tetap halus berkat radial gradient.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val accents = LocalAppAccents.current
    val isDark = accents.isDark
    val scheme = MaterialTheme.colorScheme

    if (!accents.isGlass) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(scheme.background)
        ) {
            content()
        }
        return
    }

    // Warna dasar diambil dari palet solid (base backdropColors) agar
    // background transparan pada skema kaca tidak menggerus gradasi.
    val backdrop = accents.backdropColors
    val baseTop = backdrop.getOrElse(0) { if (isDark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest }
    val baseMid = backdrop.getOrElse(1) { baseTop }
    val baseBottom = backdrop.getOrElse(2) { baseTop }

    val g1 = accents.heroGradient.getOrElse(0) { scheme.primary }
    val g2 = accents.heroGradient.getOrElse(1) { scheme.secondary }
    val g3 = accents.heroGradient.getOrElse(2) { scheme.tertiary }

    val orbAlphaTop = if (isDark) 0.52f else 0.42f
    val orbAlphaMid = if (isDark) 0.44f else 0.34f
    val orbAlphaLow = if (isDark) 0.40f else 0.32f

    val orbsModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .fillMaxSize()
            .blur(56.dp)
    } else {
        Modifier.fillMaxSize()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseTop,
                        baseMid,
                        baseBottom
                    )
                )
            )
    ) {
        Canvas(modifier = orbsModifier) {
            drawAmbientOrb(
                color = g1,
                center = Offset(size.width * 0.12f, size.height * 0.14f),
                radius = size.maxDimension * 0.52f,
                alpha = orbAlphaTop
            )
            drawAmbientOrb(
                color = g2,
                center = Offset(size.width * 0.94f, size.height * 0.32f),
                radius = size.maxDimension * 0.46f,
                alpha = orbAlphaMid
            )
            drawAmbientOrb(
                color = g3,
                center = Offset(size.width * 0.24f, size.height * 0.78f),
                radius = size.maxDimension * 0.54f,
                alpha = orbAlphaLow
            )
            drawAmbientOrb(
                color = g2,
                center = Offset(size.width * 0.86f, size.height * 0.96f),
                radius = size.maxDimension * 0.48f,
                alpha = orbAlphaMid * 0.9f
            )
            // Kilau diagonal halus dari kiri atas untuk aksen kaca
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.06f else 0.30f),
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.02f else 0.10f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height * 0.85f)
                )
            )
        }

        // Lapisan tambahan di atas backdrop (konten aplikasi)
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

/**
 * Warna container untuk ModalBottomSheet & overlay dialog.
 * Pada Full Glass memakai permukaan kaca lebih pekat agar konten tetap terbaca,
 * sedangkan pada Klasik 3D memakai permukaan solid putih/gelap.
 */
@Composable
fun glassSheetContainerColor(): Color {
    val accents = LocalAppAccents.current
    val scheme = MaterialTheme.colorScheme
    return if (accents.isGlass) {
        scheme.surfaceContainerHigh.copy(alpha = if (accents.isDark) 0.92f else 0.94f)
    } else {
        scheme.surfaceContainerLowest
    }
}

/**
 * Warna container untuk Dialog kustom agar konsisten dengan gaya tema aktif.
 */
@Composable
fun glassDialogContainerColor(): Color {
    val accents = LocalAppAccents.current
    val scheme = MaterialTheme.colorScheme
    return if (accents.isGlass) {
        scheme.surfaceContainerLowest.copy(alpha = if (accents.isDark) 0.94f else 0.96f)
    } else {
        scheme.surfaceContainerLowest
    }
}

/**
 * Warna rim/border kaca tipis untuk panel & kartu Full Glass.
 */
@Composable
fun glassBorderColor(): Color {
    val accents = LocalAppAccents.current
    return if (accents.isGlass) {
        if (accents.isDark) Color.White.copy(alpha = 0.20f)
        else Color.White.copy(alpha = 0.78f)
    } else {
        if (accents.isDark) Color.White.copy(alpha = 0.10f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
}

/** Warna overlay scrim saat ModalBottomSheet terbuka. */
@Composable
fun glassSheetScrimColor(): Color {
    val accents = LocalAppAccents.current
    return if (accents.isDark) Color.Black.copy(alpha = 0.62f) else Color.Black.copy(alpha = 0.36f)
}

private fun DrawScope.drawAmbientOrb(
    color: Color,
    center: Offset,
    radius: Float,
    alpha: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = alpha),
                color.copy(alpha = alpha * 0.45f),
                Color.Transparent
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
