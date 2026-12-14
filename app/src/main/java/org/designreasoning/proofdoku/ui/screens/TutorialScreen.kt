package org.designreasoning.proofdoku.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.R
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.ClingoEngineStatus
import org.designreasoning.proofdoku.engine.GeneralizationLens
import org.designreasoning.proofdoku.engine.ProofClassification
import org.designreasoning.proofdoku.engine.ProofPhase
import org.designreasoning.proofdoku.engine.TutorialCatalog
import org.designreasoning.proofdoku.engine.TutorialStage
import org.designreasoning.proofdoku.ui.components.SudokuGrid
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import org.designreasoning.proofdoku.ui.viewmodel.DemoComposePhase
import org.designreasoning.proofdoku.ui.viewmodel.TutorialUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorialScreen(
    uiState: TutorialUiState,
    onNavigateBack: () -> Unit,
    onSelectStage: (TutorialStage) -> Unit,
    onNextStage: () -> Unit,
    onPreviousStage: () -> Unit,
    onCellTap: (Int) -> Unit,
    onCommitProof: () -> Unit,
    onTryDirectPeers: () -> Unit,
    onAskLocalAi: () -> Unit,
    onCiteStage2Witnesses: () -> Unit,
    onSelectGeneralizationLens: (GeneralizationLens) -> Unit,
    onVerifyDemoComposition: () -> Unit,
    onResetDemoComposition: () -> Unit,
    onPlayComposedDemoPuzzle: () -> Unit,
    onOpenPuzzleComposer: () -> Unit,
    onFinishToLibrary: () -> Unit,
    onOpenImportedPuzzle: (String) -> Unit,
    onConsumeImportedNav: () -> Unit
) {
    LaunchedEffect(uiState.importedPuzzleIdToOpen) {
        val id = uiState.importedPuzzleIdToOpen
        if (id != null) {
            onConsumeImportedNav()
            onOpenImportedPuzzle(id)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("tutorial_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tutorial_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${uiState.stage.stepIndex + 1} / ${TutorialStage.entries.size}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onFinishToLibrary,
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text(stringResource(R.string.tutorial_skip))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TutorialStepperRow(
                    currentStage = uiState.stage,
                    completedStages = uiState.stageCompleted,
                    onSelectStage = onSelectStage
                )

                AnimatedContent(
                    targetState = uiState.stage,
                    transitionSpec = {
                        val forward = targetState.stepIndex >= initialState.stepIndex
                        val slideIn = slideInHorizontally { if (forward) it / 4 else -it / 4 } + fadeIn()
                        val slideOut = slideOutHorizontally { if (forward) -it / 4 else it / 4 } + fadeOut()
                        slideIn togetherWith slideOut
                    },
                    label = "tutorialStageTransition"
                ) { activeStage ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StageConceptBanner(stage = activeStage, clingoStatus = uiState.clingoStatus)

                        when (activeStage) {
                            TutorialStage.PROVE_NOT_GUESS -> Stage1Content(
                                uiState = uiState,
                                onCellTap = onCellTap,
                                onCommitProof = onCommitProof,
                                onNextStage = onNextStage
                            )

                            TutorialStage.UNNAMED_PATTERNS -> Stage2Content(
                                uiState = uiState,
                                onCellTap = onCellTap,
                                onTryDirectPeers = onTryDirectPeers,
                                onAskLocalAi = onAskLocalAi,
                                onCiteStage2Witnesses = onCiteStage2Witnesses,
                                onCommitProof = onCommitProof,
                                onNextStage = onNextStage
                            )

                            TutorialStage.GENERALIZATION_LAB -> Stage3Content(
                                uiState = uiState,
                                onCellTap = onCellTap,
                                onSelectLens = onSelectGeneralizationLens,
                                onNextStage = onNextStage
                            )

                            TutorialStage.COMPOSER_IMPORT_DEMO -> Stage4Content(
                                uiState = uiState,
                                onVerifyDemoComposition = onVerifyDemoComposition,
                                onResetDemoComposition = onResetDemoComposition,
                                onPlayComposedDemoPuzzle = onPlayComposedDemoPuzzle,
                                onOpenPuzzleComposer = onOpenPuzzleComposer,
                                onFinishToLibrary = onFinishToLibrary
                            )
                        }
                    }
                }

                // Bottom stage navigation footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.stage.stepIndex > 0) {
                        TextButton(
                            onClick = onPreviousStage,
                            modifier = Modifier.testTag("tutorial_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Previous")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (uiState.stage.stepIndex < TutorialStage.entries.lastIndex) {
                        TextButton(
                            onClick = onNextStage,
                            modifier = Modifier.testTag("tutorial_next_button")
                        ) {
                            Text(
                                text = if (uiState.isCurrentStageDone) "Next Lesson" else "Skip to Next"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialStepperRow(
    currentStage: TutorialStage,
    completedStages: Set<TutorialStage>,
    onSelectStage: (TutorialStage) -> Unit
) {
    val palette = LocalProofPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (stage in TutorialStage.entries) {
            val isCurrent = stage == currentStage
            val isDone = stage in completedStages
            val bg = when {
                isCurrent -> MaterialTheme.colorScheme.primary
                isDone -> palette.emeraldContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val fg = when {
                isCurrent -> MaterialTheme.colorScheme.onPrimary
                isDone -> palette.emerald
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectStage(stage) }
                    .testTag("tutorial_step_${stage.stepIndex}"),
                shape = RoundedCornerShape(10.dp),
                color = bg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDone && !isCurrent) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = stage.shortTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StageConceptBanner(
    stage: TutorialStage,
    clingoStatus: ClingoEngineStatus
) {
    val palette = LocalProofPalette.current
    val (eyebrow, headline, summary, iconRes) = when (stage) {
        TutorialStage.PROVE_NOT_GUESS -> Quad(
            "CONCEPT 1 · FORMAL PROOF",
            "Prove, Don't Guess",
            "Never type a digit. Tap a blank cell to select your Theorem, then cite Witnesses until Ambiguity collapses to 1.",
            R.drawable.ic_fact_check
        )
        TutorialStage.UNNAMED_PATTERNS -> Quad(
            "CONCEPT 2 · LOCAL SYMBOLIC AI",
            "Patterns Without Names",
            "No trick catalog or cloud LLM. On-device Clingo 6 proves cross-Cage deductions straight from the 4 axioms of Sudoku.",
            R.drawable.ic_psychology
        )
        TutorialStage.GENERALIZATION_LAB -> Quad(
            "CONCEPT 3 · UNIVERSAL THEOREMS",
            "One Proof, Every Sudoku",
            "Witness Loci are invariant under rotations, mirrors, and digit swaps — every proof you learn applies to every Sudoku in the world.",
            R.drawable.ic_lightbulb
        )
        TutorialStage.COMPOSER_IMPORT_DEMO -> Quad(
            "CONCEPT 4 · ZERO-PERMISSION COMPOSER",
            "Bring Any Puzzle In",
            "Enter any newspaper, book, or web Sudoku in the tactile Grid Composer. Clingo 6 (--models=2) verifies unique solvability offline with zero permissions.",
            R.drawable.ic_center_focus
        )
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (clingoStatus == ClingoEngineStatus.READY) {
                        Text(
                            text = "OFFLINE ASP",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.emerald
                        )
                    }
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LiveTelemetryStrip(uiState: TutorialUiState) {
    val palette = LocalProofPalette.current
    val candsCount = if (uiState.phase == ProofPhase.TACTICS) uiState.targetCandidates.size else 9
    val targetLabel = CellCoord.fromIndex(uiState.targetIndex).label

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (uiState.isConclusionProved) palette.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$targetLabel ambig.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (uiState.isConclusionProved) {
                        "= ${uiState.targetCandidates.first()}"
                    } else {
                        "$candsCount"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (uiState.isConclusionProved) palette.emerald else MaterialTheme.colorScheme.primary
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Witnesses",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${uiState.evidenceIndices.size} / Par ${uiState.parTarget}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (uiState.lastSolveMs != null || uiState.isComputing) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isComputing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "${"%.0f".format(uiState.lastSolveMs)} ms",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachBanner(
    message: String,
    highlighted: Boolean
) {
    val palette = LocalProofPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) palette.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (highlighted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = palette.emerald,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (highlighted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TutorialPatternChip(classification: ProofClassification) {
    val palette = LocalProofPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.emeraldContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tutorial_pattern_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${classification.badgeLabel} · ${classification.patternClass.tier.label}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.emerald
                )
                Text(
                    text = "${classification.locusSummary} · ${classification.seatSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "W=${classification.sameDigitCount + classification.otherDigitCount}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.emerald
            )
        }
    }
}

@Composable
private fun Stage1Content(
    uiState: TutorialUiState,
    onCellTap: (Int) -> Unit,
    onCommitProof: () -> Unit,
    onNextStage: () -> Unit
) {
    val palette = LocalProofPalette.current
    LiveTelemetryStrip(uiState = uiState)

    SudokuGrid(
        givens = uiState.givens,
        known = uiState.known,
        phase = uiState.phase,
        conclusionIndex = uiState.conclusionIndex,
        evidenceIndices = uiState.evidenceIndices,
        inferenceBoard = uiState.inferenceBoard,
        isConclusionProved = uiState.isConclusionProved,
        isConclusionOptimalPar = uiState.isConclusionOptimalPar,
        strategyHintCells = if (uiState.phase == ProofPhase.STRATEGY) uiState.guideHighlightCells else emptySet(),
        tacticsHintCells = if (uiState.phase == ProofPhase.TACTICS) uiState.guideHighlightCells else emptySet(),
        inspectedStep = null,
        onCellTap = onCellTap,
        modifier = Modifier.fillMaxWidth()
    )

    uiState.liveClassification?.let { TutorialPatternChip(it) }

    CoachBanner(
        message = uiState.coachMessage,
        highlighted = uiState.isConclusionProved || uiState.isCurrentStageDone
    )

    if (uiState.isConclusionProved) {
        Button(
            onClick = onCommitProof,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("tutorial_commit_button"),
            colors = ButtonDefaults.buttonColors(containerColor = palette.emerald)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Commit Proof (R1C1 = ${uiState.targetDigit})")
        }
    } else if (uiState.isCurrentStageDone) {
        Button(
            onClick = onNextStage,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("tutorial_continue_stage2")
        ) {
            Text("Continue: Unnamed AI Patterns")
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Stage2Content(
    uiState: TutorialUiState,
    onCellTap: (Int) -> Unit,
    onTryDirectPeers: () -> Unit,
    onAskLocalAi: () -> Unit,
    onCiteStage2Witnesses: () -> Unit,
    onCommitProof: () -> Unit,
    onNextStage: () -> Unit
) {
    val palette = LocalProofPalette.current
    LiveTelemetryStrip(uiState = uiState)

    // Quick discovery controls for unnamed pattern exploration
    if (!uiState.isCurrentStageDone) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onTryDirectPeers,
                enabled = !uiState.isComputing,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tutorial_try_peers_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text("Try Direct Peers", maxLines = 1)
            }
            if (!uiState.aiHintRevealed) {
                Button(
                    onClick = onAskLocalAi,
                    enabled = !uiState.isComputing,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("tutorial_ask_ai_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_psychology),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Local AI", maxLines = 1)
                }
            } else if (!uiState.isConclusionProved) {
                FilledTonalButton(
                    onClick = onCiteStage2Witnesses,
                    enabled = !uiState.isComputing,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("tutorial_cite_all_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text("Cite All 6 Witnesses", maxLines = 1)
                }
            }
        }
    }

    SudokuGrid(
        givens = uiState.givens,
        known = uiState.known,
        phase = uiState.phase,
        conclusionIndex = uiState.conclusionIndex,
        evidenceIndices = uiState.evidenceIndices,
        inferenceBoard = uiState.inferenceBoard,
        isConclusionProved = uiState.isConclusionProved,
        isConclusionOptimalPar = uiState.isConclusionOptimalPar,
        strategyHintCells = emptySet(),
        tacticsHintCells = uiState.guideHighlightCells,
        inspectedStep = null,
        onCellTap = onCellTap,
        modifier = Modifier.fillMaxWidth()
    )

    uiState.liveClassification?.let { TutorialPatternChip(it) }

    CoachBanner(
        message = uiState.coachMessage,
        highlighted = uiState.isConclusionProved || uiState.isCurrentStageDone
    )

    if (uiState.isConclusionProved) {
        Button(
            onClick = onCommitProof,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("tutorial_commit_stage2_button"),
            colors = ButtonDefaults.buttonColors(containerColor = palette.emerald)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Commit Line Squeeze (Par 6)")
        }
    } else if (uiState.isCurrentStageDone) {
        Button(
            onClick = onNextStage,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("tutorial_continue_stage3")
        ) {
            Text("Continue: See It Generalize")
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Stage3Content(
    uiState: TutorialUiState,
    onCellTap: (Int) -> Unit,
    onSelectLens: (GeneralizationLens) -> Unit,
    onNextStage: () -> Unit
) {
    val palette = LocalProofPalette.current

    // 3-Lens Transformation Switcher
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (lens in GeneralizationLens.entries) {
            val selected = uiState.activeLens == lens
            val verified = lens in uiState.lensVerifiedSet
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectLens(lens) }
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .testTag("tutorial_lens_${lens.name.lowercase()}"),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (verified) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = palette.emerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = lens.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    LiveTelemetryStrip(uiState = uiState)

    SudokuGrid(
        givens = uiState.givens,
        known = uiState.known,
        phase = uiState.phase,
        conclusionIndex = uiState.conclusionIndex,
        evidenceIndices = uiState.evidenceIndices,
        inferenceBoard = uiState.inferenceBoard,
        isConclusionProved = uiState.isConclusionProved,
        isConclusionOptimalPar = uiState.isConclusionOptimalPar,
        strategyHintCells = emptySet(),
        tacticsHintCells = uiState.guideHighlightCells,
        inspectedStep = null,
        onCellTap = onCellTap,
        modifier = Modifier.fillMaxWidth()
    )

    uiState.liveClassification?.let { TutorialPatternChip(it) }

    CoachBanner(
        message = uiState.coachMessage,
        highlighted = uiState.isConclusionProved
    )

    val nextLens = when (uiState.activeLens) {
        GeneralizationLens.ORIGINAL -> GeneralizationLens.ROTATED_RELABELED
        GeneralizationLens.ROTATED_RELABELED -> GeneralizationLens.NEW_PUZZLE
        GeneralizationLens.NEW_PUZZLE -> null
    }
    if (nextLens != null) {
        FilledTonalButton(
            onClick = { onSelectLens(nextLens) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("tutorial_next_lens_button")
        ) {
            Text("Transform → ${nextLens.label}")
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    } else if (uiState.isConclusionProved) {
        Button(
            onClick = onNextStage,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("tutorial_continue_stage4")
        ) {
            Text("Finale: Compose & Verify a Puzzle")
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Stage4Content(
    uiState: TutorialUiState,
    onVerifyDemoComposition: () -> Unit,
    onResetDemoComposition: () -> Unit,
    onPlayComposedDemoPuzzle: () -> Unit,
    onOpenPuzzleComposer: () -> Unit,
    onFinishToLibrary: () -> Unit
) {
    val palette = LocalProofPalette.current

    when (uiState.demoComposePhase) {
        DemoComposePhase.READY, DemoComposePhase.VERIFYING -> {
            val verifying = uiState.demoComposePhase == DemoComposePhase.VERIFYING
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = TutorialCatalog.DEMO_PUZZLE_TITLE,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${uiState.composedCluesCount} clues · Ready for Clingo 6 --models=2 gate",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "0 Permissions",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    VerifiedMiniGridPreview(
                        digits = uiState.composedDigits,
                        modifier = Modifier.fillMaxWidth(0.76f)
                    )
                }
            }

            CoachBanner(
                message = uiState.composeStatusMessage ?: uiState.coachMessage,
                highlighted = false
            )

            Button(
                onClick = onVerifyDemoComposition,
                enabled = !verifying && uiState.clingoStatus == ClingoEngineStatus.READY,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tutorial_verify_demo_button")
            ) {
                if (verifying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Checking Uniqueness in Clingo 6...")
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_fact_check),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verify Uniqueness with Clingo 6")
                }
            }
        }

        DemoComposePhase.VERIFIED -> {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = palette.emerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = TutorialCatalog.DEMO_PUZZLE_TITLE,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${uiState.composedCluesCount} clues · Clingo 6 Unique (${"%.0f".format(uiState.composeVerifyMs ?: 0.0)} ms)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.emerald
                                )
                            }
                        }
                        TextButton(onClick = onResetDemoComposition) {
                            Text("Reset")
                        }
                    }

                    VerifiedMiniGridPreview(
                        digits = uiState.composedDigits,
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .align(Alignment.CenterHorizontally)
                    )
                }
            }

            CoachBanner(
                message = uiState.coachMessage,
                highlighted = true
            )

            Button(
                onClick = onPlayComposedDemoPuzzle,
                enabled = !uiState.isImportingDemoPuzzle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tutorial_play_composed_button"),
                colors = ButtonDefaults.buttonColors(containerColor = palette.emerald)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Prove First Cell on This Puzzle")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenPuzzleComposer,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tutorial_open_composer_button")
                ) {
                    Text("Grid Composer")
                }
                FilledTonalButton(
                    onClick = onFinishToLibrary,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tutorial_go_library_button")
                ) {
                    Text("Puzzle Library")
                }
            }
        }
    }
}

@Composable
private fun VerifiedMiniGridPreview(
    digits: List<Int>,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(10.dp),
        color = palette.boardSurface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .border(1.5.dp, palette.emerald, RoundedCornerShape(10.dp))
                .padding(2.dp)
        ) {
            for (r in 0..8) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    for (c in 0..8) {
                        val d = digits[r * 9 + c]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(if (d != 0) palette.givenCellBg else palette.emptyCellBg)
                                .border(0.4.dp, palette.cellBorder),
                            contentAlignment = Alignment.Center
                        ) {
                            if (d in 1..9) {
                                Text(
                                    text = d.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.givenDigit,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
