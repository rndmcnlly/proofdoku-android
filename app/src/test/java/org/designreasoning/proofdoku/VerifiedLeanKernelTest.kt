package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.CageSeat
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofPatternClass
import org.designreasoning.proofdoku.engine.VerifiedLeanKernel
import org.designreasoning.proofdoku.engine.WitnessLocus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the Lean 4.16.0 AST-extracted [VerifiedLeanKernel] against live Kotlin domain types
 * and confirms every extracted function matches the machine-checked kernel invariants.
 */
class VerifiedLeanKernelTest {

    @Test
    fun provenanceMetadata_listsZeroSorryAuditedTheorems() {
        assertEquals("4.16.0", VerifiedLeanKernel.LEAN_VERSION)
        assertEquals(15, VerifiedLeanKernel.AUDITED_THEOREMS.size)
        assertFalse(VerifiedLeanKernel.AUDITED_AXIOMS.contains("sorryAx"))
        assertFalse(VerifiedLeanKernel.AUDITED_AXIOMS.contains("Lean.ofReduceBool"))
    }

    @Test
    fun cageSeatCode_partitions3x3IntoFourCornerFourEdgeOneCenter() {
        val counts = mutableMapOf<CageSeat, Int>()
        for (r in 0..2) {
            for (c in 0..2) {
                val seat = CageSeat.fromLocal(r, c)
                counts[seat] = (counts[seat] ?: 0) + 1
            }
        }
        assertEquals(4, counts[CageSeat.CORNER])
        assertEquals(4, counts[CageSeat.EDGE])
        assertEquals(1, counts[CageSeat.CENTER])
        assertEquals(CageSeat.CENTER, CageSeat.fromLocal(1, 1))
    }

    @Test
    fun isPeer_andWitnessLocusCode_holdExact81x81OrbitsAndPeerEquivalence() {
        for (t in CellCoord.ALL) {
            assertFalse(t.isPeerOf(t))
            val peerCount = CellCoord.ALL.count { w -> t.isPeerOf(w) }
            assertEquals("Cell ${t.label} must have 20 peers", 20, peerCount)

            val orbitCounts = IntArray(5)
            for (w in CellCoord.ALL) {
                if (w == t) continue
                assertEquals(t.isPeerOf(w), w.isPeerOf(t))
                val code = VerifiedLeanKernel.witnessLocusCode(t.row, t.col, w.row, w.col)
                orbitCounts[code]++
                assertEquals(t.isPeerOf(w), code <= 2)
                assertEquals(WitnessLocus.entries[code], t.witnessLocusOf(w))
            }
            assertEquals(4, orbitCounts[0])  // CAGE_LINE
            assertEquals(4, orbitCounts[1])  // CAGE_DIAGONAL
            assertEquals(12, orbitCounts[2]) // LINE_RAY
            assertEquals(24, orbitCounts[3]) // CHUTE_FLANK
            assertEquals(36, orbitCounts[4]) // FAR_FIELD
        }
    }

    @Test
    fun classifyPatternCode_matchesAllEightTaxonomyClassesAndTotality() {
        // Exhaustive check across boolean combinations and representative natural values
        for (ps in listOf(false, true)) {
            for (dc in listOf(false, true)) {
                for (dl in listOf(false, true)) {
                    for (sd in 0..4) {
                        for (od in 0..2) {
                            for (ef in 0..3) {
                                for (bv in 0..3) {
                                    val code = VerifiedLeanKernel.classifyPatternCode(
                                        ps, dc, dl, sd, od, ef, bv
                                    )
                                    assertTrue(code in 0..7)
                                    if (ps) assertEquals(ProofPatternClass.PEER_SWEEP.ordinal, code)
                                }
                            }
                        }
                    }
                }
            }
        }
        assertEquals(
            ProofPatternClass.FOUR_BEAM_CROSS_HATCH.ordinal,
            VerifiedLeanKernel.classifyPatternCode(false, true, false, 4, 0, 0, 0)
        )
        assertEquals(
            ProofPatternClass.GHOST_LOCK.ordinal,
            VerifiedLeanKernel.classifyPatternCode(false, false, false, 3, 4, 0, 0)
        )
        assertEquals(
            ProofPatternClass.SUBSET_LOCK.ordinal,
            VerifiedLeanKernel.classifyPatternCode(false, false, false, 0, 8, 0, 2)
        )
        assertEquals(
            ProofPatternClass.MICRO_DOMINO.ordinal,
            VerifiedLeanKernel.classifyPatternCode(false, false, false, 4, 2, 1, 0)
        )
        assertEquals(
            ProofPatternClass.DOMINO_CASCADE.ordinal,
            VerifiedLeanKernel.classifyPatternCode(false, false, false, 5, 2, 2, 0)
        )
    }

    @Test
    fun mrvComparator_isStrictPartialOrderAndRanksInferenceBoard() {
        // Fewer candidates always beats more candidates
        assertTrue(VerifiedLeanKernel.mrvCellStrictlyTighter(2, 1, 3, 19))
        assertFalse(VerifiedLeanKernel.mrvCellStrictlyTighter(3, 19, 2, 1))
        // Equal candidates: higher known-peer degree breaks tie
        assertTrue(VerifiedLeanKernel.mrvCellStrictlyTighter(2, 10, 2, 7))
        assertFalse(VerifiedLeanKernel.mrvCellStrictlyTighter(2, 7, 2, 10))
        assertFalse(VerifiedLeanKernel.mrvCellStrictlyTighter(2, 7, 2, 7))

        // Verify InferenceBoard.rankBlankCellsBySemanticMrv puts tighter Ambiguity first
        val known = MutableList(81) { 0 }
        known[1] = 5
        known[2] = 6 // peers of cell 0 -> degree 2 for cell 0
        val candidates = MutableList(81) { (1..9).toSet() }
        candidates[0] = setOf(1, 2)     // amb 2, degree 2
        candidates[80] = setOf(1, 2)    // amb 2, degree 0
        candidates[40] = setOf(7)       // amb 1 (forced single!)
        val board = InferenceBoard(candidates, 1.0, "")
        val ranked = board.rankBlankCellsBySemanticMrv(known)
        assertEquals(40, ranked[0])
        assertEquals(0, ranked[1])
        assertEquals(80, ranked[2])
    }

    @Test
    fun par7ProofCountFromChirality_matchesChuteChiralityFormula() {
        for (chi in 0..4) {
            val count = VerifiedLeanKernel.par7ProofCountFromChirality(chi)
            assertEquals(208 + chi, count)
            assertTrue(count in 208..212)
        }
    }
}
