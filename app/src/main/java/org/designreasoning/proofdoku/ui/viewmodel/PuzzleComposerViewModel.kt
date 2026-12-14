package org.designreasoning.proofdoku.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import org.designreasoning.proofdoku.audio.ProofSoundEngine
import org.designreasoning.proofdoku.data.PuzzleRepository
import org.designreasoning.proofdoku.data.SavedPuzzleState
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.ClingoEngineStatus
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.PuzzleDifficulty
import org.designreasoning.proofdoku.engine.PuzzleValidationResult
import org.designreasoning.proofdoku.engine.TutorialCatalog
import org.designreasoning.proofdoku.engine.VerifiedLeanKernel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed class ComposerCheckStatus {
    data object Idle : ComposerCheckStatus()
    data object Checking : ComposerCheckStatus()
    data class Unique(val solveTimeMs: Double) : ComposerCheckStatus()
    data class Multiple(val solveTimeMs: Double) : ComposerCheckStatus()
    data class Contradiction(val message: String) : ComposerCheckStatus()
}

data class PuzzleComposerUiState(
    val title: String = "",
    val digits: List<Int> = List(81) { 0 },
    val selectedCell: Int = 0,
    val autoAdvance: Boolean = true,
    val clingoStatus: ClingoEngineStatus = ClingoEngineStatus.INITIALIZING,
    val checkStatus: ComposerCheckStatus = ComposerCheckStatus.Idle,
    val isSaving: Boolean = false,
    val pasteError: String? = null,
    val importedPuzzleIdToOpen: String? = null
) {
    val cluesCount: Int get() = digits.count { it in 1..9 }

    /**
     * Exact set of cell indices violating Sudoku's row/col/Cage uniqueness axiom,
     * evaluated directly through the Lean 4.16.0 extracted [VerifiedLeanKernel.isPeer].
     */
    val conflictIndices: Set<Int> by lazy {
        findPeerConflicts(digits)
    }

    val hasConflicts: Boolean get() = conflictIndices.isNotEmpty()

    val canValidate: Boolean
        get() = cluesCount >= 17 && !hasConflicts && !isSaving &&
            checkStatus != ComposerCheckStatus.Checking &&
            clingoStatus == ClingoEngineStatus.READY

    companion object {
        fun findPeerConflicts(digits: List<Int>): Set<Int> {
            val conflicts = mutableSetOf<Int>()
            for (i in 0 until 81) {
                val d = digits.getOrElse(i) { 0 }
                if (d !in 1..9) continue
                val r1 = i / 9
                val c1 = i % 9
                for (j in (i + 1) until 81) {
                    if (digits.getOrElse(j) { 0 } == d &&
                        VerifiedLeanKernel.isPeer(r1, c1, j / 9, j % 9)
                    ) {
                        conflicts.add(i)
                        conflicts.add(j)
                    }
                }
            }
            return conflicts
        }

        fun parse81DigitString(raw: String): List<Int>? {
            val cleaned = raw.filter { it in '0'..'9' || it == '.' }
            if (cleaned.length != 81) return null
            return cleaned.map { ch -> if (ch == '.') 0 else ch.digitToInt() }
        }
    }
}

