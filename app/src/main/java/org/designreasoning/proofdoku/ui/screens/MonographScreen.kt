package org.designreasoning.proofdoku.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.R
import org.designreasoning.proofdoku.engine.MonographChapter
import org.designreasoning.proofdoku.engine.MonographVignette
import org.designreasoning.proofdoku.engine.MonographWidgetKind
import org.designreasoning.proofdoku.engine.TheoremBox
import org.designreasoning.proofdoku.ui.components.BenchmarkSpectrumFigure
import org.designreasoning.proofdoku.ui.components.EightTierLatticeFigure
import org.designreasoning.proofdoku.ui.components.InteractiveProofPlateFigure
import org.designreasoning.proofdoku.ui.components.MonographCoverArtCanvas
import org.designreasoning.proofdoku.ui.components.OrbitExplorerFigure
import org.designreasoning.proofdoku.ui.components.Par17HorizonChartFigure
import org.designreasoning.proofdoku.ui.components.RichMonographText
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import org.designreasoning.proofdoku.ui.viewmodel.MonographUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonographScreen(
    uiState: MonographUiState,
    onNavigateBack: () -> Unit,
    onOpenChapter: (Int) -> Unit,
    onCloseChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onPreviousChapter: () -> Unit,
    onSelectPlate: (Int) -> Unit,
    onTogglePlateWitness: (Int) -> Unit,
    onRestorePlateWitnesses: () -> Unit,
    onSelectOrbitTheorem: (Int) -> Unit,
    onSelectHorizonPoint: (Int) -> Unit,
    onSelectBenchmark: (Int) -> Unit,
    onOpenTacticsLab: () -> Unit,
    onPlayPuzzle: (String) -> Unit
) {
    val activeChapter = uiState.activeChapter

    BackHandler(enabled = activeChapter != null) {
        onCloseChapter()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeChapter != null) onCloseChapter() else onNavigateBack()
                        },
                        modifier = Modifier.testTag("monograph_back_button")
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
                            text = activeChapter?.let { "Chapter ${it.roman} · ${it.parFocus}" }
                                ?: stringResource(R.string.monograph_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = activeChapter?.title ?: stringResource(R.string.monograph_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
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
            if (activeChapter == null) {
                MonographTableOfContents(
                    uiState = uiState,
                    onOpenChapter = onOpenChapter,
                    onOpenTacticsLab = onOpenTacticsLab
                )
            } else {
                MonographChapterReader(
                    chapter = activeChapter,
                    totalChapters = uiState.chapters.size,
                    uiState = uiState,
                    onCloseToToc = onCloseChapter,
                    onNextChapter = onNextChapter,
                    onPreviousChapter = onPreviousChapter,
                    onSelectPlate = onSelectPlate,
                    onTogglePlateWitness = onTogglePlateWitness,
                    onRestorePlateWitnesses = onRestorePlateWitnesses,
                    onSelectOrbitTheorem = onSelectOrbitTheorem,
                    onSelectHorizonPoint = onSelectHorizonPoint,
                    onSelectBenchmark = onSelectBenchmark,
                    onOpenTacticsLab = onOpenTacticsLab,
                    onPlayPuzzle = onPlayPuzzle
                )
            }
        }
    }
}

