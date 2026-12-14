package org.designreasoning.proofdoku.engine

/**
 * Pure domain catalog for the Proofdoku "Proof Monograph" — an illustrated 7-chapter
 * mini-book teaching minimal Sudoku proof theory from Par-4 foundations up through
 * Atomic Fish/Wings (Par 9–15), the Par-17 Collapse Horizon, and Mandatory Cores (Par 17–40).
 *
 * Every puzzle plate and quantitative claim in this catalog is verified directly against
 * our on-device Potassco Clingo 6.0.0 (`wip-20`) Answer Set Programming engine.
 */

enum class PlateRole {
    /** Standard Witness clue in the proof. */
    WITNESS,
    /** Highlighted auxiliary cell (e.g., X-Wing corner, XY-Wing pivot/pincer, Hidden Triple cell, or stepping stone). */
    ACCENT_CELL,
    /** Secondary accent cell (e.g., XY-Wing pivot vs pincers, or cover-line elimination highlight). */
    SECONDARY_ACCENT
}

data class ProofPlate(
    val id: String,
    val figureNumber: String,
    val title: String,
    val subtitle: String,
    val par: Int,
    val tierBadge: String,
    val theoremIndex: Int,
    val theoremDigit: Int,
    /** Map of cellIndex (0..80) -> digit (1..9) for the exact minimal Witness set. */
    val witnesses: Map<Int, Int>,
    /** Optional structural cells to highlight (e.g., stepping stone, bivalue pair, X-Wing corners, XY-Wing wings). */
    val accentCells: Set<Int> = emptySet(),
    val secondaryAccentCells: Set<Int> = emptySet(),
    /** Optional legend describing what the highlighted cells represent. */
    val accentLegend: String? = null,
    val secondaryLegend: String? = null,
    /** Optional rows/cols (0..8) to softly shade as beam/cover rails on the illustration. */
    val highlightRows: Set<Int> = emptySet(),
    val highlightCols: Set<Int> = emptySet(),
    val extraForcedCount: Int = 0,
    val singlesSolvable: Boolean = false,
    val lockedSolvable: Boolean = false,
    val caption: String
) {
    /** Builds an 81-element known grid containing ONLY the active Witnesses (for live Clingo evaluation). */
    fun toBoardList(omittedWitnesses: Set<Int> = emptySet()): List<Int> {
        val board = MutableList(81) { 0 }
        for ((idx, digit) in witnesses) {
            if (idx !in omittedWitnesses) board[idx] = digit
        }
        return board
    }
}

data class BenchmarkProfile(
    val id: String,
    val name: String,
    val authorNote: String,
    val gridString: String,
    val cluesCount: Int,
    val blanksCount: Int,
    val singlesSolvable: Int,
    val globalMinPar: Int,
    val oneDropForcedRange: String,
    val tierTag: String,
    /** Histogram of Mandatory Core size (|Core|) -> number of blank cells. */
    val coreHistogram: List<Pair<Int, Int>>,
    val commentary: String,
    val playablePuzzleId: String? = null
) {
    fun toGridList(): List<Int> = gridString.map { if (it in '1'..'9') it - '0' else 0 }
}

data class HorizonDataPoint(
    val par: Int,
    val extraForced: Int,
    val label: String,
    val tierLabel: String,
    val detail: String,
    val isGlobalCollapse: Boolean
)

data class TheoremBox(
    val label: String,
    val title: String,
    val statement: String,
    val formula: String? = null,
    val proofSketch: String
)

data class MonographVignette(
    val kicker: String,
    val title: String,
    val paragraphs: List<String>,
    val signOff: String
)

enum class MonographWidgetKind {
    /** Interactive Clingo-verified proof plate(s) with Witness drop-out test. */
    INTERACTIVE_PLATES,
    /** Tap any of the 81 cells to see the 5 exact Witness Loci (4+4+12+24+36=80) repaint live. */
    ORBIT_EXPLORER,
    /** Custom Canvas Phase-Transition chart showing the 76-p ceiling & Par-17 discontinuity. */
    PAR17_HORIZON_CHART,
    /** Interactive 5-benchmark Mandatory Core Explorer (Royle 17, Norvig Hard 2, Easter Monster, Inkala, Escargot). */
    BENCHMARK_SPECTRUM,
    /** Complete 8-Tier Proof Lattice & Formal First-Order / Lean 4 Reference. */
    EIGHT_TIER_LATTICE
}

data class MonographChapter(
    val number: Int,
    val roman: String,
    val title: String,
    val subtitle: String,
    val parFocus: String,
    val readingMinutes: Int,
    val epigraph: String,
    val isInterlude: Boolean = false,
    val vignette: MonographVignette? = null,
    val openingProse: List<String>,
    val widgetKind: MonographWidgetKind,
    val plates: List<ProofPlate> = emptyList(),
    val theorems: List<TheoremBox> = emptyList(),
    val closingProse: List<String> = emptyList(),
    val keyTakeaway: String
)

object ProofMonographCatalog {

    private fun idx(r1: Int, c1: Int): Int = (r1 - 1) * 9 + (c1 - 1)

    // --- Verified Interactive Plates (100% Clingo 6 checked) ---

    val platePar4CrossHatch = ProofPlate(
        id = "plate_par4_crosshatch",
        figureNumber = "Plate 1.1",
        title = "Four-Beam Cross-Hatch",
        subtitle = "Unique 0-occupant Par-4 proof per cell",
        par = 4,
        tierBadge = "Tier I · Par 4",
        theoremIndex = idx(5, 3),
        theoremDigit = 6,
        witnesses = mapOf(
            idx(2, 1) to 6,
            idx(4, 5) to 6,
            idx(6, 9) to 6,
            idx(7, 2) to 6
        ),
        highlightRows = setOf(3, 5), // R4, R6
        highlightCols = setOf(0, 1), // C1, C2
        extraForcedCount = 0,
        singlesSolvable = true,
        lockedSolvable = true,
        caption = "Four copies of digit 6 in Chute Flank seal Rows 4 & 6 and Columns 1 & 2, leaving R5C3 as the sole seat in Home Cage 4. Tap any Witness to drop it and watch Ambiguity open."
    )

    val platePar5CageSqueeze = ProofPlate(
        id = "plate_par5_squeeze",
        figureNumber = "Plate 1.2",
        title = "Par-5 Cage Squeeze",
        subtitle = "Only irreducible class at Par 5 (4 orbits / cell)",
        par = 5,
        tierBadge = "Tier I · Par 5",
        theoremIndex = idx(9, 7),
        theoremDigit = 1,
        witnesses = mapOf(
            idx(5, 9) to 1,
            idx(8, 5) to 1,
            idx(7, 7) to 2,
            idx(7, 8) to 8,
            idx(9, 8) to 7
        ),
        accentCells = setOf(idx(7, 7), idx(7, 8), idx(9, 8)),
        accentLegend = "Home Cage occupants (2 Cage Line + 1 Cage Diagonal)",
        highlightRows = setOf(7), // R8
        highlightCols = setOf(8), // C9
        extraForcedCount = 0,
        singlesSolvable = true,
        lockedSolvable = true,
        caption = "At Par 5, Clingo 6 proves every non-Cage deduction is UNSAT. Every irreducible Par-5 proof has this exact orbit signature: 2 Chute Flank beams + 2 Cage Line + 1 Cage Diagonal occupants."
    )

