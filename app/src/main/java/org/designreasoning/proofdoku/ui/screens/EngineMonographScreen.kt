package org.designreasoning.proofdoku.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.R
import org.designreasoning.proofdoku.engine.EngineCallout
import org.designreasoning.proofdoku.engine.EngineChapter
import org.designreasoning.proofdoku.engine.EngineCodeSnippet
import org.designreasoning.proofdoku.engine.EngineExhibitType
import org.designreasoning.proofdoku.engine.EngineMonographCatalog
import org.designreasoning.proofdoku.engine.VerifiedLeanKernel
import org.designreasoning.proofdoku.ui.components.AspPipelineInspectorCard
import org.designreasoning.proofdoku.ui.components.IncrementalSessionsMapCard
import org.designreasoning.proofdoku.ui.components.LiveLeanExtractionWorkbenchCard
import org.designreasoning.proofdoku.ui.components.LiveMrvComparatorCard
import org.designreasoning.proofdoku.ui.components.NeurosymbolicArchitectureMapCard
import org.designreasoning.proofdoku.ui.components.RichMonographText
import org.designreasoning.proofdoku.ui.components.SaturationTraceExplorerCard
import org.designreasoning.proofdoku.ui.components.DetectorValidationPipelineCard
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import org.designreasoning.proofdoku.ui.viewmodel.EngineMonographUiState
import org.designreasoning.proofdoku.ui.viewmodel.ExtractionCodeTab
import org.designreasoning.proofdoku.ui.viewmodel.MrvComparisonMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineMonographScreen(
    uiState: EngineMonographUiState,
    liveLeanEvalOutput: String,
    onNavigateBack: () -> Unit,
    onOpenChapter: (String) -> Unit,
    onCloseChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onPreviousChapter: () -> Unit,
    onSelectPipelineStage: (Int) -> Unit,
    onSelectMrvMode: (MrvComparisonMode) -> Unit,
    onSelectMrvCell: (Int) -> Unit,
    onRetryClingoMrv: () -> Unit,
    onSelectSaturationStep: (Int) -> Unit,
    onSelectSessionIndex: (Int) -> Unit,
    onSelectDetectorStage: (Int) -> Unit,
    onSelectExtractedFn: (Int) -> Unit,
    onSelectExtractionTab: (ExtractionCodeTab) -> Unit,
    onCycleWorkbenchSample: () -> Unit,
    onSelectArchitectureLayer: (Int) -> Unit,
    onOpenProofMonograph: () -> Unit,
    onOpenTacticsLab: () -> Unit
) {
    val activeChapter = uiState.activeChapterId?.let { EngineMonographCatalog.chapterById(it) }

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
                        modifier = Modifier.testTag("engine_monograph_back_button")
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
                            text = activeChapter?.let { "Ch. ${it.numeral} · ${it.title}" }
                                ?: EngineMonographCatalog.BOOK_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = activeChapter?.tag ?: EngineMonographCatalog.BOOK_EDITION,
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
                EngineMonographToc(
                    onOpenChapter = onOpenChapter,
                    onOpenProofMonograph = onOpenProofMonograph,
                    onOpenTacticsLab = onOpenTacticsLab
                )
            } else {
                EngineChapterReader(
                    chapter = activeChapter,
                    chapterIndex = uiState.activeChapterIndex,
                    totalChapters = EngineMonographCatalog.chapters.size,
                    uiState = uiState,
                    liveLeanEvalOutput = liveLeanEvalOutput,
                    onNextChapter = onNextChapter,
                    onPreviousChapter = onPreviousChapter,
                    onCloseToToc = onCloseChapter,
                    onSelectPipelineStage = onSelectPipelineStage,
                    onSelectMrvMode = onSelectMrvMode,
                    onSelectMrvCell = onSelectMrvCell,
                    onRetryClingoMrv = onRetryClingoMrv,
                    onSelectSaturationStep = onSelectSaturationStep,
                    onSelectSessionIndex = onSelectSessionIndex,
                    onSelectDetectorStage = onSelectDetectorStage,
                    onSelectExtractedFn = onSelectExtractedFn,
                    onSelectExtractionTab = onSelectExtractionTab,
                    onCycleWorkbenchSample = onCycleWorkbenchSample,
                    onSelectArchitectureLayer = onSelectArchitectureLayer,
                    onOpenProofMonograph = onOpenProofMonograph,
                    onOpenTacticsLab = onOpenTacticsLab
                )
            }
        }
    }
}

