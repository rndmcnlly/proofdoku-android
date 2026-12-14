package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.BoardSymmetry
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofPatternClass
import org.designreasoning.proofdoku.engine.ProofTaxonomyClassifier
import org.designreasoning.proofdoku.engine.TacticsLabCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticsLabTest {

    @Test
    fun `catalog covers all 8 realizable proof pattern classes with valid solved grids`() {
        assertEquals(ProofPatternClass.entries.toSet(), TacticsLabCatalog.drills.map { it.patternClass }.toSet())
        assertEquals(8, TacticsLabCatalog.drills.size)

        for (drill in TacticsLabCatalog.drills) {
            assertValidCompleteSudoku(drill.solved, drill.id)
            assertEquals("Theorem digit must match solved grid in ${drill.id}", drill.solved[drill.theoremIndex], drill.theoremDigit)
            assertEquals("Theorem cell must be blank in givens for ${drill.id}", 0, drill.givens[drill.theoremIndex])
            assertEquals("Par must match canonical witness count in ${drill.id}", drill.canonicalWitnesses.size, drill.par)
            for (idx in 0 until 81) {
                val g = drill.givens[idx]
                if (g != 0) {
                    assertEquals("Given at $idx must match solved in ${drill.id}", drill.solved[idx], g)
                }
            }
            for (w in drill.canonicalWitnesses) {
                assertTrue("Canonical witness $w must be a given in ${drill.id}", drill.givens[w] in 1..9)
            }
        }
    }

    @Test
    fun `board symmetry preserves sudoku validity, cage seats, and witness loci across all 8 drills`() {
        val transforms = listOf(
            BoardSymmetry(quarterTurns = 1, mirrored = false, digitShift = 3),
            BoardSymmetry(quarterTurns = 2, mirrored = true, digitShift = 5),
            BoardSymmetry(quarterTurns = 3, mirrored = true, digitShift = 8)
        )

        for (drill in TacticsLabCatalog.drills) {
            val baseInf = expectedInferenceForDrill(drill, BoardSymmetry())
            val baseCls = ProofTaxonomyClassifier.classify(
                theoremIndex = drill.theoremIndex,
                provedDigit = drill.theoremDigit,
                knownBoard = drill.givens,
                witnessIndices = drill.canonicalWitnesses,
                inferenceBoard = baseInf
            )
            assertEquals(
                "Drill ${drill.id} must classify as ${drill.patternClass}",
                drill.patternClass,
                baseCls.patternClass
            )

            for (sym in transforms) {
                val transformed = sym.transformDrill(drill)
                assertValidCompleteSudoku(transformed.solved, "${drill.id}_${sym.summaryLabel}")
                val trInf = expectedInferenceForDrill(drill, sym)
                val trCls = ProofTaxonomyClassifier.classify(
                    theoremIndex = transformed.theoremIndex,
                    provedDigit = transformed.theoremDigit,
                    knownBoard = transformed.givens,
                    witnessIndices = transformed.canonicalWitnesses,
                    inferenceBoard = trInf
                )
                assertEquals(baseCls.patternClass, trCls.patternClass)
                assertEquals(baseCls.theoremSeat, trCls.theoremSeat)
                assertEquals(baseCls.homeCageSeat, trCls.homeCageSeat)
                assertEquals(baseCls.locusCounts, trCls.locusCounts)
                assertEquals(baseCls.locusSummary, trCls.locusSummary)
            }
        }
    }

    private fun expectedInferenceForDrill(
        baseDrill: org.designreasoning.proofdoku.engine.TacticsDrill,
        sym: BoardSymmetry
    ): InferenceBoard {
        val overrides = mutableMapOf<Int, Set<Int>>()
        val tIdx = sym.transformIndex(baseDrill.theoremIndex)
        val tDig = sym.transformDigit(baseDrill.theoremDigit)
        overrides[tIdx] = setOf(tDig)

        when (baseDrill.patternClass) {
            ProofPatternClass.SUBSET_LOCK -> {
                // Hidden Pair {3,6} at R5C3 and R6C3
                val pairDigits = setOf(sym.transformDigit(3), sym.transformDigit(6))
                overrides[sym.transformIndex(4 * 9 + 2)] = pairDigits
                overrides[sym.transformIndex(5 * 9 + 2)] = pairDigits
            }
            ProofPatternClass.MICRO_DOMINO -> {
                // Stepping-stone R7C5 = 7
                overrides[sym.transformIndex(6 * 9 + 4)] = setOf(sym.transformDigit(7))
            }
            ProofPatternClass.DOMINO_CASCADE -> {
                // Stepping-stones R7C5 = 7 -> R9C5 = 4
                overrides[sym.transformIndex(6 * 9 + 4)] = setOf(sym.transformDigit(7))
                overrides[sym.transformIndex(8 * 9 + 4)] = setOf(sym.transformDigit(4))
            }
            else -> Unit
        }
        val buckets = List(81) { idx -> overrides[idx] ?: (1..9).toSet() }
        return InferenceBoard(buckets, solveTimeMs = 5.0, aspProgram = "")
    }

    private fun assertValidCompleteSudoku(grid: List<Int>, label: String) {
        assertEquals("$label must have 81 cells", 81, grid.size)
        val expected = (1..9).toSet()
        for (r in 0..8) {
            val rowSet = (0..8).map { c -> grid[r * 9 + c] }.toSet()
            assertEquals("$label row $r invalid", expected, rowSet)
        }
        for (c in 0..8) {
            val colSet = (0..8).map { r -> grid[r * 9 + c] }.toSet()
            assertEquals("$label col $c invalid", expected, colSet)
        }
        for (br in 0..2) {
            for (bc in 0..2) {
                val cageSet = mutableSetOf<Int>()
                for (dr in 0..2) for (dc in 0..2) {
                    cageSet.add(grid[(br * 3 + dr) * 9 + (bc * 3 + dc)])
                }
                assertEquals("$label cage ($br,$bc) invalid", expected, cageSet)
            }
        }
    }
}
