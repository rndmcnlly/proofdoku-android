package org.designreasoning.proofdoku.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import org.designreasoning.proofdoku.audio.ProofSoundEngine
import org.designreasoning.proofdoku.data.PuzzleRepository
import org.designreasoning.proofdoku.engine.BoardSymmetry
import org.designreasoning.proofdoku.engine.ClingoEngineStatus
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofClassification
import org.designreasoning.proofdoku.engine.ProofPatternClass
import org.designreasoning.proofdoku.engine.ProofTaxonomyClassifier
import org.designreasoning.proofdoku.engine.ProofTier
import org.designreasoning.proofdoku.engine.TacticsDrill
import org.designreasoning.proofdoku.engine.TacticsLabCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lightweight local persistence for Tactics Lab drill mastery & best Par per ProofPatternClass.
 * Combined at runtime with real puzzle discoveries from PuzzleRepository.
 */
class TacticsLabPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _mastered = MutableStateFlow(loadMastered())
    val mastered: StateFlow<Map<ProofPatternClass, Int>> = _mastered.asStateFlow()

    fun recordMastered(patternClass: ProofPatternClass, witnessCount: Int) {
        val currentBest = _mastered.value[patternClass]
        val nextBest = if (currentBest == null || witnessCount < currentBest) witnessCount else currentBest
        prefs.edit().putInt(keyFor(patternClass), nextBest).apply()
        _mastered.update { it + (patternClass to nextBest) }
    }

    private fun loadMastered(): Map<ProofPatternClass, Int> {
        val map = mutableMapOf<ProofPatternClass, Int>()
        for (cls in ProofPatternClass.entries) {
            val saved = prefs.getInt(keyFor(cls), -1)
            if (saved > 0) map[cls] = saved
        }
        return map
    }

    private fun keyFor(cls: ProofPatternClass): String = "mastered_${cls.name}"

    companion object {
        private const val PREFS_NAME = "proofdoku_tactics_lab_prefs"
    }
}

data class CodexEntryStats(
    val patternClass: ProofPatternClass,
    val drill: TacticsDrill,
    val puzzleProofCount: Int = 0,
    val bestPuzzlePar: Int? = null,
    val labBestPar: Int? = null
) {
    val isMasteredInLab: Boolean get() = labBestPar != null
    val isDiscovered: Boolean get() = puzzleProofCount > 0 || isMasteredInLab
    val bestParOverall: Int?
        get() = listOfNotNull(bestPuzzlePar, labBestPar).minOrNull()
}

data class TacticsLabUiState(
    val clingoStatus: ClingoEngineStatus = ClingoEngineStatus.INITIALIZING,
    val selectedTier: ProofTier? = null,
    val codexEntries: List<CodexEntryStats> = TacticsLabCatalog.drills.map {
        CodexEntryStats(patternClass = it.patternClass, drill = it)
    },
    // Active Workbench Drill state (null = Codex Overview)
    val baseDrill: TacticsDrill? = null,
    val symmetry: BoardSymmetry = BoardSymmetry(),
    val evidenceIndices: Set<Int> = emptySet(),
    val inferenceBoard: InferenceBoard = InferenceBoard.FULL_AMBIGUITY,
    val hintHighlightCells: Set<Int> = emptySet(),
    val showLocusOverlay: Boolean = true,
    val isComputing: Boolean = false,
    val lastSolveMs: Double? = null,
    val aiHintSolveMs: Double? = null,
    val drillJustMastered: Boolean = false,
    val statusMessage: String? = null
) {
    val activeDrill: TacticsDrill?
        get() = baseDrill?.let { symmetry.transformDrill(it) }

    val discoveredCount: Int
        get() = codexEntries.count { it.isDiscovered }

    val masteredCount: Int
        get() = codexEntries.count { it.isMasteredInLab }

    val filteredEntries: List<CodexEntryStats>
        get() = selectedTier?.let { tier ->
            codexEntries.filter { it.patternClass.tier == tier }
        } ?: codexEntries

    val theoremCandidates: Set<Int>
        get() = activeDrill?.let { inferenceBoard.candidatesAt(it.theoremIndex) } ?: emptySet()

    val isProved: Boolean
        get() = activeDrill != null && theoremCandidates.size == 1

    val isOptimalPar: Boolean
        get() = activeDrill?.let { isProved && evidenceIndices.size <= it.par } ?: false

    val liveClassification: ProofClassification?
        get() {
            val drill = activeDrill ?: return null
            if (!isProved) return null
            val digit = theoremCandidates.firstOrNull() ?: return null
            return ProofTaxonomyClassifier.classify(
                theoremIndex = drill.theoremIndex,
                provedDigit = digit,
                knownBoard = drill.givens,
                witnessIndices = evidenceIndices,
                inferenceBoard = inferenceBoard
            )
        }
}

