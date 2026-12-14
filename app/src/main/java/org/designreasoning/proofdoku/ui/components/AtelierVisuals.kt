package org.designreasoning.proofdoku.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * Infinite-DPI, animated procedural editorial blueprint header for LibraryScreen.
 * Replaces static raster hero assets (reclaiming ~63 KB APK space) while delivering
 * sharper light/dark theme-native vector craft.
 */
@Composable
fun AtelierHeroBlueprintCanvas(
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val palette = LocalProofPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val emerald = palette.emerald
    val amber = palette.amber

    val infiniteTransition = rememberInfiniteTransition(label = "atelierHero")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vectorPhase"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    val bgStart = if (isDark) Color(0xFF101829) else Color(0xFF132247)
    val bgEnd = if (isDark) Color(0xFF172744) else Color(0xFF1F3B7A)
    val gridInk = Color.White.copy(alpha = if (isDark) 0.08f else 0.11f)
    val cageInk = Color.White.copy(alpha = if (isDark) 0.18f else 0.24f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Deep architectural cobalt-slate editorial gradient
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(bgStart, bgEnd),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Soft radial studio spotlight behind geometric diagram
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.34f),
                    Color.Transparent
                ),
                center = Offset(w * 0.78f, h * 0.42f),
                radius = h * 1.15f
            ),
            radius = h * 1.15f,
            center = Offset(w * 0.78f, h * 0.42f)
        )

        // Subtle drafting paper grid in background
        val draftStep = 22.dp.toPx()
        var gx = 0f
        while (gx < w) {
            drawLine(gridInk, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += draftStep
        }
        var gy = 0f
        while (gy < h) {
            drawLine(gridInk, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += draftStep
        }

        // Right-aligned stylized 3x3 logic sub-grid diagram
        val latticeSize = (h * 0.86f).coerceAtMost(w * 0.44f)
        val cellSize = latticeSize / 3f
        val left = w - latticeSize - 18.dp.toPx()
        val top = (h - latticeSize) * 0.5f

        // Subtle glass backdrop for lattice
        drawRoundRect(
            color = Color.White.copy(alpha = 0.06f),
            topLeft = Offset(left, top),
            size = Size(latticeSize, latticeSize),
            cornerRadius = CornerRadius(10.dp.toPx())
        )

        // Witness cells (amber) and Conclusion cell (emerald)
        val witnessCoords = listOf(0 to 2, 1 to 0, 2 to 1)
        val targetCoord = 0 to 0

        for ((r, c) in witnessCoords) {
            val cellLeft = left + c * cellSize + 3.dp.toPx()
            val cellTop = top + r * cellSize + 3.dp.toPx()
            val inner = cellSize - 6.dp.toPx()
            drawRoundRect(
                color = amber.copy(alpha = 0.24f),
                topLeft = Offset(cellLeft, cellTop),
                size = Size(inner, inner),
                cornerRadius = CornerRadius(6.dp.toPx())
            )
            drawRoundRect(
                color = amber.copy(alpha = 0.75f),
                topLeft = Offset(cellLeft, cellTop),
                size = Size(inner, inner),
                cornerRadius = CornerRadius(6.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // Proved target cell (top-left of 3x3)
        val tLeft = left + targetCoord.second * cellSize + 3.dp.toPx()
        val tTop = top + targetCoord.first * cellSize + 3.dp.toPx()
        val tInner = cellSize - 6.dp.toPx()
        drawRoundRect(
            color = emerald.copy(alpha = 0.28f * glowPulse + 0.14f),
            topLeft = Offset(tLeft, tTop),
            size = Size(tInner, tInner),
            cornerRadius = CornerRadius(6.dp.toPx())
        )
        drawRoundRect(
            color = emerald.copy(alpha = 0.92f),
            topLeft = Offset(tLeft, tTop),
            size = Size(tInner, tInner),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )

        // Crisp 3x3 cage lines
        for (i in 0..3) {
            val stroke = if (i == 0 || i == 3) 1.8.dp.toPx() else 0.9.dp.toPx()
            val x = left + i * cellSize
            val y = top + i * cellSize
            drawLine(cageInk, Offset(x, top), Offset(x, top + latticeSize), strokeWidth = stroke)
            drawLine(cageInk, Offset(left, y), Offset(left + latticeSize, y), strokeWidth = stroke)
        }

        // Animated logical deduction vectors converging from witnesses to target
        val targetCenter = Offset(left + cellSize * 0.5f, top + cellSize * 0.5f)
        val dashEffect = PathEffect.dashPathEffect(
            intervals = floatArrayOf(10f, 8f),
            phase = -phase * 108f
        )
        for ((idx, coord) in witnessCoords.withIndex()) {
            val start = Offset(
                left + (coord.second + 0.5f) * cellSize,
                top + (coord.first + 0.5f) * cellSize
            )
            val ctrl = Offset(
                (start.x + targetCenter.x) * 0.5f + if (idx == 0) 0f else 10.dp.toPx(),
                (start.y + targetCenter.y) * 0.5f - 8.dp.toPx()
            )
            val arc = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(ctrl.x, ctrl.y, targetCenter.x, targetCenter.y)
            }
            drawPath(
                path = arc,
                color = Color.White.copy(alpha = 0.48f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
            )
            // Witness node dot
            drawCircle(
                color = amber,
                radius = 3.5.dp.toPx(),
                center = start
            )
        }

        // Pulsing Q.E.D. core node
        val coreRadius = (4.5f + 1.5f * sin(phase * 2.0 * PI).toFloat()).dp.toPx()
        drawCircle(
            color = emerald.copy(alpha = 0.35f),
            radius = coreRadius * 1.9f,
            center = targetCenter
        )
        drawCircle(
            color = Color.White,
            radius = coreRadius * 0.72f,
            center = targetCenter
        )
    }
}