@Composable
private fun MonographTableOfContents(
    uiState: MonographUiState,
    onOpenChapter: (Int) -> Unit,
    onOpenTacticsLab: () -> Unit
) {
    val palette = LocalProofPalette.current
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Book Cover Hero Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monograph_cover_card")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                    ) {
                        MonographCoverArtCanvas(modifier = Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF0C152B).copy(alpha = 0.85f),
                                            Color(0xFF0C152B).copy(alpha = 0.40f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.emerald.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = "LEAN 4.16 & CLINGO 6 VERIFIED MONOGRAPH",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Minimal Sudoku Proof Theory",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Eight illustrated chapters from Par-4 Cross-Hatches & Par-7 Chute-Chirality to Atomic XY-Wings, the Par-17 Collapse Horizon & Par-40 Global Cores.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${uiState.visitedChapters.size} / ${uiState.chapters.size} chapters read",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Interactive plates verify live on-device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onOpenChapter(1) },
                            modifier = Modifier.testTag("monograph_start_reading_button")
                        ) {
                            Text(if (uiState.visitedChapters.isEmpty()) "Read Ch. I" else "Continue")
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

        // Table of Contents Header
        item {
            Text(
                text = "TABLE OF CONTENTS",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }

        items(uiState.chapters, key = { it.number }) { chapter ->
            val visited = chapter.number in uiState.visitedChapters
            Card(
                onClick = { onOpenChapter(chapter.number) },
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monograph_chapter_card_${chapter.number}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            visited -> palette.emeraldContainer
                            chapter.isInterlude -> palette.amberContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = chapter.roman,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    visited -> palette.emerald
                                    chapter.isInterlude -> palette.amber
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (chapter.isInterlude) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = palette.amberContainer
                                ) {
                                    Text(
                                        text = "INTERLUDE",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.amber,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = chapter.parFocus,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "· ${chapter.readingMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (visited) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Read",
                                    tint = palette.emerald,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = chapter.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(18.dp)
                    )
                }
            }
        }

        // Cross-link to Tactics Lab
        item {
            OutlinedButton(
                onClick = onOpenTacticsLab,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("monograph_toc_tactics_lab_button")
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lightbulb),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Practice Patterns Live in Tactics Lab")
            }
        }
    }
}

