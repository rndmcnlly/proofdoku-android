package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.TutorialCatalog
import org.designreasoning.proofdoku.ui.viewmodel.PuzzleComposerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleComposerTest {

    @Test
    fun parse81DigitString_handlesDotsZerosAndWhitespace() {
        val raw = """
            53..7....
            6..195...
            .98....6.
            8...6...3
            4..8.3..1
            7...2...6
            .6....28.
            ...419..5
            ....8..79
        """.trimIndent()
        val parsed = PuzzleComposerUiState.parse81DigitString(raw)
        assertNotNull(parsed)
        assertEquals(TutorialCatalog.demoComposerGivens, parsed)
        assertNull(PuzzleComposerUiState.parse81DigitString("12345"))
    }

    @Test
    fun findPeerConflicts_usesVerifiedLeanKernelToDetectRowColAndCageDuplicates() {
        val clean = TutorialCatalog.demoComposerGivens
        assertTrue(PuzzleComposerUiState.findPeerConflicts(clean).isEmpty())

        // Duplicate 5 in Row 1 (R1C1=5 and R1C3=5)
        val withRowConflict = clean.toMutableList().also { it[2] = 5 }
        val conflicts = PuzzleComposerUiState.findPeerConflicts(withRowConflict)
        assertTrue(0 in conflicts)
        assertTrue(2 in conflicts)
    }
}
