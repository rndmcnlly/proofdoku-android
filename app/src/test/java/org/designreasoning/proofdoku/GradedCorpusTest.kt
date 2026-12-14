package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.ProofPatternClass
import org.designreasoning.proofdoku.engine.PuzzleCatalog
import org.designreasoning.proofdoku.engine.PuzzleDifficulty
import org.designreasoning.proofdoku.engine.SudokuAutomorphism
import org.designreasoning.proofdoku.engine.VerifiedLeanKernel
import org.designreasoning.proofdoku.engine.WitnessLocus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class GradedCorpusTest {

    private fun resolveCorpusAsset(): File {
        val candidates = listOf(
            File("src/main/assets/puzzles/graded_corpus.lzma"),
            File("app/src/main/assets/puzzles/graded_corpus.lzma")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("graded_corpus.lzma not found from cwd=${File(".").absolutePath}")
    }

    private fun hasPeerConflict(board: List<Int>): Boolean {
        for (i in 0 until 81) {
            val d = board[i]
            if (d == 0) continue
            val r1 = i / 9
            val c1 = i % 9
            for (j in i + 1 until 81) {
                if (board[j] == d && VerifiedLeanKernel.isPeer(r1, c1, j / 9, j % 9)) {
                    return true
                }
            }
        }
        return false
    }

    @Test
    fun bundledLzmaCorpusDecodesWithFullTierAndPatternCoverage() {
        val file = resolveCorpusAsset()
        assertTrue("Compressed corpus should stay ultra-compact (< 12 KB)", file.length() in 1000L..12000L)

        val puzzles = PuzzleCatalog.loadFromLzmaBytes(file.readBytes())
        assertTrue("Expected at least 32 graded puzzles, got ${puzzles.size}", puzzles.size >= 32)

        // Unique IDs and unique 81-cell givens
        assertEquals(puzzles.size, puzzles.map { it.id }.toSet().size)
        assertEquals(puzzles.size, puzzles.map { it.givens.joinToString("") }.toSet().size)

        // Every classic puzzle ID must remain present
        listOf("tutorial_1", "tutorial_2", "easy_1", "easy_2", "medium_1", "medium_2", "hard_1", "hard_2").forEach { id ->
            assertNotNull("Missing classic id $id in corpus", puzzles.firstOrNull { it.id == id })
        }

        // All 5 built-in tiers represented
        val tiers = puzzles.map { it.difficulty }.toSet()
        for (expected in listOf(
            PuzzleDifficulty.TUTORIAL,
            PuzzleDifficulty.EASY,
            PuzzleDifficulty.MEDIUM,
            PuzzleDifficulty.HARD,
            PuzzleDifficulty.MASTER
        )) {
            assertTrue("Missing difficulty tier $expected", expected in tiers)
        }

        // All 8 ProofPatternClass categories represented
        val featuredPatterns = puzzles.mapNotNull { it.featuredPattern }.toSet()
        for (pattern in ProofPatternClass.entries) {
            assertTrue("Missing featured pattern $pattern in graded corpus", pattern in featuredPatterns)
        }

        // Every puzzle has valid 81-cell givens, zero peer conflicts, and valid Par bounds
        for (p in puzzles) {
            assertEquals("Board size for ${p.id}", 81, p.givens.size)
            assertTrue("Digits in 0..9 for ${p.id}", p.givens.all { it in 0..9 })
            assertTrue("At least 17 clues (McGuire theorem) for ${p.id}", p.cluesCount >= 17)
            assertTrue("At least 1 blank for ${p.id}", p.blanksCount >= 1)
            assertFalse("Peer conflict in ${p.id}", hasPeerConflict(p.givens))
            val open = requireNotNull(p.openingPar) { "Missing openingPar on ${p.id}" }
            val peak = requireNotNull(p.peakPar) { "Missing peakPar on ${p.id}" }
            assertTrue("Global Par floor >= 4 violated on ${p.id}: open=$open", open >= 4)
            assertTrue("peakPar >= openingPar violated on ${p.id}: $open..$peak", peak >= open)
        }
    }

    @Test
    fun sudokuAutomorphismPreservesBijectionPeersLociAndBoardValidity() {
        val rng = Random(20261212)
        val corpus = PuzzleCatalog.loadFromLzmaBytes(resolveCorpusAsset().readBytes())

        repeat(20) {
            val auto = SudokuAutomorphism.random(rng)

            // Bijection on 0..80
            val mappedIndices = (0 until 81).map { auto.transformIndex(it) }.toSet()
            assertEquals(81, mappedIndices.size)

            // Bijection on 1..9 fixing 0
            assertEquals(0, auto.transformDigit(0))
            val mappedDigits = (1..9).map { auto.transformDigit(it) }.toSet()
            assertEquals((1..9).toSet(), mappedDigits)

            // Peer relation invariance
            for (a in 0 until 81) {
                val ma = auto.transformIndex(a)
                for (b in a + 1 until 81) {
                    val mb = auto.transformIndex(b)
                    assertEquals(
                        "Peer invariance failed for ($a,$b)",
                        VerifiedLeanKernel.isPeer(a / 9, a % 9, b / 9, b % 9),
                        VerifiedLeanKernel.isPeer(ma / 9, ma % 9, mb / 9, mb % 9)
                    )
                }
            }

            // WitnessLocus invariance relative to arbitrary Theorem cell
            val theorem = rng.nextInt(81)
            val mTheorem = auto.transformIndex(theorem)
            val orbitCounts = mutableMapOf<WitnessLocus, Int>()
            for (w in 0 until 81) {
                if (w == theorem) continue
                val mw = auto.transformIndex(w)
                val locusBefore = VerifiedLeanKernel.witnessLocusCode(theorem / 9, theorem % 9, w / 9, w % 9)
                val locusAfter = VerifiedLeanKernel.witnessLocusCode(mTheorem / 9, mTheorem % 9, mw / 9, mw % 9)
                assertEquals("WitnessLocus orbit must be invariant under automorphism", locusBefore, locusAfter)
                val locus = WitnessLocus.entries[locusAfter]
                orbitCounts[locus] = (orbitCounts[locus] ?: 0) + 1
            }
            assertEquals(4, orbitCounts[WitnessLocus.CAGE_LINE])
            assertEquals(4, orbitCounts[WitnessLocus.CAGE_DIAGONAL])
            assertEquals(12, orbitCounts[WitnessLocus.LINE_RAY])
            assertEquals(24, orbitCounts[WitnessLocus.CHUTE_FLANK])
            assertEquals(36, orbitCounts[WitnessLocus.FAR_FIELD])
        }

        // Remixing every puzzle in the corpus preserves clue count and conflict-freedom
        val auto = SudokuAutomorphism.random(rng)
        for (p in corpus) {
            val remixed = auto.transformBoard(p.givens)
            assertEquals(p.cluesCount, remixed.count { it in 1..9 })
            assertFalse("Remixed board ${p.id} has peer conflict", hasPeerConflict(remixed))
        }
    }
}
