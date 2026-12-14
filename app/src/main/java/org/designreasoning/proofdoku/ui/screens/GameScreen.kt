package org.designreasoning.proofdoku.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.designreasoning.proofdoku.R
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.ProofPhase
import org.designreasoning.proofdoku.engine.ProvedStepRecord
import org.designreasoning.proofdoku.ui.components.SudokuGrid
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import org.designreasoning.proofdoku.ui.viewmodel.GameUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: GameUiState,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onNavigateBack: () -> Unit,
    onCellTap: (Int) -> Unit,
    onCommitProof: () -> Unit,
    onReturnToStrategy: () -> Unit,
    onClearEvidence: () -> Unit,
    onRequestHint: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onInspectStep: (ProvedStepRecord?) -> Unit
) {
    var showProofLogSheet by rememberSaveable { mutableStateOf(false) }
    var showAspSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = uiState.puzzle?.title ?: "Proofdoku",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatDuration(uiState.elapsedSeconds)} · ${uiState.steps.size}/${uiState.totalBlanks} proved",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("sound_toggle_button")
                    ) {
                        Icon(
                            painter = painterResource(
                                if (soundEnabled) R.drawable.ic_volume_on else R.drawable.ic_volume_off
                            ),
                            contentDescription = stringResource(R.string.cd_sound_toggle)
                        )
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = uiState.steps.isNotEmpty() && !uiState.isLoadingBoard,
                        modifier = Modifier.testTag("undo_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_undo),
                            contentDescription = stringResource(R.string.cd_undo)
                        )
                    }
                    IconButton(
                        onClick = { showProofLogSheet = true },
                        modifier = Modifier.testTag("proof_log_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_history),
                            contentDescription = stringResource(R.string.cd_proof_log)
                        )
                    }
                    IconButton(
                        onClick = { showAspSheet = true },
                        modifier = Modifier.testTag("inspect_asp_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_code),
                            contentDescription = stringResource(R.string.cd_inspect_asp)
                        )
                    }
                    IconButton(
                        onClick = onReset,
                        enabled = !uiState.isLoadingBoard,
                        modifier = Modifier.testTag("reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.cd_reset)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            if (uiState.isLoadingBoard) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = uiState.busyMessage ?: "Preparing Clingo 6 ASP solver...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else if (uiState.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onNavigateBack) {
                            Text("Back to Library")
                        }
                    }
                }
            } else if (maxWidth >= 720.dp) {
                // Tablet / Landscape split pane
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        SudokuGrid(
                            givens = uiState.givens,
                            known = uiState.known,
                            phase = uiState.phase,
                            conclusionIndex = uiState.conclusionIndex,
                            evidenceIndices = uiState.evidenceIndices,
                            inferenceBoard = uiState.inferenceBoard,
                            isConclusionProved = uiState.isConclusionProved,
                            isConclusionOptimalPar = uiState.isConclusionOptimalPar,
                            strategyHintCells = uiState.strategyHintCells,
                            tacticsHintCells = uiState.tacticsHintCells,
                            inspectedStep = uiState.inspectedStep,
                            onCellTap = onCellTap,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ScoreAndSolverBar(uiState)
                        ControlDeck(
                            uiState = uiState,
                            onCommitProof = onCommitProof,
                            onReturnToStrategy = onReturnToStrategy,
                            onClearEvidence = onClearEvidence,
                            onRequestHint = onRequestHint,
                            onClearInspection = { onInspectStep(null) },
                            onNavigateBack = onNavigateBack
                        )
                    }
                }
            } else {
                // Compact Phone Portrait layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScoreAndSolverBar(uiState)

                    SudokuGrid(
                        givens = uiState.givens,
                        known = uiState.known,
                        phase = uiState.phase,
                        conclusionIndex = uiState.conclusionIndex,
                        evidenceIndices = uiState.evidenceIndices,
                        inferenceBoard = uiState.inferenceBoard,
                        isConclusionProved = uiState.isConclusionProved,
                        isConclusionOptimalPar = uiState.isConclusionOptimalPar,
                        strategyHintCells = uiState.strategyHintCells,
                        tacticsHintCells = uiState.tacticsHintCells,
                        inspectedStep = uiState.inspectedStep,
                        onCellTap = onCellTap,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ControlDeck(
                        uiState = uiState,
                        onCommitProof = onCommitProof,
                        onReturnToStrategy = onReturnToStrategy,
                        onClearEvidence = onClearEvidence,
                        onRequestHint = onRequestHint,
                        onClearInspection = { onInspectStep(null) },
                        onNavigateBack = onNavigateBack
                    )
                }
            }
        }
    }

    if (showProofLogSheet) {
        ModalBottomSheet(
            onDismissRequest = { showProofLogSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ProofLogSheetContent(
                steps = uiState.steps,
                onSelectStep = { step ->
                    onInspectStep(step)
                    showProofLogSheet = false
                }
            )
        }
    }

    if (showAspSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAspSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AspInspectorSheetContent(
                clingoVersion = uiState.clingoVersion,
                lastSolveMs = uiState.lastAspMs,
                aspProgram = uiState.lastAspProgram.ifBlank {
                    "% Tap any blank cell to enter Tactics Phase and inspect live Clingo 6 ASP queries."
                }
            )
        }
    }
}

