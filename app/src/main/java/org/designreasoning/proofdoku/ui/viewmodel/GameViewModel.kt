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
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofClassification
import org.designreasoning.proofdoku.engine.ProofPhase
import org.designreasoning.proofdoku.engine.ProofTaxonomyClassifier
import org.designreasoning.proofdoku.engine.ProvedStepRecord
import org.designreasoning.proofdoku.engine.PuzzleDefinition
import org.designreasoning.proofdoku.engine.PuzzleDifficulty
import org.designreasoning.proofdoku.engine.PuzzleValidationResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameUiState(
    val puzzle: PuzzleDefinition? = null,
    val givens: List<Int> = List(81) { 0 },
    val known: List<Int> = List(81) { 0 },
    val solved: List<Int> = List(81) { 0 },
    val phase: ProofPhase = ProofPhase.STRATEGY,
    val conclusionIndex: Int? = null,
    val evidenceIndices: Set<Int> = emptySet(),
    val inferenceBoard: InferenceBoard = InferenceBoard.FULL_AMBIGUITY,
    val currentPar: Int? = null,
    val optimalPremisesForTarget: Set<Int> = emptySet(),
    val strategyHintCells: Set<Int> = emptySet(),
    val strategyHintMinPar: Int? = null,
    val tacticsHintCells: Set<Int> = emptySet(),
    val steps: List<ProvedStepRecord> = emptyList(),
    val totalEvidence: Int = 0,
    val totalPar: Int = 0,
    val elapsedSeconds: Int = 0,
    val hintsUsed: Int = 0,
    val isLoadingBoard: Boolean = true,
    val isSolverBusy: Boolean = false,
    val busyMessage: String? = null,
    val statusBanner: String? = null,
    val lastAspMs: Double? = null,
    val lastAspProgram: String = "",
    val clingoStatus: ClingoEngineStatus = ClingoEngineStatus.INITIALIZING,
    val clingoVersion: String = "Clingo 6.0.0",
    val inspectedStep: ProvedStepRecord? = null,
    val errorMessage: String? = null
) {
    val blanksRemaining: Int get() = known.count { it == 0 }
    val totalBlanks: Int get() = givens.count { it == 0 }
    val parDelta: Int get() = totalEvidence - totalPar
    val conclusionCandidates: Set<Int>
        get() = conclusionIndex?.let { inferenceBoard.candidatesAt(it) } ?: emptySet()
    val isConclusionProved: Boolean
        get() = conclusionIndex != null && conclusionCandidates.size == 1
    val isConclusionOptimalPar: Boolean
        get() = isConclusionProved && currentPar != null && evidenceIndices.size <= currentPar

    val theoremSeatSummary: String?
        get() = conclusionIndex?.let { idx ->
            val coord = CellCoord.fromIndex(idx)
            "${coord.seatInCage.label} cell · ${coord.cageSeatOnBoard.label} Cage"
        }

    val liveClassification: ProofClassification?
        get() {
            val target = conclusionIndex ?: return null
            if (conclusionCandidates.size != 1) return null
            return ProofTaxonomyClassifier.classify(
                theoremIndex = target,
                provedDigit = conclusionCandidates.first(),
                knownBoard = known,
                witnessIndices = evidenceIndices,
                inferenceBoard = inferenceBoard
            )
        }
}

