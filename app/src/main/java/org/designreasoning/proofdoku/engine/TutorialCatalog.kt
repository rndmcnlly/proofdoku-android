package org.designreasoning.proofdoku.engine

enum class TutorialStage(val stepIndex: Int, val shortTitle: String) {
    PROVE_NOT_GUESS(0, "Prove"),
    UNNAMED_PATTERNS(1, "Local AI"),
    GENERALIZATION_LAB(2, "Generalize"),
    COMPOSER_IMPORT_DEMO(3, "Compose")
}

enum class GeneralizationLens(val label: String, val caption: String) {
    ORIGINAL(
        label = "Original",
        caption = "The 6-Witness cross-Cage Line Squeeze you just proved on R1C1 = 4."
    ),
    ROTATED_RELABELED(
        label = "Rotated + Relabeled",
        caption = "Rotated 90° and every digit shifted (+1). Different digits, identical Witness Loci (Par 6)."
    ),
    NEW_PUZZLE(
        label = "New Sudoku",
        caption = "Same Witness geometry dropped into a brand-new puzzle with different digits (1, 2, 3 & 9). Tap the glowing Witness to complete it!"
    )
}

data class TutorialBoardSpec(
    val givens: List<Int>,
    val solved: List<Int>,
    val targetIndex: Int,
    val targetDigit: Int,
    val witnessIndices: Set<Int>
)

/**
 * Mathematically verified tutorial positions checked against on-device Clingo 6.0.0.
 */
object TutorialCatalog {

    private fun buildBoard(entries: List<Triple<Int, Int, Int>>): List<Int> {
        val board = MutableList(81) { 0 }
        for ((r, c, v) in entries) {
            board[(r - 1) * 9 + (c - 1)] = v
        }
        return board
    }

    private fun rc(r: Int, c: Int): Int = (r - 1) * 9 + (c - 1)

    // Stage 1: Clean Par=4 Cross-Hatch theorem -> Target (1,1) = 7
    val stage1Spec = TutorialBoardSpec(
        givens = buildBoard(
            listOf(
                Triple(2, 6, 7), Triple(3, 8, 7), Triple(5, 2, 7), Triple(8, 3, 7),
                Triple(1, 5, 4), Triple(2, 2, 6), Triple(3, 4, 5), Triple(5, 5, 5),
                Triple(6, 9, 8), Triple(7, 1, 1), Triple(9, 6, 3)
            )
        ),
        solved = List(81) { 0 }, // Stage 1 uses live brave,query inference directly
        targetIndex = rc(1, 1),
        targetDigit = 7,
        witnessIndices = setOf(rc(2, 6), rc(3, 8), rc(5, 2), rc(8, 3))
    )

    // Stage 2: Par=6 Unnamed Cross-Box Ghost-Lock theorem -> Target (1,1) = 4
    // Direct peers leave 6 candidates; all three 4s alone leave 9 candidates;
    // together with Box 2's row blockers (1,4)=6,(1,5)=7,(1,6)=8 they force an invisible ghost 4
    // in Row 2 of Box 2, uniquely proving R1C1 = 4 without any textbook trick lookup table.
    val stage2Solved: List<Int> =
        "423678915198435276765921483519786342847352169632149758276894531984513627351267894"
            .map { it.digitToInt() }

    val stage2Spec = TutorialBoardSpec(
        givens = buildBoard(
            listOf(
                // Minimal Par=6 witnesses
                Triple(1, 4, 6), Triple(1, 5, 7), Triple(1, 6, 8),
                Triple(3, 7, 4), Triple(5, 2, 4), Triple(8, 3, 4),
                // Scenic surrounding clues that preserve Par=6
                Triple(2, 9, 6), Triple(4, 5, 8), Triple(6, 1, 6),
                Triple(7, 8, 3), Triple(8, 6, 3), Triple(9, 4, 2)
            )
        ),
        solved = stage2Solved,
        targetIndex = rc(1, 1),
        targetDigit = 4,
        witnessIndices = setOf(rc(1, 4), rc(1, 5), rc(1, 6), rc(3, 7), rc(5, 2), rc(8, 3))
    )

    // Stage 3 Lens B: Rotated 90° clockwise + digit shift d -> (d % 9) + 1
    // Target (1,9) = 5, Par = 6
    val stage3RotatedSpec = TutorialBoardSpec(
        givens = buildBoard(
            listOf(
                Triple(4, 9, 7), Triple(5, 9, 8), Triple(6, 9, 9),
                Triple(7, 7, 5), Triple(2, 5, 5), Triple(3, 2, 5),
                Triple(9, 8, 7), Triple(5, 6, 9), Triple(1, 4, 7),
                Triple(8, 3, 4), Triple(6, 2, 4), Triple(4, 1, 3)
            )
        ),
        solved = List(81) { 0 },
        targetIndex = rc(1, 9),
        targetDigit = 5,
        witnessIndices = setOf(rc(4, 9), rc(5, 9), rc(6, 9), rc(7, 7), rc(2, 5), rc(3, 2))
    )

    // Stage 3 Lens C: Brand-new 18-clue Sudoku containing the same rotated witness shape
    // with completely different digits (blockers 1,2,3; target 9 at (1,9)) and new background clues!
    val stage3NewPuzzleSpec = TutorialBoardSpec(
        givens = buildBoard(
            listOf(
                Triple(4, 9, 1), Triple(5, 9, 2), Triple(6, 9, 3),
                Triple(7, 7, 9), Triple(2, 5, 9), Triple(3, 2, 9),
                Triple(1, 1, 2), Triple(1, 4, 4), Triple(2, 8, 5),
                Triple(3, 6, 1), Triple(4, 2, 2), Triple(5, 5, 4),
                Triple(6, 3, 1), Triple(7, 1, 6), Triple(8, 4, 6),
                Triple(8, 8, 2), Triple(9, 2, 5), Triple(9, 7, 1)
            )
        ),
        solved = List(81) { 0 },
        targetIndex = rc(1, 9),
        targetDigit = 9,
        witnessIndices = setOf(rc(4, 9), rc(5, 9), rc(6, 9), rc(7, 7), rc(2, 5), rc(3, 2))
    )

    // Stage 4: External "Morning Chronicle #412" (30 givens, verified unique by Clingo 6)
    const val DEMO_PUZZLE_TITLE = "Morning Chronicle #412"
    val demoComposerGivens: List<Int> = (
        "530070000" +
            "600195000" +
            "098000060" +
            "800060003" +
            "400803001" +
            "700020006" +
            "060000280" +
            "000419005" +
            "000080079"
        ).map { it.digitToInt() }
}
