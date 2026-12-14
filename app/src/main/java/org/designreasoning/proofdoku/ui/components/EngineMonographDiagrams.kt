package org.designreasoning.proofdoku.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.EngineMonographCatalog
import org.designreasoning.proofdoku.engine.VerifiedLeanKernel
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import org.designreasoning.proofdoku.ui.viewmodel.EngineMonographUiState
import org.designreasoning.proofdoku.ui.viewmodel.ExtractionCodeTab
import org.designreasoning.proofdoku.ui.viewmodel.MrvComparisonMode

/**
 * Chapter I Exhibit: Interactive ASP Grounding -> CDCL Solving Pipeline Inspector.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AspPipelineInspectorCard(
    selectedStage: Int,
    onSelectStage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    val stages = listOf(
        Triple("1. Axioms", "5 Lines ASP", "Four cardinality rules declare 9×9 Sudoku: 1 digit per cell, row, col, and 3×3 Cage."),
        Triple("2. Grounder", "729 Atoms", "Clingo's gringo grounder instantiates 81×9 = 729 fill(I,J,D) literals + 324 house constraints."),
        Triple("3. Assumptions", "O(k) Vector", "Known clues flip #external fill(I,J,D) assumptions without re-grounding a single rule."),
        Triple("4. CDCL clasp", "VSIDS + LBD", "Conflict-Driven Clause Learning runs unit propagation, 1-UIP nogood learning, and restarts in WASM."),
        Triple("5. Answer Sets", "--models=2", "0 models = Contradiction; 1 model = ValidUnique; 2 models = Ambiguous (halts immediately).")
    )
    val active = stages[selectedStage.coerceIn(0, stages.lastIndex)]

    ExhibitFrame(
        tag = "EXHIBIT 1.1 · GROUND VS. SOLVE",
        title = "Declarative ASP Execution Pipeline",
        modifier = modifier.testTag("exhibit_asp_pipeline")
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stages.forEachIndexed { idx, (label, _, _) ->
                FilterChip(
                    selected = idx == selectedStage,
                    onClick = { onSelectStage(idx) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("asp_stage_chip_$idx")
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = active.first,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.emeraldContainer
                    ) {
                        Text(
                            text = active.second,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = active.third,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Chapter II Exhibit: Live Local Peer-MRV vs. Clingo 6 Brave Semantic MRV Comparator
 * running on the Clingo-verified Par-7 Double Ghost Lock board (Theorem R3C9 = 7).
 */