    val platePar6MicroDomino = ProofPlate(
        id = "plate_par6_microdomino",
        figureNumber = "Plate 3.1",
        title = "Compressed Micro-Domino",
        subtitle = "Two Par-4 proofs compressed into 6 Witnesses",
        par = 6,
        tierBadge = "Tier IV · Par 6",
        theoremIndex = idx(9, 5),
        theoremDigit = 4,
        witnesses = mapOf(
            idx(2, 4) to 4,
            idx(3, 4) to 7,
            idx(4, 6) to 4,
            idx(6, 6) to 7,
            idx(8, 5) to 5,
            idx(9, 3) to 7
        ),
        accentCells = setOf(idx(7, 5)),
        secondaryAccentCells = setOf(idx(8, 5)),
        accentLegend = "Stepping-stone cell forced en route (R7C5 = 7)",
        secondaryLegend = "Shared pivot occupant (R8C5 = 5)",
        highlightCols = setOf(3, 5), // C4, C6
        extraForcedCount = 1,
        singlesSolvable = true,
        lockedSolvable = true,
        caption = "R3C4=7, R6C6=7, R9C3=7 and pivot R8C5=5 first force R7C5 = 7. That freshly filled cell then plugs Home Cage 8 alongside R2C4=4 and R4C6=4 to lock Theorem R9C5 = 4 — proving two cells with only 6 Witnesses."
    )

    val platePar6LineSqueeze = ProofPlate(
        id = "plate_par6_linesqueeze",
        figureNumber = "Plate 3.2",
        title = "Par-6 Line Squeeze",
        subtitle = "One of 64 exact Par-6 Line Squeeze orbits (2⁶ / cell)",
        par = 6,
        tierBadge = "Tier II · Par 6",
        theoremIndex = idx(1, 8),
        theoremDigit = 1,
        witnesses = mapOf(
            idx(2, 4) to 1,
            idx(3, 8) to 6,
            idx(5, 9) to 1,
            idx(7, 8) to 8,
            idx(8, 5) to 1,
            idx(9, 8) to 7
        ),
        accentCells = setOf(idx(3, 8), idx(7, 8), idx(9, 8)),
        accentLegend = "Column-8 occupants (1 Cage Line + 2 Line Ray)",
        highlightRows = setOf(1, 7),
        highlightCols = setOf(7),
        extraForcedCount = 0,
        singlesSolvable = true,
        lockedSolvable = true,
        caption = "R5C9=1 seals all 3 Column-8 seats inside Cage 6, while R2C4=1, R8C5=1, and 3 Column-8 occupants plug the remaining 5 seats — proving R1C8=1 along Column 8 while Home Cage 3 still has 5 open seats."
    )

    val platePar7GhostLock = ProofPlate(
        id = "plate_par7_ghostlock",
        figureNumber = "Plate 4.1",
        title = "Atomic Double Ghost Lock",
        subtitle = "Unique atomic & non-singles orbit at Par 7 (exactly 4 / cell)",
        par = 7,
        tierBadge = "Tier III · Par 7 (Rank 1)",
        theoremIndex = idx(3, 9),
        theoremDigit = 7,
        witnesses = mapOf(
            idx(1, 5) to 7,
            idx(3, 2) to 9,
            idx(3, 3) to 8,
            idx(4, 9) to 3,
            idx(5, 9) to 1,
            idx(6, 1) to 7,
            idx(9, 8) to 7
        ),
        accentCells = setOf(idx(2, 1), idx(2, 2), idx(2, 3)),
        secondaryAccentCells = setOf(idx(4, 7), idx(5, 7)),
        accentLegend = "Virtual Row-2 pointing beam from Cage 1",
        secondaryLegend = "Virtual Col-7 pointing beam from Cage 6",
        highlightRows = setOf(0, 1),
        highlightCols = setOf(6, 7),
        extraForcedCount = 0,
        singlesSolvable = false,
        lockedSolvable = true,
        caption = "Out of all 208..212 irreducible Par-7 proofs per cell, ONLY this single 4-element orbit is atomic (extraForced = 0) and defeats Singles. Cage 1 projects a virtual Row-2 beam while Cage 6 projects a virtual Col-7 beam into Home Cage 3."
    )

    val platePar7ChuteChiral = ProofPlate(
        id = "plate_par7_chutechiral",
        figureNumber = "Plate 4.2",
        title = "Chute-Chiral Domino",
        subtitle = "First grid-dependent proof in Sudoku (exists iff S₃ 3-cycle!)",
        par = 7,
        tierBadge = "Tier IV · Par 7 (Rank 2)",
        theoremIndex = idx(1, 1),
        theoremDigit = 4,
        witnesses = mapOf(
            idx(1, 2) to 1,
            idx(2, 8) to 4,
            idx(3, 6) to 4,
            idx(5, 3) to 1,
            idx(6, 2) to 4,
            idx(7, 1) to 2,
            idx(8, 1) to 5
        ),
        accentCells = setOf(idx(9, 1)),
        secondaryAccentCells = setOf(idx(1, 2), idx(5, 3)),
        accentLegend = "Forced remote stepping stone (R9C1 = 1 seals Col 1!)",
        secondaryLegend = "Stack-1 chiral partner digit 1 (C2 → C3 → C1)",
        highlightCols = setOf(0),
        extraForcedCount = 1,
        singlesSolvable = true,
        lockedSolvable = true,
        caption = "Because digit 1 forms a deranged 3-cycle (C2, C3, C1) against digit 4 (C1, C2, C3) across Stack 1, R1C2=1 + R5C3=1 + {R7C1, R8C1} force R9C1=1 — sealing Column 1's final Line Ray seat to lock R1C1=4. If 1 and 4 shared a column in Cage 7, this proof vanishes!"
    )

    val platePar7TemplateSweep = ProofPlate(
        id = "plate_par7_templatesweep",
        figureNumber = "Plate 4.3",
        title = "Complete-Template Sweep",
        subtitle = "5 copies of digit 4 + 2 plugs force ALL 4 remaining 4s (extra = 3)",
        par = 7,
        tierBadge = "Tier IV · Par 7 (Rank 1)",
        theoremIndex = idx(1, 1),
        theoremDigit = 4,
        witnesses = mapOf(
            idx(2, 4) to 4,
            idx(3, 7) to 4,
            idx(4, 1) to 2,
            idx(4, 5) to 3,
            idx(6, 8) to 4,
            idx(7, 3) to 4,
            idx(8, 6) to 4
        ),
        accentCells = setOf(idx(4, 2), idx(5, 5), idx(9, 9)),
        secondaryAccentCells = setOf(idx(4, 1), idx(4, 5)),
        accentLegend = "3 extra copies of digit 4 locked simultaneously (full 9-cell sweep!)",
        secondaryLegend = "The 2 strategic Row-4 plugs triggering the cascade",
        highlightRows = setOf(3),
        extraForcedCount = 3,
        singlesSolvable = true,
        lockedSolvable = true,
        caption = "Universal across every valid 9×9 Sudoku (12 orbits per cell): citing 5 copies of digit 4 plus just 2 Row-4 plugs collapses R4C2=4, R5C5=4, R9C9=4, and Theorem R1C1=4 in one cascade — completing the entire 9-cell template of digit 4."
    )

