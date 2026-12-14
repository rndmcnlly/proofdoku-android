package org.designreasoning.proofdoku.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.MonographChapter
import org.designreasoning.proofdoku.engine.ProofMonographCatalog
import org.designreasoning.proofdoku.engine.ProofPlate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MonographUiState(
    val chapters: List<MonographChapter> = ProofMonographCatalog.chapters,
    /** Null means showing the Table of Contents cover screen; non-null is 1-based chapter number. */
    val activeChapterNumber: Int? = null,
    val visitedChapters: Set<Int> = emptySet(),
    /** Selected plate index within the active chapter (for multi-plate chapters). */
    val selectedPlateIndex: Int = 0,
    /** Set of Witness indices temporarily omitted by the reader to test minimality live in Clingo 6. */
    val omittedWitnesses: Set<Int> = emptySet(),
    /** Live Clingo 6 inference board for the currently displayed plate (after omissions). */
    val plateInferenceBoard: InferenceBoard? = null,
    val isCheckingPlate: Boolean = false,
    /** Chapter II interactive Orbit Explorer: currently selected Theorem cell index (0..80). */
    val orbitTheoremIndex: Int = 40, // R5C5 (Center of Center Cage)
    /** Chapter V interactive Par-17 Horizon chart: selected milestone index. */
    val selectedHorizonIndex: Int = 6, // Par-17 Jump
    /** Chapter VI interactive Benchmark Spectrum: selected benchmark index. */
    val selectedBenchmarkIndex: Int = 1 // Norvig Hard #2
) {
    val activeChapter: MonographChapter?
        get() = activeChapterNumber?.let { num -> chapters.firstOrNull { it.number == num } }

    val activePlate: ProofPlate?
        get() = activeChapter?.plates?.getOrNull(selectedPlateIndex)
}

class MonographViewModel(
    private val clingoService: ClingoProofService
) : ViewModel() {

    private val _uiState = MutableStateFlow(MonographUiState())
    val uiState: StateFlow<MonographUiState> = _uiState.asStateFlow()

    private var verifyJob: Job? = null

    fun openChapter(chapterNumber: Int) {
        val chapter = ProofMonographCatalog.chapters.firstOrNull { it.number == chapterNumber } ?: return
        _uiState.update {
            it.copy(
                activeChapterNumber = chapterNumber,
                visitedChapters = it.visitedChapters + chapterNumber,
                selectedPlateIndex = 0,
                omittedWitnesses = emptySet(),
                plateInferenceBoard = null
            )
        }
        chapter.plates.firstOrNull()?.let { evaluatePlate(it, emptySet()) }
    }

    fun closeChapterToToc() {
        verifyJob?.cancel()
        _uiState.update {
            it.copy(
                activeChapterNumber = null,
                omittedWitnesses = emptySet(),
                plateInferenceBoard = null,
                isCheckingPlate = false
            )
        }
    }

    fun openNextChapter() {
        val current = _uiState.value.activeChapterNumber ?: return
        val next = current + 1
        if (next <= ProofMonographCatalog.chapters.size) {
            openChapter(next)
        } else {
            closeChapterToToc()
        }
    }

    fun openPreviousChapter() {
        val current = _uiState.value.activeChapterNumber ?: return
        if (current > 1) {
            openChapter(current - 1)
        } else {
            closeChapterToToc()
        }
    }

    fun selectPlate(index: Int) {
        val chapter = _uiState.value.activeChapter ?: return
        val plate = chapter.plates.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                selectedPlateIndex = index,
                omittedWitnesses = emptySet(),
                plateInferenceBoard = null
            )
        }
        evaluatePlate(plate, emptySet())
    }

    /**
     * Toggles a Witness cell on or off on the active illustration plate and re-evaluates
     * Ambiguity live using our on-device Clingo 6 solver so the reader sees irreducibility
     * firsthand.
     */
    fun togglePlateWitness(cellIndex: Int) {
        val plate = _uiState.value.activePlate ?: return
        if (cellIndex !in plate.witnesses) return
        val nextOmitted = if (cellIndex in _uiState.value.omittedWitnesses) {
            _uiState.value.omittedWitnesses - cellIndex
        } else {
            _uiState.value.omittedWitnesses + cellIndex
        }
        _uiState.update { it.copy(omittedWitnesses = nextOmitted) }
        evaluatePlate(plate, nextOmitted)
    }

    fun restoreAllPlateWitnesses() {
        val plate = _uiState.value.activePlate ?: return
        if (_uiState.value.omittedWitnesses.isEmpty()) return
        _uiState.update { it.copy(omittedWitnesses = emptySet()) }
        evaluatePlate(plate, emptySet())
    }

    fun selectOrbitTheorem(cellIndex: Int) {
        if (cellIndex !in 0..80) return
        _uiState.update { it.copy(orbitTheoremIndex = cellIndex) }
    }

    fun selectHorizonPoint(index: Int) {
        if (index !in ProofMonographCatalog.horizonDataPoints.indices) return
        _uiState.update { it.copy(selectedHorizonIndex = index) }
    }

    fun selectBenchmark(index: Int) {
        if (index !in ProofMonographCatalog.benchmarks.indices) return
        _uiState.update { it.copy(selectedBenchmarkIndex = index) }
    }

    private fun evaluatePlate(plate: ProofPlate, omitted: Set<Int>) {
        verifyJob?.cancel()
        val evidenceBoard = plate.toBoardList(omittedWitnesses = omitted)
        _uiState.update { it.copy(isCheckingPlate = true) }
        verifyJob = viewModelScope.launch {
            val inferenceBoard = clingoService.computeInferences(evidenceBoard = evidenceBoard)
            _uiState.update {
                if (it.activePlate?.id == plate.id && it.omittedWitnesses == omitted) {
                    it.copy(
                        plateInferenceBoard = inferenceBoard,
                        isCheckingPlate = false
                    )
                } else {
                    it
                }
            }
        }
    }

    companion object {
        fun factory(clingoService: ClingoProofService): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MonographViewModel(clingoService) as T
                }
            }
    }
}
