package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SavedPuzzleState
import com.example.engine.ClingoEngineStatus
import com.example.engine.PuzzleDefinition
import com.example.engine.PuzzleDifficulty
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalProofPalette
import com.example.ui.viewmodel.LibraryUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onSelectFilter: (PuzzleDifficulty?) -> Unit,
    onOpenPuzzle: (String) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenGuide: () -> Unit,
    onImportPuzzle: (String, String) -> Unit,
    onClearImportError: () -> Unit,
    onDeleteCustomPuzzle: (String) -> Unit,
    onConsumeImportedNav: () -> Unit
) {
    var showImportSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.importedPuzzleIdToOpen) {
        val targetId = uiState.importedPuzzleIdToOpen
        if (targetId != null) {
            showImportSheet = false
            onConsumeImportedNav()
            onOpenPuzzle(targetId)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = stringResource(R.string.library_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenScanner,
                        modifier = Modifier.testTag("scan_puzzle_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_camera),
                            contentDescription = stringResource(R.string.cd_scan_puzzle)
                        )
                    }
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
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("guide_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_help),
                            contentDescription = stringResource(R.string.cd_guide)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    onClearImportError()
                    showImportSheet = true
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("import_puzzle_button"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_import_puzzle)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HeroAtelierCard(
                        clingoStatus = uiState.clingoStatus,
                        clingoVersion = uiState.clingoVersion,
                        solvedCount = uiState.solvedCount,
                        totalProvedCells = uiState.totalProvedCells,
                        totalParDelta = uiState.totalParDelta
                    )
                }

                item {
                    DifficultyFilterStrip(
                        selected = uiState.selectedFilter,
                        onSelect = onSelectFilter
                    )
                }

                items(uiState.filteredPuzzles, key = { it.id }) { puzzle ->
                    PuzzleCard(
                        puzzle = puzzle,
                        progress = uiState.progressById[puzzle.id],
                        onClick = { onOpenPuzzle(puzzle.id) },
                        onDelete = if (puzzle.difficulty == PuzzleDifficulty.CUSTOM) {
                            { onDeleteCustomPuzzle(puzzle.id) }
                        } else null
                    )
                }
            }
        }
    }

    if (showImportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!uiState.isImporting) showImportSheet = false },
            sheetState = sheetState
        ) {
            ImportPuzzleSheetContent(
                isImporting = uiState.isImporting,
                errorMessage = uiState.importError,
                onScanWithCamera = {
                    showImportSheet = false
                    onOpenScanner()
                },
                onSubmit = onImportPuzzle,
                onDismiss = { showImportSheet = false }
            )
        }
    }
}

@Composable
private fun HeroAtelierCard(
    clingoStatus: ClingoEngineStatus,
    clingoVersion: String,
    solvedCount: Int,
    totalProvedCells: Int,
    totalParDelta: Int
) {
    val palette = LocalProofPalette.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_atelier_banner),
                    contentDescription = stringResource(R.string.cd_atelier_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.65f)
                                )
                            )
                        )
                )

                // Live Clingo 6 status pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when (clingoStatus) {
                                        ClingoEngineStatus.READY -> palette.emerald
                                        ClingoEngineStatus.INITIALIZING -> palette.amber
                                        ClingoEngineStatus.ERROR -> MaterialTheme.colorScheme.error
                                    }
                                )
                        )
                        Text(
                            text = when (clingoStatus) {
                                ClingoEngineStatus.READY -> "ASP Engine · ${clingoVersion.replace("clingo version ", "Clingo ")}"
                                ClingoEngineStatus.INITIALIZING -> "Loading Clingo 6 WASM..."
                                ClingoEngineStatus.ERROR -> "ASP Engine Error"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Cite Clues. Eliminate Ambiguity.",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Every digit is unlocked by formal ASP refutation on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatChip(label = "Solved", value = solvedCount.toString())
                StatChip(label = "Cells Proved", value = totalProvedCells.toString())
                StatChip(
                    label = "Par Delta",
                    value = when {
                        totalProvedCells == 0 -> "—"
                        totalParDelta == 0 -> "E"
                        totalParDelta > 0 -> "+$totalParDelta"
                        else -> totalParDelta.toString()
                    }
                )
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DifficultyFilterStrip(
    selected: PuzzleDifficulty?,
    onSelect: (PuzzleDifficulty?) -> Unit
) {
    val options: List<PuzzleDifficulty?> = listOf(null) + PuzzleDifficulty.entries
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options) { item ->
            FilterChip(
                selected = selected == item,
                onClick = { onSelect(item) },
                label = { Text(item?.label ?: "All") }
            )
        }
    }
}