class GameViewModel(
    private val puzzleId: String,
    private val repository: PuzzleRepository,
    private val clingoService: ClingoProofService,
    private val soundEngine: ProofSoundEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()
    val soundEnabled: StateFlow<Boolean> = soundEngine.soundEnabled

    fun onToggleSound() {
        soundEngine.toggleSound()
    }

    private val partialEvidenceByCell = mutableMapOf<Int, Set<Int>>()
    private var timerJob: Job? = null
    private var inferenceJob: Job? = null
    private var tacticsHintJob: Job? = null

    init {
        observeEngineStatus()
        loadPuzzle()
    }

    private fun observeEngineStatus() {
        viewModelScope.launch {
            clingoService.engineStatus.collect { status ->
                _uiState.update { it.copy(clingoStatus = status) }
            }
        }
        viewModelScope.launch {
            clingoService.versionBanner.collect { banner ->
                _uiState.update { it.copy(clingoVersion = banner) }
            }
        }
    }

    private fun loadPuzzle() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBoard = true, errorMessage = null) }
            val def = repository.getPuzzleDefinition(puzzleId)
            if (def == null) {
                _uiState.update { it.copy(isLoadingBoard = false, errorMessage = "Puzzle not found.") }
                return@launch
            }
            val saved = repository.getProgressOnce(puzzleId)
            if (saved != null && saved.solved.all { it in 1..9 }) {
                val initialPhase = if (saved.completed) ProofPhase.VICTORY else ProofPhase.STRATEGY
                _uiState.update {
                    it.copy(
                        puzzle = def,
                        givens = saved.givens,
                        known = saved.known,
                        solved = saved.solved,
                        phase = initialPhase,
                        steps = saved.steps,
                        totalEvidence = saved.totalEvidence,
                        totalPar = saved.totalPar,
                        elapsedSeconds = saved.elapsedSeconds,
                        hintsUsed = saved.hintsUsed,
                        isLoadingBoard = false
                    )
                }
                if (!saved.completed) startTimer()
                return@launch
            }

            // Solve fresh board via Clingo 6 on-device
            _uiState.update { it.copy(busyMessage = "Solving puzzle with Clingo 6...") }
            when (val res = clingoService.solveAndValidatePuzzle(def.givens)) {
                is PuzzleValidationResult.ValidUnique -> {
                    applyInitialBoard(def, res.solution, res.solveTimeMs)
                }
                is PuzzleValidationResult.MultipleSolutions -> {
                    applyInitialBoard(def, res.firstSolution, res.solveTimeMs)
                }
                is PuzzleValidationResult.Invalid -> {
                    _uiState.update {
                        it.copy(
                            puzzle = def,
                            givens = def.givens,
                            known = def.givens,
                            isLoadingBoard = false,
                            busyMessage = null,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    private suspend fun applyInitialBoard(
        def: PuzzleDefinition,
        solution: List<Int>,
        solveMs: Double
    ) {
        val freshState = SavedPuzzleState(
            puzzleId = def.id,
            title = def.title,
            difficulty = def.difficulty,
            givens = def.givens,
            known = def.givens,
            solved = solution,
            totalEvidence = 0,
            totalPar = 0,
            steps = emptyList(),
            elapsedSeconds = 0,
            hintsUsed = 0,
            completed = false,
            isCustom = def.difficulty == PuzzleDifficulty.CUSTOM,
            updatedAt = System.currentTimeMillis()
        )
        repository.saveProgress(freshState)
        _uiState.update {
            it.copy(
                puzzle = def,
                givens = def.givens,
                known = def.givens,
                solved = solution,
                phase = ProofPhase.STRATEGY,
                isLoadingBoard = false,
                busyMessage = null,
                lastAspMs = solveMs
            )
        }
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val state = _uiState.value
                if (state.phase != ProofPhase.VICTORY && !state.isLoadingBoard) {
                    _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    fun onCellTapped(index: Int) {
        val state = _uiState.value
        if (state.isLoadingBoard || state.phase == ProofPhase.VICTORY) return

        // Clear step inspection on board tap
        if (state.inspectedStep != null) {
            _uiState.update { it.copy(inspectedStep = null) }
        }

        when (state.phase) {
            ProofPhase.STRATEGY -> {
                if (state.known[index] == 0) {
                    enterTacticsForCell(index)
                } else {
                    _uiState.update {
                        it.copy(statusBanner = "${CellCoord.fromIndex(index).label} is already known (${state.known[index]}). Tap a blank cell to prove.")
                    }
                }
            }
            ProofPhase.TACTICS -> {
                val target = state.conclusionIndex
                if (index == target) {
                    if (state.isConclusionProved) {
                        commitProof()
                    } else {
                        val remaining = state.conclusionCandidates.size
                        _uiState.update {
                            it.copy(
                                statusBanner = "$remaining candidates remain in ${CellCoord.fromIndex(index).label}. Tap known clues to narrow to 1."
                            )
                        }
                    }
                } else if (state.known[index] != 0) {
                    toggleEvidenceCell(index)
                } else {
                    // Switch target blank cell smoothly
                    if (target != null) {
                        partialEvidenceByCell[target] = state.evidenceIndices
                    }
                    enterTacticsForCell(index)
                }
            }
            ProofPhase.VICTORY -> Unit
        }
    }

    private fun enterTacticsForCell(targetIndex: Int) {
        val savedEvidence = partialEvidenceByCell[targetIndex] ?: emptySet()
        soundEngine.playSelectTarget()
        _uiState.update {
            it.copy(
                phase = ProofPhase.TACTICS,
                conclusionIndex = targetIndex,
                evidenceIndices = savedEvidence,
                currentPar = null,
                optimalPremisesForTarget = emptySet(),
                strategyHintCells = emptySet(),
                tacticsHintCells = emptySet(),
                statusBanner = null
            )
        }
        recomputeInferencesAndPar(targetIndex, savedEvidence)
    }

    private fun toggleEvidenceCell(cellIndex: Int) {
        val state = _uiState.value
        val target = state.conclusionIndex ?: return
        val added = cellIndex !in state.evidenceIndices
        val nextEvidence = if (added) {
            state.evidenceIndices + cellIndex
        } else {
            state.evidenceIndices - cellIndex
        }
        if (!added) {
            soundEngine.playToggleEvidence(added = false, remainingCandidates = 9)
        }
        partialEvidenceByCell[target] = nextEvidence
        _uiState.update {
            it.copy(
                evidenceIndices = nextEvidence,
                tacticsHintCells = it.tacticsHintCells - cellIndex,
                statusBanner = null
            )
        }
        runInferencesOnly(nextEvidence, target, playSoundOnResult = added)
    }

    private fun recomputeInferencesAndPar(targetIndex: Int, evidence: Set<Int>) {
        val state = _uiState.value
        inferenceJob?.cancel()
        tacticsHintJob?.cancel()

        val evidenceBoard = buildEvidenceBoard(state.known, evidence)

        inferenceJob = viewModelScope.launch {
            _uiState.update { it.copy(isSolverBusy = true, busyMessage = "Clingo 6 enumerating brave inferences...") }
            val inf = clingoService.computeInferences(evidenceBoard)
            _uiState.update {
                it.copy(
                    inferenceBoard = inf,
                    isSolverBusy = tacticsHintJob?.isActive == true,
                    busyMessage = if (tacticsHintJob?.isActive == true) it.busyMessage else null,
                    lastAspMs = inf.solveTimeMs,
                    lastAspProgram = inf.aspProgram
                )
            }
        }

        tacticsHintJob = viewModelScope.launch {
            val tac = clingoService.computeTacticsHints(
                knownBoard = state.known,
                solvedBoard = state.solved,
                evidenceBoard = List(81) { 0 },
                conclusionIndex = targetIndex
            )
            _uiState.update {
                it.copy(
                    currentPar = tac.par,
                    optimalPremisesForTarget = tac.optimalPremises,
                    isSolverBusy = inferenceJob?.isActive == true,
                    busyMessage = if (inferenceJob?.isActive == true) it.busyMessage else null
                )
            }
        }
    }

    private fun runInferencesOnly(
        evidence: Set<Int>,
        targetIndex: Int,
        playSoundOnResult: Boolean
    ) {
        val state = _uiState.value
        inferenceJob?.cancel()
        val evidenceBoard = buildEvidenceBoard(state.known, evidence)
        inferenceJob = viewModelScope.launch {
            _uiState.update { it.copy(isSolverBusy = true, busyMessage = "Checking ambiguity in Clingo 6...") }
            val inf = clingoService.computeInferences(evidenceBoard)
            if (playSoundOnResult) {
                val remaining = inf.candidatesAt(targetIndex).size
                if (remaining == 1) {
                    soundEngine.playUniqueReached()
                } else {
                    soundEngine.playToggleEvidence(added = true, remainingCandidates = remaining)
                }
            }
            _uiState.update {
                it.copy(
                    inferenceBoard = inf,
                    isSolverBusy = false,
                    busyMessage = null,
                    lastAspMs = inf.solveTimeMs,
                    lastAspProgram = inf.aspProgram
                )
            }
        }
    }

    fun onCommitProof() {
        commitProof()
    }

    private fun commitProof() {
        val state = _uiState.value
        val target = state.conclusionIndex ?: return
        val candidates = state.inferenceBoard.candidatesAt(target)
        if (candidates.size != 1) return

        val provedDigit = candidates.first()
        val classification = ProofTaxonomyClassifier.classify(
            theoremIndex = target,
            provedDigit = provedDigit,
            knownBoard = state.known,
            witnessIndices = state.evidenceIndices,
            inferenceBoard = state.inferenceBoard
        )
        val nextKnown = state.known.toMutableList().apply { this[target] = provedDigit }
        val par = state.currentPar ?: state.evidenceIndices.size
        val step = ProvedStepRecord(
            stepNumber = state.steps.size + 1,
            cellIndex = target,
            digit = provedDigit,
            evidenceIndices = state.evidenceIndices.sorted(),
            par = par,
            solveTimeMs = state.inferenceBoard.solveTimeMs,
            aspProgram = state.inferenceBoard.aspProgram,
            patternName = classification.badgeLabel,
            locusSummary = classification.locusSummary,
            seatSummary = classification.seatSummary
        )
        val nextSteps = state.steps + step
        val nextTotalEvidence = state.totalEvidence + state.evidenceIndices.size
        val nextTotalPar = state.totalPar + par
        val isVictory = nextKnown.none { it == 0 }
        partialEvidenceByCell.remove(target)

        _uiState.update {
            it.copy(
                known = nextKnown,
                phase = if (isVictory) ProofPhase.VICTORY else ProofPhase.STRATEGY,
                conclusionIndex = null,
                evidenceIndices = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                currentPar = null,
                optimalPremisesForTarget = emptySet(),
                strategyHintCells = emptySet(),
                tacticsHintCells = emptySet(),
                steps = nextSteps,
                totalEvidence = nextTotalEvidence,
                totalPar = nextTotalPar,
                statusBanner = if (isVictory) {
                    "Q.E.D. Puzzle completely proved!"
                } else {
                    "Proved ${CellCoord.fromIndex(target).label} = $provedDigit · ${classification.badgeLabel} (${state.evidenceIndices.size}/$par Par)"
                }
            )
        }
        if (isVictory) {
            timerJob?.cancel()
            soundEngine.playVictory()
        } else {
            soundEngine.playCommitProof(isOptimalPar = state.evidenceIndices.size <= par)
        }
        persistCurrentProgress()
    }

    fun onReturnToStrategy() {
        val state = _uiState.value
        state.conclusionIndex?.let { partialEvidenceByCell[it] = state.evidenceIndices }
        inferenceJob?.cancel()
        tacticsHintJob?.cancel()
        _uiState.update {
            it.copy(
                phase = ProofPhase.STRATEGY,
                conclusionIndex = null,
                evidenceIndices = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                currentPar = null,
                optimalPremisesForTarget = emptySet(),
                tacticsHintCells = emptySet(),
                isSolverBusy = false,
                busyMessage = null,
                statusBanner = null
            )
        }
    }

    fun onClearEvidence() {
        val state = _uiState.value
        val target = state.conclusionIndex ?: return
        partialEvidenceByCell[target] = emptySet()
        _uiState.update {
            it.copy(
                evidenceIndices = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                tacticsHintCells = emptySet(),
                statusBanner = null
            )
        }
    }

    fun onRequestHint() {
        val state = _uiState.value
        if (state.isLoadingBoard || state.phase == ProofPhase.VICTORY) return

        when (state.phase) {
            ProofPhase.STRATEGY -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(isSolverBusy = true, busyMessage = "Clingo 6 finding minimum-par conclusions...") }
                    val hint = clingoService.computeStrategyHints(state.known, state.solved)
                    soundEngine.playHint()
                    _uiState.update {
                        it.copy(
                            strategyHintCells = hint.optimalConclusions,
                            strategyHintMinPar = hint.minPar,
                            hintsUsed = it.hintsUsed + 1,
                            isSolverBusy = false,
                            busyMessage = null,
                            lastAspMs = hint.solveTimeMs,
                            lastAspProgram = hint.aspProgram,
                            statusBanner = if (hint.optimalConclusions.isNotEmpty()) {
                                "Clingo 6 found ${hint.optimalConclusions.size} cell(s) provable in ${hint.minPar} clues."
                            } else {
                                "Tap any blank cell to start proving."
                            }
                        )
                    }
                    persistCurrentProgress()
                }
            }
            ProofPhase.TACTICS -> {
                val target = state.conclusionIndex ?: return
                viewModelScope.launch {
                    val optimal = state.optimalPremisesForTarget.ifEmpty {
                        _uiState.update { it.copy(isSolverBusy = true, busyMessage = "Clingo 6 computing minimal premise set...") }
                        val tac = clingoService.computeTacticsHints(
                            knownBoard = state.known,
                            solvedBoard = state.solved,
                            evidenceBoard = state.known.mapIndexed { idx, v -> if (idx in state.evidenceIndices) v else 0 },
                            conclusionIndex = target
                        )
                        _uiState.update {
                            it.copy(
                                currentPar = tac.par,
                                optimalPremisesForTarget = tac.optimalPremises,
                                isSolverBusy = false,
                                busyMessage = null,
                                lastAspMs = tac.solveTimeMs,
                                lastAspProgram = tac.aspProgram
                            )
                        }
                        tac.optimalPremises
                    }
                    val missing = optimal - state.evidenceIndices - state.tacticsHintCells
                    val toReveal = if (missing.isNotEmpty()) {
                        setOf(missing.first())
                    } else {
                        optimal - state.evidenceIndices
                    }
                    soundEngine.playHint()
                    _uiState.update {
                        it.copy(
                            tacticsHintCells = it.tacticsHintCells + toReveal,
                            hintsUsed = it.hintsUsed + 1,
                            statusBanner = if (toReveal.isNotEmpty()) {
                                "Highlighted an optimal witness clue in amber."
                            } else {
                                "All optimal clues are already selected — commit or trim extra evidence."
                            }
                        )
                    }
                    persistCurrentProgress()
                }
            }
            ProofPhase.VICTORY -> Unit
        }
    }

    fun onUndoLastStep() {
        val state = _uiState.value
        val last = state.steps.lastOrNull() ?: return
        soundEngine.playUndo()
        val nextKnown = state.known.toMutableList().apply { this[last.cellIndex] = 0 }
        val nextSteps = state.steps.dropLast(1)
        _uiState.update {
            it.copy(
                known = nextKnown,
                phase = ProofPhase.STRATEGY,
                conclusionIndex = null,
                evidenceIndices = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                steps = nextSteps,
                totalEvidence = (it.totalEvidence - last.evidenceIndices.size).coerceAtLeast(0),
                totalPar = (it.totalPar - last.par).coerceAtLeast(0),
                inspectedStep = null,
                statusBanner = "Reverted ${last.cellLabel} = ${last.digit}."
            )
        }
        startTimer()
        persistCurrentProgress()
    }

    fun onResetPuzzle() {
        val state = _uiState.value
        val def = state.puzzle ?: return
        partialEvidenceByCell.clear()
        _uiState.update {
            it.copy(
                known = def.givens,
                phase = ProofPhase.STRATEGY,
                conclusionIndex = null,
                evidenceIndices = emptySet(),
                inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                currentPar = null,
                optimalPremisesForTarget = emptySet(),
                strategyHintCells = emptySet(),
                tacticsHintCells = emptySet(),
                steps = emptyList(),
                totalEvidence = 0,
                totalPar = 0,
                elapsedSeconds = 0,
                hintsUsed = 0,
                inspectedStep = null,
                statusBanner = "Puzzle reset."
            )
        }
        startTimer()
        persistCurrentProgress()
    }

    fun onInspectStep(step: ProvedStepRecord?) {
        _uiState.update { it.copy(inspectedStep = step) }
    }

    private fun buildEvidenceBoard(known: List<Int>, evidenceIndices: Set<Int>): List<Int> =
        List(81) { idx -> if (idx in evidenceIndices) known[idx] else 0 }

    private fun persistCurrentProgress() {
        val state = _uiState.value
        val def = state.puzzle ?: return
        viewModelScope.launch {
            repository.saveProgress(
                SavedPuzzleState(
                    puzzleId = def.id,
                    title = def.title,
                    difficulty = def.difficulty,
                    givens = state.givens,
                    known = state.known,
                    solved = state.solved,
                    totalEvidence = state.totalEvidence,
                    totalPar = state.totalPar,
                    steps = state.steps,
                    elapsedSeconds = state.elapsedSeconds,
                    hintsUsed = state.hintsUsed,
                    completed = state.phase == ProofPhase.VICTORY,
                    isCustom = def.difficulty == PuzzleDifficulty.CUSTOM,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        persistCurrentProgress()
        super.onCleared()
    }

    companion object {
        fun factory(
            puzzleId: String,
            repository: PuzzleRepository,
            clingoService: ClingoProofService,
            soundEngine: ProofSoundEngine
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GameViewModel(puzzleId, repository, clingoService, soundEngine) as T
            }
        }
    }
}
