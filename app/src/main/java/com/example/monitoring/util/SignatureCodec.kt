package com.example.monitoring.util

import android.graphics.Path as AndroidPath
import androidx.compose.ui.geometry.Offset
import java.util.Locale

/**
 * Encodes/decodes normalized [0f..1f] polyline strokes so signatures render crisply as vector paths
 * in both Compose UI previews and generated A4 PDF documents.
 */
object SignatureCodec {
    fun encode(strokes: List<List<Offset>>): String {
        return strokes
            .filter { it.isNotEmpty() }
            .joinToString("|") { stroke ->
                stroke.joinToString(";") { pt ->
                    String.format(Locale.US, "%.4f,%.4f", pt.x.coerceIn(0f, 1f), pt.y.coerceIn(0f, 1f))
                }
            }
    }

    fun decode(data: String): List<List<Offset>> {
        if (data.isBlank()) return emptyList()
        return data.split("|")
            .mapNotNull { strokeStr ->
                val pts = strokeStr.split(";")
                    .mapNotNull { pair ->
                        val parts = pair.split(",")
                        if (parts.size != 2) return@mapNotNull null
                        val x = parts[0].toFloatOrNull() ?: return@mapNotNull null
                        val y = parts[1].toFloatOrNull() ?: return@mapNotNull null
                        Offset(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
                    }
                if (pts.isEmpty()) null else pts
            }
    }

    fun toAndroidPath(data: String, left: Float, top: Float, width: Float, height: Float): AndroidPath {
        val path = AndroidPath()
        val strokes = decode(data)
        for (stroke in strokes) {
            if (stroke.isEmpty()) continue
            val first = stroke.first()
            path.moveTo(left + first.x * width, top + first.y * height)
            if (stroke.size == 1) {
                path.lineTo(left + first.x * width + 0.5f, top + first.y * height + 0.5f)
            } else {
                for (i in 1 until stroke.size) {
                    val prev = stroke[i - 1]
                    val curr = stroke[i]
                    val midX = (prev.x + curr.x) / 2f
                    val midY = (prev.y + curr.y) / 2f
                    path.quadTo(
                        left + prev.x * width,
                        top + prev.y * height,
                        left + midX * width,
                        top + midY * height
                    )
                }
                val last = stroke.last()
                path.lineTo(left + last.x * width, top + last.y * height)
            }
        }
        return path
    }
}