@Composable
private fun PuzzleCard(
    puzzle: PuzzleDefinition,
    progress: SavedPuzzleState?,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val palette = LocalProofPalette.current
    val totalBlanks = puzzle.blanksCount.coerceAtLeast(1)
    val provedCount = progress?.steps?.size ?: 0
    val ratio = (provedCount.toFloat() / totalBlanks.toFloat()).coerceIn(0f, 1f)
    val isCompleted = progress?.completed == true

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("puzzle_card_${puzzle.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (puzzle.difficulty) {
                            PuzzleDifficulty.TUTORIAL -> palette.emeraldContainer
                            PuzzleDifficulty.EASY -> MaterialTheme.colorScheme.primaryContainer
                            PuzzleDifficulty.MEDIUM -> palette.amberContainer
                            PuzzleDifficulty.HARD -> MaterialTheme.colorScheme.errorContainer
                            PuzzleDifficulty.CUSTOM -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = puzzle.difficulty.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = puzzle.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Solved",
                        tint = palette.emerald,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete custom puzzle"
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = puzzle.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { if (isCompleted) 1f else ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (isCompleted) palette.emerald else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isCompleted) {
                        "Q.E.D. · ${puzzle.blanksCount} cells proved"
                    } else if (provedCount > 0) {
                        "$provedCount / ${puzzle.blanksCount} cells proved"
                    } else {
                        "${puzzle.cluesCount} clues · ${puzzle.blanksCount} blanks"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (progress != null && progress.steps.isNotEmpty()) {
                    val delta = progress.parDelta
                    val parLabel = if (delta == 0) "Par E" else if (delta > 0) "Par +$delta" else "Par $delta"
                    Text(
                        text = parLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (delta == 0) palette.emerald else MaterialTheme.colorScheme.primary
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Start",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportPuzzleSheetContent(
    isImporting: Boolean,
    errorMessage: String?,
    onScanWithCamera: () -> Unit,
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var boardText by rememberSaveable { mutableStateOf("") }
    val digitCount = boardText.count { it in '0'..'9' || it == '.' }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_psychology),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Import Custom Sudoku",
                style = MaterialTheme.typography.headlineSmall
            )
        }
        Text(
            text = "Paste an 81-character grid (0 or . for blanks). Clingo 6 verifies unique solvability before opening.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Puzzle Title (optional)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_title_input")
        )

        OutlinedTextField(
            value = boardText,
            onValueChange = { boardText = it },
            label = { Text("81-Digit Grid ($digitCount / 81)") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_grid_input")
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onScanWithCamera,
                enabled = !isImporting
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_camera),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Camera")
            }
            OutlinedButton(
                onClick = {
                    title = "Sample NYT Style"
                    boardText = "003020600900305001001806400008102900700000008006708200002609500800203009005010300"
                },
                enabled = !isImporting
            ) {
                Text("Sample")
            }

            Spacer(modifier = Modifier.weight(1f))

            OutlinedButton(onClick = onDismiss, enabled = !isImporting) {
                Text("Cancel")
            }
        }
        Button(
            onClick = { onSubmit(title, boardText) },
            enabled = !isImporting && digitCount == 81,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_submit_button")
        ) {
            if (isImporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Checking...")
            } else {
                Text("Validate & Play")
            }
        }
    }
}
