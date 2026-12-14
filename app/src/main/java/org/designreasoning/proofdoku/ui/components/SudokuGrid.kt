package org.designreasoning.proofdoku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofPhase
import org.designreasoning.proofdoku.engine.ProvedStepRecord
import org.designreasoning.proofdoku.engine.WitnessLocus
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette

@Composable
fun SudokuGrid(
    givens: List<Int>,
    known: List<Int>,
    phase: ProofPhase,
    conclusionIndex: Int?,
    evidenceIndices: Set<Int>,
    inferenceBoard: InferenceBoard,
    isConclusionProved: Boolean,
    isConclusionOptimalPar: Boolean,
    strategyHintCells: Set<Int>,
    tacticsHintCells: Set<Int>,
    inspectedStep: ProvedStepRecord?,
    onCellTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    locusOverlayTheoremIndex: Int? = null
) {
    val palette = LocalProofPalette.current
    val infiniteTransition = rememberInfiniteTransition(label = "hintPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("sudoku_grid"),
        shape = RoundedCornerShape(14.dp),
        color = palette.boardSurface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .border(2.dp, palette.cageBorder, RoundedCornerShape(11.dp))
                .clip(RoundedCornerShape(11.dp))
        ) {
            val digitSizeSp = (maxWidth.value / 19f).coerceIn(13f, 24f).sp
            val microSizeSp = (maxWidth.value / 56f).coerceIn(7f, 11f).sp

            Column(modifier = Modifier.fillMaxSize()) {
                for (row in 0..8) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        for (col in 0..8) {
                            val idx = row * 9 + col
                            val value = known[idx]
                            val isGiven = givens[idx] != 0
                            val isConclusion = phase == ProofPhase.TACTICS && conclusionIndex == idx
                            val isEvidence = phase == ProofPhase.TACTICS && idx in evidenceIndices
                            val isStrategyHint = phase == ProofPhase.STRATEGY && idx in strategyHintCells
                            val isTacticsHint = phase == ProofPhase.TACTICS && idx in tacticsHintCells
                            val isInspectedTarget = inspectedStep?.cellIndex == idx
                            val isInspectedWitness = inspectedStep != null && idx in inspectedStep.evidenceIndices

                            val ambiguity = inferenceBoard.ambiguityAt(idx).coerceIn(0, 9)
                            val cellCandidates = inferenceBoard.candidatesAt(idx)
                            val overlayLocus = if (locusOverlayTheoremIndex != null && idx != locusOverlayTheoremIndex) {
                                CellCoord.fromIndex(locusOverlayTheoremIndex).witnessLocusOf(CellCoord(row, col))
                            } else null

                            val targetBg = when {
                                isConclusion && isConclusionOptimalPar -> palette.optimalBg
                                isConclusion && isConclusionProved -> palette.provenBg
                                isConclusion -> palette.boardSurface
                                isEvidence -> palette.evidenceBg
                                isInspectedTarget -> palette.emeraldContainer
                                isInspectedWitness -> palette.amberContainer
                                isStrategyHint || isTacticsHint -> palette.hintBg.copy(alpha = pulseAlpha)
                                overlayLocus != null && value == 0 && ambiguity == 9 -> locusSurfaceTint(overlayLocus)
                                phase == ProofPhase.TACTICS && value == 0 -> palette.ambiguityTints[ambiguity]
                                overlayLocus != null && value != 0 -> locusGivenTint(overlayLocus)
                                value != 0 && isGiven -> palette.givenCellBg
                                else -> palette.emptyCellBg
                            }

                            val animatedBg by animateColorAsState(
                                targetValue = targetBg,
                                animationSpec = tween(180),
                                label = "cellBg_$idx"
                            )

                            val rightStrokeWidth = if (col == 2 || col == 5) 2.dp else 0.75.dp
                            val bottomStrokeWidth = if (row == 2 || row == 5) 2.dp else 0.75.dp
                            val rightColor = if (col == 2 || col == 5) palette.cageBorder else palette.cellBorder
                            val bottomColor = if (row == 2 || row == 5) palette.cageBorder else palette.cellBorder

                            val coordLabel = CellCoord.fromIndex(idx).label
                            val cellDesc = buildString {
                                append(coordLabel)
                                if (value != 0) append(", value $value")
                                else if (phase == ProofPhase.TACTICS) append(", $ambiguity candidates")
                                else append(", blank")
                                if (isConclusion) append(", selected conclusion")
                                if (isEvidence) append(", cited evidence")
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(animatedBg)
                                    .drawBehind {
                                        if (col < 8) {
                                            val strokePx = rightStrokeWidth.toPx()
                                            drawLine(
                                                color = rightColor,
                                                start = Offset(size.width - strokePx / 2f, 0f),
                                                end = Offset(size.width - strokePx / 2f, size.height),
                                                strokeWidth = strokePx
                                            )
                                        }
                                        if (row < 8) {
                                            val strokePx = bottomStrokeWidth.toPx()
                                            drawLine(
                                                color = bottomColor,
                                                start = Offset(0f, size.height - strokePx / 2f),
                                                end = Offset(size.width, size.height - strokePx / 2f),
                                                strokeWidth = strokePx
                                            )
                                        }
                                    }
                                    .then(
                                        when {
                                            isConclusion && isConclusionProved -> Modifier.border(2.5.dp, palette.provenBorder)
                                            isConclusion -> Modifier.border(2.5.dp, palette.conclusionBorder)
                                            isTacticsHint || isStrategyHint -> Modifier.border(1.8.dp, palette.hintBorder)
                                            isInspectedTarget -> Modifier.border(2.dp, palette.emerald)
                                            isInspectedWitness -> Modifier.border(1.5.dp, palette.amber)
                                            else -> Modifier
                                        }
                                    )
                                    .clickable { onCellTap(idx) }
                                    .semantics { contentDescription = cellDesc }
                                    .testTag("cell_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (value != 0) {
                                    Text(
                                        text = value.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = digitSizeSp,
                                        fontWeight = if (isGiven) FontWeight.Bold else FontWeight.SemiBold,
                                        color = when {
                                            isEvidence -> palette.evidenceDigit
                                            isGiven -> palette.givenDigit
                                            else -> palette.provedDigit
                                        }
                                    )
                                    // Subtle QED indicator on user-proved cells
                                    if (!isGiven && !isEvidence) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.5.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(palette.provedDigit.copy(alpha = 0.7f))
                                        )
                                    }
                                } else if (isConclusion) {
                                    if (isConclusionProved) {
                                        Text(
                                            text = cellCandidates.first().toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = digitSizeSp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.emerald
                                        )
                                    } else {
                                        MiniCandidatesGrid(
                                            candidates = cellCandidates,
                                            fontSize = microSizeSp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else if (phase == ProofPhase.TACTICS && ambiguity in 1..4) {
                                    // Show subtle mini count or unique dot on narrowed cells in Tactics heatmap
                                    if (ambiguity == 1) {
                                        Text(
                                            text = cellCandidates.first().toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (digitSizeSp.value * 0.72f).sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        )
                                    } else {
                                        Text(
                                            text = ambiguity.toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = microSizeSp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                        )
                                    }
                                }

                                // Subtle Witness Locus corner pip when Orbit Lens is active
                                if (overlayLocus != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(2.dp)
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(locusAccentColor(overlayLocus).copy(alpha = if (isEvidence) 1f else 0.72f))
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

fun locusAccentColor(locus: WitnessLocus): Color = when (locus) {
    WitnessLocus.CAGE_LINE -> Color(0xFF0D9488)      // Teal
    WitnessLocus.CAGE_DIAGONAL -> Color(0xFF7C3AED)  // Violet
    WitnessLocus.LINE_RAY -> Color(0xFF2563EB)       // Cobalt
    WitnessLocus.CHUTE_FLANK -> Color(0xFFD97706)    // Amber
    WitnessLocus.FAR_FIELD -> Color(0xFF64748B)      // Slate
}

private fun locusSurfaceTint(locus: WitnessLocus): Color = locusAccentColor(locus).copy(alpha = 0.11f)

private fun locusGivenTint(locus: WitnessLocus): Color = locusAccentColor(locus).copy(alpha = 0.17f)

@Composable
private fun MiniCandidatesGrid(
    candidates: Set<Int>,
    fontSize: androidx.compose.ui.unit.TextUnit,
    color: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        for (r in 0..2) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (c in 0..2) {
                    val d = r * 3 + c + 1
                    Text(
                        text = if (d in candidates) d.toString() else "",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = fontSize,
                        lineHeight = fontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = color,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
