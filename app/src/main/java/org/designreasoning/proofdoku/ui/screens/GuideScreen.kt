package org.designreasoning.proofdoku.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.designreasoning.proofdoku.R
import org.designreasoning.proofdoku.engine.ProofTier
import org.designreasoning.proofdoku.engine.WitnessLocus
import androidx.compose.material3.OutlinedButton
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(
    onNavigateBack: () -> Unit,
    onStartTutorial: () -> Unit = {},
    onOpenTacticsLab: () -> Unit = {},
    onOpenMonograph: () -> Unit = {},
    onOpenEngineMonograph: () -> Unit = {}
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("guide_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.action_rules_guide)) },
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Interactive 4-Step Proof Tour",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Practice proving cells live, watch local Symbolic AI uncover cross-Cage Ghost Locks, see how Witness Loci generalize to every Sudoku in the world, and verify custom grids offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                            )
                            Button(
                                onClick = onStartTutorial,
                                modifier = Modifier.testTag("guide_launch_tutorial_button")
                            ) {
                                Text(stringResource(R.string.action_start_tutorial))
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
                item {
                    GuideCard(
                        iconRes = R.drawable.ic_center_focus,
                        title = "1. Strategy Phase — Choose a Theorem",
                        body = "Unlike classic Sudoku where you enter digits directly, Proofdoku asks you to prove why a digit belongs in a cell. Tap any blank cell on the grid to select it as your Theorem."
                    )
                }
                item {
                    GuideCard(
                        iconRes = R.drawable.ic_fact_check,
                        title = "2. Tactics Phase — Cite Witnesses",
                        body = "Tap known clues on the board to cite them as Witnesses. On every tap, the on-device Clingo 6 ASP solver recomputes Ambiguity under ONLY your cited Witnesses. Shading deepens as Ambiguity drops from 9 down to 1."
                    )
                }
                item {
                    GuideCard(
                        iconRes = R.drawable.ic_lightbulb,
                        title = "3. Match Par — Universal Witness Loci",
                        body = "Every Theorem has a mathematical Par — the fewest Witnesses needed to force its digit (minimum Par 4 in 9×9 Sudoku). Because Witness Loci are invariant under rotations, mirrors, and digit relabelings, every proof transfers to any Sudoku anywhere."
                    )
                }
                item {
                    GuideCard(
                        iconRes = R.drawable.ic_psychology,
                        title = "4. Local Symbolic AI (Clingo 6 On-Device)",
                        body = "Proofdoku needs no internet and no named-trick lookup table. Pure first-order Sudoku axioms in Potassco Clingo 6 WebAssembly prove and classify even unnamed multi-Cage deductions locally on your phone."
                    )
                }
                item {
                    TaxonomyReferenceCard(
                        onOpenTacticsLab = onOpenTacticsLab,
                        onOpenMonograph = onOpenMonograph,
                        onOpenEngineMonograph = onOpenEngineMonograph
                    )
                }
            }
        }
    }
}

@Composable
private fun TaxonomyReferenceCard(
    onOpenTacticsLab: () -> Unit,
    onOpenMonograph: () -> Unit,
    onOpenEngineMonograph: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_taxonomy_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Proof Taxonomy & Witness Loci",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Every cell sits in a Corner, Edge, or Center Cage Seat. Relative to any Theorem, the other 80 cells form 5 exact symmetry orbits:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (locus in WitnessLocus.entries) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = locus.singular,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = locus.shortDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${locus.orbitSize} cells",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Four Clingo-Verified Proof Tiers",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            val tierNotes = listOf(
                ProofTier.DIRECT_CAGE to "Four-Beam Cross-Hatch & Cage Squeeze. Every Par 4–5 proof is strictly Direct Cage.",
                ProofTier.DIRECT_LINE_OR_PEER to "Line Squeeze (64 Par-6 orbits) & Peer Sweep (8 distinct peer digits at Par 8).",
                ProofTier.VIRTUAL_ATOMIC to "Ghost Lock (Par 7+ pointing/claiming beams) & Subset Lock (Par 8+ bivalue/pair locks).",
                ProofTier.COMPOSITE_CHAIN to "Micro-Domino (+1 forced stepping-stone at Par 6+) & Domino Cascade (+2 or more cells)."
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((tier, desc) in tierNotes) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tier.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tier.parRange,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Button(
                onClick = onOpenTacticsLab,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guide_open_tactics_lab_button")
            ) {
                Text(stringResource(R.string.action_open_tactics_lab))
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            OutlinedButton(
                onClick = onOpenMonograph,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guide_open_monograph_button")
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_menu_book),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_open_monograph))
            }
            OutlinedButton(
                onClick = onOpenEngineMonograph,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guide_open_engine_monograph_button")
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_psychology),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_open_engine_monograph))
            }
        }
    }
}

@Composable
private fun GuideCard(
    @DrawableRes iconRes: Int,
    title: String,
    body: String
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
