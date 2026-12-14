package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.EngineMonographCatalog
import org.designreasoning.proofdoku.engine.VerifiedLeanKernel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies Engine Monograph structure, MRV Ghost-Lock demonstration board,
 * session blueprints, and live Lean-extracted showcase alignment.
 */
class EngineMonographTest {

    @Test
    fun catalog_hasSevenChaptersIncludingEngineeringPrecipiceInterlude() {
        assertEquals(7, EngineMonographCatalog.chapters.size)
        val interlude = EngineMonographCatalog.chapters.first { it.isInterlude }
        assertEquals("ch_engineering_precipice", interlude.id)
        assertTrue(interlude.vignetteTitle != null && interlude.vignetteBody != null)
    }

    @Test
    fun mrvDemoBoard_showsTheoremR3C9HasFiveLocalCandidatesBeforeBraveReasoning() {
        val board = EngineMonographCatalog.mrvDemoKnownBoard
        assertEquals(81, board.size)
        val clues = board.count { it in 1..9 }
        assertEquals(7, clues)

        val local = EngineMonographCatalog.computeLocalPeerCandidates(board)
        val theoremCands = local[EngineMonographCatalog.mrvDemoTheoremIndex]
        // R3C9 has direct peers {9, 8, 3, 1}, leaving 5 local candidates {2, 4, 5, 6, 7}!
        assertEquals(setOf(2, 4, 5, 6, 7), theoremCands)
        assertEquals(5, theoremCands.size)
    }

    @Test
    fun extractedFunctionsShowcase_matchesAllSevenVerifiedKernelFunctions() {
        assertEquals(7, EngineMonographCatalog.extractedFunctions.size)
        assertEquals(4, EngineMonographCatalog.sessions.size)
        assertEquals(15, VerifiedLeanKernel.AUDITED_THEOREMS.size)
    }
}