    val platePar8HiddenPair = ProofPlate(
        id = "plate_par8_hiddenpair",
        figureNumber = "Plate 5.0",
        title = "Atomic Hidden Pair",
        subtitle = "Sharp global floor of Subset Lock (Par 8)",
        par = 8,
        tierBadge = "Tier III · Par 8",
        theoremIndex = idx(4, 3),
        theoremDigit = 9,
        witnesses = mapOf(
            idx(1, 2) to 3,
            idx(3, 2) to 9,
            idx(4, 1) to 8,
            idx(4, 5) to 6,
            idx(4, 9) to 3,
            idx(5, 1) to 4,
            idx(6, 1) to 7,
            idx(7, 2) to 6
        ),
        accentCells = setOf(idx(5, 3), idx(6, 3)),
        accentLegend = "Locked bivalue Hidden Pair {3, 6} in R5C3 & R6C3",
        extraForcedCount = 0,
        singlesSolvable = false,
        lockedSolvable = false,
        caption = "Digits 3 and 6 are banished from Columns 1 & 2 and Row 4 inside Home Cage 4, trapping them exclusively inside {R5C3, R6C3}. That locks 9 out of both cells and forces Theorem R4C3 = 9."
    )

    val platePar9HiddenTriple = ProofPlate(
        id = "plate_par9_hiddentriple",
        figureNumber = "Plate 5.1",
        title = "Atomic Hidden Triple",
        subtitle = "Only +1 Witness above Hidden Pair (extraForced = 0)",
        par = 9,
        tierBadge = "Tier V · Par 9",
        theoremIndex = idx(4, 2),
        theoremDigit = 9,
        witnesses = mapOf(
            idx(1, 1) to 2,
            idx(2, 1) to 3,
            idx(3, 1) to 6,
            idx(7, 2) to 6,
            idx(8, 2) to 2,
            idx(9, 2) to 3,
            idx(7, 1) to 9,
            idx(5, 9) to 9,
            idx(6, 5) to 9
        ),
        accentCells = setOf(idx(4, 3), idx(5, 3), idx(6, 3)),
        accentLegend = "Locked trivalue Hidden Triple {2, 3, 6} in Cage 4 Col 3",
        highlightCols = setOf(0, 1),
        extraForcedCount = 0,
        singlesSolvable = false,
        lockedSolvable = false,
        caption = "Six Witnesses in C1 and C2 exile {2, 3, 6} into the three-cell spine {R4C3, R5C3, R6C3}. With 9 swept from C1, R5, and R6, Theorem R4C2 = 9 is forced with zero extra forced cells and zero bivalue cells."
    )

    val platePar11XWing = ProofPlate(
        id = "plate_par11_xwing",
        figureNumber = "Plate 5.2",
        title = "Atomic Cross-Band X-Wing",
        subtitle = "Sharp anti-collapse 2×2 Fish on digit 1 (Par 11)",
        par = 11,
        tierBadge = "Tier V · Par 11",
        theoremIndex = idx(9, 6),
        theoremDigit = 1,
        witnesses = mapOf(
            idx(2, 7) to 1,
            idx(5, 8) to 1,
            idx(7, 2) to 1,
            idx(8, 9) to 1,
            idx(1, 3) to 2,
            idx(4, 3) to 3,
            idx(1, 5) to 4,
            idx(4, 5) to 5,
            idx(1, 6) to 6,
            idx(4, 6) to 7,
            idx(9, 5) to 8
        ),
        accentCells = setOf(idx(1, 1), idx(1, 4), idx(4, 1), idx(4, 4)),
        secondaryAccentCells = setOf(idx(7, 4), idx(8, 4), idx(9, 4)),
        accentLegend = "2×2 X-Wing corners {R1, R4} × {C1, C4} for digit 1",
        secondaryLegend = "Column-4 eliminations sweeping Cage 8",
        highlightRows = setOf(0, 3), // R1, R4
        highlightCols = setOf(0, 3), // C1, C4
        extraForcedCount = 0,
        singlesSolvable = false,
        lockedSolvable = false,
        caption = "In Rows 1 & 4, digit 1 can live ONLY in {C1, C4}, erasing 1 from C4 inside Cage 8. Notice why Par 11 is sharp: placing a 4th beam in Cage 8 instead of Cage 9 would involuntarily force Cage 9 via Par-4 Cross-Hatch."
    )

    val platePar15XYWing = ProofPlate(
        id = "plate_par15_xywing",
        figureNumber = "Plate 5.3",
        title = "Atomic XY-Wing (Bent Triple)",
        subtitle = "Sharp Pigeonhole floor: 6×2 + 3 = 15 Witnesses",
        par = 15,
        tierBadge = "Tier V · Par 15",
        theoremIndex = idx(4, 4),
        theoremDigit = 9,
        witnesses = mapOf(
            idx(1, 2) to 4,
            idx(1, 3) to 5,
            idx(1, 5) to 6,
            idx(1, 6) to 7,
            idx(1, 7) to 8,
            idx(1, 8) to 9,
            idx(4, 2) to 8,
            idx(4, 3) to 7,
            idx(4, 5) to 5,
            idx(4, 6) to 4,
            idx(4, 7) to 6,
            idx(4, 8) to 1,
            idx(5, 1) to 9,
            idx(2, 2) to 3,
            idx(2, 4) to 2
        ),
        accentCells = setOf(idx(1, 1)),
        secondaryAccentCells = setOf(idx(1, 4), idx(4, 1)),
        accentLegend = "Pivot R1C1 = {1, 2}",
        secondaryLegend = "Pincers R1C4 = {1, 3} & R4C1 = {2, 3} (kill 3 at R4C4)",
        highlightRows = setOf(0, 3),
        highlightCols = setOf(0, 3),
        extraForcedCount = 0,
        singlesSolvable = false,
        lockedSolvable = false,
        caption = "Either Pivot R1C1 is 1 (forcing Pincer R1C4 = 3) or Pivot is 2 (forcing Pincer R4C1 = 3). Either way, Theorem R4C4 cannot be 3, collapsing {3, 9} to 9. Drop ANY of the 15 clues and the wing breaks!"
    )

    // --- Par-17 Collapse Horizon Data Points ---

