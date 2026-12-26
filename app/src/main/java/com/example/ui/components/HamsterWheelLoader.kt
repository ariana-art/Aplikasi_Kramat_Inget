/*
 * From Uiverse.io by Nawsome - https://uiverse.io/Nawsome/wet-mayfly-23
 * MIT License, Copyright (c) Nawsome
 */
package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Port Compose dari loader "wheel and hamster" Uiverse.
 *
 * Seluruh geometri memakai satuan `em` seperti CSS aslinya (kanvas 12em x 12em),
 * sehingga proporsi, gerakan, dan urutan gambar tetap sama:
 * spoke (paling belakang) -> hamster -> ring roda (paling depan).
 */
@Composable
fun HamsterWheelLoader(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val transition = rememberInfiniteTransition(label = "hamsterWheel")

    // Roda berputar penuh tiap 1 detik.
    val wheelAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = DURATION_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheel"
    )

    // Badan naik-turun: 4deg -> 0deg -> 4deg.
    val bob by transition.animateFloat(
        initialValue = 4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = DURATION_MS
                4f at 0
                0f at DURATION_MS / 2
                4f at DURATION_MS
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "bob"
    )

    val headAngle by transition.animateWobble(amount = 8f, label = "head")
    val earAngle by transition.animateWobble(amount = 12f, label = "ear")
    val bodyAngle by transition.animateWobble(amount = -2f, label = "body")

    // Kedip: scaleY 1 -> 0 -> 1 pada 90%..100% siklus.
    val eyeScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = DURATION_MS
                1f at 0
                1f at (DURATION_MS * 0.9f).toInt()
                0f at (DURATION_MS * 0.95f).toInt()
                1f at DURATION_MS
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "eye"
    )

    val frontRight by transition.animateLimbs(from = 50f, to = -30f, label = "fr")
    val frontLeft by transition.animateLimbs(from = -30f, to = 50f, label = "fl")
    val backRight by transition.animateLimbs(from = -60f, to = 20f, label = "br")
    val backLeft by transition.animateLimbs(from = 20f, to = -60f, label = "bl")
    val tailAngle by transition.animateLimbs(from = 30f, to = 10f, label = "tail")

    Canvas(
        modifier = modifier
            .size(size)
            .aspectRatio(1f)
            .semantics {
                contentDescription =
                    "Hamster oranye berlari di roda logam, animasi pemuat"
            }
    ) {
        val em = this.size.minDimension / 12f
        val center = Offset(6f * em, 6f * em)

        // ---------- Spoke (paling belakang) ----------
        rotate(degrees = -wheelAngle, pivot = center) {
            drawLine(
                color = Gray55,
                start = Offset(center.x - 5.9f * em, center.y),
                end = Offset(center.x + 5.9f * em, center.y),
                strokeWidth = 0.5f * em,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = Gray60, radius = 0.55f * em, center = center)

        // ---------- Hamster ----------
        translate(left = 1.7f * em, top = 7.85f * em) {
            rotate(degrees = bob, pivot = Offset(3.5f * em, 0f)) {
                translate(left = 2f * em, top = 0.25f * em) {
                    rotate(degrees = bodyAngle, pivot = Offset(0.765f * em, 1.5f * em)) {
                        drawHamsterBody(em)

                        // Kepala (anak dari body, seperti DOM aslinya)
                        translate(left = -2f * em, top = 0f) {
                            rotate(degrees = headAngle, pivot = Offset(2.75f * em, 1.25f * em)) {
                                drawHead(em, earAngle, eyeScale)
                            }
                        }

                        // Kaki depan
                        rotate(degrees = frontRight, pivot = Offset(1f * em, 2f * em)) {
                            drawFrontLimb(em, atX = 0.5f * em, atY = 2f * em, light = false)
                        }
                        rotate(degrees = frontLeft, pivot = Offset(1f * em, 2f * em)) {
                            drawFrontLimb(em, atX = 0.5f * em, atY = 2f * em, light = true)
                        }
                        // Kaki belakang
                        rotate(degrees = backRight, pivot = Offset(3.55f * em, 1.75f * em)) {
                            drawBackLimb(em, atX = 2.8f * em, atY = 1f * em, light = false)
                        }
                        rotate(degrees = backLeft, pivot = Offset(3.55f * em, 1.75f * em)) {
                            drawBackLimb(em, atX = 2.8f * em, atY = 1f * em, light = true)
                        }
                        // Ekor
                        rotate(degrees = tailAngle, pivot = Offset(4.25f * em, 1.75f * em)) {
                            drawRoundRect(
                                color = Pink85,
                                topLeft = Offset(4f * em, 1.5f * em),
                                size = Size(1f * em, 0.5f * em),
                                cornerRadius = CornerRadius(0.25f * em, 0.25f * em)
                            )
                        }
                    }
                }
            }
        }

        // ---------- Ring roda (paling depan) ----------
        drawCircle(
            color = Gray60,
            radius = 5.72f * em,
            center = center,
            style = Stroke(width = 0.5f * em)
        )
    }
}

private const val DURATION_MS = 1000

private val Gray55 = Color(0xFF8C8C8C)
private val Gray60 = Color(0xFF999999)
private val Tan55 = Color(0xFFF48C25)
private val Tan80 = Color(0xFFFACD9E)
private val Tan90 = Color(0xFFFCE6CE)
private val Pink85 = Color(0xFFFBB6B6)
private val Pink75 = Color(0xFFF98686)

