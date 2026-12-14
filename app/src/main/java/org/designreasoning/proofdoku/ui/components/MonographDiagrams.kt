package org.designreasoning.proofdoku.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.engine.BenchmarkProfile
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.HorizonDataPoint
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofMonographCatalog
import org.designreasoning.proofdoku.engine.ProofPlate
import org.designreasoning.proofdoku.engine.WitnessLocus
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import kotlin.math.hypot

/**
 * Editorial geometric cover artwork for the Proof Monograph Table of Contents.
 * Pure Compose Canvas vector art — zero raster bloat.
 */
@Composable
fun MonographCoverArtCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0E172A), Color(0xFF1A2949), Color(0xFF0F2B36)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Subtle 9x9 blueprint grid in the right half
        val gridSize = minOf(w * 0.46f, h * 0.84f)
        val gx = w - gridSize - 18.dp.toPx()
        val gy = (h - gridSize) / 2f
        val step = gridSize / 9f

        // Highlight a subtle 2x2 X-Wing rectangle inside the blueprint
        val xwFill = Color(0xFF38BDF8).copy(alpha = 0.16f)
        val xwRows = listOf(0, 3)
        val xwCols = listOf(0, 3)
        for (r in xwRows) {
            drawRect(
                color = xwFill,
                topLeft = Offset(gx, gy + r * step),
                size = Size(gridSize, step)
            )
        }
        for (c in xwCols) {
            drawRect(
                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                topLeft = Offset(gx + c * step, gy),
                size = Size(step, gridSize)
            )
        }
        for (r in xwRows) {
            for (c in xwCols) {
                drawRect(
                    color = Color(0xFF38BDF8).copy(alpha = 0.65f),
                    topLeft = Offset(gx + c * step + 1.5f, gy + r * step + 1.5f),
                    size = Size(step - 3f, step - 3f),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
        }
        // Theorem cell highlight at R9C6
        drawRect(
            color = Color(0xFF10B981).copy(alpha = 0.82f),
            topLeft = Offset(gx + 5 * step + 1.5f, gy + 8 * step + 1.5f),
            size = Size(step - 3f, step - 3f)
        )

        // Grid lines
        for (i in 0..9) {
            val isCage = i % 3 == 0
            val stroke = if (isCage) 1.5.dp.toPx() else 0.6.dp.toPx()
            val alpha = if (isCage) 0.55f else 0.22f
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(gx + i * step, gy),
                end = Offset(gx + i * step, gy + gridSize),
                strokeWidth = stroke
            )
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(gx, gy + i * step),
                end = Offset(gx + gridSize, gy + i * step),
                strokeWidth = stroke
            )
        }

        // Decorative phase-horizon curve sweeping across bottom-left
        val curve = Path().apply {
            moveTo(0f, h * 0.88f)
            lineTo(w * 0.34f, h * 0.66f)
            lineTo(w * 0.36f, h * 0.24f)
            lineTo(w * 0.52f, h * 0.34f)
        }
        drawPath(
            path = curve,
            color = Color(0xFF10B981).copy(alpha = 0.28f),
            style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        )
    }
}

