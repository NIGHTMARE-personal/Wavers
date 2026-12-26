package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.EqBand
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import kotlin.math.max
import kotlin.math.min

@Composable
fun EqCurveChart(
    bands: List<EqBand>,
    compact: Boolean = false,
    highlightIndex: Int? = null,
    modifier: Modifier = Modifier,
) {
    val colors = WaversTheme.colors
    val sizeMod = if (compact) {
        modifier
            .width(108.dp)
            .height(34.dp)
    } else {
        modifier
            .fillMaxWidth()
            .height(132.dp)
    }

    // Reuse Paint, PathEffect, Path, and coordinate arrays across redraws to avoid GC churn.
    val dashFull = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 8f)) }
    val dashCompact = remember { PathEffect.dashPathEffect(floatArrayOf(4f, 6f)) }
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val labelPaint = remember(colors.inkSubtle) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            color = colors.inkSubtle.toArgb()
            textAlign = android.graphics.Paint.Align.RIGHT
            typeface = android.graphics.Typeface.MONOSPACE
        }
    }
    val xs = remember(bands.size) { FloatArray(bands.size) }
    val ys = remember(bands.size) { FloatArray(bands.size) }

    // Single lightweight Animatable interpolates all 10 bands simultaneously (0 animators on compact sparkline).
    val fromGains = remember(bands.size) { FloatArray(bands.size) { bands[it].gain.coerceIn(-12f, 12f) } }
    val toGains = remember(bands.size) { FloatArray(bands.size) { bands[it].gain.coerceIn(-12f, 12f) } }
    val morph = remember { Animatable(1f) }
    val gainsKey = remember(bands) {
        var hash = 1
        for (i in bands.indices) {
            hash = 31 * hash + bands[i].gain.toBits()
        }
        hash
    }

    LaunchedEffect(gainsKey, compact) {
        if (compact) {
            for (i in bands.indices) {
                val g = bands[i].gain.coerceIn(-12f, 12f)
                fromGains[i] = g
                toGains[i] = g
            }
            return@LaunchedEffect
        }
        val t = morph.value
        for (i in bands.indices) {
            fromGains[i] = fromGains[i] + (toGains[i] - fromGains[i]) * t
            toGains[i] = bands[i].gain.coerceIn(-12f, 12f)
        }
        morph.snapTo(0f)
        morph.animateTo(1f, animationSpec = WaversMotion.EqCurveSpringFloat)
    }

    Canvas(
        modifier = sizeMod.semantics {
            contentDescription = "10-band equalizer frequency response curve"
        },
    ) {
        val count = bands.size
        if (count == 0) return@Canvas
        val padLeft = if (compact) 4.dp.toPx() else 36.dp.toPx()
        val padRight = if (compact) 4.dp.toPx() else 10.dp.toPx()
        val padY = if (compact) 4.dp.toPx() else 16.dp.toPx()
        val innerW = size.width - padLeft - padRight
        val innerH = size.height - padY * 2f
        val midY = padY + innerH / 2f
        val halfH = innerH / 2f
        val stroke1 = 1.dp.toPx()

        if (!compact) {
            drawLine(colors.gridLine, Offset(padLeft, padY), Offset(size.width - padRight, padY), stroke1, pathEffect = dashFull)
            drawLine(colors.ringStrong, Offset(padLeft, midY), Offset(size.width - padRight, midY), stroke1)
            drawLine(colors.gridLine, Offset(padLeft, padY + innerH), Offset(size.width - padRight, padY + innerH), stroke1, pathEffect = dashFull)

            labelPaint.textSize = 9.5.dp.toPx()
            val textOffsetX = padLeft - 6.dp.toPx()
            val textPad = 3.dp.toPx()
            val nc = drawContext.canvas.nativeCanvas
            nc.drawText("+12", textOffsetX, padY + textPad, labelPaint)
            nc.drawText("0 dB", textOffsetX, midY + textPad, labelPaint)
            nc.drawText("-12", textOffsetX, padY + innerH + textPad, labelPaint)
        } else {
            drawLine(colors.gridLine, Offset(padLeft, midY), Offset(size.width - padRight, midY), stroke1, pathEffect = dashCompact)
        }

        val t = if (compact) 1f else morph.value
        val denom = max(1, count - 1).toFloat()
        for (i in 0 until count) {
            xs[i] = padLeft + (i / denom) * innerW
            val gain = if (compact) {
                bands[i].gain.coerceIn(-12f, 12f)
            } else {
                fromGains[i] + (toGains[i] - fromGains[i]) * t
            }
            ys[i] = midY - (gain / 12f) * halfH
        }

        linePath.reset()
        linePath.moveTo(xs[0], ys[0])
        for (i in 0 until count - 1) {
            val i0 = max(0, i - 1)
            val i3 = min(count - 1, i + 2)
            val cp1x = xs[i] + (xs[i + 1] - xs[i0]) / 6f
            val cp1y = ys[i] + (ys[i + 1] - ys[i0]) / 6f
            val cp2x = xs[i + 1] - (xs[i3] - xs[i]) / 6f
            val cp2y = ys[i + 1] - (ys[i3] - ys[i]) / 6f
            linePath.cubicTo(cp1x, cp1y, cp2x, cp2y, xs[i + 1], ys[i + 1])
        }

        fillPath.reset()
        fillPath.addPath(linePath)
        fillPath.lineTo(xs[count - 1], midY)
        fillPath.lineTo(xs[0], midY)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(colors.gilt.copy(alpha = 0.28f), colors.gilt.copy(alpha = 0.02f)),
                startY = padY,
                endY = padY + innerH,
            ),
        )
        drawPath(
            path = linePath,
            color = colors.gilt,
            style = Stroke(width = if (compact) 1.8.dp.toPx() else 2.4.dp.toPx(), cap = StrokeCap.Round),
        )

        if (!compact) {
            val activeR = 5.dp.toPx()
            val idleR = 3.2.dp.toPx()
            val activeStroke = Stroke(width = 2.4.dp.toPx())
            val idleStroke = Stroke(width = 1.8.dp.toPx())
            for (idx in 0 until count) {
                val center = Offset(xs[idx], ys[idx])
                val isCut = bands[idx].gain <= -3f
                val isActive = highlightIndex == idx
                val radius = if (isActive) activeR else idleR
                val ringColor = if (isCut) colors.accent else colors.gilt
                val fill = if (isCut) colors.accent else colors.surfaceElevated
                drawCircle(color = fill, radius = radius, center = center)
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = if (isActive) activeStroke else idleStroke,
                )
            }
        }
    }
}
