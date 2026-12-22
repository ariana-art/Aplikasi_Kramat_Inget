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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppAccents

/**
 * Tactile 3D surface styling combining a colored ambient drop shadow, a subtle
 * vertical specular sheen, a thin top rim highlight, and a grounded bottom lip.
 */
@Composable
fun Modifier.surface3D(
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    elevation: Dp = 8.dp,
    lipDepth: Dp = 3.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    shadowTint: Color? = null
): Modifier {
    val isDark = LocalAppAccents.current.isDark
    val effectiveShadow = shadowTint ?: if (isDark) {
        Color.Black.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            .compositeOver(Color(0xFF0F172A).copy(alpha = 0.28f))
    }
    val topSheen = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.65f)
    }
    val bottomTint = if (isDark) {
        Color.Black.copy(alpha = 0.28f)
    } else {
        lerp(containerColor, Color(0xFF0F172A), 0.045f).copy(alpha = 0.55f)
    }
    val resolvedBorder = borderColor ?: if (isDark) {
        Color.White.copy(alpha = 0.11f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val lipColor = if (isDark) {
        Color.Black.copy(alpha = 0.52f)
    } else {
        lerp(containerColor, MaterialTheme.colorScheme.onSurface, 0.14f)
    }

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = effectiveShadow,
            spotColor = effectiveShadow
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    topSheen.compositeOver(containerColor),
                    containerColor,
                    bottomTint.compositeOver(containerColor)
                )
            ),
            shape = shape
        )
        .drawWithContent {
            drawContent()
            val lipPx = lipDepth.toPx()
            if (lipPx > 0f) {
                // Grounded bottom 3D bevel lip
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, lipColor.copy(alpha = 0.6f)),
                        startY = (size.height - lipPx * 2.2f).coerceAtLeast(0f),
                        endY = size.height
                    ),
                    topLeft = Offset(0f, (size.height - lipPx * 2.2f).coerceAtLeast(0f)),
                    size = Size(size.width, lipPx * 2.2f)
                )
            }
            // Delicate top specular highlight line
            val inset = 1.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.16f else 0.72f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.12f, inset),
                end = Offset(size.width * 0.88f, inset),
                strokeWidth = 1.2.dp.toPx()
            )
        }
        .border(BorderStroke(borderWidth, resolvedBorder), shape)
}

/**
 * Convenience container with tactile 3D depth, optional click ripple, and
 * soft bottom bevel lip.
 */
@Composable
fun Card3D(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    elevation: Dp = 8.dp,
    lipDepth: Dp = 3.dp,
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
                elevation = elevation,
                lipDepth = lipDepth,
                borderColor = borderColor,
                borderWidth = borderWidth,
                shadowTint = shadowTint
            )
            .then(clickModifier),
        content = content
    )
}

/**
 * Raised glossy 3D button/tile modifier suited for primary CTA tiles, FABs,
 * and icon pedestals.
 */
@Composable
fun Modifier.raisedTile3D(
    shape: Shape = RoundedCornerShape(18.dp),
    containerColor: Color,
    elevation: Dp = 9.dp,
    lipDepth: Dp = 3.5.dp
): Modifier {
    val isDark = LocalAppAccents.current.isDark
    val highlight = lerp(containerColor, Color.White, if (isDark) 0.14f else 0.34f)
    val deeper = lerp(containerColor, Color.Black, if (isDark) 0.24f else 0.12f)
    val lip = lerp(containerColor, Color.Black, if (isDark) 0.38f else 0.20f)
    val shadowColor = lerp(containerColor, Color.Black, 0.30f).copy(alpha = if (isDark) 0.65f else 0.42f)

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(colors = listOf(highlight, containerColor, deeper)),
            shape = shape
        )
        .drawWithContent {
            drawContent()
            val lipPx = lipDepth.toPx()
            drawRect(
                color = lip.copy(alpha = 0.55f),
                topLeft = Offset(0f, (size.height - lipPx).coerceAtLeast(0f)),
                size = Size(size.width, lipPx)
            )
            val rimY = 1.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.65f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.14f, rimY),
                end = Offset(size.width * 0.86f, rimY),
                strokeWidth = 1.5.dp.toPx()
            )
        }
        .border(
            width = 1.dp,
            color = Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
            shape = shape
        )
}