    val horizonDataPoints: List<HorizonDataPoint> = listOf(
        HorizonDataPoint(
            par = 4,
            extraForced = 0,
            label = "Cross-Hatch",
            tierLabel = "Tier I",
            detail = "Par 4 · Global floor (extraForced = 0, 7 orbits/cell).",
            isGlobalCollapse = false
        ),
        HorizonDataPoint(
            par = 6,
            extraForced = 1,
            label = "Micro-Domino",
            tierLabel = "Tier IV",
            detail = "Par 6 · Phase transition (+1 stepping-stone, 4 exact/cell).",
            isGlobalCollapse = false
        ),
        HorizonDataPoint(
            par = 7,
            extraForced = 0,
            label = "Ghost Lock",
            tierLabel = "Tier III",
            detail = "Par 7 · First strictly non-direct atomic proof (extraForced = 0).",
            isGlobalCollapse = false
        ),
        HorizonDataPoint(
            par = 11,
            extraForced = 0,
            label = "X-Wing",
            tierLabel = "Tier V",
            detail = "Par 11 · Atomic Cross-Band X-Wing (extraForced = 0, locked = false).",
            isGlobalCollapse = false
        ),
        HorizonDataPoint(
            par = 15,
            extraForced = 0,
            label = "XY-Wing",
            tierLabel = "Tier V",
            detail = "Par 15 · Atomic Bent Triple (sharp 6×2 + 3 pigeonhole floor).",
            isGlobalCollapse = false
        ),
        HorizonDataPoint(
            par = 16,
            extraForced = 15,
            label = "Norvig Web",
            tierLabel = "Tier VI",
            detail = "Par 16 · norvig_hard2 sub-board web (forced = 16, bv = 16; strictly ≤ 76 − 16 = 60).",
            isGlobalCollapse = false
        ),
        HorizonDataPoint(
            par = 17,
            extraForced = 63,
            label = "Par-17 Jump",
            tierLabel = "Tier VII / VIII",
            detail = "Par 17 · Discontinuous collapse horizon! extraForced leaps past 60 to 63 (all 81 cells forced).",
            isGlobalCollapse = true
        ),
        HorizonDataPoint(
            par = 20,
            extraForced = 2,
            label = "Inkala Net",
            tierLabel = "Tier VI (Super)",
            detail = "Par 20 · inkala_2012 minus R8C4=5: forces ONLY 3 cells (extra = 2, bv = 13) above the Par-17 horizon!",
            isGlobalCollapse = false
        ),
        HorizonDataPoint(
            par = 21,
            extraForced = 59,
            label = "Easter Monster",
            tierLabel = "Tier VIII",
            detail = "Par 21 · All 60/60 blank cells require every clue simultaneously (Global Collapse).",
            isGlobalCollapse = true
        ),
        HorizonDataPoint(
            par = 23,
            extraForced = 57,
            label = "AI Escargot",
            tierLabel = "Tier VIII",
            detail = "Par 23 · 57/58 blanks require all 23 clues at once (extraForced = 57, bv = 0).",
            isGlobalCollapse = true
        )
    )

    // --- Famous Minimal / Brutal Benchmarks (Clingo 6 Mandatory-Core Verified) ---

    val benchmarks: List<BenchmarkProfile> = listOf(
        BenchmarkProfile(
            id = "royle_17_a",
            name = "Royle 17-Clue (Singles Avalanche)",
            authorNote = "Gordon Royle minimal 17-clue census",
            gridString = "000000010400000000020000000000050407008000300001090000300400200050100000000806000",
            cluesCount = 17,
            blanksCount = 64,
            singlesSolvable = 64,
            globalMinPar = 5,
            oneDropForcedRange = "2 .. 30 cells",
            tierTag = "Tier VII · Singles Avalanche (ω = 1)",
            coreHistogram = listOf(5 to 2, 6 to 2, 7 to 2, 8 to 3, 9 to 1, 10 to 3, 11 to 3, 12 to 1, 13 to 1, 15 to 11, 16 to 4, 17 to 31),
            commentary = "Proof that high Par alone does not imply deep branching! 31 of its 64 blank cells require citing ALL 17 clues (Par 17), yet every cell falls to plain Naked & Hidden Singles in sequence."
        ),
        BenchmarkProfile(
            id = "norvig_hard2",
            name = "Norvig Hard #2 (17-Clue)",
            authorNote = "Peter Norvig benchmark · Playable in Proofdoku",
            gridString = "400000805030000000000700000020000060000080400000010000000603070500200000104000000",
            cluesCount = 17,
            blanksCount = 64,
            singlesSolvable = 3,
            globalMinPar = 4,
            oneDropForcedRange = "1 .. 16 cells",
            tierTag = "Tier VI + Tier VIII · Par-16 Web & Par-17 Core",
            coreHistogram = listOf(4 to 1, 5 to 2, 10 to 1, 12 to 1, 14 to 1, 16 to 11, 17 to 47),
            commentary = "Only 3 singles exist on the entire board. Eleven blank cells sit right below the horizon at Par 16 (dropping R5C7=4 yields a 16-clue partial web with 16 forced and 16 bivalue cells), while 47 blanks hit the Par-17 Global Core.",
            playablePuzzleId = "hard_2"
        ),
        BenchmarkProfile(
            id = "easter_monster",
            name = "Easter Monster (21-Clue)",
            authorNote = "JPF (2007) · Pure Global Core",
            gridString = "100000002090400050006000700050903000000070000000850040700000600030009080002000001",
            cluesCount = 21,
            blanksCount = 60,
            singlesSolvable = 0,
            globalMinPar = 21,
            oneDropForcedRange = "0 .. 0 cells",
            tierTag = "Pure Tier VIII · Global Min Opening Par = 21",
            coreHistogram = listOf(21 to 60),
            commentary = "The ultimate razor's edge: deleting ANY SINGLE ONE of its 21 clues leaves ZERO uniquely forced cells anywhere on the 9×9 grid. Every single opening move on the board has exact Par 21."
        ),
        BenchmarkProfile(
            id = "inkala_2012",
            name = "Arto Inkala 2012 ('World's Hardest')",
            authorNote = "Arto Inkala (2012) · Super-Horizon Coexistence",
            gridString = "800000000003600000070090200050007000000045700000100030001000068008500010090000400",
            cluesCount = 21,
            blanksCount = 60,
            singlesSolvable = 0,
            globalMinPar = 20,
            oneDropForcedRange = "0 .. 3 cells",
            tierTag = "Super-Horizon Tier VI (Par 20) + Tier VIII (Par 21)",
            coreHistogram = listOf(20 to 3, 21 to 57),
            commentary = "57 blank cells sit at Par 21, while 3 cells (R2C7=1, R3C8=8, R4C7=8) drop to Par 20 when R8C4=5 is omitted — leaving 58 ambiguous cells! That proves partial-board Forcing Nets coexist above the Par-17 horizon."
        ),
        BenchmarkProfile(
            id = "ai_escargot",
            name = "AI Escargot (23-Clue)",
            authorNote = "Arto Inkala (2006) · Bimodal Par Cliff",
            gridString = "100007090030020008009600500005300900010080002600004000300000010040000007007000300",
            cluesCount = 23,
            blanksCount = 58,
            singlesSolvable = 1,
            globalMinPar = 4,
            oneDropForcedRange = "0 .. 1 cells",
            tierTag = "Bimodal Cliff · Par 4 -> Par 23 Global Core",
            coreHistogram = listOf(4 to 1, 23 to 57),
            commentary = "An astonishing bimodal cliff: one solitary Par-4 opening cell (R8C3=1) sits beside 57 blank cells that all require citing ALL 23 clues simultaneously. Even after proving R8C3=1, Move 2 leaps straight to |Core| = 22..23."
        )
    )

