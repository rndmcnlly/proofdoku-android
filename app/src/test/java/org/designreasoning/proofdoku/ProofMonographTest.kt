package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.CellCoord
import org.designreasoning.proofdoku.engine.ProofMonographCatalog
import org.designreasoning.proofdoku.engine.PuzzleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProofMonographTest {

    @Test
    fun allEightChaptersAreSequentiallyNumberedAndRichlyPopulated() {
        val chapters = ProofMonographCatalog.chapters
        assertEquals(8, chapters.size)
        chapters.forEachIndexed { idx, ch ->
            assertEquals(idx + 1, ch.number)
            assertTrue("Chapter ${ch.number} opening prose", ch.openingProse.isNotEmpty())
            assertTrue("Chapter ${ch.number} theorems", ch.theorems.isNotEmpty())
            assertTrue("Chapter ${ch.number} takeaway", ch.keyTakeaway.isNotBlank())
        }
        val interlude = chapters[3]
        assertTrue("Chapter IV must be marked as interlude", interlude.isInterlude)
        assertNotNull("Chapter IV must carry the Precipice Vignette", interlude.vignette)
        assertTrue("Precipice Vignette must have paragraphs", interlude.vignette!!.paragraphs.size >= 2)
    }

    @Test
    fun allInteractivePlatesHaveValidCoordinatesZeroConflictsAndExactPar() {
        val allPlates = ProofMonographCatalog.chapters.flatMap { it.plates }
        assertEquals(11, allPlates.size)

        for (plate in allPlates) {
            assertEquals("Plate ${plate.id} Par matches witness count", plate.par, plate.witnesses.size)
            assertTrue("Plate ${plate.id} theorem index valid", plate.theoremIndex in 0..80)
            assertTrue("Plate ${plate.id} theorem digit valid", plate.theoremDigit in 1..9)
            assertFalse(
                "Plate ${plate.id} theorem must not overlap a witness",
                plate.theoremIndex in plate.witnesses
            )

            // Verify no direct Sudoku conflicts among Witnesses + Theorem
            val combined = plate.witnesses + (plate.theoremIndex to plate.theoremDigit)
            val entries = combined.entries.toList()
            for (i in entries.indices) {
                val (idxA, digA) = entries[i]
                assertTrue("Valid witness index $idxA", idxA in 0..80)
                assertTrue("Valid witness digit $digA", digA in 1..9)
                val cA = CellCoord.fromIndex(idxA)
                for (j in i + 1 until entries.size) {
                    val (idxB, digB) = entries[j]
                    if (digA == digB) {
                        val cB = CellCoord.fromIndex(idxB)
                        val clash = cA.row == cB.row || cA.col == cB.col || cA.cage == cB.cage
                        assertFalse(
                            "Plate ${plate.id} has duplicate digit $digA at ${cA.label} and ${cB.label}",
                            clash
                        )
                    }
                }
            }
        }
    }

    @Test
    fun benchmarkProfilesHaveValid81CharGridsAndMatchingClueCounts() {
        val benchmarks = ProofMonographCatalog.benchmarks
        assertEquals(5, benchmarks.size)

        for (bm in benchmarks) {
            assertEquals("${bm.id} grid length", 81, bm.gridString.length)
            val grid = bm.toGridList()
            assertEquals("${bm.id} clues count", bm.cluesCount, grid.count { it != 0 })
            assertEquals("${bm.id} blanks count", bm.blanksCount, grid.count { it == 0 })
            assertEquals("${bm.id} histogram total equals blanks", bm.blanksCount, bm.coreHistogram.sumOf { it.second })
            bm.playablePuzzleId?.let { id ->
                assertNotNull("Playable puzzle $id must exist in PuzzleCatalog", PuzzleCatalog.byId(id))
            }
        }
    }

    @Test
    fun horizonDataPointsRespectUnavoidableSetResidualBound() {
        for (pt in ProofMonographCatalog.horizonDataPoints) {
            if (pt.par <= 16) {
                assertTrue(
                    "Par ${pt.par} (${pt.label}) must satisfy extraForced <= 76 - par",
                    pt.extraForced <= 76 - pt.par
                )
                assertFalse("Par <= 16 cannot be Global Collapse", pt.isGlobalCollapse)
            } else {
                assertTrue(
                    "Par ${pt.par} (${pt.label}) must satisfy extraForced <= 80 - par",
                    pt.extraForced <= 80 - pt.par
                )
            }
        }
    }
}