class PuzzleComposerViewModel(
    private val repository: PuzzleRepository,
    private val clingoService: ClingoProofService,
    private val soundEngine: ProofSoundEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(PuzzleComposerUiState())
    val uiState: StateFlow<PuzzleComposerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            clingoService.engineStatus.collect { status ->
                _uiState.update { it.copy(clingoStatus = status) }
            }
        }
    }

    fun onUpdateTitle(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onSelectCell(index: Int) {
        soundEngine.playSelectTarget()
        _uiState.update { it.copy(selectedCell = index.coerceIn(0, 80)) }
    }

    fun onToggleAutoAdvance() {
        _uiState.update { it.copy(autoAdvance = !it.autoAdvance) }
    }

    fun onEnterDigit(digit: Int) {
        val s = _uiState.value
        val idx = s.selectedCell.coerceIn(0, 80)
        val clamped = digit.coerceIn(0, 9)
        val updated = s.digits.toMutableList().also { it[idx] = clamped }
        val nextCell = if (s.autoAdvance && clamped in 1..9) (idx + 1).coerceAtMost(80) else idx
        soundEngine.playToggleEvidence(added = clamped != 0, remainingCandidates = if (clamped == 0) 9 else 3)
        _uiState.update {
            it.copy(
                digits = updated,
                selectedCell = nextCell,
                checkStatus = ComposerCheckStatus.Idle,
                pasteError = null
            )
        }
    }

    fun onStepCursor(delta: Int) {
        _uiState.update { st ->
            st.copy(selectedCell = (st.selectedCell + delta).coerceIn(0, 80))
        }
    }

    fun onClearBoard() {
        soundEngine.playUndo()
        _uiState.update {
            it.copy(
                digits = List(81) { 0 },
                selectedCell = 0,
                checkStatus = ComposerCheckStatus.Idle,
                pasteError = null
            )
        }
    }

    fun onLoadSample() {
        soundEngine.playSelectTarget()
        _uiState.update {
            it.copy(
                title = TutorialCatalog.DEMO_PUZZLE_TITLE,
                digits = TutorialCatalog.demoComposerGivens,
                selectedCell = 0,
                checkStatus = ComposerCheckStatus.Idle,
                pasteError = null
            )
        }
    }

    fun onApplyPastedGrid(raw: String): Boolean {
        val parsed = PuzzleComposerUiState.parse81DigitString(raw)
        if (parsed == null) {
            val count = raw.count { it in '0'..'9' || it == '.' }
            _uiState.update {
                it.copy(pasteError = "Expected 81 digits (0 or . for blanks), found $count.")
            }
            return false
        }
        soundEngine.playSelectTarget()
        _uiState.update {
            it.copy(
                digits = parsed,
                selectedCell = 0,
                checkStatus = ComposerCheckStatus.Idle,
                pasteError = null
            )
        }
        return true
    }

    fun onClearPasteError() {
        _uiState.update { it.copy(pasteError = null) }
    }

    /**
     * Runs Clingo 6 (`SESSION_VALIDATE --models=2`) non-destructively to verify whether
     * the current grid has 0, 1 (Unique), or 2+ valid Sudoku completions.
     */
    fun onCheckUniqueness() {
        val s = _uiState.value
        if (s.hasConflicts) {
            _uiState.update {
                it.copy(checkStatus = ComposerCheckStatus.Contradiction("Resolve highlighted peer conflicts first."))
            }
            return
        }
        if (s.cluesCount < 17) {
            _uiState.update {
                it.copy(checkStatus = ComposerCheckStatus.Contradiction("A 9×9 Sudoku requires at least 17 clues for a unique solution."))
            }
            return
        }
        if (s.checkStatus == ComposerCheckStatus.Checking) return

        _uiState.update { it.copy(checkStatus = ComposerCheckStatus.Checking) }
        viewModelScope.launch {
            when (val res = clingoService.solveAndValidatePuzzle(s.digits)) {
                is PuzzleValidationResult.ValidUnique -> {
                    soundEngine.playUniqueReached()
                    _uiState.update {
                        it.copy(checkStatus = ComposerCheckStatus.Unique(res.solveTimeMs))
                    }
                }
                is PuzzleValidationResult.MultipleSolutions -> {
                    _uiState.update {
                        it.copy(checkStatus = ComposerCheckStatus.Multiple(res.solveTimeMs))
                    }
                }
                is PuzzleValidationResult.Invalid -> {
                    _uiState.update {
                        it.copy(checkStatus = ComposerCheckStatus.Contradiction(res.message))
                    }
                }
            }
        }
    }

    /**
     * Validates uniqueness via Clingo 6, saves the composed puzzle to local Room storage,
     * and triggers navigation directly into GameScreen.
     */
    fun onValidateAndPlay() {
        val s = _uiState.value
        if (s.isSaving || s.checkStatus == ComposerCheckStatus.Checking) return
        if (s.hasConflicts) {
            _uiState.update {
                it.copy(checkStatus = ComposerCheckStatus.Contradiction("Resolve highlighted peer conflicts first."))
            }
            return
        }
        if (s.cluesCount < 17) {
            _uiState.update {
                it.copy(checkStatus = ComposerCheckStatus.Contradiction("Enter at least 17 clues before validating uniqueness."))
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, checkStatus = ComposerCheckStatus.Checking) }
        viewModelScope.launch {
            when (val res = clingoService.solveAndValidatePuzzle(s.digits)) {
                is PuzzleValidationResult.ValidUnique -> {
                    val puzzleId = "custom_${UUID.randomUUID().toString().take(8)}"
                    val cleanTitle = s.title.trim().ifEmpty {
                        "Custom Puzzle · ${s.cluesCount} Clues"
                    }
                    repository.saveProgress(
                        SavedPuzzleState(
                            puzzleId = puzzleId,
                            title = cleanTitle,
                            difficulty = PuzzleDifficulty.CUSTOM,
                            givens = s.digits,
                            known = s.digits,
                            solved = res.solution,
                            totalEvidence = 0,
                            totalPar = 0,
                            steps = emptyList(),
                            elapsedSeconds = 0,
                            hintsUsed = 0,
                            completed = false,
                            isCustom = true,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    soundEngine.playVictory()
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            checkStatus = ComposerCheckStatus.Unique(res.solveTimeMs),
                            importedPuzzleIdToOpen = puzzleId
                        )
                    }
                }
                is PuzzleValidationResult.MultipleSolutions -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            checkStatus = ComposerCheckStatus.Multiple(res.solveTimeMs)
                        )
                    }
                }
                is PuzzleValidationResult.Invalid -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            checkStatus = ComposerCheckStatus.Contradiction(res.message)
                        )
                    }
                }
            }
        }
    }

    fun onConsumeImportedNav() {
        _uiState.update { it.copy(importedPuzzleIdToOpen = null) }
    }

    companion object {
        fun factory(
            repository: PuzzleRepository,
            clingoService: ClingoProofService,
            soundEngine: ProofSoundEngine
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PuzzleComposerViewModel(repository, clingoService, soundEngine) as T
            }
        }
    }
}
