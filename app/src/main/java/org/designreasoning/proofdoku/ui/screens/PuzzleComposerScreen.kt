package org.designreasoning.proofdoku.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.R
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.designreasoning.proofdoku.ui.theme.LocalProofPalette
import org.designreasoning.proofdoku.ui.viewmodel.ComposerCheckStatus
import org.designreasoning.proofdoku.ui.viewmodel.PuzzleComposerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleComposerScreen(
    uiState: PuzzleComposerUiState,
    onNavigateBack: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onSelectCell: (Int) -> Unit,
    onToggleAutoAdvance: () -> Unit,
    onEnterDigit: (Int) -> Unit,
    onStepCursor: (Int) -> Unit,
    onClearBoard: () -> Unit,
    onLoadSample: () -> Unit,
    onApplyPastedGrid: (String) -> Boolean,
    onClearPasteError: () -> Unit,
    onCheckUniqueness: () -> Unit,
    onValidateAndPlay: () -> Unit,
    onOpenPuzzle: (String) -> Unit,
    onConsumeImportedNav: () -> Unit
) {
    var showPasteSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.importedPuzzleIdToOpen) {
        val targetId = uiState.importedPuzzleIdToOpen
        if (targetId != null) {
            onConsumeImportedNav()
            onOpenPuzzle(targetId)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("composer_back_button")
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
                            text = stringResource(R.string.composer_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.composer_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            onClearPasteError()
                            showPasteSheet = true
                        },
                        modifier = Modifier.testTag("composer_open_paste_button")
                    ) {
                        Text("Paste 81")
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onUpdateTitle,
                        label = { Text("Puzzle Title (optional)") },
                        placeholder = { Text("e.g. Sunday Newspaper #14") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("composer_title_input")
                    )
                }

                // Status bar: active coordinate, clue counter, auto-advance toggle
                item {
                    ComposerTelemetryRow(
                        uiState = uiState,
                        onToggleAutoAdvance = onToggleAutoAdvance
                    )
                }

                // Interactive 9x9 tactile entry grid
                item {
                    ComposerGrid(
                        digits = uiState.digits,
                        selectedCell = uiState.selectedCell,
                        conflictIndices = uiState.conflictIndices,
                        onSelectCell = onSelectCell,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("composer_grid")
                    )
                }

                // Live conflict or Clingo 6 uniqueness readout
                item {
                    ComposerStatusBanner(uiState = uiState)
                }

                // Tactile 1–9 keypad + Skip / Erase / Cursor navigation
                item {
                    ComposerKeypad(
                        onEnterDigit = onEnterDigit,
                        onStepCursor = onStepCursor
                    )
                }

                // Quick utilities: Sample, Clear, Check Uniqueness
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLoadSample,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("composer_sample_button")
                        ) {
                            Text("Sample")
                        }
                        OutlinedButton(
                            onClick = onClearBoard,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("composer_clear_button")
                        ) {
                            Text("Clear")
                        }
                        OutlinedButton(
                            onClick = onCheckUniqueness,
                            enabled = uiState.canValidate,
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("composer_check_button")
                        ) {
                            Text("Check ASP")
                        }
                    }
                }

                // Primary action: Validate & Play
                item {
                    Button(
                        onClick = onValidateAndPlay,
                        enabled = uiState.canValidate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("composer_validate_play_button")
                    ) {
                        if (uiState.isSaving || uiState.checkStatus == ComposerCheckStatus.Checking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying Uniqueness in Clingo 6...")
                        } else {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Validate & Play")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showPasteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPasteSheet = false },
            sheetState = sheetState
        ) {
            PasteGridSheetContent(
                errorMessage = uiState.pasteError,
                onApply = { raw ->
                    if (onApplyPastedGrid(raw)) {
                        showPasteSheet = false
                    }
                },
                onDismiss = { showPasteSheet = false }
            )
        }
    }
}

@Composable
private fun ComposerTelemetryRow(
    uiState: PuzzleComposerUiState,
    onToggleAutoAdvance: () -> Unit
) {
    val palette = LocalProofPalette.current
    val activeCoord = CellCoord.fromIndex(uiState.selectedCell)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = activeCoord.label,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (uiState.cluesCount >= 17) palette.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "${uiState.cluesCount} clues" + if (uiState.cluesCount < 17) " (min 17)" else "",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.cluesCount >= 17) palette.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        FilterChip(
            selected = uiState.autoAdvance,
            onClick = onToggleAutoAdvance,
            label = {
                Text(
                    text = "Auto-Step",
                    style = MaterialTheme.typography.labelSmall
                )
            },
            modifier = Modifier.testTag("composer_autostep_chip")
        )
    }
}

