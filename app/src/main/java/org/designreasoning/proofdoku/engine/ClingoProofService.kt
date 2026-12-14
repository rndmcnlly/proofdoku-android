package org.designreasoning.proofdoku.engine

class ClingoProofService(private val aspSolver: AspSolver) {

    val engineStatus = aspSolver.status
    val versionBanner = aspSolver.versionBanner

    private val fillRegex = Regex("""fill\((\d),(\d),(\d)\)""")
    private val conclusionRegex = Regex("""conclusion\((\d),(\d)\)""")
    private val premiseRegex = Regex("""premise\((\d),(\d)\)""")

    suspend fun solveAndValidatePuzzle(board: List<Int>): PuzzleValidationResult {
        val activeFills = ClingoProgramBuilder.boardToFillAtoms(board)
        val res = aspSolver.solveIncremental(
            sessionKey = SESSION_VALIDATE,
            baseProgram = ClingoProgramBuilder.SUDOKU_BASE_CODE,
            args = listOf("--models=2"),
            indexSpecs = listOf(AtomIndexSpec("fill", 3, assumeFalseWhenAbsent = false)),
            activeAtoms = activeFills,
            lastWitnessOnly = false,
            optimalOnly = false
        )
        if (res.resultStatus == "ERROR") {
            return PuzzleValidationResult.Invalid(res.errorMessage ?: "Clingo 6 failed to evaluate puzzle.")
        }
        if (res.resultStatus == "UNSATISFIABLE" || res.witnesses.isEmpty()) {
            return PuzzleValidationResult.Invalid("Clues are contradictory (UNSATISFIABLE in Clingo 6).")
        }
        val firstSolution = MutableList(81) { 0 }
        for (atom in res.witnesses.first()) {
            val match = fillRegex.matchEntire(atom) ?: continue
            val r = match.groupValues[1].toInt() - 1
            val c = match.groupValues[2].toInt() - 1
            val d = match.groupValues[3].toInt()
            firstSolution[r * 9 + c] = d
        }
        return if (res.modelsCount > 1) {
            PuzzleValidationResult.MultipleSolutions(firstSolution, res.totalTimeMs)
        } else {
            PuzzleValidationResult.ValidUnique(firstSolution, res.totalTimeMs)
        }
    }

    suspend fun computeInferences(evidenceBoard: List<Int>): InferenceBoard {
        val activeFills = ClingoProgramBuilder.boardToFillAtoms(evidenceBoard)
        val displayProgram = ClingoProgramBuilder.formatIncrementalInspection(
            baseProgram = ClingoProgramBuilder.SUDOKU_BASE_CODE,
            modeSummary = "--enum-mode=brave,query --project --models=0",
            activeAtoms = activeFills
        )
        if (activeFills.isEmpty()) {
            return InferenceBoard.FULL_AMBIGUITY.copy(aspProgram = displayProgram)
        }

        val res = aspSolver.solveIncremental(
            sessionKey = SESSION_INFERENCES,
            baseProgram = ClingoProgramBuilder.SUDOKU_BASE_CODE,
            args = listOf("--enum-mode=brave,query", "--project", "--models=0"),
            indexSpecs = listOf(AtomIndexSpec("fill", 3, assumeFalseWhenAbsent = false)),
            activeAtoms = activeFills,
            lastWitnessOnly = true,
            optimalOnly = false
        )
        if (res.resultStatus == "ERROR" || res.witnesses.isEmpty()) {
            return InferenceBoard.FULL_AMBIGUITY.copy(aspProgram = displayProgram, solveTimeMs = res.totalTimeMs)
        }
        val buckets = List(81) { mutableSetOf<Int>() }
        val braveAtoms = res.witnesses.last()
        for (atom in braveAtoms) {
            val match = fillRegex.matchEntire(atom) ?: continue
            val r = match.groupValues[1].toInt() - 1
            val c = match.groupValues[2].toInt() - 1
            val d = match.groupValues[3].toInt()
            buckets[r * 9 + c].add(d)
        }
        return InferenceBoard(
            candidatesByIndex = buckets.map { it.toSet() },
            solveTimeMs = res.totalTimeMs,
            aspProgram = displayProgram
        )
    }

