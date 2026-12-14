package org.designreasoning.proofdoku.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.EngineMonographCatalog
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.VerifiedLeanKernel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MrvComparisonMode {
    LOCAL_PEER_MRV,
    CLINGO_BRAVE_MRV
}

enum class ExtractionCodeTab {
    LEAN_SOURCE,
    THEOREM,
    KOTLIN_EXTRACTED
}

data class EngineMonographUiState(
    val activeChapterId: String? = null,
    // Ch I: ASP Ground/Solve pipeline stage (0..4)
    val selectedPipelineStage: Int = 0,
    // Ch II: Live Local MRV vs Clingo Semantic MRV comparator
    val mrvMode: MrvComparisonMode = MrvComparisonMode.CLINGO_BRAVE_MRV,
    val mrvLocalCandidates: List<Set<Int>> = EngineMonographCatalog.computeLocalPeerCandidates(
        EngineMonographCatalog.mrvDemoKnownBoard
    ),
    val mrvBraveBoard: InferenceBoard? = null,
    val isComputingMrv: Boolean = false,
    val mrvSelectedCell: Int = EngineMonographCatalog.mrvDemoTheoremIndex,
    // Ch III: Disjunctive saturation trace step (0..4)
    val selectedSaturationStep: Int = 0,
    // Ch IV: Incremental session inspector index (0..3)
    val selectedSessionIndex: Int = 2,
    // Ch V: Pattern Detector & Grid Validation pipeline stage (0..4)
    val selectedDetectorStage: Int = 0,
    // Ch VI: Live Lean 4 -> Kotlin Extraction Workbench
    val selectedExtractedFnIndex: Int = 3, // witnessLocusCode by default
    val extractionTab: ExtractionCodeTab = ExtractionCodeTab.KOTLIN_EXTRACTED,
    val workbenchTheoremCell: Int = 0, // R1C1
    val workbenchWitnessCell: Int = 14, // R2C6 (Chute Flank)
    val workbenchChirality: Int = 2,
    // Ch VII: Neurosymbolic layer selector (0..3)
    val selectedArchitectureLayer: Int = 0
) {
    val activeChapterIndex: Int
        get() = EngineMonographCatalog.chapters.indexOfFirst { it.id == activeChapterId }
}

