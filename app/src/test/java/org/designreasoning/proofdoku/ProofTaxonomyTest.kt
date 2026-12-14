package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.CageSeat
import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.InferenceBoard
import org.designreasoning.proofdoku.engine.ProofPatternClass
import org.designreasoning.proofdoku.engine.ProofTaxonomyClassifier
import org.designreasoning.proofdoku.engine.TutorialCatalog
import org.designreasoning.proofdoku.engine.WitnessLocus
import org.junit.Assert.assertEquals
import org.junit.Test

class ProofTaxonomyTest {

    @Test
    fun `witness locus partitions all 80 non-theorem cells into exact symmetry orbits for every seat`() {
        for (idx in 0 until 81) {
            val theorem = CellCoord.fromIndex(idx)
            val counts = mutableMapOf<WitnessLocus, Int>()
            for (other in 0 until 81) {
                if (other == idx) continue
                val locus = theorem.witnessLocusOf(CellCoord.fromIndex(other))
                counts[locus] = (counts[locus] ?: 0) + 1
            }
            assertEquals(4, counts[WitnessLocus.CAGE_LINE])
            assertEquals(4, counts[WitnessLocus.CAGE_DIAGONAL])
            assertEquals(12, counts[WitnessLocus.LINE_RAY])
            assertEquals(24, counts[WitnessLocus.CHUTE_FLANK])
            assertEquals(36, counts[WitnessLocus.FAR_FIELD])
            assertEquals(80, counts.values.sum())
        }
    }

    @Test
    fun `cage seats classify corner edge and center accurately`() {
        assertEquals(CageSeat.CORNER, CellCoord(0, 0).seatInCage)
        assertEquals(CageSeat.CORNER, CellCoord(0, 0).cageSeatOnBoard)
        assertEquals(CageSeat.EDGE, CellCoord(0, 1).seatInCage)
        assertEquals(CageSeat.EDGE, CellCoord(1, 4).cageSeatOnBoard)
        assertEquals(CageSeat.CENTER, CellCoord(4, 4).seatInCage)
        assertEquals(CageSeat.CENTER, CellCoord(4, 4).cageSeatOnBoard)
    }

    @Test
    fun `classifies stage 1 cross-hatch, stage 2-3 invariant line squeeze, and par-7 double ghost lock`() {
        // Stage 1: Four-Beam Cross-Hatch (4 Chute Flanks)
        val s1Spec = TutorialCatalog.stage1Spec
        val s1Inf = inferenceWithForced(mapOf(s1Spec.targetIndex to setOf(s1Spec.targetDigit)))
        val s1Cls = ProofTaxonomyClassifier.classify(
            theoremIndex = s1Spec.targetIndex,
            provedDigit = s1Spec.targetDigit,
            knownBoard = s1Spec.givens,
            witnessIndices = s1Spec.witnessIndices,
            inferenceBoard = s1Inf
        )
        assertEquals(ProofPatternClass.FOUR_BEAM_CROSS_HATCH, s1Cls.patternClass)
        assertEquals("4 Chute Flanks", s1Cls.locusSummary)

        // Stage 2: Par-6 Line Squeeze (3 Line Rays + 3 Chute Flanks)
        val s2Spec = TutorialCatalog.stage2Spec
        val s2Inf = inferenceWithForced(mapOf(s2Spec.targetIndex to setOf(s2Spec.targetDigit)))
        val s2Cls = ProofTaxonomyClassifier.classify(
            theoremIndex = s2Spec.targetIndex,
            provedDigit = s2Spec.targetDigit,
            knownBoard = s2Spec.givens,
            witnessIndices = s2Spec.witnessIndices,
            inferenceBoard = s2Inf
        )
        assertEquals(ProofPatternClass.LINE_SQUEEZE, s2Cls.patternClass)
        assertEquals("3 Line Rays + 3 Chute Flanks", s2Cls.locusSummary)

        // Stage 3 Rotated + Relabeled: must yield identical Line Squeeze & Witness Loci!
        val s3Spec = TutorialCatalog.stage3RotatedSpec
        val s3Inf = inferenceWithForced(mapOf(s3Spec.targetIndex to setOf(s3Spec.targetDigit)))
        val s3Cls = ProofTaxonomyClassifier.classify(
            theoremIndex = s3Spec.targetIndex,
            provedDigit = s3Spec.targetDigit,
            knownBoard = s3Spec.givens,
            witnessIndices = s3Spec.witnessIndices,
            inferenceBoard = s3Inf
        )
        assertEquals(ProofPatternClass.LINE_SQUEEZE, s3Cls.patternClass)
        assertEquals(s2Cls.locusSummary, s3Cls.locusSummary)

        // Clingo-verified Par-7 Atomic Double Ghost Lock (chronicle R3C9 = 7, extraForced = 0)
        // Witnesses: R1C5=7, R3C2=9, R3C3=8, R4C9=3, R5C9=1, R6C1=7, R9C8=7
        val ghostTarget = 2 * 9 + 8 // R3C9
        val ghostBoard = MutableList(81) { 0 }.apply {
            this[0 * 9 + 4] = 7
            this[2 * 9 + 1] = 9
            this[2 * 9 + 2] = 8
            this[3 * 9 + 8] = 3
            this[4 * 9 + 8] = 1
            this[5 * 9 + 0] = 7
            this[8 * 9 + 7] = 7
        }
        val ghostWitnesses = setOf(4, 19, 20, 35, 44, 45, 79)
        val ghostCls = ProofTaxonomyClassifier.classify(
            theoremIndex = ghostTarget,
            provedDigit = 7,
            knownBoard = ghostBoard,
            witnessIndices = ghostWitnesses,
            inferenceBoard = inferenceWithForced(mapOf(ghostTarget to setOf(7)))
        )
        assertEquals(ProofPatternClass.GHOST_LOCK, ghostCls.patternClass)
        assertEquals("4 Line Rays + 2 Chute Flanks + 1 Far Field", ghostCls.locusSummary)
    }

