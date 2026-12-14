package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.TutorialCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class TutorialPipelineTest {

    @Test
    fun `tutorial board specs have valid dimensions and witness counts`() {
        assertEquals(81, TutorialCatalog.stage1Spec.givens.size)
        assertEquals(4, TutorialCatalog.stage1Spec.witnessIndices.size)
        assertEquals(81, TutorialCatalog.stage2Spec.givens.size)
        assertEquals(6, TutorialCatalog.stage2Spec.witnessIndices.size)
        assertEquals(6, TutorialCatalog.stage3RotatedSpec.witnessIndices.size)
        assertEquals(6, TutorialCatalog.stage3NewPuzzleSpec.witnessIndices.size)
        assertEquals(30, TutorialCatalog.demoComposerGivens.count { it in 1..9 })
    }
}