@Composable
private fun EngineMonographToc(
    onOpenChapter: (String) -> Unit,
    onOpenProofMonograph: () -> Unit,
    onOpenTacticsLab: () -> Unit
) {
    val palette = LocalProofPalette.current
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .testTag("engine_monograph_toc"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, palette.emerald.copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.emeraldContainer
                    ) {
                        Text(
                            text = "COMPANION FIELD GUIDE · ON-DEVICE AI & FORMAL EXTRACTION",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = EngineMonographCatalog.BOOK_TITLE,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = EngineMonographCatalog.BOOK_SUBTITLE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Written for the software engineer turned aspirational AI researcher: basic, brave, disjunctive (Σ₂ᴾ), and multi-shot ASP in WebAssembly, zero-overhead geometric pattern detection & symbolic validation, and real Kotlin code extracted straight from Lean ${VerifiedLeanKernel.LEAN_VERSION} kernel ASTs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onOpenChapter(EngineMonographCatalog.chapters.first().id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("engine_monograph_start_reading_button")
                    ) {
                        Text("Start Chapter I · Basic ASP")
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

        items(EngineMonographCatalog.chapters, key = { it.id }) { chapter ->
            EngineChapterTocCard(
                chapter = chapter,
                onClick = { onOpenChapter(chapter.id) }
            )
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Companion Volumes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenProofMonograph,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("engine_to_proof_monograph_button")
                        ) {
                            Text("Proof Monograph")
                        }
                        OutlinedButton(
                            onClick = onOpenTacticsLab,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("engine_to_tactics_lab_button")
                        ) {
                            Text("Tactics Lab")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineChapterTocCard(
    chapter: EngineChapter,
    onClick: () -> Unit
) {
    val palette = LocalProofPalette.current
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (chapter.isInterlude) {
                palette.emeraldContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (chapter.isInterlude) {
            BorderStroke(1.dp, palette.emerald.copy(alpha = 0.5f))
        } else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("engine_chapter_card_${chapter.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (chapter.isInterlude) palette.emerald else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = chapter.numeral,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (chapter.isInterlude) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${chapter.tag} · ${chapter.readingMinutes} min",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (chapter.isInterlude) palette.emerald else MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EngineChapterReader(
    chapter: EngineChapter,
    chapterIndex: Int,
    totalChapters: Int,
    uiState: EngineMonographUiState,
    liveLeanEvalOutput: String,
    onNextChapter: () -> Unit,
    onPreviousChapter: () -> Unit,
    onCloseToToc: () -> Unit,
    onSelectPipelineStage: (Int) -> Unit,
    onSelectMrvMode: (MrvComparisonMode) -> Unit,
    onSelectMrvCell: (Int) -> Unit,
    onRetryClingoMrv: () -> Unit,
    onSelectSaturationStep: (Int) -> Unit,
    onSelectSessionIndex: (Int) -> Unit,
    onSelectDetectorStage: (Int) -> Unit,
    onSelectExtractedFn: (Int) -> Unit,
    onSelectExtractionTab: (ExtractionCodeTab) -> Unit,
    onCycleWorkbenchSample: () -> Unit,
    onSelectArchitectureLayer: (Int) -> Unit,
    onOpenProofMonograph: () -> Unit,
    onOpenTacticsLab: () -> Unit
) {
    val palette = LocalProofPalette.current
    val listState = rememberLazyListState()

    LaunchedEffect(chapter.id) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .testTag("engine_chapter_reader_${chapter.id}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "CHAPTER ${chapter.numeral} · ${chapter.tag.uppercase()}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (chapter.isInterlude) palette.emerald else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                RichMonographText(
                    text = chapter.epigraph,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (chapter.vignetteTitle != null && chapter.vignetteBody != null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = palette.emeraldContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, palette.emerald.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("engine_precipice_vignette_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = chapter.vignetteTitle,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald
                        )
                        RichMonographText(
                            text = chapter.vignetteBody,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        items(chapter.sections) { section ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = section.heading,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                for (paragraph in section.paragraphs) {
                    RichMonographText(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (section.snippet != null) {
                    CodeExhibitCard(snippet = section.snippet)
                }
                if (section.callout != null) {
                    EngineeringCalloutCard(callout = section.callout)
                }
            }
        }

        item {
            when (chapter.exhibit) {
                EngineExhibitType.ASP_PIPELINE_INSPECTOR -> AspPipelineInspectorCard(
                    selectedStage = uiState.selectedPipelineStage,
                    onSelectStage = onSelectPipelineStage
                )
                EngineExhibitType.LIVE_MRV_COMPARATOR -> LiveMrvComparatorCard(
                    uiState = uiState,
                    onSelectMode = onSelectMrvMode,
                    onSelectCell = onSelectMrvCell,
                    onRetryClingo = onRetryClingoMrv
                )
                EngineExhibitType.SATURATION_TRACE_EXPLORER -> SaturationTraceExplorerCard(
                    selectedStep = uiState.selectedSaturationStep,
                    onSelectStep = onSelectSaturationStep
                )
                EngineExhibitType.INCREMENTAL_SESSIONS_MAP -> IncrementalSessionsMapCard(
                    selectedSessionIndex = uiState.selectedSessionIndex,
                    onSelectSession = onSelectSessionIndex
                )
                EngineExhibitType.DETECTOR_VALIDATION_PIPELINE -> DetectorValidationPipelineCard(
                    selectedStage = uiState.selectedDetectorStage,
                    onSelectStage = onSelectDetectorStage
                )
                EngineExhibitType.LIVE_LEAN_EXTRACTION_WORKBENCH -> LiveLeanExtractionWorkbenchCard(
                    uiState = uiState,
                    liveEvalOutput = liveLeanEvalOutput,
                    onSelectFunction = onSelectExtractedFn,
                    onSelectTab = onSelectExtractionTab,
                    onCycleSample = onCycleWorkbenchSample
                )
                EngineExhibitType.NEUROSYMBOLIC_ARCHITECTURE_MAP -> NeurosymbolicArchitectureMapCard(
                    selectedLayer = uiState.selectedArchitectureLayer,
                    onSelectLayer = onSelectArchitectureLayer
                )
            }
        }

        if (chapter.id == "ch_neurosymbolic_loop") {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenProofMonograph,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_menu_book),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Proof Monograph")
                    }
                    OutlinedButton(
                        onClick = onOpenTacticsLab,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Tactics Lab")
                    }
                }
            }
        }

        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = if (chapterIndex > 0) onPreviousChapter else onCloseToToc,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("engine_prev_chapter_button")
                ) {
                    Text(if (chapterIndex > 0) "Previous" else "Contents")
                }
                Button(
                    onClick = if (chapterIndex < totalChapters - 1) onNextChapter else onCloseToToc,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("engine_next_chapter_button")
                ) {
                    Text(if (chapterIndex < totalChapters - 1) "Next Chapter" else "Finish Book")
                }
            }
        }
    }
}

@Composable
private fun CodeExhibitCard(snippet: EngineCodeSnippet) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    text = snippet.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = snippet.languageTag,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = snippet.sourcePath,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = snippet.code,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EngineeringCalloutCard(callout: EngineCallout) {
    val palette = LocalProofPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.amberContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, palette.amber.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = callout.label.uppercase(),
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.amber
            )
            RichMonographText(
                text = callout.statement,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            RichMonographText(
                text = callout.footnote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