@Composable
private fun ScoreAndSolverBar(uiState: GameUiState) {
    val palette = LocalProofPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Evidence ${uiState.totalEvidence}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Par ${uiState.totalPar}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (uiState.steps.isNotEmpty()) {
                    val delta = uiState.parDelta
                    Text(
                        text = if (delta == 0) "E" else if (delta > 0) "+$delta" else delta.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (delta == 0) palette.emerald else palette.amber
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.isSolverBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                }
                Text(
                    text = uiState.lastAspMs?.let { "Clingo 6 · ${it.toInt()}ms" } ?: "Clingo 6 Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ControlDeck(
    uiState: GameUiState,
    onCommitProof: () -> Unit,
    onReturnToStrategy: () -> Unit,
    onClearEvidence: () -> Unit,
    onRequestHint: () -> Unit,
    onClearInspection: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val palette = LocalProofPalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (uiState.inspectedStep != null) {
            val step = uiState.inspectedStep
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = palette.amberContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inspecting Proof #${step.stepNumber}: ${step.cellLabel} = ${step.digit}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val detailLine = buildString {
                            if (step.patternName.isNotBlank()) {
                                append(step.patternName)
                                append(" · ")
                            }
                            if (step.locusSummary.isNotBlank()) {
                                append(step.locusSummary)
                                append(" · ")
                            }
                            append("${step.evidenceIndices.size}/${step.par} Par")
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onClearInspection) {
                        Text("Done")
                    }
                }
            }
        }

        AnimatedVisibility(visible = uiState.statusBanner != null) {
            uiState.statusBanner?.let { msg ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        when (uiState.phase) {
            ProofPhase.STRATEGY -> {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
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
                            Text(
                                text = stringResource(R.string.phase_strategy_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${uiState.blanksRemaining} left",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = stringResource(R.string.phase_strategy_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onRequestHint,
                                enabled = !uiState.isSolverBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hint_button")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_lightbulb),
                                    contentDescription = stringResource(R.string.cd_hint),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Find Lowest Par")
                            }
                        }
                    }
                }
            }

            ProofPhase.TACTICS -> {
                val target = uiState.conclusionIndex
                val targetLabel = target?.let { CellCoord.fromIndex(it).label } ?: ""
                val candidates = uiState.conclusionCandidates
                val parText = uiState.currentPar?.let { "Par $it" } ?: "Par …"

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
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
                            Column {
                                Text(
                                    text = "Theorem $targetLabel",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                uiState.theoremSeatSummary?.let { seat ->
                                    Text(
                                        text = seat,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (uiState.isConclusionOptimalPar) palette.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Witnesses ${uiState.evidenceIndices.size} · $parText",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (uiState.isConclusionOptimalPar) palette.emerald else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Remaining candidate pills (live from Clingo 6!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Possibilities:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            for (d in 1..9) {
                                val alive = d in candidates
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = when {
                                        uiState.isConclusionProved && alive -> palette.emerald
                                        alive -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (alive) d.toString() else "·",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (alive) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                uiState.isConclusionProved && alive -> MaterialTheme.colorScheme.onSecondary
                                                alive -> MaterialTheme.colorScheme.onPrimaryContainer
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.isSolverBusy) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }

                        if (uiState.isConclusionProved) {
                            val digit = candidates.first()
                            val classification = uiState.liveClassification
                            if (classification != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.emeraldContainer.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("live_pattern_badge")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = classification.badgeLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.emerald
                                            )
                                            Text(
                                                text = classification.patternClass.tier.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (classification.locusSummary.isNotBlank()) {
                                            Text(
                                                text = classification.locusSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = onCommitProof,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("commit_proof_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.emerald,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.isConclusionOptimalPar) {
                                        "Commit $targetLabel = $digit (Optimal Par!)"
                                    } else {
                                        "Commit $targetLabel = $digit"
                                    }
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.phase_tactics_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReturnToStrategy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("back_strategy_button")
                            ) {
                                Text(stringResource(R.string.action_back_strategy))
                            }
                            OutlinedButton(
                                onClick = onClearEvidence,
                                enabled = uiState.evidenceIndices.isNotEmpty(),
                                modifier = Modifier.testTag("clear_evidence_button")
                            ) {
                                Text(stringResource(R.string.action_clear_evidence))
                            }
                            FilledTonalButton(
                                onClick = onRequestHint,
                                enabled = !uiState.isSolverBusy,
                                modifier = Modifier.testTag("hint_button")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_lightbulb),
                                    contentDescription = stringResource(R.string.cd_hint),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_hint))
                            }
                        }
                    }
                }
            }

            ProofPhase.VICTORY -> {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = palette.emeraldContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_trophy),
                            contentDescription = "Victory",
                            tint = palette.emerald,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Q.E.D. — Puzzle Completely Proved!",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${uiState.steps.size} steps · Evidence ${uiState.totalEvidence} / Par ${uiState.totalPar} · ${formatDuration(uiState.elapsedSeconds)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("victory_library_button")
                        ) {
                            Text("Back to Puzzle Library")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProofLogSheetContent(
    steps: List<ProvedStepRecord>,
    onSelectStep: (ProvedStepRecord) -> Unit
) {
    val palette = LocalProofPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Proof Log (${steps.size} steps)",
            style = MaterialTheme.typography.headlineSmall
        )
        if (steps.isEmpty()) {
            Text(
                text = "No cells proved yet. Tap a blank cell on the grid and cite peer clues to prove your first deduction.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            Text(
                text = "Tap any step to highlight the target cell and its cited witnesses on the grid.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyColumn(
                modifier = Modifier.height(320.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(steps.reversed(), key = { it.stepNumber }) { step ->
                    Card(
                        onClick = { onSelectStep(step) },
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${step.stepNumber} · ${step.cellLabel} = ${step.digit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                    if (step.patternName.isNotBlank()) {
                                        Text(
                                            text = step.patternName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = if (step.locusSummary.isNotBlank()) {
                                        step.locusSummary
                                    } else {
                                        "Witnesses: ${step.evidenceIndices.joinToString(", ") { CellCoord.fromIndex(it).label }}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (step.deltaFromPar <= 0) palette.emeraldContainer else MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    text = "${step.evidenceIndices.size}/${step.par} Par",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
private fun AspInspectorSheetContent(
    clingoVersion: String,
    lastSolveMs: Double?,
    aspProgram: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Clingo 6 ASP Inspector",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = buildString {
                append(clingoVersion)
                if (lastSolveMs != null) append(" · Last run: ${"%.1f".format(lastSolveMs)} ms")
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        ) {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = aspProgram.trim(),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}