/**
 * Interactive illustrated Sudoku proof plate embedded inside a Monograph chapter.
 * Readers can tap ANY cited Witness to toggle it off and watch Clingo 6 recompute
 * Ambiguity live — proving irreducibility with their own eyes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveProofPlateFigure(
    plates: List<ProofPlate>,
    selectedPlateIndex: Int,
    omittedWitnesses: Set<Int>,
    inferenceBoard: InferenceBoard?,
    isChecking: Boolean,
    onSelectPlate: (Int) -> Unit,
    onToggleWitness: (Int) -> Unit,
    onRestoreAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val plate = plates.getOrNull(selectedPlateIndex) ?: return
    val palette = LocalProofPalette.current
    val activeCount = plate.witnesses.size - omittedWitnesses.size
    val theoremAmbiguity = inferenceBoard?.ambiguityAt(plate.theoremIndex)
    val theoremCandidates = inferenceBoard?.candidatesAt(plate.theoremIndex).orEmpty()
    val isCurrentlyProved = theoremAmbiguity == 1 && plate.theoremDigit in theoremCandidates

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monograph_plate_${plate.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (plates.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    plates.forEachIndexed { idx, p ->
                        FilterChip(
                            selected = idx == selectedPlateIndex,
                            onClick = { onSelectPlate(idx) },
                            label = {
                                Text(
                                    text = "${p.figureNumber} · Par ${p.par}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("plate_tab_${p.id}")
                        )
                    }
                }
            }

            // Plate Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${plate.figureNumber} — ${plate.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = plate.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = plate.tierBadge,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Live Clingo 6 Irreducibility Status Bar
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    omittedWitnesses.isEmpty() -> palette.emeraldContainer
                    isCurrentlyProved -> palette.amberContainer
                    else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        val statusText = when {
                            isChecking -> "Clingo 6 checking $activeCount / ${plate.par} Witnesses..."
                            omittedWitnesses.isEmpty() -> {
                                val ambLabel = theoremAmbiguity?.let { "Ambiguity $it" } ?: "Verified"
                                "Q.E.D. · ${CellCoord.fromIndex(plate.theoremIndex).label} = ${plate.theoremDigit} ($ambLabel · $activeCount/${plate.par} Witnesses)"
                            }
                            !isCurrentlyProved -> {
                                val amb = theoremAmbiguity ?: 9
                                "Proof Broken! Ambiguity = $amb (${theoremCandidates.sorted().joinToString(",")}) with $activeCount/${plate.par} Witnesses"
                            }
                            else -> "Still proved with $activeCount/${plate.par} Witnesses"
                        }
                        Text(
                            text = statusText,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (omittedWitnesses.isNotEmpty()) {
                        TextButton(
                            onClick = onRestoreAll,
                            modifier = Modifier.testTag("plate_restore_witnesses_button")
                        ) {
                            Text("Restore", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 9x9 Illustrated Grid
            MonographBoardGrid(
                plate = plate,
                omittedWitnesses = omittedWitnesses,
                inferenceBoard = inferenceBoard,
                onToggleWitness = onToggleWitness
            )

            // Legend Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendSwatch(color = palette.emerald, label = "Theorem ${CellCoord.fromIndex(plate.theoremIndex).label} = ${plate.theoremDigit}")
                LegendSwatch(color = palette.evidenceBg, label = "Witness (tap to drop)")
                plate.accentLegend?.let {
                    LegendSwatch(color = palette.amber, label = it)
                }
                plate.secondaryLegend?.let {
                    LegendSwatch(color = Color(0xFF7C3AED), label = it)
                }
            }

            // Figure Caption
            Text(
                text = plate.caption,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonographBoardGrid(
    plate: ProofPlate,
    omittedWitnesses: Set<Int>,
    inferenceBoard: InferenceBoard?,
    onToggleWitness: (Int) -> Unit
) {
    val palette = LocalProofPalette.current
    val primaryAccent = palette.amber
    val secondaryAccent = Color(0xFF7C3AED)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.boardSurface)
            .border(2.dp, palette.cageBorder, RoundedCornerShape(10.dp))
    ) {
        val digitSp = (maxWidth.value / 20f).coerceIn(11f, 20f).sp
        val microSp = (maxWidth.value / 56f).coerceIn(7f, 10f).sp

        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0..8) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    for (col in 0..8) {
                        val idx = row * 9 + col
                        val isTheorem = idx == plate.theoremIndex
                        val witnessDigit = plate.witnesses[idx]
                        val isActiveWitness = witnessDigit != null && idx !in omittedWitnesses
                        val isOmittedWitness = witnessDigit != null && idx in omittedWitnesses
                        val isAccent = idx in plate.accentCells
                        val isSecondary = idx in plate.secondaryAccentCells
                        val isRail = row in plate.highlightRows || col in plate.highlightCols

                        val amb = inferenceBoard?.ambiguityAt(idx)
                        val cands = inferenceBoard?.candidatesAt(idx).orEmpty()
                        val theoremProved = isTheorem && (amb == null || amb == 1) && omittedWitnesses.isEmpty()

                        val bgColor = when {
                            isTheorem && theoremProved -> palette.optimalBg
                            isTheorem -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            isActiveWitness -> palette.evidenceBg
                            isOmittedWitness -> MaterialTheme.colorScheme.surfaceVariant
                            isAccent -> primaryAccent.copy(alpha = 0.22f)
                            isSecondary -> secondaryAccent.copy(alpha = 0.18f)
                            isRail -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else -> palette.emptyCellBg
                        }

                        val rightStroke = if (col == 2 || col == 5) 1.8.dp else 0.6.dp
                        val bottomStroke = if (row == 2 || row == 5) 1.8.dp else 0.6.dp
                        val rightColor = if (col == 2 || col == 5) palette.cageBorder else palette.cellBorder
                        val bottomColor = if (row == 2 || row == 5) palette.cageBorder else palette.cellBorder

                        val desc = buildString {
                            append(CellCoord.fromIndex(idx).label)
                            if (isTheorem) append(", Theorem digit ${plate.theoremDigit}")
                            else if (isActiveWitness) append(", active Witness $witnessDigit, tap to drop")
                            else if (isOmittedWitness) append(", dropped Witness $witnessDigit, tap to restore")
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bgColor)
                                .drawBehind {
                                    if (col < 8) {
                                        val px = rightStroke.toPx()
                                        drawLine(
                                            color = rightColor,
                                            start = Offset(size.width - px / 2f, 0f),
                                            end = Offset(size.width - px / 2f, size.height),
                                            strokeWidth = px
                                        )
                                    }
                                    if (row < 8) {
                                        val px = bottomStroke.toPx()
                                        drawLine(
                                            color = bottomColor,
                                            start = Offset(0f, size.height - px / 2f),
                                            end = Offset(size.width, size.height - px / 2f),
                                            strokeWidth = px
                                        )
                                    }
                                }
                                .then(
                                    when {
                                        isTheorem -> Modifier.border(2.2.dp, if (theoremProved) palette.emerald else MaterialTheme.colorScheme.error)
                                        isOmittedWitness -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                                        isAccent -> Modifier.border(1.5.dp, primaryAccent)
                                        isSecondary -> Modifier.border(1.5.dp, secondaryAccent)
                                        else -> Modifier
                                    }
                                )
                                .then(
                                    if (witnessDigit != null) {
                                        Modifier.clickable { onToggleWitness(idx) }
                                    } else Modifier
                                )
                                .semantics { contentDescription = desc }
                                .testTag("plate_cell_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isActiveWitness -> {
                                    Text(
                                        text = witnessDigit.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = digitSp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.evidenceDigit
                                    )
                                }
                                isOmittedWitness -> {
                                    Text(
                                        text = witnessDigit.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = digitSp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                                    )
                                }
                                isTheorem -> {
                                    if (theoremProved || (amb == 1 && cands.isNotEmpty())) {
                                        Text(
                                            text = plate.theoremDigit.toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = digitSp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.emerald
                                        )
                                    } else {
                                        Text(
                                            text = if (cands.isNotEmpty()) cands.sorted().take(4).joinToString("") else "?",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = microSp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                amb == 1 && cands.isNotEmpty() -> {
                                    // Extra forced stepping stone discovered live!
                                    Text(
                                        text = cands.first().toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = (digitSp.value * 0.78f).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryAccent
                                    )
                                }
                                (isAccent || isSecondary) && amb != null && amb in 2..3 -> {
                                    Text(
                                        text = cands.sorted().joinToString(""),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = microSp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAccent) primaryAccent else secondaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Chapter II Interactive Plate 2.1: Tap ANY cell to move Theorem T and watch all 5
 * Witness Loci (4 + 4 + 12 + 24 + 36 = 80) recompute live under dihedral symmetry.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrbitExplorerFigure(
    theoremIndex: Int,
    onSelectTheorem: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    val theoremCoord = CellCoord.fromIndex(theoremIndex)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monograph_orbit_explorer"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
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
                        text = "Plate 2.1 — Live 5-Orbit Witness Lens",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any cell to relocate Theorem T and inspect its invariant orbits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.emeraldContainer
                ) {
                    Text(
                        text = theoremCoord.label,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.emerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Spatial seat badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "Seat: ${theoremCoord.seatInCage.label} of Home Cage ${theoremCoord.cage + 1} (${theoremCoord.cageSeatOnBoard.label} Cage of Board) · Always 20 Direct + 60 Remote = 80",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Interactive 9x9 Orbit Grid
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.boardSurface)
                    .border(2.dp, palette.cageBorder, RoundedCornerShape(10.dp))
            ) {
                val labelSp = (maxWidth.value / 24f).coerceIn(10f, 16f).sp
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0..8) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            for (c in 0..8) {
                                val idx = r * 9 + c
                                val isT = idx == theoremIndex
                                val locus = if (!isT) theoremCoord.witnessLocusOf(CellCoord(r, c)) else null
                                val bg = if (isT) {
                                    palette.emerald
                                } else {
                                    locusAccentColor(locus!!).copy(alpha = 0.24f)
                                }
                                val rightStroke = if (c == 2 || c == 5) 1.8.dp else 0.6.dp
                                val bottomStroke = if (r == 2 || r == 5) 1.8.dp else 0.6.dp
                                val rightColor = if (c == 2 || c == 5) palette.cageBorder else palette.cellBorder
                                val bottomColor = if (r == 2 || r == 5) palette.cageBorder else palette.cellBorder

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(bg)
                                        .drawBehind {
                                            if (c < 8) {
                                                val px = rightStroke.toPx()
                                                drawLine(
                                                    color = rightColor,
                                                    start = Offset(size.width - px / 2f, 0f),
                                                    end = Offset(size.width - px / 2f, size.height),
                                                    strokeWidth = px
                                                )
                                            }
                                            if (r < 8) {
                                                val px = bottomStroke.toPx()
                                                drawLine(
                                                    color = bottomColor,
                                                    start = Offset(0f, size.height - px / 2f),
                                                    end = Offset(size.width, size.height - px / 2f),
                                                    strokeWidth = px
                                                )
                                            }
                                        }
                                        .clickable { onSelectTheorem(idx) }
                                        .semantics {
                                            contentDescription = "${CellCoord(r, c).label}, ${if (isT) "Theorem" else locus?.singular}"
                                        }
                                        .testTag("orbit_cell_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isT) {
                                        Text(
                                            text = "T",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = labelSp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    } else {
                                        val code = when (locus) {
                                            WitnessLocus.CAGE_LINE -> "CL"
                                            WitnessLocus.CAGE_DIAGONAL -> "CD"
                                            WitnessLocus.LINE_RAY -> "LR"
                                            WitnessLocus.CHUTE_FLANK -> "CF"
                                            WitnessLocus.FAR_FIELD -> "FF"
                                            null -> ""
                                        }
                                        Text(
                                            text = code,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (labelSp.value * 0.62f).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = locusAccentColor(locus!!).copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Orbit counts legend
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (locus in WitnessLocus.entries) {
                    LegendSwatch(
                        color = locusAccentColor(locus),
                        label = "${locus.singular} (${locus.orbitSize})"
                    )
                }
            }
        }
    }
}

/**
 * Chapter V Interactive Plate 5.1: Custom Compose Canvas Phase-Transition Chart
 * plotting Witness Mass p (Par 4..24) against extraForced(W, T), highlighting the
 * Unavoidable-Set 4-cell gap (76 - p vs 80 - p) and the sharp jump at Par 17 (60 -> 63).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Par17HorizonChartFigure(
    selectedIndex: Int,
    onSelectPoint: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val points = ProofMonographCatalog.horizonDataPoints
    val selected = points.getOrNull(selectedIndex) ?: points.first()
    val palette = LocalProofPalette.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outlineVariant
    val errorColor = MaterialTheme.colorScheme.error

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monograph_horizon_chart"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Plate 5.1 — The Par-17 Collapse Horizon",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Maximum extraForced(W, T) vs Witness Mass p. Tap any milestone dot or chip to inspect.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(10.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(points) {
                            detectTapGestures { tap ->
                                val padL = 28.dp.toPx()
                                val padR = 14.dp.toPx()
                                val padT = 16.dp.toPx()
                                val padB = 22.dp.toPx()
                                val plotW = size.width - padL - padR
                                val plotH = size.height - padT - padB
                                var bestIdx = selectedIndex
                                var bestDist = Float.MAX_VALUE
                                points.forEachIndexed { i, pt ->
                                    val x = padL + ((pt.par - 3f) / 22f) * plotW
                                    val y = padT + (1f - (pt.extraForced / 80f)) * plotH
                                    val d = hypot(tap.x - x, tap.y - y)
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestIdx = i
                                    }
                                }
                                if (bestDist < 48.dp.toPx()) onSelectPoint(bestIdx)
                            }
                        }
                ) {
                    val padL = 28.dp.toPx()
                    val padR = 14.dp.toPx()
                    val padT = 16.dp.toPx()
                    val padB = 22.dp.toPx()
                    val plotW = size.width - padL - padR
                    val plotH = size.height - padT - padB

                    fun xOf(p: Float) = padL + ((p - 3f) / 22f) * plotW
                    fun yOf(e: Float) = padT + (1f - (e / 80f)) * plotH

                    // Horizontal guide lines (0, 20, 40, 60, 80)
                    for (v in listOf(0, 20, 40, 60, 80)) {
                        val y = yOf(v.toFloat())
                        drawLine(
                            color = outline.copy(alpha = 0.6f),
                            start = Offset(padL, y),
                            end = Offset(padL + plotW, y),
                            strokeWidth = 0.8.dp.toPx()
                        )
                    }

                    // Shaded forbidden 4-cell deadly-rectangle strip (p in 4..16, between 76-p and 80-p)
                    val forbiddenPath = Path().apply {
                        moveTo(xOf(4f), yOf(76f))
                        lineTo(xOf(16f), yOf(64f))
                        lineTo(xOf(16f), yOf(60f))
                        lineTo(xOf(4f), yOf(72f))
                        close()
                    }
                    drawPath(
                        path = forbiddenPath,
                        color = errorColor.copy(alpha = 0.16f)
                    )

                    // Vertical Par-17 Collapse Horizon line
                    val x17 = xOf(17f)
                    drawLine(
                        color = palette.emerald.copy(alpha = 0.75f),
                        start = Offset(x17, padT),
                        end = Offset(x17, padT + plotH),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )

                    // Naive 80 - p ceiling (dashed)
                    drawLine(
                        color = onSurface.copy(alpha = 0.35f),
                        start = Offset(xOf(4f), yOf(76f)),
                        end = Offset(xOf(24f), yOf(56f)),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )

                    // Exact upper bound: 76 - p for p in 4..16, vertical jump at 17, then 80 - p for 17..24
                    val boundPath = Path().apply {
                        moveTo(xOf(4f), yOf(72f))
                        lineTo(xOf(16f), yOf(60f))
                        lineTo(xOf(17f), yOf(63f))
                        lineTo(xOf(24f), yOf(56f))
                    }
                    drawPath(
                        path = boundPath,
                        color = primaryColor,
                        style = Stroke(width = 2.4.dp.toPx())
                    )

                    // Data points
                    points.forEachIndexed { idx, pt ->
                        val cx = xOf(pt.par.toFloat())
                        val cy = yOf(pt.extraForced.toFloat())
                        val isSel = idx == selectedIndex
                        val dotColor = if (pt.isGlobalCollapse) palette.emerald else palette.amber
                        if (isSel) {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.28f),
                                radius = 12.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                        }
                        drawCircle(
                            color = dotColor,
                            radius = if (isSel) 6.dp.toPx() else 4.5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = if (isSel) 2.2.dp.toPx() else 1.5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }

                // Minimalist axis labels overlaid cleanly
                Text(
                    text = "extraForced (max 80−p)",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.TopStart)
                )
                Text(
                    text = "Par 17 Horizon",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.emerald,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp)
                )
                Text(
                    text = "Par 4  ··············  Par 16 | 17  ······  Par 24",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Selected Milestone Detail Card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected.isGlobalCollapse) palette.emeraldContainer else palette.amberContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${selected.label} · ${selected.tierLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Par ${selected.par} · +${selected.extraForced}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = selected.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Quick selector chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                points.forEachIndexed { idx, pt ->
                    FilterChip(
                        selected = idx == selectedIndex,
                        onClick = { onSelectPoint(idx) },
                        label = {
                            Text(
                                text = "P${pt.par} ${pt.label}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * Chapter VI Interactive Plate 6.1: Flip across 5 world-famous minimal/brutal benchmarks
 * showing each puzzle's real 9x9 clue constellation + Clingo 6 Mandatory-Core Histogram.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BenchmarkSpectrumFigure(
    selectedIndex: Int,
    onSelectBenchmark: (Int) -> Unit,
    onPlayPuzzle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val benchmarks = ProofMonographCatalog.benchmarks
    val bm = benchmarks.getOrNull(selectedIndex) ?: benchmarks.first()
    val palette = LocalProofPalette.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monograph_benchmark_spectrum"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Plate 6.1 — Mandatory-Core Benchmark Atlas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                benchmarks.forEachIndexed { idx, item ->
                    FilterChip(
                        selected = idx == selectedIndex,
                        onClick = { onSelectBenchmark(idx) },
                        label = {
                            Text(
                                text = when (item.id) {
                                    "royle_17_a" -> "Royle 17"
                                    "norvig_hard2" -> "Norvig #2"
                                    "easter_monster" -> "Easter (21)"
                                    "inkala_2012" -> "Inkala (21)"
                                    else -> "Escargot (23)"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("benchmark_chip_${item.id}")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = bm.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${bm.authorNote} · ${bm.tierTag}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Compact 9x9 Clue Constellation + Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniBenchmarkBoard(
                    grid = bm.toGridList(),
                    modifier = Modifier.size(136.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricRow("Clues / Blanks", "${bm.cluesCount} / ${bm.blanksCount}")
                    MetricRow("Singles Solvable", "${bm.singlesSolvable} / ${bm.blanksCount}")
                    MetricRow("Global Min Par", "Par ${bm.globalMinPar}")
                    MetricRow("1-Drop Forced", bm.oneDropForcedRange)
                }
            }

            // Mandatory-Core Histogram Bars
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Mandatory Core |Core(T)| across all ${bm.blanksCount} blank cells",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CoreHistogramCanvas(
                    histogram = bm.coreHistogram,
                    maxClues = bm.cluesCount,
                    barColor = MaterialTheme.colorScheme.primary,
                    highlightColor = palette.emerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                )
                val summary = bm.coreHistogram.joinToString("  ·  ") { (k, v) -> "|Core|=$k: $v" }
                Text(
                    text = summary,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = bm.commentary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            bm.playablePuzzleId?.let { puzzleId ->
                OutlinedButton(
                    onClick = { onPlayPuzzle(puzzleId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monograph_play_norvig_button")
                ) {
                    Text("Open Norvig Hard #2 in Proofdoku")
                }
            }
        }
    }
}

@Composable
private fun MiniBenchmarkBoard(grid: List<Int>, modifier: Modifier = Modifier) {
    val palette = LocalProofPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.boardSurface)
            .border(1.5.dp, palette.cageBorder, RoundedCornerShape(8.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0..8) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..8) {
                        val v = grid[r * 9 + c]
                        val rightStroke = if (c == 2 || c == 5) 1.3.dp else 0.4.dp
                        val bottomStroke = if (r == 2 || r == 5) 1.3.dp else 0.4.dp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (v != 0) palette.givenCellBg else palette.emptyCellBg)
                                .drawBehind {
                                    if (c < 8) {
                                        val px = rightStroke.toPx()
                                        drawLine(
                                            color = if (c == 2 || c == 5) palette.cageBorder else palette.cellBorder,
                                            start = Offset(size.width - px / 2f, 0f),
                                            end = Offset(size.width - px / 2f, size.height),
                                            strokeWidth = px
                                        )
                                    }
                                    if (r < 8) {
                                        val px = bottomStroke.toPx()
                                        drawLine(
                                            color = if (r == 2 || r == 5) palette.cageBorder else palette.cellBorder,
                                            start = Offset(0f, size.height - px / 2f),
                                            end = Offset(size.width, size.height - px / 2f),
                                            strokeWidth = px
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (v != 0) {
                                Text(
                                    text = v.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.givenDigit
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoreHistogramCanvas(
    histogram: List<Pair<Int, Int>>,
    maxClues: Int,
    barColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    val maxCount = (histogram.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(trackColor.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        val count = histogram.size.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4.dp.toPx())
        histogram.forEachIndexed { i, (coreVal, freq) ->
            val h = ((freq.toFloat() / maxCount.toFloat()) * size.height).coerceAtLeast(4.dp.toPx())
            val x = i * (barW + gap)
            val y = size.height - h
            drawRoundRect(
                color = if (coreVal == maxClues) highlightColor else barColor.copy(alpha = 0.78f),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Chapter VII Plate 7.1: Complete 8-Tier Proof Lattice (In-Game Tiers I–IV + Theoretical Higher-Par Tiers V–VIII)
 * plus Lean 4.16 kernel verification summary.
 */
