package org.designreasoning.proofdoku.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.R
import org.designreasoning.proofdoku.engine.ClingoEngineStatus
import org.designreasoning.proofdoku.engine.ProofPhase
import org.designreasoning.proofdoku.engine.ProofTier
import org.designreasoning.proofdoku.engine.TacticsDrill
import org.designreasoning.proofdoku.engine.WitnessLocus
import org.designreasoning.proofdoku.ui.components.SudokuGrid
import org.designreasoning.proofdoku.ui.components.locusAccentColor
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import org.designreasoning.proofdoku.ui.viewmodel.CodexEntryStats
import org.designreasoning.proofdoku.ui.viewmodel.TacticsLabUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticsLabScreen(
    uiState: TacticsLabUiState,
    onNavigateBack: () -> Unit,
    onSelectTier: (ProofTier?) -> Unit,
    onOpenDrill: (String) -> Unit,
    onCloseDrill: () -> Unit,
    onOpenNextDrill: () -> Unit,
    onToggleLocusOverlay: () -> Unit,
    onRotate90: () -> Unit,
    onToggleMirror: () -> Unit,
    onShiftDigits: () -> Unit,
    onResetSymmetry: () -> Unit,
    onCellTap: (Int) -> Unit,
    onClearWitnesses: () -> Unit,
    onAskLocalAi: () -> Unit,
    onCiteOptimal: () -> Unit,
    onRecordMastery: () -> Unit
) {
    val activeDrill = uiState.activeDrill
    BackHandler(enabled = activeDrill != null) {
        onCloseDrill()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeDrill != null) onCloseDrill() else onNavigateBack()
                        },
                        modifier = Modifier.testTag("tactics_lab_back_button")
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
                            text = activeDrill?.title ?: stringResource(R.string.tactics_lab_title),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeDrill?.let {
                                "${it.patternClass.tier.label} · Par ${it.par}"
                            } ?: "${uiState.discoveredCount} / ${uiState.codexEntries.size} Patterns Discovered",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (activeDrill != null && !uiState.symmetry.isIdentity) {
                        IconButton(
                            onClick = onResetSymmetry,
                            modifier = Modifier.testTag("lab_reset_symmetry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset symmetry"
                            )
                        }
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
            AnimatedContent(
                targetState = activeDrill != null,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tacticsLabModeTransition"
            ) { inWorkbench ->
                if (inWorkbench && activeDrill != null) {
                    TacticsWorkbenchView(
                        uiState = uiState,
                        drill = activeDrill,
                        onToggleLocusOverlay = onToggleLocusOverlay,
                        onRotate90 = onRotate90,
                        onToggleMirror = onToggleMirror,
                        onShiftDigits = onShiftDigits,
                        onCellTap = onCellTap,
                        onClearWitnesses = onClearWitnesses,
                        onAskLocalAi = onAskLocalAi,
                        onCiteOptimal = onCiteOptimal,
                        onRecordMastery = onRecordMastery,
                        onOpenNextDrill = onOpenNextDrill
                    )
                } else {
                    CodexOverviewList(
                        uiState = uiState,
                        onSelectTier = onSelectTier,
                        onOpenDrill = onOpenDrill
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CodexOverviewList(
    uiState: TacticsLabUiState,
    onSelectTier: (ProofTier?) -> Unit,
    onOpenDrill: (String) -> Unit
) {
    val palette = LocalProofPalette.current
    val totalClasses = uiState.codexEntries.size.coerceAtLeast(1)
    val discoveryRatio = uiState.discoveredCount.toFloat() / totalClasses.toFloat()

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Proof Codex & Pattern Workbench",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Explore all 8 Clingo-verified Sudoku proof classes, inspect the 5 Witness Loci live, and test symmetry invariance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.emeraldContainer
                        ) {
                            Text(
                                text = "${uiState.discoveredCount}/${uiState.codexEntries.size}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.emerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { discoveryRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = palette.emerald,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lab Drills Mastered: ${uiState.masteredCount}/${uiState.codexEntries.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (uiState.clingoStatus == ClingoEngineStatus.READY) "CLINGO 6 READY" else "WARMING UP...",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (uiState.clingoStatus == ClingoEngineStatus.READY) palette.emerald else palette.amber
                        )
                    }
                }
            }
        }

        // Compact 5-Orbit Witness Locus Key
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "FIVE EXACT WITNESS LOCI (4 + 4 + 12 + 24 + 36 = 80 CELLS)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (locus in WitnessLocus.entries) {
                            LocusLegendPill(locus = locus)
                        }
                    }
                }
            }
        }

        // Tier filter strip
        item {
            val tiers: List<ProofTier?> = listOf(null) + ProofTier.entries
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tiers) { tier ->
                    FilterChip(
                        selected = uiState.selectedTier == tier,
                        onClick = { onSelectTier(tier) },
                        label = { Text(tier?.label ?: "All 8") },
                        modifier = Modifier.testTag("lab_tier_chip_${tier?.name?.lowercase() ?: "all"}")
                    )
                }
            }
        }

        items(uiState.filteredEntries, key = { it.drill.id }) { entry ->
            CodexPatternCard(
                entry = entry,
                onClick = { onOpenDrill(entry.drill.id) }
            )
        }
    }
}

