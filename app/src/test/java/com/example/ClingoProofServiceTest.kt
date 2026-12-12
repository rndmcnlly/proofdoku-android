package com.example

import com.example.engine.AspSolveResult
import com.example.engine.AspSolver
import com.example.engine.ClingoEngineStatus
import com.example.engine.ClingoProgramBuilder
import com.example.engine.ClingoProofService
import com.example.engine.PuzzleCatalog
import com.example.engine.PuzzleValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClingoProofServiceTest {

    private class FakeAspSolver(
        incrementalSupported: Boolean = false,
        private val responder: (String, List<String>) -> AspSolveResult = { p, _ ->
            AspSolveResult("SATISFIABLE", emptyList(), 0, 1.0, "clingo", p)
        },
        private val incrementalResponder: (String, String, List<String>) -> AspSolveResult = { _, base, _ ->
            AspSolveResult("SATISFIABLE", emptyList(), 0, 1.0, "clingo (incremental)", base)
        }
    ) : AspSolver {
        override val status: StateFlow<ClingoEngineStatus> =
            MutableStateFlow(ClingoEngineStatus.READY)
        override val versionBanner: StateFlow<String> =
            MutableStateFlow("clingo version 6.0.0")
        override val supportsIncremental: StateFlow<Boolean> =
            MutableStateFlow(incrementalSupported)

        override suspend fun solve(program: String, args: List<String>): AspSolveResult =
            responder(program, args)

        override suspend fun solveIncremental(
            sessionKey: String,
            baseProgram: String,
            args: List<String>,
            activeExternals: List<String>,
            externalPredicate: String,
            externalArity: Int,
            lastWitnessOnly: Boolean
        ): AspSolveResult = incrementalResponder(sessionKey, baseProgram, activeExternals)
    }

    @Test
    fun catalogPuzzlesAllHave81ValidCellsAndNoConflicts() {
        for (puzzle in PuzzleCatalog.puzzles) {
            assertEquals("Puzzle ${puzzle.id} must have 81 cells", 81, puzzle.givens.size)
            assertTrue(puzzle.givens.all { it in 0..9 })

            // Verify no duplicate givens in any row, col, or box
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
    fun programBuilderGeneratesValidClingoFacts() {
        val tutorial = PuzzleCatalog.byId("tutorial_1")!!
        val lp = ClingoProgramBuilder.buildSolvePuzzleProgram(tutorial.givens)
        assertTrue(lp.contains("clue(1,1,1)."))
        assertTrue(lp.contains("#show fill/3."))
        assertTrue(!lp.contains("clue(1,3,0)."))
    }

    @Test
    fun computeInferencesAggregatesBraveCandidates() = runTest {
        val solver = FakeAspSolver(incrementalSupported = false, responder = { program, _ ->
            AspSolveResult(
                resultStatus = "SATISFIABLE",
                witnesses = listOf(listOf("fill(1,3,7)", "fill(5,5,3)", "fill(5,5,9)")),
                modelsCount = 1,
                totalTimeMs = 12.5,
                solverBanner = "clingo version 6.0.0",
                rawProgram = program
            )
        })
        val service = ClingoProofService(solver)
        val board = List(81) { if (it == 0) 1 else 0 }
        val inf = service.computeInferences(board)

        assertEquals(setOf(7), inf.candidatesAt(2))
        assertEquals(1, inf.ambiguityAt(2))
        assertEquals(setOf(3, 9), inf.candidatesAt(4 * 9 + 4))
    }

    @Test
    fun computeInferencesUsesIncrementalAssumptionsWhenSupported() = runTest {
        var capturedKey: String? = null
        var capturedBase: String? = null
        var capturedExternals: List<String> = emptyList()

        val solver = FakeAspSolver(
            incrementalSupported = true,
            responder = { _, _ ->
                throw AssertionError("Should not call one-shot solve when incremental is supported")
            },
            incrementalResponder = { sessionKey, base, activeExternals ->
                capturedKey = sessionKey
                capturedBase = base
                capturedExternals = activeExternals
                AspSolveResult(
                    resultStatus = "SATISFIABLE",
                    witnesses = listOf(listOf("fill(1,2,4)")),
                    modelsCount = 1,
                    totalTimeMs = 1.8,
                    solverBanner = "clingo version 6.0.0 (incremental)",
                    rawProgram = base
                )
            }
        )
        val service = ClingoProofService(solver)
        val board = MutableList(81) { 0 }.apply {
            this[0] = 5
            this[10] = 9
        }
        val inf = service.computeInferences(board)

        assertEquals("sudoku_inferences", capturedKey)
        assertTrue(capturedBase!!.contains("#external clue(I,J, D) : num(I), num(J), num(D). [free]"))
        assertEquals(listOf("clue(1,1,5)", "clue(2,2,9)"), capturedExternals)
        assertEquals(setOf(4), inf.candidatesAt(1))
        assertTrue(inf.aspProgram.contains("% assume +clue(1,1,5)."))
    }

    @Test
    fun solveAndValidateDetectsMultipleSolutions() = runTest {
        val solver = FakeAspSolver(responder = { program, _ ->
            AspSolveResult(
                resultStatus = "SATISFIABLE",
                witnesses = listOf(listOf("fill(1,1,1)"), listOf("fill(1,1,2)")),
                modelsCount = 2,
                totalTimeMs = 9.0,
                solverBanner = "clingo version 6.0.0",
                rawProgram = program
            )
        })
        val service = ClingoProofService(solver)
        val res = service.solveAndValidatePuzzle(List(81) { 0 })
        assertTrue(res is PuzzleValidationResult.MultipleSolutions)
    }
}