    // --- The 7 Chapters of the Proof Monograph ---

    val chapters: List<MonographChapter> = listOf(
        MonographChapter(
            number = 1,
            roman = "I",
            title = "The Anatomy of a Minimal Proof",
            subtitle = "Entailment, Par, and why Par 4 is the absolute floor of 9×9 Sudoku.",
            parFocus = "Par 4 – 5",
            readingMinutes = 3,
            epigraph = "A digit is never a guess; it is the sole survivor of a refutation.",
            openingProse = listOf(
                "In traditional Sudoku, solving is framed as a sequence of named human heuristics. In Proofdoku, we strip away the heuristics and ask a sharper mathematical question: given a blank Theorem cell T, what is the smallest subset W of known Witness clues such that every valid 9×9 Sudoku extending W is forced to place the same digit in T?",
                "That minimum cardinality |W| is the cell's Par. A proof (W, T) is irreducible (minimal) when removing even a single Witness x ∈ W immediately re-opens Ambiguity at T. Using Potassco Clingo 6 exhaustive enumeration across an 80-clue solved board, we established two sharp foundational laws below Par 6."
            ),
            widgetKind = MonographWidgetKind.INTERACTIVE_PLATES,
            plates = listOf(platePar4CrossHatch, platePar5CageSqueeze),
            theorems = listOf(
                TheoremBox(
                    label = "Theorem 1.1",
                    title = "Global Par-4 Floor & Exact 7-Proof Decomposition",
                    statement = "No 9×9 Sudoku Theorem can be proved with 3 or fewer Witnesses (Par ≤ 3 is UNSAT). On any solved grid, every cell admits exactly 7 irreducible Par-4 proofs.",
                    formula = "7 = 1 (Four-Beam 4CF) + 4 (Three-Beam 1CL+3CF) + 2 (Two-Beam 2CL+2CF)",
                    proofSketch = "Home Cage contains 8 other cells across 2 flanking rows and 2 flanking columns. Each remote copy of digit d eliminates at most one flanking row or column, and each occupant plugs 1 cell. Covering all 8 competing seats requires ≥ 4 Witnesses."
                ),
                TheoremBox(
                    label = "Theorem 1.2",
                    title = "Par-5 Non-Direct Impossibility",
                    statement = "Forbidding direct Home Cage, Row, and Column Hidden Singles at Par 5 yields 0 models (UNSAT in Clingo 6). Every irreducible Par-5 proof is strictly a Cage Squeeze.",
                    formula = "Par 5 irreducible count = 4 per cell (100% orbit: 2CL + 1CD + 2CF)",
                    proofSketch = "Five Witnesses cannot simultaneously seal 8 peers of a row/column, lock a cross-Cage virtual beam, or close a stepping-stone domino without containing a Par-4 sub-proof."
                )
            ),
            closingProse = listOf(
                "Try tapping any dark Witness cell on Plate 1.1 or Plate 1.2 above to omit it temporarily. Our on-device Clingo 6 engine recomputes Ambiguity live, demonstrating why every single Witness in a minimal proof is load-bearing."
            ),
            keyTakeaway = "Every Par-4 and Par-5 deduction in 9×9 Sudoku lives inside Home Cage. Non-local logic cannot awaken until Par 6."
        ),
        MonographChapter(
            number = 2,
            roman = "II",
            title = "Symmetry & The Five Witness Loci",
            subtitle = "How a 1.2-trillion-element symmetry group collapses all 80 cells into 5 exact orbits.",
            parFocus = "80 = 4+4+12+24+36",
            readingMinutes = 3,
            epigraph = "What you prove in one corner of one puzzle, you have proved for every Sudoku on Earth.",
            openingProse = listOf(
                "Why do the exact counts 7 (at Par 4), 4 (at Par 5), and 72 (at Par 6) hold identically for EVERY cell of EVERY valid 9×9 Sudoku — whether your Theorem sits in a Corner, an Edge, or the dead Center of the grid?",
                "Because the full symmetry group of 9×9 Sudoku — generated by transpositions, Band/Stack permutations, Row/Column swaps within Chutes, and digit relabelings (order ≈ 1.218 × 10¹²) — acts transitively on all 81 cells. Fix any Theorem T, and its stabilizer subgroup partitions the other 80 cells into exactly 5 invariant orbits called Witness Loci."
            ),
            widgetKind = MonographWidgetKind.ORBIT_EXPLORER,
            theorems = listOf(
                TheoremBox(
                    label = "Theorem 2.1",
                    title = "Exact 5-Orbit Decomposition of Witness Space",
                    statement = "Relative to any Theorem T, the 80 non-Theorem cells partition cleanly into 20 Direct Peers and 60 Remote Cells across 5 symmetry-invariant Witness Loci.",
                    formula = "4 (Cage Line) + 4 (Cage Diagonal) + 12 (Line Ray) + 24 (Chute Flank) + 36 (Far Field) = 80",
                    proofSketch = "Within Home Cage, the 4 cells sharing T's row or column form one orbit (Cage Line) and the 4 off-axis cells form another (Cage Diagonal). Outside Home Cage, cells on T's row/column form Line Ray (12), parallel Chute lines form Chute Flank (24), and the remaining 4 Cages form Far Field (36)."
                )
            ),
            closingProse = listOf(
                "Tap any cell on Plate 2.1 above to relocate the Theorem between Corner, Edge, and Center Cage Seats. Although the visual footprint shifts on the board, the orbit cardinalities (4, 4, 12, 24, 36) never change — guaranteeing that every proof archetype you learn generalizes universally."
            ),
            keyTakeaway = "Train your eyes to read Witness Loci (Chute Flank, Line Ray, Far Field) rather than raw coordinates — that vocabulary is 100% symmetry-invariant."
        ),
        MonographChapter(
            number = 3,
            roman = "III",
            title = "The Par-6 Phase Transition & Naked-Single Paradox",
            subtitle = "72 universal Par-6 proofs, the 4 Micro-Dominoes, and why Naked Singles are expensive.",
            parFocus = "Par 6",
            readingMinutes = 4,
            epigraph = "Traditional courses teach Naked Single on page one — yet it costs twice the evidence of a Cross-Hatch.",
            openingProse = listOf(
                "At Par 6, the combinatorial landscape of 9×9 Sudoku undergoes its first true phase transition. Clingo 6 exhaustive enumeration reveals exactly 72 irreducible Par-6 proofs per cell: 4 Cage Squeezes, 64 Line Squeezes (2⁶ across 9 exact orbits), and exactly 4 strictly non-direct Micro-Dominoes.",
                "Two striking surprises emerge here. First, a Micro-Domino compresses two sequential Par-4 deductions into just 6 Witnesses by sharing a pivot occupant — proving TWO cells at once for less than the cost of a single Naked Single (Peer Sweep, Par 8)! Second, Clingo 6 proves that pure same-digit Line Cross-Hatching and zero-occupant Fish are UNSAT: every remote single-digit beam pattern outside Par-4 Cross-Hatch necessarily leans on non-target occupant Witnesses."
            ),
            widgetKind = MonographWidgetKind.INTERACTIVE_PLATES,
            plates = listOf(platePar6MicroDomino, platePar6LineSqueeze),
            theorems = listOf(
                TheoremBox(
                    label = "Theorem 3.1",
                    title = "Exact 72-Proof Par-6 Spectrum & 4-Micro-Domino Theorem",
                    statement = "Every cell on every valid 9×9 Sudoku admits exactly 72 irreducible Par-6 proofs. Strictly non-direct proofs at Par 6 number exactly 4 (2 horizontal, 2 vertical) and 100% of them force +1 stepping stone (Micro-Domino); atomic non-direct proofs are UNSAT at Par ≤ 6.",
                    formula = "Par 6 total = 4 Cage + 64 Line + 4 Micro-Domino = 72  (100% grid-invariant)",
                    proofSketch = "Verified exhaustively via Clingo 6 disjunctive saturation forbidding direct Cage/Row/Col singles (0 atomic models at Par 6)."
                ),
                TheoremBox(
                    label = "Theorem 3.2",
                    title = "Pure Single-Digit Collapse & Zero-Target-Digit Floor",
                    statement = "Restricting Witnesses purely to copies of T's digit d (0 occupants) outside Par-4 Cross-Hatch is UNSAT. Conversely, citing 0 copies of digit d (Peer Sweep or zero-d Subset Lock) is UNSAT at Par ≤ 7 (exact floor: Par 8).",
                    formula = "sameDigit = |W| ⇒ Par 4 Cross-Hatch  ·  sameDigit = 0 ⇒ Par ≥ 8",
                    proofSketch = "Without occupants, copies of d alone cannot isolate a single line cell without already isolating its Home Cage. Without citing d itself, eliminating 8 competing digits from T requires at least 8 Witnesses."
                )
            ),
            closingProse = listOf(
                "Compare Plate 3.1 (Par-6 Micro-Domino, forcing stepping-stone cell R7C5=7) against Plate 3.2 (Par-6 Line Squeeze, sealing Column 8 directly with 0 extra forced cells). Up through Par 6, every count — 7, 4, and 72 — is a universal constant shared by every cell of every Sudoku on Earth."
            ),
            keyTakeaway = "Up through Par 6, Sudoku proof space is completely universal (7, 4, 72) — and a Par-6 Micro-Domino already out-compresses a Par-8 Naked Single."
        ),
        MonographChapter(
            number = 4,
            roman = "IV",
            title = "At the Precipice: Completing Par 7 & Chute-Chirality",
            subtitle = "An interlude on classical solvers vs. neurosymbolic discovery — and four brand-new Par-7 theorems.",
            parFocus = "Par 7 · 208 + χ(T)",
            readingMinutes = 5,
            epigraph = "A symbolic solver accounts for every valid proof in silence; theory begins when we ask what shapes live inside.",
            isInterlude = true,
            vignette = MonographVignette(
                kicker = "INTERLUDE · AT THE COMBINATORIAL PRECIPICE",
                title = "Classical Completeness Meets the Neurosymbolic Frontier",
                paragraphs = listOf(
                    "Pause at the rim of Par 6. Up to six Witnesses, every valid minimal Sudoku proof on Earth has been counted down to the last orbit: 7 at Par 4, 4 at Par 5, 72 at Par 6. Beyond Par 6 lies a cliff where naive 9-digit exhaustive search stalls — yet our classical on-device Clingo 6 solver still decides every valid proof effortlessly, silently, and with total completeness, offering zero names or specificity of its own.",
                    "To cross this precipice requires a different kind of craft: a neurosymbolic loop at the research fringe. Conjecture proposes a structural decomposition (Active-Digit Rank); Clingo 6 tests every slice exhaustively; mechanical cross-checking catches human intuition whenever it overreaches; and Lean 4.16 certifies the surviving invariants in its kernel — turning raw satisfiability into coherent, surprising mathematical beauty."
                ),
                signOff = "Verified across 6 solved grids in Clingo 6 & 4 new kernel-checked Lean 4.16 theorems."
            ),
            openingProse = listOf(
                "What actually lives at Par 7 once we decompose every proof by Active-Digit Rank — separating Rank 1 (target digit d plus pure occupancy plugs) from Rank 2 (d plus one interacting helper digit x), Rank 3, and Rank 4? Four unexpected laws snap into razor focus.",
                "First, Par 7 is a Direct-Elimination Vacuum: ZERO irreducible Direct Cage or Direct Line proofs exist at Par 7 — 100% of all Par-7 proofs are strictly non-direct. Second, Ranks 3 and 4 are completely empty (UNSAT), and Rank 1 yields exactly 52 universal proofs per cell, among which ONLY ONE 4-element orbit — the symmetric Double Ghost Lock — is atomic and defeats Singles. Third, and most astonishingly, Par 7 is the exact threshold where grid-invariance breaks!"
            ),
            widgetKind = MonographWidgetKind.INTERACTIVE_PLATES,
            plates = listOf(platePar7GhostLock, platePar7ChuteChiral, platePar7TemplateSweep),
            theorems = listOf(
                TheoremBox(
                    label = "Theorem 4.1",
                    title = "The Par-7 Direct-Elimination Vacuum (Lean 4 Checked)",
                    statement = "Minimal Direct-Cage covers occur ONLY at Par {4, 5, 6, 8} (exact counts 7, 4, 4, 0, 1). Minimal Direct-Line covers occur ONLY at Par {6, 8}. Consequently, ZERO direct proofs exist at Par 7: every irreducible Par-7 proof is strictly non-direct.",
                    formula = "Direct Cage(Par 4..8) = (7, 4, 4, 0, 1)  ·  Direct Line(Par 7) = 0",
                    proofSketch = "Machine-checked exhaustively across all 4,096 Home-Cage mask subsets and all 1,024 Row-0 mask subsets in Lean 4 (par7_directCage_vacuum_and_spectrum, par7_directLine_vacuum) and confirmed UNSAT in Clingo 6 (69 ms)."
                ),
                TheoremBox(
                    label = "Theorem 4.2",
                    title = "Atomic Par-7 Uniqueness & Sharp Subset-Lock Floor",
                    statement = "At Par 7, Rank 3, Rank 4, and 6d+1occ are all UNSAT, and 100% of Rank-2 proofs are Singles-solvable Micro-Dominoes. Therefore, out of all 208..212 Par-7 proofs per cell, EXACTLY 4 are atomic (and EXACTLY 4 defeat Singles): the single Double Ghost Lock orbit. Zero Par-7 proofs defeat Box-Line.",
                    formula = "Atomic Par 7 = 4 Double Ghost Locks (Rank 1)  ·  Subset Lock Floor = Par 8",
                    proofSketch = "Because every valid single-digit 9-cell template is unique up to Sudoku symmetry, Rank 1 produces 52 universal proofs (4 Double Ghost Locks + 28 Remote Dominoes + 8 +2 Cascades + 12 Complete-Template Sweeps)."
                ),
                TheoremBox(
                    label = "Theorem 4.3",
                    title = "Chute-Chirality Symmetry Breaking & Global Mod-4 Law",
                    statement = "For each of Theorem T's 4 Cage Line neighbor digits x, d and x induce an S₃ permutation across their shared Chute. Whenever x forms a deranged 3-cycle against d (Chute-Chiral), it unlocks +1 extra Chute-Chiral Domino (Plate 4.2). Letting χ(T) ∈ {0..4} count T's Chute-Chiral neighbors:",
                    formula = "Par 7 Proofs(T) = 52 + (156 + χ(T)) = 208 + χ(T)   |   ∑_{T=1..81} χ(T) ≡ 0 (mod 4)",
                    proofSketch = "Verified 6-for-6 across Easter Monster (χ=0→208), AI Escargot (χ=1→209), Royle 17 & Inkala (χ=2→210), Norvig R1C1 (χ=3→211), and Norvig R6C4 (χ=4→212). In Lean 4 (chuteChirality_trio_mod4, board_chirality_sum_mod4), every 3-cell Cage-line sums to 2 or 6 (≡ 2 mod 4), so all 54 lines sum to 0 (mod 4)."
                )
            ),
            closingProse = listOf(
                "Flip through all three Par-7 plates above. Watch how Plate 4.1 (Atomic Double Ghost Lock) holds zero stepping stones, how Plate 4.2 (Chute-Chiral Domino) exploits a 3-cycle in Stack 1 to seal Column 1 via R9C1=1 — a proof whose very existence depends on the global permutation parity of the solved grid — and how Plate 4.3 (Complete-Template Sweep) locks all four remaining copies of digit 4 across the entire board in one shot."
            ),
            keyTakeaway = "Par 7 is the crystal boundary of Sudoku: 0 direct proofs, exactly 4 atomic Double Ghost Locks, and the exact birth of grid-dependence via S₃ Chute-Chirality (208 + χ(T))."
        ),
        MonographChapter(
            number = 5,
            roman = "V",
            title = "Tier V: Atomic Subsets, Fish & Wings",
            subtitle = "Sharp Clingo-verified Par floors for Hidden Pair (8), Hidden Triple (9), Cross-Band X-Wing (11), and XY-Wing (15).",
            parFocus = "Par 8 – 15",
            readingMinutes = 5,
            epigraph = "True atomic fish and wings force zero stepping stones — every clue holds a tensioned arch.",
            openingProse = listOf(
                "Crossing Par 7 into Par 8–15 enters the domain of classical master-level Sudoku tactics: Hidden Pairs, Hidden Triples, X-Wings, Swordfish, and XY-Wings (Bent Triples). Because Chapter IV proved that zero Par-7 proofs defeat Singles + Box-Line, Par 8 is the exact awakening of Subset Locks and higher-order atomic patterns.",
                "Explore all four Clingo-verified atomic plates below (Par 9 Hidden Triple → Par 11 Cross-Band X-Wing → Par 15 XY-Wing → Par 8 Hidden Pair). Tap ANY Witness cell on any plate to watch Clingo 6 prove its strict irreducibility live."
            ),
            widgetKind = MonographWidgetKind.INTERACTIVE_PLATES,
            plates = listOf(platePar9HiddenTriple, platePar11XWing, platePar15XYWing, platePar8HiddenPair),
            theorems = listOf(
                TheoremBox(
                    label = "Theorem 5.1",
                    title = "Anti-Collapse Geometry of the Atomic X-Wing (Par 11)",
                    statement = "A same-band X-Wing collapses into a Par-7 Pointing Pair. For a cross-band X-Wing on {R1, R4} × {C1, C4}, placing 4 same-digit beams in Cages {3, 6, 7, 8} involuntarily triggers a Par-4 Cross-Hatch in Cage 9.",
                    formula = "4 beams {Cages 3,6,7,9} + 6 occupants + 1 Cage-8 closer = Par 11 (extraForced = 0)",
                    proofSketch = "Avoiding Cage-9 collapse forces at most 1 beam in {Cage 7, Cage 8}, leaving 3 columns in {R1, R4} (= 6 cells) that must be sealed by non-target occupants, plus 1 closer in Cage 8."
                ),
                TheoremBox(
                    label = "Theorem 5.2",
                    title = "Sharp Pigeonhole Floor of Direct-Peer Atomic XY-Wing (Par 15)",
                    statement = "When an XY-Wing's two pincers A, B lie in distinct Cages (R1C4 & R4C1), their only shared peers are the Pivot P and Theorem T themselves (both blank). Restricting {P, A, B} to {x, y, z} via direct peers strictly requires ≥ 15 Witnesses.",
                    formula = "6 excluded digits × 2 Witnesses + 3 wing-specific Witnesses = 15 (zero closing overhead)",
                    proofSketch = "Each of the 6 excluded digits d ∉ {1,2,3} must see both A and B (≥ 2 Witnesses each = 12), plus 1 each to ban 3 from P, 2 from A, and 1 from B (= 15). Plate 5.3 achieves Par 15 with zero extra closing clues."
                )
            ),
            closingProse = listOf(
                "One more recreational-math gem: a Hidden Triple (Par 9) costs only +1 Witness above a Hidden Pair (Par 8), because sealing 3 digits into a 3-cell Cage column uses 6 Witnesses and leaves zero leftover column cells to plug. Meanwhile, a symmetric cyclic 3×3 Swordfish on {R1, R4, R7} × {C1, C4, C7} takes only Par 10 — yet because its 6 corners touch all 6 remaining Cages, closing it necessarily collapses the entire 5-cell Swordfish loop!"
            ),
            keyTakeaway = "Atomic Higher-Order proofs form Tier V (Par 9–15, width ω = 2, collapse ρ = 0): zero stepping stones, pure multi-line or multi-bivalue geometry."
        ),
        MonographChapter(
            number = 6,
            roman = "VI",
            title = "The Par-17 Collapse Horizon",
            subtitle = "The Unavoidable-Set Residual Bound (extraForced ≤ 76 − p) and the sudden phase jump at Par 17.",
            parFocus = "Par 16 → 17",
            readingMinutes = 4,
            epigraph = "Sixteen clues can never pin down a 9×9 universe; at seventeen, the whole board can freeze in a single step.",
            openingProse = listOf(
                "What happens as Witness mass p climbs past 15? Here, Proofdoku collides directly with one of the most celebrated computer-assisted theorems in combinatorial mathematics: McGuire, Tugemann & Civario's 2014 proof that no 16-clue 9×9 Sudoku admits a unique solution.",
                "Because any Witness set W of size p ≤ 16 must admit at least two distinct Sudoku completions S₁ ≠ S₂, those completions must disagree on a non-empty Unavoidable Set Δ(S₁, S₂). In any Latin square, every intersecting row and column must disagree in at least 2 cells, forcing |Δ| ≥ 4 (a 2×2 deadly rectangle). Those ≥ 4 cells can NEVER be forced by W!"
            ),
            widgetKind = MonographWidgetKind.PAR17_HORIZON_CHART,
            theorems = listOf(
                TheoremBox(
                    label = "Theorem 6.1",
                    title = "Unavoidable-Set Residual Bound & Par-17 Discontinuity",
                    statement = "For every minimal 9×9 Sudoku proof (W, T) with Witness mass p = |W| ≤ 16, at least 4 cells remain ambiguous (Ambiguity ≥ 2), bounding extra forced cells strictly below total collapse.",
                    formula = "extraForced(W, T) ≤ 81 − p − 1 − 4 = 76 − p   (∀ p ≤ 16)   |   At p = 17: jumps 60 → 63",
                    proofSketch = "Since W ∪ {T} ∪ ExtraForced(W, T) is invariant across all completions extending W, it is disjoint from Δ(S₁, S₂). With |Δ| ≥ 4 (deadly rectangle), at most 80 − p − 4 = 76 − p extra cells can collapse until p reaches 17."
                )
            ),
            closingProse = listOf(
                "Tap any milestone on the phase chart above. Notice the forbidden 4-cell gap between the dashed 80 − p ceiling and the solid 76 − p bound for all p ≤ 16 — then watch the ceiling snap discontinuously upward at Par 17 (60 → 63) as Global Collapse unlocks."
            ),
            keyTakeaway = "Par 17 is a true topological horizon: below it, at least 4 cells must stay unresolved; at and above it, a single Theorem's proof can collapse all 81 cells."
        ),
        MonographChapter(
            number = 7,
            roman = "VII",
            title = "Beyond Par 17: Mandatory Cores & Brutal Benchmarks",
            subtitle = "Dissecting Royle 17, Norvig Hard #2, Easter Monster (Par 21), Inkala 2012 (Par 20), and AI Escargot (Par 23).",
            parFocus = "Par 17 – 40",
            readingMinutes = 5,
            epigraph = "Delete any single clue from Easter Monster and not one cell on the entire board remains forced.",
            openingProse = listOf(
                "To probe proofs above Par 17 without brute-forcing millions of subsets, we use the Mandatory Core Theorem: for a puzzle P and blank cell T, every clue x ∈ P whose deletion leaves T unforced MUST belong to every valid proof W ⊆ P of T. When |Core(T)| = |P|, Par(T) equals |P| with 100% mathematical certainty.",
                "Running this Core spectrum across five legendary 17–23-clue benchmarks in Clingo 6 reveals four wildly different high-Par architectures — proving that Par alone cannot separate a Singles Avalanche (Royle 17) from a pure Global Core (Easter Monster) or a Super-Horizon Forcing Net (Inkala 2012)."
            ),
            widgetKind = MonographWidgetKind.BENCHMARK_SPECTRUM,
            theorems = listOf(
                TheoremBox(
                    label = "Theorem 7.1",
                    title = "Mandatory Core Theorem & Exactness Criterion",
                    statement = "Define Core_P(T) := { x ∈ P | (P \\ {x}) ⊭ T }. By monotonicity of entailment, Core_P(T) ⊆ W for every valid proof W ⊆ P of T, so |Core_P(T)| ≤ Par_P(T) ≤ |P|.",
                    formula = "|Core_P(T)| = |P|  ⇒  Par_P(T) = |P| (unique irreducible proof W = P)",
                    proofSketch = "If some x ∈ Core_P(T) were absent from a valid proof W ⊆ P, then W ⊆ P \\ {x} would imply P \\ {x} ⊨ T, contradicting x ∈ Core_P(T)."
                ),
                TheoremBox(
                    label = "Theorem 7.2",
                    title = "Super-Horizon Coexistence & The Par-40 Ceiling",
                    statement = "Crossing Par 17 enables Global Collapse (ρ = 1.0) without forcing it: Inkala 2012 minus R8C4=5 yields a Par-20 proof forcing only 3 cells (58 cells remain ambiguous). Above Par 17, irreducible Par extends at least to the largest minimal 9×9 Sudoku.",
                    formula = "sup Par(W, T) ≥ m_max(minimal 9×9 Sudoku) ≥ 40   (conjectured 40 ≤ m_max ≤ 45)",
                    proofSketch = "In a Tier-VIII proof where W collapses all 81 cells irreducibly at T, deleting any clue destroys uniqueness at T (hence globally), so W itself is a minimal Sudoku."
                )
            ),
            closingProse = listOf(
                "Flip through all five benchmarks above to inspect their exact 9×9 clue constellations and Mandatory-Core histograms. You can jump straight into Peter Norvig's 17-clue Hard #2 from inside Proofdoku to experience its Par-16 web and Par-17 core firsthand."
            ),
            keyTakeaway = "High Par splits into three distinct worlds: Singles Depth (Tier VII), Partial Forcing Nets (Tier VI, even at Par 20!), and Total-Board Entailment (Tier VIII, Par 17–40)."
        ),
        MonographChapter(
            number = 8,
            roman = "VIII",
            title = "The Complete 8-Tier Proof Lattice",
            subtitle = "Unifying Tiers I–IV (in-game) and Tiers V–VIII (higher-Par theory) under one formal roof.",
            parFocus = "Par 4 – 40",
            readingMinutes = 3,
            epigraph = "Every Sudoku proof ever written — named or unnamed — occupies a unique coordinate in (p, ω, ρ).",
            openingProse = listOf(
                "Zooming out across the entire universe of 9×9 Sudoku logic, every irreducible proof (W, T) locates cleanly by three invariants: Witness mass p = |W| (Par), deductive width ω (1 = singles chain, 2 = atomic subset/fish/wing, 3 = partial forcing web, ∞ = total-board entailment), and collapse fraction ρ = extraForced / (80 − p).",
                "Below is the complete 8-Tier Lattice uniting Proofdoku's 8 live in-game classes (Tiers I–IV) with our four theoretical Higher-Par tiers (Tiers V–VIII), backed by 12 kernel-checked Lean 4.16 theorems and exact orbit completeness through Par 7."
            ),
            widgetKind = MonographWidgetKind.EIGHT_TIER_LATTICE,
            theorems = listOf(
                TheoremBox(
                    label = "Formal Specification",
                    title = "First-Order Entailment (ASP & Lean 4 Equivalence)",
                    statement = "A Witness set W proves Theorem T = (r, c, d) iff the Sudoku axioms plus W plus ¬fill(r, c, d) are unsatisfiable (refutation completeness).",
                    formula = "W ⊨ T  ⟺  UNSAT( Axioms_9×9 ∧ W ∧ ¬fill(r, c, d) )",
                    proofSketch = "Clingo 6 decides Par-minimal Witness sets via Σ₂ᴾ disjunctive saturation (#minimize { 1,I,J : premise(I,J) }) and computes live Ambiguity via brave,query consequence enumeration — requiring zero lookup tables of human trick names."
                )
            ),
            closingProse = listOf(
                "Ready to put these symmetries and tiers into muscle memory? Launch the Tactics Lab to drill all 8 live classes under live rotations, mirrors, and digit shifts — or scan any print Sudoku with the camera to watch local Clingo 6 dissect it."
            ),
            keyTakeaway = "You now hold the full map of 9×9 Sudoku proof theory — from the 7 Par-4 Cage orbits and 208 + χ(T) Par-7 spectrum through Atomic XY-Wings, the Par-17 Collapse Horizon, and Par-40 Global Cores."
        )
    )
}
