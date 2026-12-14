package org.designreasoning.proofdoku.engine

import android.content.Context
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

enum class PuzzleDifficulty(val label: String, val badgeOrder: Int) {
    TUTORIAL("Tutorial", 0),
    EASY("Easy", 1),
    MEDIUM("Medium", 2),
    HARD("Hard", 3),
    MASTER("Master", 4),
    CUSTOM("Custom", 5)
}

data class PuzzleDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val difficulty: PuzzleDifficulty,
    val givens: List<Int>,
    val openingPar: Int? = null,
    val peakPar: Int? = null,
    val featuredPattern: ProofPatternClass? = null,
    val isRemixed: Boolean = false
) {
    val blanksCount: Int get() = givens.count { it == 0 }
    val cluesCount: Int get() = givens.count { it in 1..9 }

    val parRangeLabel: String?
        get() = when {
            openingPar == null && peakPar == null -> null
            openingPar != null && peakPar != null && openingPar != peakPar -> "Par $openingPar→$peakPar"
            else -> "Par ${peakPar ?: openingPar}"
        }
}

object PuzzleCatalog {

    private const val CORPUS_ASSET_PATH = "puzzles/graded_corpus.lzma"

    private val fallbackClassics: List<PuzzleDefinition> = listOf(
        // Authentic Tutorial 1 from rndmcnlly/proofdoku puzzle.js
        PuzzleDefinition(
            id = "tutorial_1",
            title = "Tutorial · First Proof",
            subtitle = "Prove the 3 missing cells by citing minimal peer Witnesses.",
            difficulty = PuzzleDifficulty.TUTORIAL,
            givens = listOf(
                1,4,0, 3,2,9, 6,8,5,
                0,8,9, 1,6,4, 2,7,3,
                6,3,2, 8,5,7, 4,1,9,
                2,7,8, 5,1,6, 9,3,4,
                4,9,5, 7,0,8, 1,6,2,
                3,1,6, 9,4,2, 7,5,8,
                9,5,3, 4,7,1, 8,2,6,
                8,2,1, 6,9,5, 3,4,7,
                7,6,4, 2,8,3, 5,9,1
            ),
            openingPar = 4,
            peakPar = 4,
            featuredPattern = ProofPatternClass.FOUR_BEAM_CROSS_HATCH
        ),
        PuzzleDefinition(
            id = "tutorial_2",
            title = "Tutorial · Chain Logic",
            subtitle = "Practice chaining proved cells into new Witnesses.",
            difficulty = PuzzleDifficulty.TUTORIAL,
            givens = listOf(
                1,4,7, 3,2,9, 6,8,5,
                5,8,9, 1,6,4, 2,7,3,
                6,3,2, 8,5,7, 4,1,9,
                2,7,8, 5,1,6, 9,0,4,
                4,9,5, 7,0,8, 1,6,2,
                3,1,6, 9,4,2, 7,5,8,
                9,0,3, 4,7,1, 8,2,6,
                8,2,1, 6,9,5, 3,0,7,
                7,6,4, 2,8,0, 5,9,1
            ),
            openingPar = 4,
            peakPar = 4,
            featuredPattern = ProofPatternClass.CAGE_SQUEEZE
        ),
        // Authentic Easy 1 from rndmcnlly/proofdoku puzzle.js
        PuzzleDefinition(
            id = "easy_1",
            title = "Easy I · Proofdoku Classic",
            subtitle = "Original Proofdoku opening board — 43 blanks.",
            difficulty = PuzzleDifficulty.EASY,
            givens = listOf(
                1,0,0, 3,2,9, 6,0,0,
                0,8,9, 1,6,0, 0,7,0,
                6,0,2, 0,0,0, 4,0,9,
                0,7,8, 0,1,6, 0,0,0,
                4,0,0, 7,0,0, 1,6,0,
                3,0,0, 0,0,0, 0,5,8,
                9,0,3, 0,0,1, 8,0,6,
                0,2,1, 0,9,0, 0,4,0,
                0,0,4, 2,8,3, 0,0,0
            ),
            openingPar = 4,
            peakPar = 6,
            featuredPattern = ProofPatternClass.CAGE_SQUEEZE
        ),
        PuzzleDefinition(
            id = "easy_2",
            title = "Easy II · Symmetric Lattice",
            subtitle = "Clean single-cell and Home Cage cross-hatch deductions.",
            difficulty = PuzzleDifficulty.EASY,
            givens = listOf(
                5,3,0, 0,7,0, 0,0,0,
                6,0,0, 1,9,5, 0,0,0,
                0,9,8, 0,0,0, 0,6,0,
                8,0,0, 0,6,0, 0,0,3,
                4,0,0, 8,0,3, 0,0,1,
                7,0,0, 0,2,0, 0,0,6,
                0,6,0, 0,0,0, 2,8,0,
                0,0,0, 4,1,9, 0,0,5,
                0,0,0, 0,8,0, 0,7,9
            ),
            openingPar = 4,
            peakPar = 5,
            featuredPattern = ProofPatternClass.CAGE_SQUEEZE
        ),
        // Authentic Medium 1 from rndmcnlly/proofdoku puzzle.js
        PuzzleDefinition(
            id = "medium_1",
            title = "Medium I · Proofdoku Classic",
            subtitle = "Requires multi-cell inference chains and Ghost Lock pointing logic.",
            difficulty = PuzzleDifficulty.MEDIUM,
            givens = listOf(
                0,0,0, 6,3,0, 0,8,0,
                1,8,0, 0,0,0, 2,0,0,
                0,0,0, 0,0,0, 9,7,0,
                7,1,0, 0,0,0, 8,4,0,
                0,0,5, 0,0,3, 0,0,0,
                0,0,0, 0,0,0, 0,2,5,
                0,4,1, 5,0,0, 0,0,0,
                2,9,0, 0,4,0, 0,1,0,
                0,0,0, 0,8,0, 0,0,0
            ),
            openingPar = 6,
            peakPar = 9,
            featuredPattern = ProofPatternClass.GHOST_LOCK
        ),
        PuzzleDefinition(
            id = "medium_2",
            title = "Medium II · Meridian",
            subtitle = "Balanced constraints across central Cages.",
            difficulty = PuzzleDifficulty.MEDIUM,
            givens = listOf(
                0,2,0, 6,0,8, 0,0,0,
                5,8,0, 0,0,9, 7,0,0,
                0,0,0, 0,4,0, 0,0,0,
                3,7,0, 0,0,0, 5,0,0,
                6,0,0, 0,0,0, 0,0,4,
                0,0,8, 0,0,0, 0,1,3,
                0,0,0, 0,2,0, 0,0,0,
                0,0,9, 8,0,0, 0,3,6,
                0,0,0, 3,0,6, 0,9,0
            ),
            openingPar = 4,
            peakPar = 15,
            featuredPattern = ProofPatternClass.DOMINO_CASCADE
        ),
        // Authentic Hard 1 from rndmcnlly/proofdoku puzzle.js
        PuzzleDefinition(
            id = "hard_1",
            title = "Hard I · Proofdoku Classic",
            subtitle = "Sparse givens demanding deep Clingo constraint chains.",
            difficulty = PuzzleDifficulty.HARD,
            givens = listOf(
                0,6,0, 0,0,0, 0,3,2,
                8,0,9, 0,0,0, 0,7,5,
                0,0,0, 6,0,0, 8,0,0,
                0,3,0, 2,0,0, 0,0,0,
                4,0,6, 0,1,0, 0,0,0,
                0,1,0, 4,0,7, 0,0,0,
                2,0,3, 0,7,0, 0,5,8,
                0,0,0, 3,0,0, 0,0,0,
                7,0,0, 0,0,0, 0,9,0
            ),
            openingPar = 4,
            peakPar = 14,
            featuredPattern = ProofPatternClass.DOMINO_CASCADE
        ),
        PuzzleDefinition(
            id = "hard_2",
            title = "Hard II · Norvig Theorem",
            subtitle = "17-clue minimal Sudoku where every Witness counts.",
            difficulty = PuzzleDifficulty.MASTER,
            givens = listOf(
                4,0,0, 0,0,0, 8,0,5,
                0,3,0, 0,0,0, 0,0,0,
                0,0,0, 7,0,0, 0,0,0,
                0,2,0, 0,0,0, 0,6,0,
                0,0,0, 0,8,0, 4,0,0,
                0,0,0, 0,1,0, 0,0,0,
                0,0,0, 6,0,3, 0,7,0,
                5,0,0, 2,0,0, 0,0,0,
                1,0,4, 0,0,0, 0,0,0
            ),
            openingPar = 4,
            peakPar = 17,
            featuredPattern = ProofPatternClass.DOMINO_CASCADE
        )
    )

