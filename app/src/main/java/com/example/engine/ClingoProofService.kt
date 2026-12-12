package com.example.engine

class ClingoProofService(private val aspSolver: AspSolver) {

    val engineStatus = aspSolver.status
    val versionBanner = aspSolver.versionBanner
    val supportsIncremental = aspSolver.supportsIncremental

    private val fillRegex = Regex("""fill\((\d),(\d),(\d)\)""")
    private val conclusionRegex = Regex("""conclusion\((\d),(\d)\)""")
    private val premiseRegex = Regex("""premise\((\d),(\d)\)""")

    suspend fun solveAndValidatePuzzle(board: List<Int>): PuzzleValidationResult {
        val program = ClingoProgramBuilder.buildSolvePuzzleProgram(board)
        val res = aspSolver.solve(program, listOf("2", "--outf=2", "--stats=2"))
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
        val hasAnyEvidence = evidenceBoard.any { it in 1..9 }
        val useIncremental = aspSolver.supportsIncremental.value
        val displayProgram = if (useIncremental) {
            ClingoProgramBuilder.buildIncrementalInspectionProgram(evidenceBoard)
        } else {
            ClingoProgramBuilder.buildComputeInferencesProgram(evidenceBoard)
        }
        if (!hasAnyEvidence) {
            return InferenceBoard.FULL_AMBIGUITY.copy(
                aspProgram = displayProgram
            )
        }

        val res = if (useIncremental) {
            val activeFacts = ClingoProgramBuilder.convertBoardToAtomNames(evidenceBoard, "clue")
            aspSolver.solveIncremental(
                sessionKey = "sudoku_inferences",
                baseProgram = ClingoProgramBuilder.INCREMENTAL_INFERENCES_CODE,
                args = listOf("--project", "--enum-mode=brave", "0", "--quiet=1"),
                activeExternals = activeFacts,
                externalPredicate = "clue",
                externalArity = 3,
                lastWitnessOnly = true
            )
        } else {
            aspSolver.solve(
                displayProgram,
                listOf("--outf=2", "--project", "--enum-mode=brave", "0", "--quiet=1")
            )
        }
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
        val program = ClingoProgramBuilder.buildStrategyHintsProgram(knownBoard, solvedBoard)
        val res = aspSolver.solve(
            program,
            listOf("--outf=2", "--quiet=1", "--trans-ext=all", "--opt-mode=optN")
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
            aspProgram = program
        )
    }

    suspend fun computeTacticsHints(
        knownBoard: List<Int>,
        solvedBoard: List<Int>,
        evidenceBoard: List<Int>,
        conclusionIndex: Int
    ): TacticsHintResult {
        val program = ClingoProgramBuilder.buildTacticsHintsProgram(
            knownBoard = knownBoard,
            solvedBoard = solvedBoard,
            evidenceBoard = evidenceBoard,
            conclusionIndex = conclusionIndex
        )
        val res = aspSolver.solve(
            program,
            listOf("--enum-mode=brave", "--opt-mode=optN", "--outf=2", "--quiet=1")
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
            aspProgram = program
        )
    }
}
