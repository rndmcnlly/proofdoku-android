package com.example.engine

enum class PuzzleDifficulty(val label: String, val badgeOrder: Int) {
    TUTORIAL("Tutorial", 0),
    EASY("Easy", 1),
    MEDIUM("Medium", 2),
    HARD("Hard", 3),
    CUSTOM("Custom", 4)
}

data class PuzzleDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val difficulty: PuzzleDifficulty,
    val givens: List<Int>
) {
    val blanksCount: Int get() = givens.count { it == 0 }
    val cluesCount: Int get() = givens.count { it in 1..9 }
}

object PuzzleCatalog {

    val puzzles: List<PuzzleDefinition> = listOf(
        // Authentic Tutorial 1 from rndmcnlly/proofdoku puzzle.js
        PuzzleDefinition(
            id = "tutorial_1",
            title = "Tutorial · First Proof",
            subtitle = "Prove the 2 missing cells by selecting minimal peer evidence.",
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
            )
        ),
        PuzzleDefinition(
            id = "tutorial_2",
            title = "Tutorial · Chain Logic",
            subtitle = "Practice chaining proved cells into new evidence.",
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
            )
        ),
        // Authentic Easy 1 from rndmcnlly/proofdoku puzzle.js
        PuzzleDefinition(
            id = "easy_1",
            title = "Easy I · Proofdoku Classic",
            subtitle = "Original Proofdoku opening board — 47 blanks.",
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
            )
        ),
        PuzzleDefinition(
            id = "easy_2",
            title = "Easy II · Symmetric Lattice",
            subtitle = "Clean single-cell and box-cross deductions.",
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
            )
        ),
        // Authentic Medium 1 from rndmcnlly/proofdoku puzzle.js
        PuzzleDefinition(
            id = "medium_1",
            title = "Medium I · Proofdoku Classic",
            subtitle = "Requires multi-cell inference chains and pointing logic.",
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
            )
        ),
        PuzzleDefinition(
            id = "medium_2",
            title = "Medium II · Meridian",
            subtitle = "Balanced constraints across central boxes.",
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
            )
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
            )
        ),
        PuzzleDefinition(
            id = "hard_2",
            title = "Hard II · Norvig Theorem",
            subtitle = "High-par deductions where every witness counts.",
            difficulty = PuzzleDifficulty.HARD,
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
            )
        )
    )

    fun byId(id: String): PuzzleDefinition? = puzzles.firstOrNull { it.id == id }

    fun parse81String(raw: String): List<Int>? {
        val cleaned = raw.filter { it in '0'..'9' || it == '.' }
        if (cleaned.length != 81) return null
        return cleaned.map { if (it == '.') 0 else it.digitToInt() }
    }
}
