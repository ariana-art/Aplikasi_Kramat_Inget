package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Permukaan kartu aplikasi: solid, rata, garis tepi tipis.
 *
 * Nama komponen lama dipertahankan agar semua layar tetap memanggil API yang
 * sama. Tidak ada bayangan berwarna, kilau kaca, atau bevel: hierarki dibuat
 * dari warna, ukuran, dan jarak, bukan dari efek.
 */
@Composable
fun Modifier.surface3D(
    shape: Shape = RoundedCornerShape(18.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    elevation: Dp = 0.dp,
    lipDepth: Dp = 0.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    shadowTint: Color? = null
): Modifier {
    val resolvedBorder = borderColor ?: MaterialTheme.colorScheme.outlineVariant
    return this
        .clip(shape)
        .background(containerColor, shape)
        .border(width = borderWidth, color = resolvedBorder, shape = shape)
}

/** Wadah kartu solid dengan ripple sentuh bila bisa diketuk. */
@Composable
fun Card3D(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    elevation: Dp = 0.dp,
    lipDepth: Dp = 0.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    shadowTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(),
            onClick = onClick
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .surface3D(
                shape = shape,
                containerColor = containerColor,
                borderColor = borderColor,
                borderWidth = borderWidth
            )
            .then(clickModifier),
        content = content
    )
}

/** Ubin atau tombol utama: warna solid, tanpa gradasi dan kilau. */
@Composable
fun Modifier.raisedTile3D(
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color,
    elevation: Dp = 0.dp,
    lipDepth: Dp = 0.dp
): Modifier {
    return this
        .clip(shape)
        .background(containerColor, shape)
}

/** Alas ikon: lingkaran atau kotak membulat berwarna solid. */
@Composable
fun IconOrb3D(
    baseColor: Color,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    elevation: Dp = 0.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(baseColor, shape),
        content = content
    )
}

/** Label status kecil berbentuk pill berwarna solid. */
@Composable
fun Pill3D(
    backgroundColor: Color,
    borderColor: Color? = null,
    shape: Shape = RoundedCornerShape(999.dp),
    elevation: Dp = 0.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .then(
                if (borderColor != null) {
                    Modifier.border(width = 1.dp, color = borderColor, shape = shape)
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

/** Lencana jumlah chat belum dibaca, maksimal tampil 99+. */
@Composable
fun ChatUnreadBadge3D(
    count: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (count <= 0) return
    val label = if (count > 99) "99+" else count.toString()
    val minSize = if (compact) 18.dp else 24.dp
    val hPad = if (compact) 5.dp else 7.dp
    val fontSize = if (compact) 10.sp else 11.5.sp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clip(CircleShape)
            .background(Color(0xFFB3261E), CircleShape)
            .border(width = 1.5.dp, color = Color.White, shape = CircleShape)
            .padding(horizontal = hPad, vertical = 1.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Wadah navbar bawah: solid dengan garis atas tipis. */
@Composable
fun BottomBar3DContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        content()
    }
}
