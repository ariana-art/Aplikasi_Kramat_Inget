package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Latar aplikasi: warna solid dari tema.
 *
 * Nama file dipertahankan agar pemanggil lama tidak berubah. Tidak ada lagi
 * glow orb, blur, atau kilau diagonal: permukaan solid lebih terbaca di
 * bawah matahari dan lebih ringan di HP kelas bawah.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        content()
    }
}

/** Warna wadah ModalBottomSheet: solid agar isi tetap terbaca. */
@Composable
fun glassSheetContainerColor(): Color = MaterialTheme.colorScheme.surfaceContainerLow

/** Warna wadah dialog: solid agar isi tetap terbaca. */
@Composable
fun glassDialogContainerColor(): Color = MaterialTheme.colorScheme.surfaceContainerLowest

/** Warna garis tepi panel dan kartu. */
@Composable
fun glassBorderColor(): Color = MaterialTheme.colorScheme.outlineVariant

/** Warna lapisan gelap saat ModalBottomSheet terbuka. */
@Composable
fun glassSheetScrimColor(): Color {
    val accents = LocalAppAccents.current
    return if (accents.isDark) Color.Black.copy(alpha = 0.62f) else Color.Black.copy(alpha = 0.36f)
}