@Composable
fun EightTierLatticeFigure(modifier: Modifier = Modifier) {
    val palette = LocalProofPalette.current
    val rows = listOf(
        Triple("Tier I · Direct Cage", "Par 4–6 · ω=1 · ρ=0", "Four-Beam Cross-Hatch (1/cell), Cage Squeeze (6 at P4, 4 at P5, 4 at P6)"),
        Triple("Tier II · Line & Peer", "Par 6–8 · ω=1 · ρ=0", "Line Squeeze (64 Par-6 orbits) & Peer Sweep / Naked Single (Par 8 floor)"),
        Triple("Tier III · Virtual Atomic", "Par 7–8 · ω=2 · ρ=0", "Ghost Lock (Par 7 floor, pointing/claiming) & Subset Lock (Hidden Pair Par 8)"),
        Triple("Tier IV · Composite Chain", "Par 6–10+ · ω=1..2 · ρ>0", "Micro-Domino (+1 forced, 4 exact at Par 6) & Domino Cascade (+2 or more)"),
        Triple("Tier V · Atomic Fish & Wings", "Par 9–15 · ω=2 · ρ=0", "Hidden Triple (9), Cross-Band X-Wing (11), Atomic XY-Wing (15)"),
        Triple("Tier VI · Deep Forcing Nets", "Par 10–20+ · ω=3 · 0<ρ<1", "Partial-board webs & AICs; extraForced ≤ 76−p for p≤16; Inkala Par-20 net"),
        Triple("Tier VII · Singles Avalanche", "Par 12–17+ · ω=1 · ρ→1", "High Par purely from sequential chain depth (e.g. Royle 17, 64/64 singles)"),
        Triple("Tier VIII · Global Core", "Par 17–40 · ω=∞ · ρ=1.0", "Irreducible minimal Sudoku collapsing all 81 cells: Easter (21), Escargot (23), max ≥ 40")
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monograph_eight_tier_lattice"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Plate 7.1 — The Complete 8-Tier Proof Lattice",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Every irreducible 9×9 Sudoku proof sits at a unique coordinate (Par p, Width ω, Collapse ρ).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            rows.forEachIndexed { index, (tierName, invariant, summary) ->
                val isHigherPar = index >= 4
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isHigherPar) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tierName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isHigherPar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = invariant,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (index == 7) palette.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Lean 4.16 Kernel Audit Badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.emeraldContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Machine-Checked in Lean 4.16 & Clingo 6.0.0",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.emerald
                    )
                    Text(
                        text = "All core theorems in this monograph — 5-Orbit Partition (80), Home-Cage Par-4 Floor, Mandatory Core Inclusion, Minimum Unavoidable Set (≥ 4), Sub-17 Residual Bound (76 − p), and Atomic XY-Wing Floor (≥ 15) — are formally verified with zero sorrys in proofs/ProofdokuTheory.lean.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
