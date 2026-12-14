package org.designreasoning.proofdoku.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import org.designreasoning.proofdoku.audio.ProofSoundEngine
import org.designreasoning.proofdoku.data.PuzzleRepository
import org.designreasoning.proofdoku.data.SavedPuzzleState
import org.designreasoning.proofdoku.engine.ClingoEngineStatus
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.PuzzleCatalog
import org.designreasoning.proofdoku.engine.PuzzleDefinition
import org.designreasoning.proofdoku.engine.PuzzleDifficulty
import org.designreasoning.proofdoku.engine.PuzzleValidationResult
import org.designreasoning.proofdoku.engine.SudokuAutomorphism
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class LibraryUiState(
    val selectedFilter: PuzzleDifficulty? = null,
    val puzzles: List<PuzzleDefinition> = PuzzleCatalog.puzzles,
    val progressById: Map<String, SavedPuzzleState> = emptyMap(),
    val clingoStatus: ClingoEngineStatus = ClingoEngineStatus.INITIALIZING,
    val clingoVersion: String = "Clingo 6.0.0",
    val isImporting: Boolean = false,
    val importError: String? = null,
    val importedPuzzleIdToOpen: String? = null
) {
    val filteredPuzzles: List<PuzzleDefinition>
        get() = if (selectedFilter == null) puzzles else puzzles.filter { it.difficulty == selectedFilter }

    fun countFor(difficulty: PuzzleDifficulty?): Int =
        if (difficulty == null) puzzles.size else puzzles.count { it.difficulty == difficulty }

    val solvedCount: Int get() = progressById.values.count { it.completed }
    val totalProvedCells: Int get() = progressById.values.sumOf { it.steps.size }
    val totalParDelta: Int get() = progressById.values.filter { it.steps.isNotEmpty() }.sumOf { it.parDelta }
}

class LibraryViewModel(
    private val repository: PuzzleRepository,
    private val clingoService: ClingoProofService,
    private val soundEngine: ProofSoundEngine
) : ViewModel() {

    val soundEnabled: StateFlow<Boolean> = soundEngine.soundEnabled

    fun onToggleSound() {
        soundEngine.toggleSound()
    }

    private val selectedFilter = MutableStateFlow<PuzzleDifficulty?>(null)
    private val isImporting = MutableStateFlow(false)
    private val importError = MutableStateFlow<String?>(null)
    private val importedPuzzleIdToOpen = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LibraryUiState> = combine(
        selectedFilter,
        repository.customPuzzles,
        repository.allProgress,
        clingoService.engineStatus,
        clingoService.versionBanner,
        isImporting,
        importError,
        importedPuzzleIdToOpen
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val filter = values[0] as PuzzleDifficulty?
        @Suppress("UNCHECKED_CAST")
        val custom = values[1] as List<PuzzleDefinition>
        @Suppress("UNCHECKED_CAST")
        val progress = values[2] as Map<String, SavedPuzzleState>
        val status = values[3] as ClingoEngineStatus
        val version = values[4] as String
        val importing = values[5] as Boolean
        val error = values[6] as String?
        val openId = values[7] as String?

        LibraryUiState(
            selectedFilter = filter,
            puzzles = PuzzleCatalog.puzzles + custom,
            progressById = progress,
            clingoStatus = status,
            clingoVersion = version,
            isImporting = importing,
            importError = error,
            importedPuzzleIdToOpen = openId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    fun selectFilter(difficulty: PuzzleDifficulty?) {
        selectedFilter.value = difficulty
    }

    fun clearImportError() {
        importError.value = null
    }

    fun consumeImportedNavigation() {
        importedPuzzleIdToOpen.value = null
    }

    fun deleteCustomPuzzle(puzzleId: String) {
        viewModelScope.launch {
            repository.deleteProgress(puzzleId)
        }
    }

    /**
     * Spawns a fresh isomorphic variant of a graded puzzle via the full 1.218e12 Sudoku
     * automorphism group, strictly preserving unique solvability, Par, and Witness geometry.
     */
    fun remixPuzzle(source: PuzzleDefinition) {
        viewModelScope.launch {
            val remixedGivens = SudokuAutomorphism.random().transformBoard(source.givens)
            val remixId = "remix_${source.id}__${UUID.randomUUID().toString().take(6)}"
            repository.saveProgress(
                SavedPuzzleState(
                    puzzleId = remixId,
                    title = "${source.title} · Remix",
                    difficulty = PuzzleDifficulty.CUSTOM,
                    givens = remixedGivens,
                    known = remixedGivens,
                    solved = List(81) { 0 },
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
            importedPuzzleIdToOpen.value = remixId
        }
    }

    fun importCustomPuzzle(rawTitle: String, rawBoardString: String) {
        val parsed = PuzzleCatalog.parse81String(rawBoardString)
        if (parsed == null) {
            importError.value = "Enter exactly 81 digits (use 0 or . for blank cells)."
            return
        }
        val title = rawTitle.trim().ifBlank { "Custom Board" }
        isImporting.value = true
        importError.value = null

        viewModelScope.launch {
            when (val validation = clingoService.solveAndValidatePuzzle(parsed)) {
                is PuzzleValidationResult.ValidUnique -> {
                    val customId = "custom_${UUID.randomUUID().toString().take(8)}"
                    repository.saveProgress(
                        SavedPuzzleState(
                            puzzleId = customId,
                            title = title,
                            difficulty = PuzzleDifficulty.CUSTOM,
                            givens = parsed,
                            known = parsed,
                            solved = validation.solution,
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
                    isImporting.value = false
                    importedPuzzleIdToOpen.value = customId
                }
                is PuzzleValidationResult.MultipleSolutions -> {
                    isImporting.value = false
                    importError.value = "Clingo 6 found multiple valid solutions — a valid Sudoku must have a unique solution."
                }
                is PuzzleValidationResult.Invalid -> {
                    isImporting.value = false
                    importError.value = validation.message
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: PuzzleRepository,
            clingoService: ClingoProofService,
            soundEngine: ProofSoundEngine
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LibraryViewModel(repository, clingoService, soundEngine) as T
            }
        }
    }
}