/**
 * Glossy 3D circular/rounded pedestal for icons & avatars.
 */
@Composable
fun IconOrb3D(
    baseColor: Color,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    elevation: Dp = 6.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalAppAccents.current.isDark
    val lightEdge = lerp(baseColor, Color.White, if (isDark) 0.22f else 0.42f)
    val darkEdge = lerp(baseColor, Color.Black, if (isDark) 0.25f else 0.12f)
    val shadowColor = lerp(baseColor, Color.Black, 0.28f).copy(alpha = if (isDark) 0.65f else 0.36f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(lightEdge, baseColor, darkEdge),
                    start = Offset(0f, 0f),
                    end = Offset(140f, 140f)
                )
            )
            .drawWithContent {
                drawContent()
                // Glossy spherical specular reflection at top-left
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.24f else 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = this.size.height * 0.52f
                    ),
                    topLeft = Offset(this.size.width * 0.14f, this.size.height * 0.08f),
                    size = Size(this.size.width * 0.72f, this.size.height * 0.36f),
                    cornerRadius = CornerRadius(this.size.width * 0.35f, this.size.height * 0.35f)
                )
            }
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (isDark) 0.18f else 0.62f),
                shape = shape
            ),
        content = content
    )
}

/**
 * Raised 3D pill container for compact tags/status badges.
 */
@Composable
fun Pill3D(
    backgroundColor: Color,
    borderColor: Color? = null,
    shape: Shape = RoundedCornerShape(999.dp),
    elevation: Dp = 3.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalAppAccents.current.isDark
    val lightEdge = lerp(backgroundColor, Color.White, if (isDark) 0.12f else 0.32f)
    val darkEdge = lerp(backgroundColor, Color.Black, if (isDark) 0.22f else 0.08f)
    val shadowColor = lerp(backgroundColor, Color.Black, 0.35f).copy(alpha = if (isDark) 0.5f else 0.24f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lightEdge, backgroundColor, darkEdge)))
            .border(
                width = 0.8.dp,
                color = borderColor ?: Color.White.copy(alpha = if (isDark) 0.15f else 0.65f),
                shape = shape
            ),
        content = content
    )
}

/**
 * Glossy 3D unread chat count bubble ("bobble chat nomer").
 * Displays exact count up to 99, then "99+".
 */
@Composable
fun ChatUnreadBadge3D(
    count: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (count <= 0) return
    val label = if (count > 99) "99+" else count.toString()
    val badgeTop = Color(0xFFFF6B6B)
    val badgeMid = Color(0xFFEF4444)
    val badgeBot = Color(0xFFB91C1C)
    val minSize = if (compact) 18.dp else 24.dp
    val hPad = if (compact) 5.dp else 7.dp
    val fontSize = if (compact) 10.sp else 11.5.sp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .shadow(
                elevation = if (compact) 4.dp else 6.dp,
                shape = CircleShape,
                ambientColor = Color(0xFFDC2626).copy(alpha = 0.65f),
                spotColor = Color(0xFFDC2626).copy(alpha = 0.65f)
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(badgeTop, badgeMid, badgeBot)))
            .drawWithContent {
                drawContent()
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.52f), Color.Transparent)
                    ),
                    topLeft = Offset(size.width * 0.16f, size.height * 0.08f),
                    size = Size(size.width * 0.68f, size.height * 0.36f)
                )
            }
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

/**
 * Tactile 3D navigation bar container wrapper with top bevel rim and deep soft shadow.
 */
@Composable
fun BottomBar3DContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = LocalAppAccents.current.isDark
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 14.dp,
        tonalElevation = 3.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.90f)
        ),
        modifier = modifier.drawWithContent {
            drawContent()
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.18f else 0.78f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.08f, 1.dp.toPx()),
                end = Offset(size.width * 0.92f, 1.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    ) {
        content()
    }
}