class TacticsLabViewModel(
    private val repository: PuzzleRepository,
    private val clingoService: ClingoProofService,
    private val soundEngine: ProofSoundEngine,
    private val labPrefs: TacticsLabPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(TacticsLabUiState())
    val uiState: StateFlow<TacticsLabUiState> = _uiState.asStateFlow()

    private var inferJob: Job? = null
    private var lastProvedNotified = false

    private var latestPuzzleCounts: Map<ProofPatternClass, Pair<Int, Int>> = emptyMap()
    private var latestLabMastered: Map<ProofPatternClass, Int> = emptyMap()

    init {
        viewModelScope.launch {
            clingoService.engineStatus.collect { status ->
                _uiState.update { it.copy(clingoStatus = status) }
            }
        }
        viewModelScope.launch {
            repository.allProgress.collect { allSaved ->
                val counts = mutableMapOf<ProofPatternClass, Int>()
                val bestPars = mutableMapOf<ProofPatternClass, Int>()
                for (saved in allSaved.values) {
                    for (step in saved.steps) {
                        val matched = ProofPatternClass.entries.firstOrNull { cls ->
                            step.patternName.startsWith(cls.displayName)
                        } ?: continue
                        counts[matched] = (counts[matched] ?: 0) + 1
                        val wCount = step.evidenceIndices.size
                        if (wCount > 0) {
                            val prev = bestPars[matched]
                            if (prev == null || wCount < prev) bestPars[matched] = wCount
                        }
                    }
                }
                latestPuzzleCounts = counts.mapValues { (k, c) -> c to (bestPars[k] ?: 0) }
                refreshCodexEntries()
            }
        }
        viewModelScope.launch {
            labPrefs.mastered.collect { masteredMap ->
                latestLabMastered = masteredMap
                refreshCodexEntries()
            }
        }
    }

    private fun refreshCodexEntries() {
        val entries = TacticsLabCatalog.drills.map { drill ->
            val cls = drill.patternClass
            val (pCount, pBest) = latestPuzzleCounts[cls] ?: (0 to 0)
            CodexEntryStats(
                patternClass = cls,
                drill = drill,
                puzzleProofCount = pCount,
                bestPuzzlePar = pBest.takeIf { it > 0 },
                labBestPar = latestLabMastered[cls]
            )
        }
        _uiState.update { it.copy(codexEntries = entries) }
    }

    fun selectTierFilter(tier: ProofTier?) {
        _uiState.update { it.copy(selectedTier = tier) }
    }

    fun openDrill(drillId: String) {
        val drill = TacticsLabCatalog.byId(drillId) ?: return
        inferJob?.cancel()
        lastProvedNotified = false
        soundEngine.playSelectTarget()
        _uiState.update {
            it.copy(
                baseDrill = drill,
                symmetry = BoardSymmetry(),
                evidenceIndices = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                hintHighlightCells = emptySet(),
                isComputing = false,
                lastSolveMs = null,
                aiHintSolveMs = null,
                drillJustMastered = false,
                statusMessage = drill.coachingPrompt
            )
        }
    }

    fun closeDrill() {
        inferJob?.cancel()
        lastProvedNotified = false
        _uiState.update {
            it.copy(
                baseDrill = null,
                evidenceIndices = emptySet(),
                hintHighlightCells = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                isComputing = false,
                drillJustMastered = false,
                statusMessage = null
            )
        }
    }

    fun openNextDrill() {
        val current = _uiState.value.baseDrill ?: return
        val drills = TacticsLabCatalog.drills
        val nextIdx = (drills.indexOfFirst { it.id == current.id } + 1) % drills.size
        openDrill(drills[nextIdx].id)
    }

    fun toggleLocusOverlay() {
        soundEngine.playSelectTarget()
        _uiState.update { it.copy(showLocusOverlay = !it.showLocusOverlay) }
    }

    fun rotateBoard90() {
        applySymmetryTransform { it.nextRotation() }
    }

    fun toggleMirrorBoard() {
        applySymmetryTransform { it.toggleMirror() }
    }

    fun shiftDigitsPlus1() {
        applySymmetryTransform { it.nextDigitShift() }
    }

    fun resetSymmetry() {
        applySymmetryTransform { BoardSymmetry() }
    }

    private fun applySymmetryTransform(transform: (BoardSymmetry) -> BoardSymmetry) {
        val s = _uiState.value
        val base = s.baseDrill ?: return
        val oldSym = s.symmetry
        val newSym = transform(oldSym)
        val oldDrill = oldSym.transformDrill(base)
        val newDrill = newSym.transformDrill(base)

        // Remap currently cited Witnesses seamlessly through the symmetry transform!
        val baseEvidence = s.evidenceIndices.mapNotNull { curIdx ->
            (0 until 81).firstOrNull { oldSym.transformIndex(it) == curIdx }
        }
        val remappedEvidence = baseEvidence.map { newSym.transformIndex(it) }.toSet()

        val baseHints = s.hintHighlightCells.mapNotNull { curIdx ->
            (0 until 81).firstOrNull { oldSym.transformIndex(it) == curIdx }
        }
        val remappedHints = baseHints.map { newSym.transformIndex(it) }.toSet()

        soundEngine.playSelectTarget()
        _uiState.update {
            it.copy(
                symmetry = newSym,
                evidenceIndices = remappedEvidence,
                hintHighlightCells = remappedHints,
                statusMessage = "Symmetry: ${newSym.summaryLabel} · Theorem ${newDrill.theoremCoord.label} (${newDrill.theoremCoord.seatInCage.label} cell · ${newDrill.theoremCoord.cageSeatOnBoard.label} Cage)"
            )
        }

        if (remappedEvidence.isNotEmpty() || oldDrill.theoremIndex != newDrill.theoremIndex) {
            recomputeInferences(
                drill = newDrill,
                evidence = remappedEvidence,
                added = true
            )
        }
    }

    fun onCellTapped(index: Int) {
        val s = _uiState.value
        val drill = s.activeDrill ?: return
        if (drill.givens[index] == 0) return

        val added = index !in s.evidenceIndices
        val nextEvidence = if (added) s.evidenceIndices + index else s.evidenceIndices - index
        val nextHints = s.hintHighlightCells - nextEvidence

        _uiState.update {
            it.copy(
                evidenceIndices = nextEvidence,
                hintHighlightCells = nextHints,
                drillJustMastered = false
            )
        }

        recomputeInferences(drill = drill, evidence = nextEvidence, added = added)
    }

    fun onClearWitnesses() {
        val drill = _uiState.value.activeDrill ?: return
        inferJob?.cancel()
        lastProvedNotified = false
        soundEngine.playUndo()
        _uiState.update {
            it.copy(
                evidenceIndices = emptySet(),
                hintHighlightCells = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                isComputing = false,
                lastSolveMs = null,
                drillJustMastered = false,
                statusMessage = drill.coachingPrompt
            )
        }
    }

    fun onAskLocalAi() {
        val s = _uiState.value
        val drill = s.activeDrill ?: return
        if (s.isComputing) return

        soundEngine.playHint()
        _uiState.update {
            it.copy(
                isComputing = true,
                statusMessage = "Asking local Clingo 6 (optN) for a minimal Witness set on ${drill.theoremCoord.label}..."
            )
        }

        val currentEvidenceBoard = List(81) { idx ->
            if (idx in s.evidenceIndices) drill.givens[idx] else 0
        }

        viewModelScope.launch {
            val result = clingoService.computeTacticsHints(
                knownBoard = drill.givens,
                solvedBoard = drill.solved,
                evidenceBoard = currentEvidenceBoard,
                conclusionIndex = drill.theoremIndex
            )
            val discovered = result.optimalPremises.ifEmpty { drill.canonicalWitnesses }
            val parFound = result.par.takeIf { it > 0 } ?: discovered.size
            _uiState.update {
                it.copy(
                    isComputing = false,
                    aiHintSolveMs = result.solveTimeMs,
                    hintHighlightCells = discovered - it.evidenceIndices,
                    statusMessage = "Clingo 6 found a Par-$parFound proof in ${"%.0f".format(result.solveTimeMs)} ms. Tap the pulsing amber Witnesses or tap Cite Optimal."
                )
            }
        }
    }

    fun onCiteCanonicalWitnesses() {
        val s = _uiState.value
        val drill = s.activeDrill ?: return
        val targets = if (s.hintHighlightCells.isNotEmpty()) {
            s.evidenceIndices + s.hintHighlightCells
        } else {
            drill.canonicalWitnesses
        }
        _uiState.update {
            it.copy(
                evidenceIndices = targets,
                hintHighlightCells = emptySet()
            )
        }
        recomputeInferences(drill = drill, evidence = targets, added = true)
    }

    fun onRecordMastery() {
        val s = _uiState.value
        val drill = s.activeDrill ?: return
        if (!s.isProved) return

        val cls = s.liveClassification
        soundEngine.playCommitProof(s.isOptimalPar)
        // Record mastery for the drill's target pattern class (and also any alternate class if player proved another way)
        labPrefs.recordMastered(drill.patternClass, s.evidenceIndices.size)
        if (cls != null && cls.patternClass != drill.patternClass) {
            labPrefs.recordMastered(cls.patternClass, s.evidenceIndices.size)
        }

        val patternNote = cls?.let { "${it.badgeLabel} (${it.locusSummary})" } ?: drill.patternClass.displayName
        _uiState.update {
            it.copy(
                drillJustMastered = true,
                statusMessage = "Q.E.D.! Recorded $patternNote at ${s.evidenceIndices.size} Witnesses (Par ${drill.par}). Try rotating or mirroring to see Witness Loci stay invariant!"
            )
        }
    }

    private fun recomputeInferences(
        drill: TacticsDrill,
        evidence: Set<Int>,
        added: Boolean
    ) {
        inferJob?.cancel()
        if (evidence.isEmpty()) {
            lastProvedNotified = false
            soundEngine.playToggleEvidence(added = false, remainingCandidates = 9)
            _uiState.update {
                it.copy(
                    inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                    isComputing = false,
                    lastSolveMs = null,
                    statusMessage = drill.coachingPrompt
                )
            }
            return
        }

        val evidenceBoard = List(81) { idx -> if (idx in evidence) drill.givens[idx] else 0 }
        _uiState.update { it.copy(isComputing = true) }
        inferJob = viewModelScope.launch {
            val result = clingoService.computeInferences(evidenceBoard = evidenceBoard)
            val cands = result.candidatesAt(drill.theoremIndex)
            val nowProved = cands.size == 1
            if (nowProved && !lastProvedNotified) {
                lastProvedNotified = true
                soundEngine.playUniqueReached()
            } else {
                if (!nowProved) lastProvedNotified = false
                soundEngine.playToggleEvidence(added = added, remainingCandidates = cands.size.coerceIn(1, 9))
            }

            val msg = if (nowProved) {
                val cls = ProofTaxonomyClassifier.classify(
                    theoremIndex = drill.theoremIndex,
                    provedDigit = cands.first(),
                    knownBoard = drill.givens,
                    witnessIndices = evidence,
                    inferenceBoard = result
                )
                "Proved ${drill.theoremCoord.label} = ${cands.first()} · ${cls.badgeLabel} (${cls.locusSummary}) in ${"%.0f".format(result.solveTimeMs)} ms!"
            } else {
                "${evidence.size} / Par ${drill.par} Witnesses cited · Ambiguity ${cands.size} at ${drill.theoremCoord.label} (${"%.0f".format(result.solveTimeMs)} ms)."
            }

            _uiState.update {
                it.copy(
                    inferenceBoard = result,
                    isComputing = false,
                    lastSolveMs = result.solveTimeMs,
                    statusMessage = msg
                )
            }
        }
    }

    companion object {
        fun factory(
            repository: PuzzleRepository,
            clingoService: ClingoProofService,
            soundEngine: ProofSoundEngine,
            labPrefs: TacticsLabPreferences
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TacticsLabViewModel(repository, clingoService, soundEngine, labPrefs) as T
            }
        }
    }
}
