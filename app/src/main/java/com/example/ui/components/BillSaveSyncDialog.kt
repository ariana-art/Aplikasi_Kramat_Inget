package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.viewmodel.BillSaveSyncPhase
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassDialogContainerColor
import com.example.ui.viewmodel.BillSaveSyncState
import kotlinx.coroutines.delay

@Composable
fun BillSaveSyncProgressDialog(
    state: BillSaveSyncState,
    onDismiss: () -> Unit
) {
    if (state.phase == BillSaveSyncPhase.IDLE) return

    val isLoading = state.phase == BillSaveSyncPhase.SAVING_LOCAL ||
        state.phase == BillSaveSyncPhase.UPLOADING_ONLINE

    // Auto-close smoothly after data save confirmation so user can keep working
    LaunchedEffect(state.phase) {
        if (state.phase == BillSaveSyncPhase.SUCCESS_ONLINE ||
            state.phase == BillSaveSyncPhase.SAVED_LOCAL_ONLY
        ) {
            delay(1750L)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isLoading,
            dismissOnClickOutside = !isLoading
        )
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = glassDialogContainerColor(),
            border = BorderStroke(1.dp, glassBorderColor()),
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = state,
                contentKey = { it.phase },
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) +
                        scaleIn(initialScale = 0.92f, animationSpec = tween(220))) togetherWith
                        fadeOut(animationSpec = tween(160))
                },
                label = "bill_save_sync_content"
            ) { current ->
                val pulseTransition = rememberInfiniteTransition(label = "sync_pulse")
                val pulseScale by pulseTransition.animateFloat(
                    initialValue = 0.94f,
                    targetValue = 1.07f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(750, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulse_scale"
                )

                val isSuccess = current.phase == BillSaveSyncPhase.SUCCESS_ONLINE ||
                    current.phase == BillSaveSyncPhase.SAVED_LOCAL_ONLY
                val successScale = remember(current.phase) {
                    Animatable(if (isSuccess) 0.35f else 1f)
                }
                val rippleProgress = remember(current.phase) { Animatable(0f) }

                LaunchedEffect(current.phase) {
                    if (isSuccess) {
                        successScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }
                LaunchedEffect(current.phase) {
                    if (isSuccess) {
                        rippleProgress.snapTo(0f)
                        rippleProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                        )
                    }
                }

                val (icon, tint, containerColor) = when (current.phase) {
                    BillSaveSyncPhase.SAVING_LOCAL -> Triple(
                        Icons.Filled.PhoneAndroid,
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                    BillSaveSyncPhase.UPLOADING_ONLINE -> Triple(
                        Icons.Filled.CloudUpload,
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                    BillSaveSyncPhase.SUCCESS_ONLINE -> Triple(
                        Icons.Filled.CloudDone,
                        PaidGreen,
                        PaidGreenContainer
                    )
                    BillSaveSyncPhase.SAVED_LOCAL_ONLY -> Triple(
                        Icons.Filled.CheckCircle,
                        PaidGreen,
                        PaidGreenContainer
                    )
                    BillSaveSyncPhase.UPLOAD_FAILED -> Triple(
                        Icons.Filled.CloudOff,
                        DueTodayAmber,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                    BillSaveSyncPhase.ERROR -> Triple(
                        Icons.Filled.ErrorOutline,
                        MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.errorContainer
                    )
                    BillSaveSyncPhase.IDLE -> Triple(
                        Icons.Filled.CloudDone,
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                }

                val activeLoading = current.phase == BillSaveSyncPhase.SAVING_LOCAL ||
                    current.phase == BillSaveSyncPhase.UPLOADING_ONLINE

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(96.dp)
                    ) {
                        if (isSuccess) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .graphicsLayer {
                                        val s = 1f + (rippleProgress.value * 0.65f)
                                        scaleX = s
                                        scaleY = s
                                        alpha = (1f - rippleProgress.value).coerceIn(0f, 0.75f)
                                    }
                                    .clip(CircleShape)
                                    .border(3.dp, tint, CircleShape)
                            )
                        }
                        if (activeLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 4.dp,
                                color = tint,
                                trackColor = containerColor.copy(alpha = 0.45f),
                                modifier = Modifier.size(84.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .scale(
                                    when {
                                        activeLoading -> pulseScale
                                        isSuccess -> successScale.value
                                        else -> 1f
                                    }
                                )
                                .clip(CircleShape)
                                .background(containerColor)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = current.title,
                                tint = tint,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    // Two-step visual progress indicator
                    if (current.phase != BillSaveSyncPhase.ERROR) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SyncStepPill(
                                label = "1. Simpan HP",
                                done = current.phase != BillSaveSyncPhase.SAVING_LOCAL,
                                active = current.phase == BillSaveSyncPhase.SAVING_LOCAL,
                                failed = false,
                                modifier = Modifier.weight(1f)
                            )
                            SyncStepPill(
                                label = "2. Online DB",
                                done = current.phase == BillSaveSyncPhase.SUCCESS_ONLINE,
                                active = current.phase == BillSaveSyncPhase.UPLOADING_ONLINE,
                                failed = current.phase == BillSaveSyncPhase.UPLOAD_FAILED,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (activeLoading) {
                        Spacer(modifier = Modifier.height(2.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (current.phase) {
                                    BillSaveSyncPhase.SUCCESS_ONLINE,
                                    BillSaveSyncPhase.SAVED_LOCAL_ONLY -> "Selesai"
                                    BillSaveSyncPhase.ERROR -> "Tutup"
                                    else -> "Mengerti"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStepPill(
    label: String,
    done: Boolean,
    active: Boolean,
    failed: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = when {
        done -> PaidGreenContainer
        failed -> MaterialTheme.colorScheme.secondaryContainer
        active -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val fg: Color = when {
        done -> PaidGreen
        failed -> DueTodayAmber
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (active) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = fg,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            } else if (done) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            } else if (failed) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1
            )
        }
    }
}