    suspend fun computeStrategyHints(
        knownBoard: List<Int>,
        solvedBoard: List<Int>
    ): StrategyHintResult {
        val baseProgram = ClingoProgramBuilder.buildStrategyHintsBaseProgram(solvedBoard)
        val activeClued = ClingoProgramBuilder.boardToCellAtoms(knownBoard, "clued")
        val displayProgram = ClingoProgramBuilder.formatIncrementalInspection(
            baseProgram = baseProgram,
            modeSummary = "--trans-ext=all --opt-mode=optN --enum-mode=brave --models=0",
            activeAtoms = activeClued
        )
        val res = aspSolver.solveIncremental(
            sessionKey = SESSION_STRATEGY,
            baseProgram = baseProgram,
            args = listOf("--trans-ext=all", "--opt-mode=optN", "--enum-mode=brave", "--models=0"),
            indexSpecs = listOf(AtomIndexSpec("clued", 2, assumeFalseWhenAbsent = true)),
            activeAtoms = activeClued,
            lastWitnessOnly = true,
            optimalOnly = true
        )
        val optimal = mutableSetOf<Int>()
        for (witness in res.witnesses) {
            for (atom in witness) {
                val m = conclusionRegex.matchEntire(atom) ?: continue
                val r = m.groupValues[1].toInt() - 1
                val c = m.groupValues[2].toInt() - 1
                optimal.add(r * 9 + c)
            }
        }
        return StrategyHintResult(
            optimalConclusions = optimal,
            minPar = res.optimalCost ?: 0,
            solveTimeMs = res.totalTimeMs,
            aspProgram = displayProgram
        )
    }

    suspend fun computeTacticsHints(
        knownBoard: List<Int>,
        solvedBoard: List<Int>,
        evidenceBoard: List<Int>,
        conclusionIndex: Int
    ): TacticsHintResult {
        val baseProgram = ClingoProgramBuilder.buildTacticsHintsBaseProgram(solvedBoard)
        val activeAtoms = buildList {
            addAll(ClingoProgramBuilder.boardToCellAtoms(knownBoard, "clued"))
            add(ClingoProgramBuilder.cellAtom(conclusionIndex, "conclusion"))
            addAll(ClingoProgramBuilder.boardToCellAtoms(evidenceBoard, "forced_premise"))
        }
        val displayProgram = ClingoProgramBuilder.formatIncrementalInspection(
            baseProgram = baseProgram,
            modeSummary = "--enum-mode=brave --opt-mode=optN --models=0",
            activeAtoms = activeAtoms
        )
        val res = aspSolver.solveIncremental(
            sessionKey = SESSION_TACTICS,
            baseProgram = baseProgram,
            args = listOf("--enum-mode=brave", "--opt-mode=optN", "--models=0"),
            indexSpecs = listOf(
                AtomIndexSpec("clued", 2, assumeFalseWhenAbsent = true),
                AtomIndexSpec("conclusion", 2, assumeFalseWhenAbsent = true),
                AtomIndexSpec("forced_premise", 2, assumeFalseWhenAbsent = true)
            ),
            activeAtoms = activeAtoms,
            lastWitnessOnly = true,
            optimalOnly = true
        )
        val premises = mutableSetOf<Int>()
        if (res.witnesses.isNotEmpty()) {
            val braveOpt = res.witnesses.last()
            for (atom in braveOpt) {
                val m = premiseRegex.matchEntire(atom) ?: continue
                val r = m.groupValues[1].toInt() - 1
                val c = m.groupValues[2].toInt() - 1
                premises.add(r * 9 + c)
            }
        }
        return TacticsHintResult(
            conclusionIndex = conclusionIndex,
            par = res.optimalCost ?: premises.size,
            optimalPremises = premises,
            solveTimeMs = res.totalTimeMs,
            aspProgram = displayProgram
        )
    }

    companion object {
        const val SESSION_VALIDATE = "sudoku_validate"
        const val SESSION_INFERENCES = "sudoku_inferences"
        const val SESSION_STRATEGY = "strategy_hints"
        const val SESSION_TACTICS = "tactics_hints"
    }
}
