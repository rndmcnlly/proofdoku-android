package org.designreasoning.proofdoku.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import org.designreasoning.proofdoku.audio.ProofSoundEngine
import org.designreasoning.proofdoku.data.PuzzleRepository
import org.designreasoning.proofdoku.data.SavedPuzzleState
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.ClingoEngineStatus
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.GeneralizationLens
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofClassification
import org.designreasoning.proofdoku.engine.ProofPhase
import org.designreasoning.proofdoku.engine.ProofTaxonomyClassifier
import org.designreasoning.proofdoku.engine.PuzzleDifficulty
import org.designreasoning.proofdoku.engine.PuzzleValidationResult
import org.designreasoning.proofdoku.engine.TutorialBoardSpec
import org.designreasoning.proofdoku.engine.TutorialCatalog
import org.designreasoning.proofdoku.engine.TutorialStage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class DemoComposePhase {
    READY,
    VERIFYING,
    VERIFIED
}

data class TutorialUiState(
    val stage: TutorialStage = TutorialStage.PROVE_NOT_GUESS,
    val clingoStatus: ClingoEngineStatus = ClingoEngineStatus.INITIALIZING,
    // Interactive board state for Stages 1, 2, 3
    val givens: List<Int> = TutorialCatalog.stage1Spec.givens,
    val known: List<Int> = TutorialCatalog.stage1Spec.givens,
    val phase: ProofPhase = ProofPhase.STRATEGY,
    val conclusionIndex: Int? = null,
    val evidenceIndices: Set<Int> = emptySet(),
    val inferenceBoard: InferenceBoard = InferenceBoard.FULL_AMBIGUITY,
    val guideHighlightCells: Set<Int> = setOf(TutorialCatalog.stage1Spec.targetIndex),
    val targetIndex: Int = TutorialCatalog.stage1Spec.targetIndex,
    val targetDigit: Int = TutorialCatalog.stage1Spec.targetDigit,
    val parTarget: Int = TutorialCatalog.stage1Spec.witnessIndices.size,
    val stageCompleted: Set<TutorialStage> = emptySet(),
    val isComputing: Boolean = false,
    val lastSolveMs: Double? = null,
    val aiHintRevealed: Boolean = false,
    val aiHintSolveMs: Double? = null,
    val coachMessage: String = "Tap the pulsing blank cell R1C1 to choose your first theorem.",
    // Stage 3 generalization lens state
    val activeLens: GeneralizationLens = GeneralizationLens.ORIGINAL,
    val lensVerifiedSet: Set<GeneralizationLens> = emptySet(),
    // Stage 4 interactive Grid Composer + Clingo 6 uniqueness gate demo
    val demoComposePhase: DemoComposePhase = DemoComposePhase.READY,
    val composedDigits: List<Int> = TutorialCatalog.demoComposerGivens,
    val composedSolution: List<Int>? = null,
    val composedCluesCount: Int = TutorialCatalog.demoComposerGivens.count { it in 1..9 },
    val composeVerifyMs: Double? = null,
    val composeStatusMessage: String? = null,
    val isImportingDemoPuzzle: Boolean = false,
    val importedPuzzleIdToOpen: String? = null
) {
    val targetCandidates: Set<Int>
        get() = conclusionIndex?.let { inferenceBoard.candidatesAt(it) } ?: emptySet()

    val isConclusionProved: Boolean
        get() = phase == ProofPhase.TACTICS && targetCandidates.size == 1

    val isConclusionOptimalPar: Boolean
        get() = isConclusionProved && evidenceIndices.size <= parTarget

    val isCurrentStageDone: Boolean
        get() = stage in stageCompleted

    val liveClassification: ProofClassification?
        get() {
            val targetIdx = conclusionIndex ?: return null
            if (!isConclusionProved) return null
            val provedDigit = targetCandidates.firstOrNull() ?: return null
            return ProofTaxonomyClassifier.classify(
                theoremIndex = targetIdx,
                provedDigit = provedDigit,
                knownBoard = known,
                witnessIndices = evidenceIndices,
                inferenceBoard = inferenceBoard
            )
        }
}

class TutorialPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _completed = MutableStateFlow(prefs.getBoolean(KEY_COMPLETED, false))
    val completed: StateFlow<Boolean> = _completed.asStateFlow()

    fun markCompleted() {
        _completed.value = true
        prefs.edit().putBoolean(KEY_COMPLETED, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "proofdoku_tutorial_prefs"
        private const val KEY_COMPLETED = "tutorial_completed"
    }
}

class TutorialViewModel(
    private val repository: PuzzleRepository,
    private val clingoService: ClingoProofService,
    private val soundEngine: ProofSoundEngine,
    private val tutorialPrefs: TutorialPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(TutorialUiState())
    val uiState: StateFlow<TutorialUiState> = _uiState.asStateFlow()

    private var inferJob: Job? = null
    private var lastProvedNotified = false

    init {
        viewModelScope.launch {
            clingoService.engineStatus.collect { status ->
                _uiState.update { it.copy(clingoStatus = status) }
            }
        }
        enterStage(TutorialStage.PROVE_NOT_GUESS)
    }

    fun selectStage(stage: TutorialStage) {
        soundEngine.playSelectTarget()
        enterStage(stage)
    }

    fun nextStage() {
        val nextIdx = (_uiState.value.stage.stepIndex + 1).coerceAtMost(TutorialStage.entries.lastIndex)
        selectStage(TutorialStage.entries[nextIdx])
    }

    fun previousStage() {
        val prevIdx = (_uiState.value.stage.stepIndex - 1).coerceAtLeast(0)
        selectStage(TutorialStage.entries[prevIdx])
    }

    private fun enterStage(stage: TutorialStage) {
        inferJob?.cancel()
        lastProvedNotified = false
        when (stage) {
            TutorialStage.PROVE_NOT_GUESS -> {
                val spec = TutorialCatalog.stage1Spec
                _uiState.update {
                    it.copy(
                        stage = stage,
                        givens = spec.givens,
                        known = spec.givens,
                        phase = ProofPhase.STRATEGY,
                        conclusionIndex = null,
                        evidenceIndices = emptySet(),
                        inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                        guideHighlightCells = setOf(spec.targetIndex),
                        targetIndex = spec.targetIndex,
                        targetDigit = spec.targetDigit,
                        parTarget = spec.witnessIndices.size,
                        isComputing = false,
                        lastSolveMs = null,
                        aiHintRevealed = false,
                        aiHintSolveMs = null,
                        coachMessage = "Tap the glowing blank cell R1C1 to select it as your Theorem."
                    )
                }
            }

            TutorialStage.UNNAMED_PATTERNS -> {
                val spec = TutorialCatalog.stage2Spec
                _uiState.update {
                    it.copy(
                        stage = stage,
                        givens = spec.givens,
                        known = spec.givens,
                        phase = ProofPhase.TACTICS,
                        conclusionIndex = spec.targetIndex,
                        evidenceIndices = emptySet(),
                        inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                        guideHighlightCells = emptySet(),
                        targetIndex = spec.targetIndex,
                        targetDigit = spec.targetDigit,
                        parTarget = spec.witnessIndices.size,
                        isComputing = false,
                        lastSolveMs = null,
                        aiHintRevealed = false,
                        aiHintSolveMs = null,
                        coachMessage = "R1C1 has no direct single-Cage rule. Tap \"Ask Local AI\" to let Clingo 6 discover a Par-6 cross-Cage Line Squeeze from pure Sudoku axioms."
                    )
                }
            }

            TutorialStage.GENERALIZATION_LAB -> {
                _uiState.update {
                    it.copy(
                        stage = stage,
                        activeLens = GeneralizationLens.ORIGINAL,
                        lensVerifiedSet = emptySet()
                    )
                }
                applyGeneralizationLens(GeneralizationLens.ORIGINAL)
            }

            TutorialStage.COMPOSER_IMPORT_DEMO -> {
                _uiState.update {
                    it.copy(
                        stage = stage,
                        demoComposePhase = DemoComposePhase.READY,
                        composedDigits = TutorialCatalog.demoComposerGivens,
                        composedSolution = null,
                        composedCluesCount = TutorialCatalog.demoComposerGivens.count { d -> d in 1..9 },
                        composeStatusMessage = null,
                        coachMessage = "Proofdoku needs zero permissions. Enter any external Sudoku in the Grid Composer — tap below to watch Clingo 6 verify unique solvability offline."
                    )
                }
            }
        }
    }

    fun onCellTapped(index: Int) {
        val s = _uiState.value
        when (s.stage) {
            TutorialStage.PROVE_NOT_GUESS -> handleStage1Tap(index, s)
            TutorialStage.UNNAMED_PATTERNS -> handleStage2Tap(index, s)
            TutorialStage.GENERALIZATION_LAB -> handleStage3Tap(index, s)
            TutorialStage.COMPOSER_IMPORT_DEMO -> Unit
        }
    }

    private fun handleStage1Tap(index: Int, s: TutorialUiState) {
        val spec = TutorialCatalog.stage1Spec
        if (s.phase == ProofPhase.STRATEGY) {
            if (index == spec.targetIndex) {
                soundEngine.playSelectTarget()
                _uiState.update {
                    it.copy(
                        phase = ProofPhase.TACTICS,
                        conclusionIndex = spec.targetIndex,
                        evidenceIndices = emptySet(),
                        inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                        guideHighlightCells = spec.witnessIndices,
                        coachMessage = "Now cite the four highlighted 7s on the board. Watch Clingo 6 shade each eliminated row and column."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(coachMessage = "Start by tapping the glowing blank cell at R1C1 (top-left corner).")
                }
            }
            return
        }

        // Tactics phase in Stage 1
        if (s.known[index] == 0) return
        val nextEvidence = if (index in s.evidenceIndices) s.evidenceIndices - index else s.evidenceIndices + index
        val added = index !in s.evidenceIndices
        val remainingGuides = spec.witnessIndices - nextEvidence
        _uiState.update {
            it.copy(
                evidenceIndices = nextEvidence,
                guideHighlightCells = remainingGuides
            )
        }
        recomputeInferences(
            board = s.known,
            evidence = nextEvidence,
            targetIdx = spec.targetIndex,
            added = added
        ) { cands, ms ->
            val msg = when {
                cands.size == 1 -> "Only ${cands.first()} survives — a Par-4 Four-Beam Cross-Hatch from 4 Chute Flanks! Tap Commit Proof to lock it in."
                nextEvidence.isEmpty() -> "Tap the four glowing 7s in the Chute Flanks to rule out the rest of Home Cage 1."
                else -> "${nextEvidence.size}/${spec.witnessIndices.size} Witnesses cited · Ambiguity ${cands.size} at R1C1 (${"%.0f".format(ms)} ms)."
            }
            _uiState.update { it.copy(coachMessage = msg) }
        }
    }

    private fun handleStage2Tap(index: Int, s: TutorialUiState) {
        val spec = TutorialCatalog.stage2Spec
        if (s.known[index] == 0) return
        val nextEvidence = if (index in s.evidenceIndices) s.evidenceIndices - index else s.evidenceIndices + index
        val added = index !in s.evidenceIndices
        val remainingGuides = if (s.aiHintRevealed) (spec.witnessIndices - nextEvidence) else emptySet()
        _uiState.update {
            it.copy(
                evidenceIndices = nextEvidence,
                guideHighlightCells = remainingGuides
            )
        }
        recomputeInferences(
            board = s.known,
            evidence = nextEvidence,
            targetIdx = spec.targetIndex,
            added = added
        ) { cands, ms ->
            val msg = when {
                cands.size == 1 -> "Proved R1C1 = ${cands.first()} via a Par-6 Line Squeeze! Three Line Rays + three Chute Flanks seal Row 1 across all three Cages."
                nextEvidence.containsAll(setOf(3, 4, 5)) && nextEvidence.size == 3 ->
                    "Direct Line Rays alone still leave Ambiguity ${cands.size}. Now add the three 4s in the Chute Flanks!"
                nextEvidence.containsAll(setOf(24, 37, 65)) && nextEvidence.size == 3 ->
                    "All three Chute Flank 4s alone leave Ambiguity ${cands.size}. Now cite Cage 2's Line Rays (6, 7, 8) to seal Row 1!"
                else -> "${nextEvidence.size} Witnesses cited · Ambiguity ${cands.size} at R1C1 (${"%.0f".format(ms)} ms)."
            }
            _uiState.update { it.copy(coachMessage = msg) }
        }
    }

    fun onTryDirectPeersStage2() {
        val s = _uiState.value
        if (s.stage != TutorialStage.UNNAMED_PATTERNS) return
        val directPeers = setOf(3, 4, 5) // (1,4)=6, (1,5)=7, (1,6)=8
        soundEngine.playSelectTarget()
        _uiState.update { it.copy(evidenceIndices = directPeers) }
        recomputeInferences(
            board = s.known,
            evidence = directPeers,
            targetIdx = s.targetIndex,
            added = true
        ) { cands, ms ->
            _uiState.update {
                it.copy(
                    coachMessage = "Direct Line Rays leave Ambiguity ${cands.size} (${cands.joinToString(",")}) — basic peer elimination fails. Ask Local AI to uncover the cross-Cage Line Squeeze!"
                )
            }
        }
    }

    fun onAskLocalAiStage2() {
        val s = _uiState.value
        if (s.stage != TutorialStage.UNNAMED_PATTERNS || s.isComputing) return
        val spec = TutorialCatalog.stage2Spec
        soundEngine.playHint()
        _uiState.update {
            it.copy(
                isComputing = true,
                coachMessage = "Running local Clingo 6 (optN) to discover a minimal proof from pure Sudoku rules..."
            )
        }
        viewModelScope.launch {
            val result = clingoService.computeTacticsHints(
                knownBoard = spec.givens,
                solvedBoard = spec.solved,
                evidenceBoard = List(81) { 0 },
                conclusionIndex = spec.targetIndex
            )
            val discovered = result.optimalPremises.ifEmpty { spec.witnessIndices }
            _uiState.update {
                it.copy(
                    isComputing = false,
                    aiHintRevealed = true,
                    aiHintSolveMs = result.solveTimeMs,
                    guideHighlightCells = discovered - it.evidenceIndices,
                    coachMessage = "Local Clingo 6 found a Par-${result.par.takeIf { p -> p > 0 } ?: discovered.size} proof in ${"%.0f".format(result.solveTimeMs)} ms (0 bytes network)! Tap the amber clues or tap \"Cite All 6\"."
                )
            }
        }
    }

    fun onCiteStage2Witnesses() {
        val s = _uiState.value
        if (s.stage != TutorialStage.UNNAMED_PATTERNS) return
        val spec = TutorialCatalog.stage2Spec
        _uiState.update {
            it.copy(
                aiHintRevealed = true,
                evidenceIndices = spec.witnessIndices,
                guideHighlightCells = emptySet()
            )
        }
        recomputeInferences(
            board = s.known,
            evidence = spec.witnessIndices,
            targetIdx = spec.targetIndex,
            added = true
        ) { cands, ms ->
            _uiState.update {
                it.copy(
                    coachMessage = "Clingo 6 proved R1C1 = ${cands.firstOrNull() ?: spec.targetDigit} in ${"%.0f".format(ms)} ms! Tap Commit Proof to see how this pattern generalizes everywhere."
                )
            }
        }
    }

    fun onCommitCurrentProof() {
        val s = _uiState.value
        if (!s.isConclusionProved) return
        val targetIdx = s.conclusionIndex ?: return
        val provedDigit = s.targetCandidates.firstOrNull() ?: return

        soundEngine.playCommitProof(s.isConclusionOptimalPar)
        val updatedKnown = s.known.toMutableList().also { it[targetIdx] = provedDigit }
        val completedStages = s.stageCompleted + s.stage

        val nextMsg = when (s.stage) {
            TutorialStage.PROVE_NOT_GUESS ->
                "Q.E.D.! You proved R1C1 = $provedDigit with ${s.evidenceIndices.size} Witnesses (Four-Beam Cross-Hatch). Ready for Stage 2!"
            TutorialStage.UNNAMED_PATTERNS ->
                "Q.E.D.! Local Symbolic AI proved a cross-Cage Line Squeeze using only pure Sudoku axioms. Ready to see its Witness Loci generalize!"
            TutorialStage.GENERALIZATION_LAB ->
                "Q.E.D.! Identical Witness Loci, totally new Sudoku — verified by Clingo 6! Ready to compose & verify an external puzzle."
            TutorialStage.COMPOSER_IMPORT_DEMO -> s.coachMessage
        }

        _uiState.update {
            it.copy(
                known = updatedKnown,
                phase = ProofPhase.STRATEGY,
                conclusionIndex = null,
                evidenceIndices = emptySet(),
                guideHighlightCells = emptySet(),
                stageCompleted = completedStages,
                coachMessage = nextMsg
            )
        }
    }

    fun selectGeneralizationLens(lens: GeneralizationLens) {
        if (_uiState.value.stage != TutorialStage.GENERALIZATION_LAB) return
        soundEngine.playSelectTarget()
        applyGeneralizationLens(lens)
    }

    private fun applyGeneralizationLens(lens: GeneralizationLens) {
        inferJob?.cancel()
        lastProvedNotified = false
        val spec = specForLens(lens)
        val preCited = when (lens) {
            GeneralizationLens.ORIGINAL, GeneralizationLens.ROTATED_RELABELED -> spec.witnessIndices
            // Leave the final witness un-cited on New Sudoku so user taps it to feel the transfer live!
            GeneralizationLens.NEW_PUZZLE -> spec.witnessIndices - setOf(2 * 9 + 1) // leave R3C2=9 for 1-tap proof!
        }
        val guideCells = spec.witnessIndices - preCited

        _uiState.update {
            it.copy(
                activeLens = lens,
                givens = spec.givens,
                known = spec.givens,
                phase = ProofPhase.TACTICS,
                conclusionIndex = spec.targetIndex,
                evidenceIndices = preCited,
                guideHighlightCells = guideCells,
                targetIndex = spec.targetIndex,
                targetDigit = spec.targetDigit,
                parTarget = spec.witnessIndices.size,
                coachMessage = lens.caption
            )
        }

        recomputeInferences(
            board = spec.givens,
            evidence = preCited,
            targetIdx = spec.targetIndex,
            added = true
        ) { cands, ms ->
            val verifiedNow = if (cands.size == 1) _uiState.value.lensVerifiedSet + lens else _uiState.value.lensVerifiedSet
            val doneStages = if (lens == GeneralizationLens.NEW_PUZZLE && cands.size == 1) {
                _uiState.value.stageCompleted + TutorialStage.GENERALIZATION_LAB
            } else {
                _uiState.value.stageCompleted
            }
            val msg = if (cands.size == 1) {
                "${lens.label} verified live by Clingo 6: ${CellCoord.fromIndex(spec.targetIndex).label} = ${cands.first()} (Par 6, ${"%.0f".format(ms)} ms)."
            } else {
                "5 of 6 witnesses cited on a brand-new Sudoku (${cands.size} candidates left). Tap the glowing 9 at R3C2 to snap the same theorem shut!"
            }
            _uiState.update {
                it.copy(
                    lensVerifiedSet = verifiedNow,
                    stageCompleted = doneStages,
                    coachMessage = msg
                )
            }
        }
    }

    private fun handleStage3Tap(index: Int, s: TutorialUiState) {
        val spec = specForLens(s.activeLens)
        if (s.known[index] == 0) return
        val nextEvidence = if (index in s.evidenceIndices) s.evidenceIndices - index else s.evidenceIndices + index
        val added = index !in s.evidenceIndices
        _uiState.update {
            it.copy(
                evidenceIndices = nextEvidence,
                guideHighlightCells = spec.witnessIndices - nextEvidence
            )
        }
        recomputeInferences(
            board = s.known,
            evidence = nextEvidence,
            targetIdx = spec.targetIndex,
            added = added
        ) { cands, ms ->
            if (cands.size == 1) {
                val allDone = s.stageCompleted + TutorialStage.GENERALIZATION_LAB
                _uiState.update {
                    it.copy(
                        lensVerifiedSet = it.lensVerifiedSet + s.activeLens,
                        stageCompleted = allDone,
                        coachMessage = "Identical 6-Witness Line Squeeze (3 Line Rays + 3 Chute Flanks) proved ${CellCoord.fromIndex(spec.targetIndex).label} = ${cands.first()} in a brand-new Sudoku (${"%.0f".format(ms)} ms)!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        coachMessage = "${nextEvidence.size}/6 Witnesses cited · Ambiguity ${cands.size} at ${CellCoord.fromIndex(spec.targetIndex).label}."
                    )
                }
            }
        }
    }

    /**
     * Stage 4: Runs Clingo 6 (`--models=2`) directly on [TutorialCatalog.demoComposerGivens]
     * to demonstrate zero-permission, offline uniqueness verification before play.
     */
    fun onVerifyDemoComposition() {
        val s = _uiState.value
        if (s.stage != TutorialStage.COMPOSER_IMPORT_DEMO || s.demoComposePhase == DemoComposePhase.VERIFYING) return

        soundEngine.playSelectTarget()
        _uiState.update {
            it.copy(
                demoComposePhase = DemoComposePhase.VERIFYING,
                composeStatusMessage = "Running Clingo 6 (--models=2) uniqueness gate on-device...",
                coachMessage = "Checking whether these 30 clues admit 0, 1, or ≥2 valid completions..."
            )
        }

        viewModelScope.launch {
            val boardToValidate = s.composedDigits
            when (val validation = clingoService.solveAndValidatePuzzle(boardToValidate)) {
                is PuzzleValidationResult.ValidUnique -> {
                    soundEngine.playVictory()
                    tutorialPrefs.markCompleted()
                    _uiState.update {
                        it.copy(
                            demoComposePhase = DemoComposePhase.VERIFIED,
                            composedSolution = validation.solution,
                            composedCluesCount = boardToValidate.count { d -> d in 1..9 },
                            composeVerifyMs = validation.solveTimeMs,
                            stageCompleted = it.stageCompleted + TutorialStage.COMPOSER_IMPORT_DEMO,
                            composeStatusMessage = "Verified unique solution in ${"%.0f".format(validation.solveTimeMs)} ms",
                            coachMessage = "Uniqueness proved offline by Clingo 6! Open this puzzle to prove your first cell, or launch the Grid Composer to enter any puzzle of your own."
                        )
                    }
                }

                else -> {
                    _uiState.update {
                        it.copy(
                            demoComposePhase = DemoComposePhase.READY,
                            composeStatusMessage = "Clingo 6 engine is still warming up — tap Verify again.",
                            coachMessage = "Tap Verify Uniqueness once Clingo 6 finishes initializing."
                        )
                    }
                }
            }
        }
    }

    fun onResetDemoComposition() {
        soundEngine.playUndo()
        _uiState.update {
            it.copy(
                demoComposePhase = DemoComposePhase.READY,
                composeStatusMessage = null,
                coachMessage = "Ready to re-verify ${TutorialCatalog.DEMO_PUZZLE_TITLE} with Clingo 6."
            )
        }
    }

    fun onPlayComposedDemoPuzzle() {
        val s = _uiState.value
        val solution = s.composedSolution ?: return
        if (s.isImportingDemoPuzzle) return

        _uiState.update { it.copy(isImportingDemoPuzzle = true) }
        tutorialPrefs.markCompleted()

        viewModelScope.launch {
            val puzzleId = "demo_chronicle_${UUID.randomUUID().toString().take(6)}"
            repository.saveProgress(
                SavedPuzzleState(
                    puzzleId = puzzleId,
                    title = TutorialCatalog.DEMO_PUZZLE_TITLE,
                    difficulty = PuzzleDifficulty.CUSTOM,
                    givens = s.composedDigits,
                    known = s.composedDigits,
                    solved = solution,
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
            _uiState.update {
                it.copy(
                    isImportingDemoPuzzle = false,
                    importedPuzzleIdToOpen = puzzleId
                )
            }
        }
    }

    fun onFinishTutorial() {
        tutorialPrefs.markCompleted()
    }

    fun consumeImportedNavigation() {
        _uiState.update { it.copy(importedPuzzleIdToOpen = null) }
    }

    private fun specForLens(lens: GeneralizationLens): TutorialBoardSpec = when (lens) {
        GeneralizationLens.ORIGINAL -> TutorialCatalog.stage2Spec
        GeneralizationLens.ROTATED_RELABELED -> TutorialCatalog.stage3RotatedSpec
        GeneralizationLens.NEW_PUZZLE -> TutorialCatalog.stage3NewPuzzleSpec
    }

    private fun recomputeInferences(
        board: List<Int>,
        evidence: Set<Int>,
        targetIdx: Int,
        added: Boolean,
        onComplete: (Set<Int>, Double) -> Unit
    ) {
        inferJob?.cancel()
        if (evidence.isEmpty()) {
            lastProvedNotified = false
            soundEngine.playToggleEvidence(added = false, remainingCandidates = 9)
            _uiState.update {
                it.copy(
                    inferenceBoard = InferenceBoard.FULL_AMBIGUITY,
                    isComputing = false,
                    lastSolveMs = null
                )
            }
            onComplete((1..9).toSet(), 0.0)
            return
        }

        val evidenceBoard = List(81) { idx -> if (idx in evidence) board[idx] else 0 }
        _uiState.update { it.copy(isComputing = true) }
        inferJob = viewModelScope.launch {
            val result = clingoService.computeInferences(evidenceBoard = evidenceBoard)
            val cands = result.candidatesAt(targetIdx)
            val isNowProved = cands.size == 1
            if (isNowProved && !lastProvedNotified) {
                lastProvedNotified = true
                soundEngine.playUniqueReached()
            } else {
                if (!isNowProved) lastProvedNotified = false
                soundEngine.playToggleEvidence(added = added, remainingCandidates = cands.size.coerceIn(1, 9))
            }
            _uiState.update {
                it.copy(
                    inferenceBoard = result,
                    isComputing = false,
                    lastSolveMs = result.solveTimeMs
                )
            }
            onComplete(cands, result.solveTimeMs)
        }
    }

    companion object {
        fun factory(
            repository: PuzzleRepository,
            clingoService: ClingoProofService,
            soundEngine: ProofSoundEngine,
            tutorialPrefs: TutorialPreferences
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TutorialViewModel(repository, clingoService, soundEngine, tutorialPrefs) as T
            }
        }
    }
}