/** Gerakan bergoyang 0 -> X -> 0 -> X -> 0 (meniru keyframes 12.5% pada CSS). */
@Composable
private fun androidx.compose.animation.core.InfiniteTransition.animateWobble(
    amount: Float,
    label: String
) = animateFloat(
    initialValue = 0f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
        animation = keyframes {
            durationMillis = DURATION_MS
            0f at 0
            amount at 125
            0f at 250
            amount at 375
            0f at 500
            amount at 625
            0f at 750
            amount at 875
            0f at DURATION_MS
        },
        repeatMode = RepeatMode.Restart
    ),
    label = label
)

/** Ayunan kaki/ekor bolak-balik: nilai `from` di 0% dan `to` di 12.5% (selang-seling). */
@Composable
private fun androidx.compose.animation.core.InfiniteTransition.animateLimbs(
    from: Float,
    to: Float,
    label: String
) = animateFloat(
    initialValue = from,
    targetValue = from,
    animationSpec = infiniteRepeatable(
        animation = keyframes {
            durationMillis = DURATION_MS
            from at 0
            to at 125
            from at 250
            to at 375
            from at 500
            to at 625
            from at 750
            to at 875
            from at DURATION_MS
        },
        repeatMode = RepeatMode.Restart
    ),
    label = label
)

private fun DrawScope.drawHamsterBody(em: Float) {
    val bodyTopLeft = Offset(0f, 0f)
    val bodySize = Size(4.5f * em, 3f * em)
    val bodyRadius = CornerRadius(1.4f * em, 1.2f * em)
    val bodyPath = Path().apply {
        addRoundRect(RoundRect(Rect(bodyTopLeft, bodySize), bodyRadius))
    }

    drawRoundRect(
        color = Tan90,
        topLeft = bodyTopLeft,
        size = bodySize,
        cornerRadius = bodyRadius
    )
    // Perut/rim oranye di bagian bawah (meniru inset shadow CSS)
    clipPath(bodyPath) {
        drawRect(
            color = Tan55,
            topLeft = Offset(0f, 1.72f * em),
            size = Size(4.5f * em, 1.3f * em)
        )
    }
    // Sorotan terang di punggung
    clipPath(bodyPath) {
        drawOval(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(0.55f * em, 0.12f * em),
            size = Size(2.4f * em, 0.9f * em)
        )
    }
}

private fun DrawScope.drawHead(em: Float, earAngle: Float, eyeScale: Float) {
    val headTopLeft = Offset(0f, 0f)
    val headSize = Size(2.75f * em, 2.5f * em)
    val headRadius = CornerRadius(1.5f * em, 1.15f * em)
    val headPath = Path().apply {
        addRoundRect(RoundRect(Rect(headTopLeft, headSize), headRadius))
    }

    drawRoundRect(
        color = Tan55,
        topLeft = headTopLeft,
        size = headSize,
        cornerRadius = headRadius
    )
    // Pipi/muka lebih terang
    clipPath(headPath) {
        drawOval(
            color = Tan80,
            topLeft = Offset(0.1f * em, 0.55f * em),
            size = Size(2.1f * em, 1.7f * em)
        )
    }
    // Moncong kiri
    drawCircle(
        color = Tan80,
        radius = 0.62f * em,
        center = Offset(0.1f * em, 1.45f * em)
    )

    // Telinga
    translate(left = 2.25f * em, top = -0.25f * em) {
        rotate(degrees = earAngle, pivot = Offset(0.375f * em, 0.5625f * em)) {
            drawCircle(color = Pink85, radius = 0.375f * em, center = Offset(0.375f * em, 0.375f * em))
            drawCircle(
                color = Tan55,
                radius = 0.375f * em,
                center = Offset(0.375f * em, 0.375f * em),
                style = Stroke(width = 0.12f * em)
            )
        }
    }

    // Mata (berkedip dengan scaleY)
    val eyeH = (0.5f * em * eyeScale).coerceAtLeast(0.02f * em)
    drawOval(
        color = Color(0xFF111111),
        topLeft = Offset(1.25f * em, 0.375f * em + (0.25f * em - eyeH / 2f)),
        size = Size(0.5f * em, eyeH)
    )

    // Hidung
    drawCircle(color = Pink75, radius = 0.13f * em, center = Offset(0.06f * em, 0.9f * em))
}

private fun DrawScope.drawFrontLimb(em: Float, atX: Float, atY: Float, light: Boolean) {
    val base = if (light) Tan90 else Tan80
    drawRoundRect(
        color = base,
        topLeft = Offset(atX, atY),
        size = Size(1f * em, 1.5f * em),
        cornerRadius = CornerRadius(0.45f * em, 0.35f * em)
    )
    // Ujung kaki oranye/pink
    drawRoundRect(
        color = if (light) Pink85 else Pink75,
        topLeft = Offset(atX, atY + 1.15f * em),
        size = Size(1f * em, 0.35f * em),
        cornerRadius = CornerRadius(0.18f * em, 0.18f * em)
    )
}

private fun DrawScope.drawBackLimb(em: Float, atX: Float, atY: Float, light: Boolean) {
    val base = if (light) Tan90 else Tan80
    drawRoundRect(
        color = base,
        topLeft = Offset(atX, atY),
        size = Size(1.5f * em, 2.5f * em),
        cornerRadius = CornerRadius(0.75f * em, 0.75f * em)
    )
    drawRoundRect(
        color = if (light) Pink85 else Pink75,
        topLeft = Offset(atX, atY + 1.85f * em),
        size = Size(1.5f * em, 0.65f * em),
        cornerRadius = CornerRadius(0.3f * em, 0.3f * em)
    )
}