@Composable
private fun CodexPatternCard(
    entry: CodexEntryStats,
    onClick: () -> Unit
) {
    val palette = LocalProofPalette.current
    val cls = entry.patternClass
    val tierColor = when (cls.tier) {
        ProofTier.DIRECT_CAGE -> palette.emeraldContainer
        ProofTier.DIRECT_LINE_OR_PEER -> MaterialTheme.colorScheme.primaryContainer
        ProofTier.VIRTUAL_ATOMIC -> palette.amberContainer
        ProofTier.COMPOSITE_CHAIN -> MaterialTheme.colorScheme.tertiaryContainer
    }

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codex_card_${cls.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = tierColor
                    ) {
                        Text(
                            text = cls.tier.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Par ${entry.drill.par}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                if (entry.isMasteredInLab) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Mastered",
                            tint = palette.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Mastered",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald
                        )
                    }
                } else if (entry.isDiscovered) {
                    Text(
                        text = "Seen ${entry.puzzleProofCount}×",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "Practice →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = cls.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = cls.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val seat = entry.drill.theoremCoord
                Text(
                    text = "Drill: ${entry.drill.title} · ${seat.seatInCage.label} cell",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                entry.bestParOverall?.let { best ->
                    Text(
                        text = "Best W=$best",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.emerald
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TacticsWorkbenchView(
    uiState: TacticsLabUiState,
    drill: TacticsDrill,
    onToggleLocusOverlay: () -> Unit,
    onRotate90: () -> Unit,
    onToggleMirror: () -> Unit,
    onShiftDigits: () -> Unit,
    onCellTap: (Int) -> Unit,
    onClearWitnesses: () -> Unit,
    onAskLocalAi: () -> Unit,
    onCiteOptimal: () -> Unit,
    onRecordMastery: () -> Unit,
    onOpenNextDrill: () -> Unit
) {
    val palette = LocalProofPalette.current
    val theorem = drill.theoremCoord
    val candsCount = uiState.theoremCandidates.size

    Column(
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Telemetry strip: Theorem Seat + Ambiguity + Witnesses/Par + Solve ms
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (uiState.isProved) palette.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1.1f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = "Theorem ${theorem.label}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.isProved) palette.emerald else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${theorem.seatInCage.label} cell · ${theorem.cageSeatOnBoard.label} Cage",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(0.9f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = "W ${uiState.evidenceIndices.size} / Par ${drill.par}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (uiState.isProved) {
                            "= ${uiState.theoremCandidates.first()} proved"
                        } else {
                            "Ambiguity $candsCount"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (uiState.isProved) palette.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.isComputing || uiState.lastSolveMs != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.isComputing) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = "${"%.0f".format(uiState.lastSolveMs)} ms",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Symmetry & Witness Orbit Lens Controls
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                WorkbenchChip(
                    label = if (uiState.showLocusOverlay) "Orbit Lens: ON" else "Orbit Lens: OFF",
                    selected = uiState.showLocusOverlay,
                    onClick = onToggleLocusOverlay,
                    tag = "lab_orbit_lens_toggle"
                )
            }
            item {
                WorkbenchChip(
                    label = "Rotate 90°",
                    selected = uiState.symmetry.quarterTurns != 0,
                    onClick = onRotate90,
                    tag = "lab_rotate_button"
                )
            }
            item {
                WorkbenchChip(
                    label = "Mirror",
                    selected = uiState.symmetry.mirrored,
                    onClick = onToggleMirror,
                    tag = "lab_mirror_button"
                )
            }
            item {
                WorkbenchChip(
                    label = if (uiState.symmetry.digitShift == 0) "Shift +1" else "Shift +${uiState.symmetry.digitShift}",
                    selected = uiState.symmetry.digitShift != 0,
                    onClick = onShiftDigits,
                    tag = "lab_shift_digits_button"
                )
            }
        }

        // Interactive 9x9 Grid with live Clingo 6 Ambiguity + optional 5-Orbit Witness Lens
        SudokuGrid(
            givens = drill.givens,
            known = drill.givens,
            phase = ProofPhase.TACTICS,
            conclusionIndex = drill.theoremIndex,
            evidenceIndices = uiState.evidenceIndices,
            inferenceBoard = uiState.inferenceBoard,
            isConclusionProved = uiState.isProved,
            isConclusionOptimalPar = uiState.isOptimalPar,
            strategyHintCells = emptySet(),
            tacticsHintCells = uiState.hintHighlightCells,
            inspectedStep = null,
            onCellTap = onCellTap,
            locusOverlayTheoremIndex = if (uiState.showLocusOverlay) drill.theoremIndex else null,
            modifier = Modifier.fillMaxWidth()
        )

        if (uiState.showLocusOverlay) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (locus in WitnessLocus.entries) {
                    LocusLegendPill(locus = locus)
                }
            }
        }

        // Live Proof Taxonomy classification badge when proved
        uiState.liveClassification?.let { cls ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.emeraldContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lab_live_classification_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${cls.badgeLabel} · ${cls.patternClass.tier.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald
                        )
                        Text(
                            text = "${cls.locusSummary} · ${uiState.symmetry.summaryLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (uiState.isOptimalPar) "PAR!" else "W=${uiState.evidenceIndices.size}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.emerald
                    )
                }
            }
        }

        // Coach / Status banner
        uiState.statusMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (uiState.drillJustMastered) palette.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        // Primary action controls
        if (uiState.isProved && !uiState.drillJustMastered) {
            Button(
                onClick = onRecordMastery,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lab_record_mastery_button"),
                colors = ButtonDefaults.buttonColors(containerColor = palette.emerald)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Record Discovery (${drill.theoremCoord.label} = ${uiState.theoremCandidates.first()})")
            }
        } else if (uiState.drillJustMastered) {
            Button(
                onClick = onOpenNextDrill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lab_next_drill_button")
            ) {
                Text("Next Pattern Drill")
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onClearWitnesses,
                enabled = uiState.evidenceIndices.isNotEmpty() && !uiState.isComputing,
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("lab_clear_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Text("Clear", maxLines = 1)
            }
            if (uiState.hintHighlightCells.isEmpty()) {
                FilledTonalButton(
                    onClick = onAskLocalAi,
                    enabled = !uiState.isComputing && uiState.clingoStatus == ClingoEngineStatus.READY,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("lab_ask_ai_button"),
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
            } else {
                FilledTonalButton(
                    onClick = onCiteOptimal,
                    enabled = !uiState.isComputing,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("lab_cite_optimal_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text("Cite Optimal (${drill.par})", maxLines = 1)
                }
            }
        }

        // Mathematical insight card
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lightbulb),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Why This Pattern Matters",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = drill.mechanismInsight,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WorkbenchChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun LocusLegendPill(locus: WitnessLocus) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(locusAccentColor(locus))
        )
        Text(
            text = "${locus.singular} (${locus.orbitSize})",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