@Composable
private fun ComposerGrid(
    digits: List<Int>,
    selectedCell: Int,
    conflictIndices: Set<Int>,
    onSelectCell: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalProofPalette.current
    val selCoord = CellCoord.fromIndex(selectedCell)
    val selectedDigit = digits.getOrElse(selectedCell) { 0 }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, palette.cageBorder, RoundedCornerShape(12.dp))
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
                        val d = digits[idx]
                        val coord = CellCoord(r, c)
                        val isSelected = idx == selectedCell
                        val isConflict = idx in conflictIndices
                        val isPeer = selCoord.isPeerOf(coord)
                        val isSameDigit = selectedDigit in 1..9 && d == selectedDigit && !isSelected

                        val bg = when {
                            isConflict -> MaterialTheme.colorScheme.errorContainer
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            isSameDigit -> palette.amberContainer.copy(alpha = 0.7f)
                            isPeer -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            d in 1..9 -> palette.givenCellBg
                            else -> palette.emptyCellBg
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bg)
                                .border(
                                    width = if (isSelected) 2.dp else 0.5.dp,
                                    color = when {
                                        isConflict -> MaterialTheme.colorScheme.error
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> palette.cellBorder
                                    }
                                )
                                .clickable { onSelectCell(idx) }
                                .testTag("composer_cell_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (d in 1..9) {
                                Text(
                                    text = d.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isConflict) MaterialTheme.colorScheme.error else palette.givenDigit,
                                    textAlign = TextAlign.Center
                                )
                            } else if (isSelected) {
                                Text(
                                    text = "·",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val thirdW = size.width / 3f
            val thirdH = size.height / 3f
            for (k in 1..2) {
                drawLine(
                    color = palette.cageBorder,
                    start = Offset(thirdW * k, 0f),
                    end = Offset(thirdW * k, size.height),
                    strokeWidth = 4f,
                    cap = StrokeCap.Square
                )
                drawLine(
                    color = palette.cageBorder,
                    start = Offset(0f, thirdH * k),
                    end = Offset(size.width, thirdH * k),
                    strokeWidth = 4f,
                    cap = StrokeCap.Square
                )
            }
        }
    }
}

@Composable
private fun ComposerStatusBanner(uiState: PuzzleComposerUiState) {
    val palette = LocalProofPalette.current
    val (bg, fg, msg) = when {
        uiState.hasConflicts -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            "Peer conflict detected by VerifiedLeanKernel.isPeer (${uiState.conflictIndices.size} cells highlighted)."
        )
        uiState.checkStatus is ComposerCheckStatus.Unique -> Triple(
            palette.emeraldContainer,
            palette.emerald,
            "Clingo 6 verified a unique Sudoku solution in ${"%.0f".format(uiState.checkStatus.solveTimeMs)} ms!"
        )
        uiState.checkStatus is ComposerCheckStatus.Multiple -> Triple(
            palette.amberContainer,
            palette.amber,
            "Underdetermined (${"%.0f".format(uiState.checkStatus.solveTimeMs)} ms): ≥2 solutions exist. Add more clues."
        )
        uiState.checkStatus is ComposerCheckStatus.Contradiction -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            uiState.checkStatus.message
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Tap cells and enter clues, or tap Sample / Paste 81. Clingo 6 (--models=2) verifies uniqueness offline."
        )
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("composer_status_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.checkStatus is ComposerCheckStatus.Unique) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = fg
            )
        }
    }
}

@Composable
private fun ComposerKeypad(
    onEnterDigit: (Int) -> Unit,
    onStepCursor: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Row 1: 1..5
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (d in 1..5) {
                KeypadDigitButton(
                    label = d.toString(),
                    onClick = { onEnterDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_key_$d")
                )
            }
        }
        // Row 2: 6..9 + Erase
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (d in 6..9) {
                KeypadDigitButton(
                    label = d.toString(),
                    onClick = { onEnterDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_key_$d")
                )
            }
            Surface(
                onClick = { onEnterDigit(0) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("composer_key_erase")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Erase cell",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        // Row 3: Prev cell | Skip Blank -> | Next Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = { onStepCursor(-1) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("composer_step_prev")
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous cell",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Prev", style = MaterialTheme.typography.labelMedium)
                }
            }
            Surface(
                onClick = { onStepCursor(1) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .weight(1.4f)
                    .height(44.dp)
                    .testTag("composer_step_skip")
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Blank · Next",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Skip blank cell",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Surface(
                onClick = { onStepCursor(9) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("composer_step_down")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Next Row", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .height(48.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PasteGridSheetContent(
    errorMessage: String?,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var rawText by rememberSaveable { mutableStateOf("") }
    val count = rawText.count { it in '0'..'9' || it == '.' }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Paste 81-Digit Grid",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Paste any 81-character Sudoku string (0 or . for blank cells) to load it directly into the Grid Composer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = rawText,
            onValueChange = { rawText = it },
            label = { Text("81-Digit String ($count / 81)") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("composer_paste_input")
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = { onApply(rawText) },
                enabled = count == 81,
                modifier = Modifier
                    .weight(1f)
                    .testTag("composer_paste_apply_button")
            ) {
                Text("Load Into Grid")
            }
        }
    }
}