@Composable
fun LiveMrvComparatorCard(
    uiState: EngineMonographUiState,
    onSelectMode: (MrvComparisonMode) -> Unit,
    onSelectCell: (Int) -> Unit,
    onRetryClingo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    val board = EngineMonographCatalog.mrvDemoKnownBoard
    val theoremIdx = EngineMonographCatalog.mrvDemoTheoremIndex
    val selectedIdx = uiState.mrvSelectedCell
    val selectedCoord = CellCoord.fromIndex(selectedIdx)

    val localSet = uiState.mrvLocalCandidates.getOrElse(selectedIdx) { emptySet() }
    val braveSet = uiState.mrvBraveBoard?.candidatesAt(selectedIdx)
    val isBrave = uiState.mrvMode == MrvComparisonMode.CLINGO_BRAVE_MRV

    ExhibitFrame(
        tag = "EXHIBIT 2.1 · LIVE CLINGO 6 EXPERIMENT",
        title = "Local Peer-MRV vs. Brave Semantic MRV",
        modifier = modifier.testTag("exhibit_live_mrv")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isBrave,
                onClick = { onSelectMode(MrvComparisonMode.LOCAL_PEER_MRV) },
                label = { Text("Local Peer-MRV", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mrv_mode_local")
            )
            FilterChip(
                selected = isBrave,
                onClick = { onSelectMode(MrvComparisonMode.CLINGO_BRAVE_MRV) },
                label = { Text("Clingo Brave MRV", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mrv_mode_brave")
            )
        }

        if (isBrave && uiState.isComputingMrv) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    text = "Running Clingo 6 --enum-mode=brave,query on Par-7 Ghost Lock...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Compact interactive 9x9 heatmap showing candidate count in every blank cell
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, palette.cageBorder, RoundedCornerShape(10.dp))
                .background(palette.boardSurface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0..8) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        for (c in 0..8) {
                            val idx = r * 9 + c
                            val clue = board[idx]
                            val candCount = if (isBrave && uiState.mrvBraveBoard != null) {
                                uiState.mrvBraveBoard.ambiguityAt(idx)
                            } else {
                                uiState.mrvLocalCandidates[idx].size
                            }
                            val isTheorem = idx == theoremIdx
                            val isSelected = idx == selectedIdx
                            val bg = when {
                                clue in 1..9 -> palette.evidenceBg
                                isTheorem && isBrave && uiState.mrvBraveBoard != null && candCount == 1 ->
                                    palette.provenBg
                                isTheorem -> palette.amberContainer
                                candCount in 1..9 -> palette.ambiguityTints[candCount.coerceIn(0, 9)]
                                else -> palette.emptyCellBg
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(bg)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else palette.cellBorder
                                    )
                                    .clickable { onSelectCell(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (clue in 1..9) {
                                    Text(
                                        text = clue.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.evidenceDigit
                                    )
                                } else {
                                    Text(
                                        text = if (isTheorem && candCount == 1 && isBrave && uiState.mrvBraveBoard != null) {
                                            "7!"
                                        } else {
                                            candCount.toString()
                                        },
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = if (isTheorem || candCount <= 2) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isTheorem && candCount == 1 && isBrave -> palette.emerald
                                            isTheorem -> palette.amber
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Crisp 3x3 Cage dividers drawn over grid
            Canvas(modifier = Modifier.fillMaxSize()) {
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                for (k in 1..2) {
                    drawLine(
                        color = palette.cageBorder,
                        start = Offset(thirdW * k, 0f),
                        end = Offset(thirdW * k, size.height),
                        strokeWidth = 3f,
                        cap = StrokeCap.Square
                    )
                    drawLine(
                        color = palette.cageBorder,
                        start = Offset(0f, thirdH * k),
                        end = Offset(size.width, thirdH * k),
                        strokeWidth = 3f,
                        cap = StrokeCap.Square
                    )
                }
            }
        }

        // Comparison readout for tapped cell (defaults to Theorem R3C9)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Inspected Cell: ${selectedCoord.label}" +
                        if (selectedIdx == theoremIdx) " (Par-7 Double Ghost Lock Theorem)" else "",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Local Peer-MRV: ${localSet.size} candidates ${localSet.sorted()}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (braveSet != null) {
                    val delta = localSet.size - braveSet.size
                    Text(
                        text = "Clingo Brave MRV: ${braveSet.size} candidate(s) ${braveSet.sorted()}  " +
                            if (delta > 0) "(-$delta pruned globally!)" else "(matches local)",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (braveSet.size == 1) palette.emerald else MaterialTheme.colorScheme.primary
                    )
                } else if (!uiState.isComputingMrv) {
                    OutlinedButton(onClick = onRetryClingo) {
                        Text("Run Live Clingo 6 Brave Query")
                    }
                }
            }
        }
    }
}

/**
 * Chapter III Exhibit: Interactive Eiter-Gottlob Sigma_2^P Saturation Trace Explorer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaturationTraceExplorerCard(
    selectedStep: Int,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    val steps = listOf(
        Triple("1. Guess W", "∃W ⊆ Clues", "{ premise(I,J) } :- clued(I,J). Clingo picks candidate Witnesses among known clues."),
        Triple("2. Fork S'", "∀S' Disjunction", "alt_fill(I,J,D) : num(D) :- cell(I,J). Disjunctive head explores EVERY alternative completion."),
        Triple("3. Refute", "Trigger bot", "bot fires if S' disagrees with W, breaks any Sudoku rule, OR matches sol(T,d) at the Theorem."),
        Triple("4. Saturate", "alt_fill :- bot", "If bot fires, ALL 729 alt_fill atoms turn true. Any surviving counterexample breaks minimality!"),
        Triple("5. Minimize", "--opt-mode=optN", "#minimize { 1,I,J : premise(I,J) } with --enum-mode=brave returns ALL Par-optimal Witnesses.")
    )
    val active = steps[selectedStep.coerceIn(0, steps.lastIndex)]

    ExhibitFrame(
        tag = "EXHIBIT 3.1 · EITER–GOTTLOB SATURATION (Σ₂ᴾ)",
        title = "Inside One Disjunctive Par-Optimization Solve",
        modifier = modifier.testTag("exhibit_saturation_trace")
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            steps.forEachIndexed { idx, (label, _, _) ->
                FilterChip(
                    selected = idx == selectedStep,
                    onClick = { onSelectStep(idx) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("saturation_step_$idx")
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = active.first,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.amberContainer
                    ) {
                        Text(
                            text = active.second,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.amber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = active.third,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Chapter IV Exhibit: Interactive Multi-Shot Incremental Session Blueprint Map.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncrementalSessionsMapCard(
    selectedSessionIndex: Int,
    onSelectSession: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sessions = EngineMonographCatalog.sessions
    val active = sessions[selectedSessionIndex.coerceIn(0, sessions.lastIndex)]
    val palette = LocalProofPalette.current

    ExhibitFrame(
        tag = "EXHIBIT 4.1 · MULTI-SHOT WASM ARCHITECTURE",
        title = "Four Persistent Clingo 6 Incremental Sessions",
        modifier = modifier.testTag("exhibit_incremental_sessions")
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sessions.forEachIndexed { idx, s ->
                FilterChip(
                    selected = idx == selectedSessionIndex,
                    onClick = { onSelectSession(idx) },
                    label = {
                        Text(
                            text = s.name.removePrefix("SESSION_"),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("session_chip_${s.id}")
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = active.name,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.emeraldContainer
                    ) {
                        Text(
                            text = active.complexityClass,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = active.roleSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Flags: ${active.flags}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Externals: ${active.externals.joinToString("  |  ")}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Policy: ${active.assumeFalsePolicy}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Chapter V Exhibit: Tactile Grid Composer Validation & Sub-Millisecond Pattern Detection Pipeline.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetectorValidationPipelineCard(
    selectedStage: Int,
    onSelectStage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val stages = listOf(
        Triple("1. Lean Peer Gate", "O(1) · isPeer", "Every digit tapped in the Grid Composer runs VerifiedLeanKernel.isPeer across all 20 direct peers instantaneously."),
        Triple("2. Clingo Gate", "SESSION_VALIDATE", "Clingo 6 (--models=2) enforces global Sudoku consistency: 0 models = Contradiction, 1 = ValidUnique, 2 = Ambiguous."),
        Triple("3. Brave Board", "0 Extra Solves", "During gameplay, ProofTaxonomyClassifier reuses the cached brave InferenceBoard from your last tap — zero extra solver calls."),
        Triple("4. 5-Orbit Lens", "witnessLocusCode", "Each Witness maps to its symmetry-invariant orbit (4+4+12+24+36 = 80) via Lean-extracted geometry."),
        Triple("5. 8-Class Code", "classifyPattern", "Lean-extracted classifyPatternCode maps peer-sweep, direct house, extraForced, and bivalue counts to exact classes 0..7.")
    )
    val active = stages[selectedStage.coerceIn(0, stages.lastIndex)]

    ExhibitFrame(
        tag = "EXHIBIT 5.1 · ZERO-OVERHEAD SYMBOLIC PIPELINE",
        title = "Grid Validation & Sub-Millisecond Pattern Detection",
        modifier = modifier.testTag("exhibit_detector_pipeline")
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stages.forEachIndexed { idx, (label, _, _) ->
                FilterChip(
                    selected = idx == selectedStage,
                    onClick = { onSelectStage(idx) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("detector_stage_$idx")
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = active.first,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = active.second,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = active.third,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Chapter VI Exhibit: Live Lean 4.16.0 -> Kotlin AST Extraction Workbench.
 * Lets the reader inspect every extracted function's Lean source, audited theorem,
 * generated Kotlin code, and execute the live extracted Kotlin object right on-device.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveLeanExtractionWorkbenchCard(
    uiState: EngineMonographUiState,
    liveEvalOutput: String,
    onSelectFunction: (Int) -> Unit,
    onSelectTab: (ExtractionCodeTab) -> Unit,
    onCycleSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    val fns = EngineMonographCatalog.extractedFunctions
    val activeFn = fns[uiState.selectedExtractedFnIndex.coerceIn(0, fns.lastIndex)]

    ExhibitFrame(
        tag = "EXHIBIT 6.1 · LIVE VERIFIED KERNEL (LEAN ${VerifiedLeanKernel.LEAN_VERSION})",
        title = "Lean 4 → Kotlin Extraction Workbench",
        modifier = modifier.testTag("exhibit_lean_workbench")
    ) {
        // Provenance strip read straight from VerifiedLeanKernel.kt
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.emeraldContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${VerifiedLeanKernel.AUDITED_THEOREMS.size} Theorems · 0 sorryAx",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.emerald
                )
                Text(
                    text = "Axioms: ${VerifiedLeanKernel.AUDITED_AXIOMS.joinToString(", ")}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        // Function selector chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            fns.forEachIndexed { idx, fn ->
                FilterChip(
                    selected = idx == uiState.selectedExtractedFnIndex,
                    onClick = { onSelectFunction(idx) },
                    label = {
                        Text(
                            text = fn.name,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("lean_fn_chip_${fn.id}")
                )
            }
        }

        // View mode tabs: Lean 4 Source | Verified Theorem | Extracted Kotlin
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                ExtractionCodeTab.LEAN_SOURCE to "Lean 4",
                ExtractionCodeTab.THEOREM to "Theorem",
                ExtractionCodeTab.KOTLIN_EXTRACTED to "Kotlin AST"
            ).forEach { (tab, label) ->
                FilterChip(
                    selected = uiState.extractionTab == tab,
                    onClick = { onSelectTab(tab) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lean_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Code / theorem display surface
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when (uiState.extractionTab) {
                        ExtractionCodeTab.LEAN_SOURCE -> "proofs/ProofdokuKernel.lean"
                        ExtractionCodeTab.THEOREM -> "Audited Theorem: ${activeFn.theoremName}"
                        ExtractionCodeTab.KOTLIN_EXTRACTED -> "VerifiedLeanKernel.kt · Caller: ${activeFn.productionCaller}"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (uiState.extractionTab) {
                        ExtractionCodeTab.LEAN_SOURCE -> activeFn.leanSource
                        ExtractionCodeTab.THEOREM -> activeFn.theoremSummary
                        ExtractionCodeTab.KOTLIN_EXTRACTED -> activeFn.kotlinGenerated
                    },
                    fontFamily = if (uiState.extractionTab == ExtractionCodeTab.THEOREM) null else JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Live on-device execution readout!
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "LIVE ON-DEVICE EXECUTION (VerifiedLeanKernel.${activeFn.name})",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = liveEvalOutput,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("lean_workbench_live_output")
                )
                OutlinedButton(
                    onClick = onCycleSample,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lean_workbench_cycle_sample")
                ) {
                    Text("Cycle Sample Inputs & Re-Evaluate Kernel")
                }
            }
        }
    }
}

/**
 * Chapter VII Exhibit: Interactive Full-Stack Neurosymbolic Architecture Map.
 */
@Composable
fun NeurosymbolicArchitectureMapCard(
    selectedLayer: Int,
    onSelectLayer: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val layers = listOf(
        Triple(
            "Layer 4 · Offline Neurosymbolic Frontier",
            "Research Time · Agentic + Lean 4",
            "Conjectures (Par-7 Chute-Chirality 208+χ, Rank ≤ 2) are discovered, checked exhaustively via Clingo 6, proved with zero sorrys in Lean 4.16.0, and compiled into VerifiedLeanKernel.kt."
        ),
        Triple(
            "Layer 3 · Verified Lean→Kotlin Domain Kernel",
            "On-Device · 0.01 ms · 0 sorryAx",
            "7 pure total functions extracted directly from Lean 4 ASTs govern Cage geometry, 5-orbit Witness Loci, 8-class proof classification, and strict partial-order MRV ranking."
        ),
        Triple(
            "Layer 2 · Clingo 6 Incremental & Disjunctive ASP",
            "On-Device WASM · 1–40 ms",
            "Four multi-shot sessions (NP validation, Brave Ambiguity, Σ₂ᴾ Strategy & Tactics saturation + optN) execute inside a zero-network LZMA1-streamed WebView sandbox."
        ),
        Triple(
            "Layer 1 · Grid Composer + Compose UI + Room",
            "On-Device · 0 Permissions",
            "Tactile 9×9 Grid Composer feeds Clingo's uniqueness gate with zero camera or network permissions; Jetpack Compose renders live Ambiguity heatmaps; Room persists every proved step locally."
        )
    )
    val palette = LocalProofPalette.current

    ExhibitFrame(
        tag = "EXHIBIT 7.1 · COMPLETE SYSTEM BLUEPRINT",
        title = "Offline Neurosymbolic Research → Classical On-Device AI",
        modifier = modifier.testTag("exhibit_architecture_map")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            layers.forEachIndexed { idx, (title, badge, desc) ->
                val isSelected = idx == selectedLayer
                Surface(
                    onClick = { onSelectLayer(idx) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("arch_layer_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = badge,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx == 1) palette.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End
                            )
                        }
                        if (isSelected) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExhibitFrame(
    tag: String,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = tag,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}