@Composable
private fun MonographChapterReader(
    chapter: MonographChapter,
    totalChapters: Int,
    uiState: MonographUiState,
    onCloseToToc: () -> Unit,
    onNextChapter: () -> Unit,
    onPreviousChapter: () -> Unit,
    onSelectPlate: (Int) -> Unit,
    onTogglePlateWitness: (Int) -> Unit,
    onRestorePlateWitnesses: () -> Unit,
    onSelectOrbitTheorem: (Int) -> Unit,
    onSelectHorizonPoint: (Int) -> Unit,
    onSelectBenchmark: (Int) -> Unit,
    onOpenTacticsLab: () -> Unit,
    onPlayPuzzle: (String) -> Unit
) {
    val palette = LocalProofPalette.current
    val listState = rememberLazyListState()

    LaunchedEffect(chapter.number) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .testTag("monograph_reader_ch_${chapter.number}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Chapter Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "CHAPTER ${chapter.roman} OF $totalChapters",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${chapter.parFocus} · ${chapter.readingMinutes} min read",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                // Epigraph quote with vertical rule
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                    )
                    Text(
                        text = "“${chapter.epigraph}”",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Optional Editorial Frontier Vignette (e.g., Interlude at the Combinatorial Precipice)
        chapter.vignette?.let { vignette ->
            item {
                PrecipiceVignetteCard(vignette = vignette)
            }
        }

        // Opening Prose
        items(chapter.openingProse) { paragraph ->
            RichMonographText(
                text = paragraph,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Interactive Illustrated Plate / Chart / Atlas
        item {
            when (chapter.widgetKind) {
                MonographWidgetKind.INTERACTIVE_PLATES -> {
                    InteractiveProofPlateFigure(
                        plates = chapter.plates,
                        selectedPlateIndex = uiState.selectedPlateIndex,
                        omittedWitnesses = uiState.omittedWitnesses,
                        inferenceBoard = uiState.plateInferenceBoard,
                        isChecking = uiState.isCheckingPlate,
                        onSelectPlate = onSelectPlate,
                        onToggleWitness = onTogglePlateWitness,
                        onRestoreAll = onRestorePlateWitnesses
                    )
                }
                MonographWidgetKind.ORBIT_EXPLORER -> {
                    OrbitExplorerFigure(
                        theoremIndex = uiState.orbitTheoremIndex,
                        onSelectTheorem = onSelectOrbitTheorem
                    )
                }
                MonographWidgetKind.PAR17_HORIZON_CHART -> {
                    Par17HorizonChartFigure(
                        selectedIndex = uiState.selectedHorizonIndex,
                        onSelectPoint = onSelectHorizonPoint
                    )
                }
                MonographWidgetKind.BENCHMARK_SPECTRUM -> {
                    BenchmarkSpectrumFigure(
                        selectedIndex = uiState.selectedBenchmarkIndex,
                        onSelectBenchmark = onSelectBenchmark,
                        onPlayPuzzle = onPlayPuzzle
                    )
                }
                MonographWidgetKind.EIGHT_TIER_LATTICE -> {
                    EightTierLatticeFigure()
                }
            }
        }

        // Formal Theorem Callout Boxes
        items(chapter.theorems) { theorem ->
            TheoremCalloutCard(theorem = theorem)
        }

        // Closing Prose
        items(chapter.closingProse) { paragraph ->
            RichMonographText(
                text = paragraph,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Key Takeaway Strip
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = palette.emeraldContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = palette.emerald.copy(alpha = 0.35f),
                        shape = MaterialTheme.shapes.medium
                    )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "KEY TAKEAWAY · Q.E.D.",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.emerald
                    )
                    RichMonographText(
                        text = chapter.keyTakeaway,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Final Chapter Action: Practice in Tactics Lab
        if (chapter.number == totalChapters) {
            item {
                Button(
                    onClick = onOpenTacticsLab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monograph_finish_tactics_lab_button")
                ) {
                    Text("Practice All 8 Live Classes in Tactics Lab")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Chapter Pager Footer
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPreviousChapter,
                    modifier = Modifier.testTag("monograph_prev_chapter_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (chapter.number > 1) "Ch. ${chapter.number - 1}" else "Contents")
                }

                OutlinedButton(
                    onClick = onCloseToToc,
                    modifier = Modifier.testTag("monograph_toc_button")
                ) {
                    Text("Contents")
                }

                Button(
                    onClick = onNextChapter,
                    modifier = Modifier.testTag("monograph_next_chapter_button")
                ) {
                    Text(if (chapter.number < totalChapters) "Ch. ${chapter.number + 1}" else "Finish")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TheoremCalloutCard(theorem: TheoremBox) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                shape = MaterialTheme.shapes.medium
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = theorem.label.uppercase(),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = theorem.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            RichMonographText(
                text = theorem.statement,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            theorem.formula?.let { formula ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formula,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            RichMonographText(
                text = "Proof sketch: ${theorem.proofSketch}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PrecipiceVignetteCard(vignette: MonographVignette) {
    val palette = LocalProofPalette.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentAmber = palette.amber

    Surface(
        shape = MaterialTheme.shapes.large,
        color = palette.amberContainer.copy(alpha = 0.48f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.2.dp,
                color = accentAmber.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.large
            )
            .testTag("monograph_precipice_vignette")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentAmber
                ) {
                    Text(
                        text = vignette.kicker,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = vignette.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Subtle geometric precipice divider: crisp ordered ticks (Par 4-6) transitioning to dashed open frontier (Par 7+)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val midY = size.height / 2f
                val splitX = size.width * 0.46f
                drawLine(
                    color = primaryColor.copy(alpha = 0.7f),
                    start = Offset(0f, midY),
                    end = Offset(splitX, midY),
                    strokeWidth = 2.5f
                )
                for (i in 0..2) {
                    val tx = splitX * (i + 1) / 3.2f
                    drawCircle(
                        color = primaryColor,
                        radius = 3.5f,
                        center = Offset(tx, midY)
                    )
                }
                // Precipice marker diamond
                drawCircle(
                    color = accentAmber,
                    radius = 5f,
                    center = Offset(splitX, midY)
                )
                drawLine(
                    color = accentAmber.copy(alpha = 0.75f),
                    start = Offset(splitX + 8f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            vignette.paragraphs.forEach { para ->
                RichMonographText(
                    text = para,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                )
            }

            Text(
                text = "— ${vignette.signOff}",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentAmber
            )
        }
    }
}