    @Volatile
    private var loadedPuzzles: List<PuzzleDefinition> = fallbackClassics

    @Volatile
    private var corpusLoaded: Boolean = false

    val puzzles: List<PuzzleDefinition>
        get() = loadedPuzzles

    fun byId(id: String): PuzzleDefinition? = loadedPuzzles.firstOrNull { it.id == id }

    /**
     * Decodes the bundled Clingo-6-certified graded puzzle corpus from LZMA1 assets once.
     * Falls back cleanly to the 8 classic definitions if the asset is absent in isolated tests.
     */
    fun loadBundledCorpus(context: Context) {
        if (corpusLoaded) return
        synchronized(this) {
            if (corpusLoaded) return
            runCatching {
                val compressed = context.assets.open(CORPUS_ASSET_PATH).use { it.readBytes() }
                val decoded = loadFromLzmaBytes(compressed)
                if (decoded.isNotEmpty()) {
                    loadedPuzzles = decoded
                    corpusLoaded = true
                }
            }
        }
    }

    fun loadFromLzmaBytes(lzmaBytes: ByteArray): List<PuzzleDefinition> {
        val rawBytes = LzmaDecoder.decode(ByteArrayInputStream(lzmaBytes))
        val text = String(rawBytes, StandardCharsets.UTF_8)
        return parseCorpusTsv(text)
    }

    fun parseCorpusTsv(raw: String): List<PuzzleDefinition> {
        val patternEntries = ProofPatternClass.entries
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size < 8) return@mapNotNull null
                val id = parts[0]
                val title = parts[1]
                val subtitle = parts[2]
                val difficulty = runCatching { PuzzleDifficulty.valueOf(parts[3]) }.getOrNull()
                    ?: return@mapNotNull null
                val openingPar = parts[4].toIntOrNull()
                val peakPar = parts[5].toIntOrNull()
                val patternCode = parts[6].toIntOrNull()
                val featuredPattern = patternCode?.let { patternEntries.getOrNull(it) }
                val givens = parse81String(parts[7]) ?: return@mapNotNull null
                PuzzleDefinition(
                    id = id,
                    title = title,
                    subtitle = subtitle,
                    difficulty = difficulty,
                    givens = givens,
                    openingPar = openingPar,
                    peakPar = peakPar,
                    featuredPattern = featuredPattern
                )
            }
            .toList()
    }

    fun parse81String(raw: String): List<Int>? {
        val cleaned = raw.filter { it in '0'..'9' || it == '.' }
        if (cleaned.length != 81) return null
        return cleaned.map { if (it == '.') 0 else it.digitToInt() }
    }
}