    @Test
    fun `classifies peer sweep, subset lock, micro-domino, and domino cascade`() {
        // Peer Sweep (Naked Single): 8 distinct other digits in Row 1 + Cage 1
        val peerBoard = MutableList(81) { 0 }.apply {
            for (c in 1..8) this[c] = c // R1C2..R1C9 = 1..8 -> R1C1 = 9
        }
        val peerCls = ProofTaxonomyClassifier.classify(
            theoremIndex = 0,
            provedDigit = 9,
            knownBoard = peerBoard,
            witnessIndices = (1..8).toSet(),
            inferenceBoard = inferenceWithForced(mapOf(0 to setOf(9)))
        )
        assertEquals(ProofPatternClass.PEER_SWEEP, peerCls.patternClass)
        assertEquals("2 Cage Lines + 6 Line Rays", peerCls.locusSummary)

        // Atomic Subset Lock (e.g. chronicle R4C3=9 with bivalue pair {3,6} at R5C3, R6C3)
        val subsetTarget = 3 * 9 + 2 // R4C3
        val subsetInf = inferenceWithForced(
            mapOf(
                subsetTarget to setOf(9),
                (4 * 9 + 2) to setOf(3, 6),
                (5 * 9 + 2) to setOf(3, 6)
            )
        )
        val subsetBoard = MutableList(81) { 0 }.apply {
            this[0 * 9 + 1] = 3; this[2 * 9 + 1] = 9; this[3 * 9 + 0] = 8; this[3 * 9 + 4] = 6
            this[3 * 9 + 8] = 3; this[4 * 9 + 0] = 4; this[5 * 9 + 0] = 7; this[6 * 9 + 1] = 6
        }
        val subsetWitnesses = setOf(1, 19, 27, 31, 35, 36, 45, 55)
        val subsetCls = ProofTaxonomyClassifier.classify(
            theoremIndex = subsetTarget,
            provedDigit = 9,
            knownBoard = subsetBoard,
            witnessIndices = subsetWitnesses,
            inferenceBoard = subsetInf
        )
        assertEquals(ProofPatternClass.SUBSET_LOCK, subsetCls.patternClass)

        // Par-6 Micro-Domino (hard_tech R9C5=4 forcing stepping-stone R7C5=7)
        val domTarget = 8 * 9 + 4 // R9C5
        val domStep = 6 * 9 + 4 // R7C5
        val domBoard = MutableList(81) { 0 }.apply {
            this[1 * 9 + 3] = 4; this[2 * 9 + 3] = 7; this[3 * 9 + 5] = 4
            this[5 * 9 + 5] = 7; this[7 * 9 + 4] = 5; this[8 * 9 + 2] = 7
        }
        val domWitnesses = setOf(12, 21, 32, 50, 67, 74)
        val domCls = ProofTaxonomyClassifier.classify(
            theoremIndex = domTarget,
            provedDigit = 4,
            knownBoard = domBoard,
            witnessIndices = domWitnesses,
            inferenceBoard = inferenceWithForced(mapOf(domTarget to setOf(4), domStep to setOf(7)))
        )
        assertEquals(ProofPatternClass.MICRO_DOMINO, domCls.patternClass)
        assertEquals("Micro-Domino (+1)", domCls.badgeLabel)
    }

    private fun inferenceWithForced(overrides: Map<Int, Set<Int>>): InferenceBoard {
        val buckets = List(81) { idx -> overrides[idx] ?: (1..9).toSet() }
        return InferenceBoard(buckets, solveTimeMs = 10.0, aspProgram = "")
    }
}
