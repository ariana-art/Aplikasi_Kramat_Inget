package com.example.monitoring.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.monitoring.ui.theme.RoyalBlueDark
import com.example.monitoring.util.SignatureCodec

@Composable
fun SignaturePadDialog(
    roleTitle: String,
    initialSignatureData: String,
    initialSignerName: String,
    onDismiss: () -> Unit,
    onSave: (strokeData: String, signerName: String) -> Unit
) {
    val strokes = remember(initialSignatureData) {
        mutableStateListOf<List<Offset>>().apply {
            addAll(SignatureCodec.decode(initialSignatureData))
        }
    }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var signerName by remember(initialSignerName) { mutableStateOf(initialSignerName) }
    var padSize by remember { mutableStateOf(IntSize(1, 1)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Draw,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Tanda Tangan Digital",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = roleTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Pure white drawing pad surface so ink looks identical to paper PDF
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { padSize = it }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val nx = (offset.x / padSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (offset.y / padSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        activeStroke = listOf(Offset(nx, ny))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val nx = (change.position.x / padSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (change.position.y / padSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        activeStroke = activeStroke + Offset(nx, ny)
                                    },
                                    onDragEnd = {
                                        if (activeStroke.isNotEmpty()) {
                                            strokes.add(activeStroke)
                                            activeStroke = emptyList()
                                        }
                                    },
                                    onDragCancel = {
                                        activeStroke = emptyList()
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Subtle guide line
                            drawLine(
                                color = Color(0xFFCBD5E1),
                                start = Offset(24f, size.height * 0.78f),
                                end = Offset(size.width - 24f, size.height * 0.78f),
                                strokeWidth = 1.5f
                            )
                            val allStrokes = if (activeStroke.isNotEmpty()) strokes + listOf(activeStroke) else strokes.toList()
                            allStrokes.forEach { pts ->
                                if (pts.isEmpty()) return@forEach
                                val path = Path()
                                path.moveTo(pts.first().x * size.width, pts.first().y * size.height)
                                if (pts.size == 1) {
                                    path.lineTo(pts.first().x * size.width + 1f, pts.first().y * size.height + 1f)
                                } else {
                                    for (i in 1 until pts.size) {
                                        val prev = pts[i - 1]
                                        val curr = pts[i]
                                        val mx = (prev.x + curr.x) / 2f
                                        val my = (prev.y + curr.y) / 2f
                                        path.quadraticTo(
                                            prev.x * size.width,
                                            prev.y * size.height,
                                            mx * size.width,
                                            my * size.height
                                        )
                                    }
                                    path.lineTo(pts.last().x * size.width, pts.last().y * size.height)
                                }
                                drawPath(
                                    path = path,
                                    color = RoyalBlueDark,
                                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        if (strokes.isEmpty() && activeStroke.isEmpty()) {
                            Text(
                                text = "Goreskan tanda tangan di sini",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                MonTextField(
                    value = signerName,
                    onValueChange = { signerName = it },
                    label = "Nama Terang (Opsional)",
                    placeholder = "Cth. Ahmad Fauzi",
                    testTag = "signer_name_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            strokes.clear()
                            activeStroke = emptyList()
                        },
                        modifier = Modifier.testTag("clear_signature_button")
                    ) {
                        Icon(Icons.Outlined.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bersihkan")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Batal")
                        }
                        Button(
                            onClick = {
                                onSave(SignatureCodec.encode(strokes.toList()), signerName)
                            },
                            modifier = Modifier.testTag("save_signature_button")
                        ) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SignaturePreviewBox(
    title: String,
    subtitle: String? = null,
    signatureData: String,
    signerName: String,
    dateText: String,
    onEditSignature: () -> Unit,
    onDateChange: (String) -> Unit,
    testTag: String
) {
    val hasSig = signatureData.isNotBlank()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onEditSignature,
                    modifier = Modifier.testTag(testTag)
                ) {
                    Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasSig) "Ubah TTD" else "Tanda Tangan")
                }
            }

            // Preview area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .clickable(onClick = onEditSignature),
                contentAlignment = Alignment.Center
            ) {
                if (hasSig) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp)) {
                        val decoded = SignatureCodec.decode(signatureData)
                        decoded.forEach { pts ->
                            if (pts.isEmpty()) return@forEach
                            val path = Path()
                            path.moveTo(pts.first().x * size.width, pts.first().y * size.height)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val curr = pts[i]
                                path.quadraticTo(
                                    prev.x * size.width,
                                    prev.y * size.height,
                                    ((prev.x + curr.x) / 2f) * size.width,
                                    ((prev.y + curr.y) / 2f) * size.height
                                )
                            }
                            path.lineTo(pts.last().x * size.width, pts.last().y * size.height)
                            drawPath(
                                path = path,
                                color = RoyalBlueDark,
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    if (signerName.isNotBlank()) {
                        Text(
                            text = "($signerName)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF334155),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 3.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Ketuk untuk membubuhkan tanda tangan",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            MonDateField(
                value = dateText,
                onValueChange = onDateChange,
                label = "Tanggal ($title)",
                testTag = "${testTag}_date"
            )
        }
    }
}