class EngineMonographViewModel(
    private val clingoService: ClingoProofService
) : ViewModel() {

    private val _uiState = MutableStateFlow(EngineMonographUiState())
    val uiState: StateFlow<EngineMonographUiState> = _uiState.asStateFlow()

    fun openChapter(chapterId: String) {
        _uiState.update { it.copy(activeChapterId = chapterId) }
        if (chapterId == "ch_brave_mrv" && _uiState.value.mrvBraveBoard == null) {
            runLiveBraveMrv()
        }
    }

    fun closeChapterToToc() {
        _uiState.update { it.copy(activeChapterId = null) }
    }

    fun openNextChapter() {
        val currentIdx = _uiState.value.activeChapterIndex
        if (currentIdx in 0 until EngineMonographCatalog.chapters.lastIndex) {
            openChapter(EngineMonographCatalog.chapters[currentIdx + 1].id)
        }
    }

    fun openPreviousChapter() {
        val currentIdx = _uiState.value.activeChapterIndex
        if (currentIdx > 0) {
            openChapter(EngineMonographCatalog.chapters[currentIdx - 1].id)
        }
    }

    fun selectPipelineStage(stage: Int) {
        _uiState.update { it.copy(selectedPipelineStage = stage.coerceIn(0, 4)) }
    }

    fun selectMrvMode(mode: MrvComparisonMode) {
        _uiState.update { it.copy(mrvMode = mode) }
        if (mode == MrvComparisonMode.CLINGO_BRAVE_MRV && _uiState.value.mrvBraveBoard == null) {
            runLiveBraveMrv()
        }
    }

    fun selectMrvCell(cellIndex: Int) {
        _uiState.update { it.copy(mrvSelectedCell = cellIndex.coerceIn(0, 80)) }
    }

    fun runLiveBraveMrv() {
        if (_uiState.value.isComputingMrv) return
        _uiState.update { it.copy(isComputingMrv = true) }
        viewModelScope.launch {
            runCatching {
                clingoService.computeInferences(EngineMonographCatalog.mrvDemoKnownBoard)
            }.onSuccess { board ->
                _uiState.update {
                    it.copy(
                        mrvBraveBoard = board,
                        isComputingMrv = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isComputingMrv = false) }
            }
        }
    }

    fun selectSaturationStep(step: Int) {
        _uiState.update { it.copy(selectedSaturationStep = step.coerceIn(0, 4)) }
    }

    fun selectSessionIndex(index: Int) {
        _uiState.update {
            it.copy(selectedSessionIndex = index.coerceIn(0, EngineMonographCatalog.sessions.lastIndex))
        }
    }

    fun selectDetectorStage(stage: Int) {
        _uiState.update { it.copy(selectedDetectorStage = stage.coerceIn(0, 4)) }
    }

    fun selectExtractedFn(index: Int) {
        _uiState.update {
            it.copy(
                selectedExtractedFnIndex = index.coerceIn(
                    0,
                    EngineMonographCatalog.extractedFunctions.lastIndex
                )
            )
        }
    }

    fun selectExtractionTab(tab: ExtractionCodeTab) {
        _uiState.update { it.copy(extractionTab = tab) }
    }

    fun cycleWorkbenchSample() {
        val pairs = listOf(
            0 to 14,   // R1C1 vs R2C6 -> CHUTE_FLANK (3)
            0 to 1,    // R1C1 vs R1C2 -> CAGE_LINE (0)
            0 to 10,   // R1C1 vs R2C2 -> CAGE_DIAGONAL (1)
            0 to 5,    // R1C1 vs R1C6 -> LINE_RAY (2)
            40 to 80   // R5C5 vs R9C9 -> FAR_FIELD (4)
        )
        _uiState.update { st ->
            val currentIdx = pairs.indexOfFirst {
                it.first == st.workbenchTheoremCell && it.second == st.workbenchWitnessCell
            }
            val next = pairs[(currentIdx + 1) % pairs.size]
            val nextChi = (st.workbenchChirality + 1) % 5
            st.copy(
                workbenchTheoremCell = next.first,
                workbenchWitnessCell = next.second,
                workbenchChirality = nextChi
            )
        }
    }

    fun selectArchitectureLayer(layer: Int) {
        _uiState.update { it.copy(selectedArchitectureLayer = layer.coerceIn(0, 3)) }
    }

    /**
     * Executes the actual Lean 4.16.0 AST-extracted [VerifiedLeanKernel] live on-device
     * for the currently selected showcase function and workbench sample inputs.
     */
    fun evaluateLiveExtractedKernel(state: EngineMonographUiState): String {
        val t = CellCoord.fromIndex(state.workbenchTheoremCell)
        val w = CellCoord.fromIndex(state.workbenchWitnessCell)
        return when (EngineMonographCatalog.extractedFunctions[state.selectedExtractedFnIndex].id) {
            "cageOf" -> {
                val cage = VerifiedLeanKernel.cageOf(t.row, t.col)
                "cageOf(${t.row}, ${t.col}) -> $cage  (${t.label} sits in Cage ${cage + 1})"
            }
            "cageSeatCode" -> {
                val lr = t.row % 3
                val lc = t.col % 3
                val code = VerifiedLeanKernel.cageSeatCode(lr, lc)
                val name = listOf("CORNER", "EDGE", "CENTER")[code]
                "cageSeatCode($lr, $lc) -> $code ($name seat for ${t.label})"
            }
            "isPeer" -> {
                val peer = VerifiedLeanKernel.isPeer(t.row, t.col, w.row, w.col)
                "isPeer(${t.row}, ${t.col}, ${w.row}, ${w.col}) -> $peer  (${t.label} ↔ ${w.label})"
            }
            "witnessLocusCode" -> {
                val code = VerifiedLeanKernel.witnessLocusCode(t.row, t.col, w.row, w.col)
                val names = listOf("CAGE_LINE", "CAGE_DIAGONAL", "LINE_RAY", "CHUTE_FLANK", "FAR_FIELD")
                "witnessLocusCode(${t.row}, ${t.col}, ${w.row}, ${w.col}) -> $code (${names[code]})"
            }
            "classifyPatternCode" -> {
                val code = VerifiedLeanKernel.classifyPatternCode(
                    isPeerSweep = false,
                    isDirectCage = false,
                    isDirectLine = false,
                    sameDigitCount = 4,
                    otherDigitCount = 3,
                    extraForced = 0,
                    bivalueCells = 0
                )
                "classifyPatternCode(false,false,false, 4,3,0,0) -> $code (GHOST_LOCK)"
            }
            "mrvCellStrictlyTighter" -> {
                val tighter = VerifiedLeanKernel.mrvCellStrictlyTighter(1, 5, 2, 12)
                "mrvCellStrictlyTighter(amb=1,deg=5 vs amb=2,deg=12) -> $tighter"
            }
            else -> {
                val chi = state.workbenchChirality
                val count = VerifiedLeanKernel.par7ProofCountFromChirality(chi)
                "par7ProofCountFromChirality(χ=$chi) -> $count minimal Par-7 proofs"
            }
        }
    }

    companion object {
        fun factory(clingoService: ClingoProofService): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EngineMonographViewModel(clingoService) as T
                }
            }
    }
}
