package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.AspSolveResult
import org.designreasoning.proofdoku.engine.AspSolver
import org.designreasoning.proofdoku.engine.AtomIndexSpec
import org.designreasoning.proofdoku.engine.ClingoEngineStatus
import org.designreasoning.proofdoku.engine.ClingoProgramBuilder
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.PuzzleCatalog
import org.designreasoning.proofdoku.engine.PuzzleValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClingoProofServiceTest {

    private data class RecordedCall(
        val sessionKey: String,
        val baseProgram: String,
        val args: List<String>,
        val indexSpecs: List<AtomIndexSpec>,
        val activeAtoms: List<String>,
        val lastWitnessOnly: Boolean,
        val optimalOnly: Boolean
    )

    private class FakeAspSolver(
        private val responder: (RecordedCall) -> AspSolveResult
    ) : AspSolver {
        override val status: StateFlow<ClingoEngineStatus> =
            MutableStateFlow(ClingoEngineStatus.READY)
        override val versionBanner: StateFlow<String> =
            MutableStateFlow("clingo version 6.0.0 (incremental)")

        val calls = mutableListOf<RecordedCall>()

        override suspend fun solveIncremental(
            sessionKey: String,
            baseProgram: String,
            args: List<String>,
            indexSpecs: List<AtomIndexSpec>,
            activeAtoms: List<String>,
            lastWitnessOnly: Boolean,
            optimalOnly: Boolean
        ): AspSolveResult {
            val call = RecordedCall(
                sessionKey = sessionKey,
                baseProgram = baseProgram,
                args = args,
                indexSpecs = indexSpecs,
                activeAtoms = activeAtoms,
                lastWitnessOnly = lastWitnessOnly,
                optimalOnly = optimalOnly
            )
            calls.add(call)
            return responder(call)
        }
    }

    @Test
    fun catalogPuzzlesAllHave81ValidCellsAndNoConflicts() {
        for (puzzle in PuzzleCatalog.puzzles) {
            assertEquals("Puzzle ${puzzle.id} must have 81 cells", 81, puzzle.givens.size)
            assertTrue(puzzle.givens.all { it in 0..9 })

            for (r in 0..8) {
                val rowVals = (0..8).map { c -> puzzle.givens[r * 9 + c] }.filter { it != 0 }
                assertEquals("Row $r conflict in ${puzzle.id}", rowVals.size, rowVals.toSet().size)
            }
            for (c in 0..8) {
                val colVals = (0..8).map { r -> puzzle.givens[r * 9 + c] }.filter { it != 0 }
                assertEquals("Col $c conflict in ${puzzle.id}", colVals.size, colVals.toSet().size)
            }
            for (b in 0..8) {
                val br = (b / 3) * 3
                val bc = (b % 3) * 3
                val boxVals = (0..2).flatMap { dr ->
                    (0..2).map { dc -> puzzle.givens[(br + dr) * 9 + (bc + dc)] }
                }.filter { it != 0 }
                assertEquals("Box $b conflict in ${puzzle.id}", boxVals.size, boxVals.toSet().size)
            }
        }
    }

    @Test
    fun parse81StringAcceptsDotsAndZeros() {
        val sample = "003020600900305001001806400008102900700000008006708200002609500800203009005010300"
        val parsed = PuzzleCatalog.parse81String(sample.replace('0', '.'))
        assertNotNull(parsed)
        assertEquals(81, parsed!!.size)
        assertEquals(0, parsed[0])
        assertEquals(3, parsed[2])
    }

    @Test
    fun programBuilderGeneratesIncrementalAtomsAndBasePrograms() {
        val tutorial = PuzzleCatalog.byId("tutorial_1")!!
        val fills = ClingoProgramBuilder.boardToFillAtoms(tutorial.givens)
        assertTrue(fills.contains("fill(1,1,1)"))
        assertFalse(fills.any { it.endsWith(",0)") })

        val strategyBase = ClingoProgramBuilder.buildStrategyHintsBaseProgram(tutorial.givens)
        assertTrue(strategyBase.contains("#external clued(I,J) : num(I), num(J). [free]"))
        assertTrue(strategyBase.contains("#show conclusion/2."))
    }

    @Test
    fun computeInferencesUsesBraveQueryIncrementalAssumptions() = runTest {
        val solver = FakeAspSolver { call ->
            AspSolveResult(
                resultStatus = "SATISFIABLE",
                witnesses = listOf(listOf("fill(1,3,7)", "fill(5,5,3)", "fill(5,5,9)")),
                modelsCount = 1,
                totalTimeMs = 11.2,
                solverBanner = "clingo version 6.0.0 (incremental)",
                rawProgram = call.baseProgram
            )
        }
        val service = ClingoProofService(solver)
        val board = MutableList(81) { 0 }.apply {
            this[0] = 5
            this[10] = 9
        }
        val inf = service.computeInferences(board)

        val call = solver.calls.single()
        assertEquals(ClingoProofService.SESSION_INFERENCES, call.sessionKey)
        assertTrue(call.args.contains("--enum-mode=brave,query"))
        assertEquals(listOf(AtomIndexSpec("fill", 3, assumeFalseWhenAbsent = false)), call.indexSpecs)
        assertEquals(listOf("fill(1,1,5)", "fill(2,2,9)"), call.activeAtoms)
        assertTrue(call.lastWitnessOnly)
        assertEquals(setOf(7), inf.candidatesAt(2))
        assertEquals(1, inf.ambiguityAt(2))
        assertEquals(setOf(3, 9), inf.candidatesAt(4 * 9 + 4))
        assertTrue(inf.aspProgram.contains("% assume +fill(1,1,5)."))
    }

    @Test
    fun computeStrategyAndTacticsHintsUseIncrementalExternals() = runTest {
        val solver = FakeAspSolver { call ->
            if (call.sessionKey == ClingoProofService.SESSION_STRATEGY) {
                AspSolveResult(
                    resultStatus = "OPTIMUM FOUND",
                    witnesses = listOf(listOf("conclusion(1,2)", "conclusion(2,3)")),
                    modelsCount = 1,
                    totalTimeMs = 1200.0,
                    solverBanner = "clingo version 6.0.0 (incremental)",
                    rawProgram = call.baseProgram,
                    optimalCost = 4
                )
            } else {
                AspSolveResult(
                    resultStatus = "OPTIMUM FOUND",
                    witnesses = listOf(listOf("premise(1,1)", "premise(2,2)")),
                    modelsCount = 1,
                    totalTimeMs = 350.0,
                    solverBanner = "clingo version 6.0.0 (incremental)",
                    rawProgram = call.baseProgram,
                    optimalCost = 2
                )
            }
        }
        val service = ClingoProofService(solver)
        val known = MutableList(81) { 0 }.apply { this[0] = 1; this[10] = 3 }
        val solved = List(81) { (it % 9) + 1 }

        val strat = service.computeStrategyHints(known, solved)
        assertEquals(setOf(1, 11), strat.optimalConclusions)
        assertEquals(4, strat.minPar)

        val tac = service.computeTacticsHints(known, solved, known, conclusionIndex = 2)
        assertEquals(2, tac.par)
        assertEquals(setOf(0, 10), tac.optimalPremises)
        val tacCall = solver.calls.last()
        assertEquals(ClingoProofService.SESSION_TACTICS, tacCall.sessionKey)
        assertTrue(tacCall.activeAtoms.contains("conclusion(1,3)"))
        assertTrue(tacCall.activeAtoms.contains("forced_premise(1,1)"))
        assertTrue(tacCall.args.contains("--enum-mode=brave"))
        assertFalse(tacCall.args.contains("--enum-mode=brave,query"))
    }

    @Test
    fun solveAndValidateDetectsMultipleSolutions() = runTest {
        val solver = FakeAspSolver { call ->
            AspSolveResult(
                resultStatus = "SATISFIABLE",
                witnesses = listOf(listOf("fill(1,1,1)"), listOf("fill(1,1,2)")),
                modelsCount = 2,
                totalTimeMs = 5.0,
                solverBanner = "clingo version 6.0.0 (incremental)",
                rawProgram = call.baseProgram
            )
        }
        val service = ClingoProofService(solver)
        val res = service.solveAndValidatePuzzle(List(81) { 0 })
        assertTrue(res is PuzzleValidationResult.MultipleSolutions)
        assertEquals(ClingoProofService.SESSION_VALIDATE, solver.calls.single().sessionKey)
        assertFalse(solver.calls.single().lastWitnessOnly)
    }
}
