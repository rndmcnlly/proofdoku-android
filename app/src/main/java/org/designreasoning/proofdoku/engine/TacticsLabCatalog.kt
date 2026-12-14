package org.designreasoning.proofdoku.engine

/**
 * Symmetry transformation in the 9x9 Sudoku automorphism group (dihedral D4 + cyclic digit shift).
 * Preserves Sudoku validity, exact Par, CageSeat orbits, and all 5 WitnessLocus counts.
 */
data class BoardSymmetry(
    val quarterTurns: Int = 0,
    val mirrored: Boolean = false,
    val digitShift: Int = 0
) {
    val isIdentity: Boolean
        get() = quarterTurns == 0 && !mirrored && digitShift == 0

    val summaryLabel: String
        get() {
            if (isIdentity) return "Original"
            val parts = mutableListOf<String>()
            if (mirrored) parts.add("Mirror")
            if (quarterTurns != 0) parts.add("${quarterTurns * 90}°")
            if (digitShift != 0) parts.add("+$digitShift")
            return parts.joinToString(" · ")
        }

    fun nextRotation(): BoardSymmetry = copy(quarterTurns = (quarterTurns + 1) % 4)

    fun toggleMirror(): BoardSymmetry = copy(mirrored = !mirrored)

    fun nextDigitShift(): BoardSymmetry = copy(digitShift = (digitShift + 1) % 9)

    fun transformCoord(row: Int, col: Int): Pair<Int, Int> {
        var r = row
        var c = if (mirrored) 8 - col else col
        repeat(((quarterTurns % 4) + 4) % 4) {
            val nextR = c
            val nextC = 8 - r
            r = nextR
            c = nextC
        }
        return r to c
    }

    fun transformIndex(index: Int): Int {
        val (r, c) = transformCoord(index / 9, index % 9)
        return r * 9 + c
    }

    fun transformDigit(digit: Int): Int {
        if (digit !in 1..9) return 0
        val s = ((digitShift % 9) + 9) % 9
        return ((digit - 1 + s) % 9) + 1
    }

    fun transformBoard(board: List<Int>): List<Int> {
        val out = MutableList(81) { 0 }
        for (idx in 0 until 81) {
            val v = board[idx]
            if (v in 1..9) {
                out[transformIndex(idx)] = transformDigit(v)
            }
        }
        return out
    }

    fun transformDrill(drill: TacticsDrill): TacticsDrill = drill.copy(
        theoremIndex = transformIndex(drill.theoremIndex),
        theoremDigit = transformDigit(drill.theoremDigit),
        givens = transformBoard(drill.givens),
        solved = transformBoard(drill.solved),
        canonicalWitnesses = drill.canonicalWitnesses.map { transformIndex(it) }.toSet()
    )
}

/**
 * A Clingo-6-verified single-Theorem micro-drill belonging to one of the 8 realizable ProofPatternClasses.
 */
data class TacticsDrill(
    val id: String,
    val patternClass: ProofPatternClass,
    val title: String,
    val par: Int,
    val theoremIndex: Int,
    val theoremDigit: Int,
    val givens: List<Int>,
    val solved: List<Int>,
    val canonicalWitnesses: Set<Int>,
    val coachingPrompt: String,
    val mechanismInsight: String
) {
    val theoremCoord: CellCoord get() = CellCoord.fromIndex(theoremIndex)
}

/**
 * Complete catalog of Clingo-6-verified Tactics Lab drills covering all 8 realizable ProofPatternClasses
 * across all 4 Tiers (Direct Cage, Line & Peer, Virtual Atomic, Composite Chain).
 */
object TacticsLabCatalog {

    private fun rc(r: Int, c: Int): Int = (r - 1) * 9 + (c - 1)

    private fun parseSolved(digits: String): List<Int> = digits.map { it.digitToInt() }

    private fun boardFromEntries(entries: List<Triple<Int, Int, Int>>): List<Int> {
        val board = MutableList(81) { 0 }
        for ((r, c, v) in entries) {
            board[rc(r, c)] = v
        }
        return board
    }

    private val chronicleSolved: List<Int> = parseSolved(
        "534678912" +
            "672195348" +
            "198342567" +
            "859761423" +
            "426853791" +
            "713924856" +
            "961537284" +
            "287419635" +
            "345286179"
    )

    private val dominoSolved: List<Int> = parseSolved(
        "382516479" +
            "971428356" +
            "465739218" +
            "793164582" +
            "614285937" +
            "258397641" +
            "549671823" +
            "136852794" +
            "827943165"
    )

    val drills: List<TacticsDrill> = listOf(
        // 1. Tier I · Four-Beam Cross-Hatch (Par 4) — chronicle R5C3 = 6
        TacticsDrill(
            id = "drill_four_beam",
            patternClass = ProofPatternClass.FOUR_BEAM_CROSS_HATCH,
            title = "Four-Beam Cross-Hatch",
            par = 4,
            theoremIndex = rc(5, 3),
            theoremDigit = 6,
            givens = boardFromEntries(
                listOf(
                    // Par-4 Witnesses (4 Chute Flanks)
                    Triple(2, 1, 6), Triple(4, 5, 6), Triple(6, 9, 6), Triple(7, 2, 6),
                    // Scenic clues preserving Par 4 (no Home Cage occupants)
                    Triple(1, 1, 5), Triple(1, 5, 7), Triple(2, 4, 1), Triple(3, 3, 8),
                    Triple(5, 6, 3), Triple(7, 8, 8), Triple(8, 4, 4), Triple(9, 9, 9)
                )
            ),
            solved = chronicleSolved,
            canonicalWitnesses = setOf(rc(2, 1), rc(4, 5), rc(6, 9), rc(7, 2)),
            coachingPrompt = "Cite the four 6s sitting in the Chute Flanks around Cage 4 to isolate R5C3 with zero Home Cage occupants.",
            mechanismInsight = "The global Par floor of 9×9 Sudoku is 4. Every solved cell admits exactly 1 Four-Beam Cross-Hatch — pure Chute Flank beams with zero occupants."
        ),

        // 2. Tier I · Cage Squeeze (Par 4) — chronicle R1C6 = 8
        TacticsDrill(
            id = "drill_cage_squeeze",
            patternClass = ProofPatternClass.CAGE_SQUEEZE,
            title = "Three-Beam Cage Squeeze",
            par = 4,
            theoremIndex = rc(1, 6),
            theoremDigit = 8,
            givens = boardFromEntries(
                listOf(
                    // Par-4 Witnesses (1 Cage Line + 3 Chute Flanks)
                    Triple(2, 6, 5), Triple(3, 3, 8), Triple(5, 4, 8), Triple(9, 5, 8),
                    // Scenic clues preserving Par 4 (omit the 4th Chute Flank 8 at R2C9)
                    Triple(1, 1, 5), Triple(1, 2, 3), Triple(2, 1, 6), Triple(4, 9, 3),
                    Triple(6, 1, 7), Triple(7, 2, 6), Triple(8, 6, 9), Triple(9, 8, 7)
                )
            ),
            solved = chronicleSolved,
            canonicalWitnesses = setOf(rc(2, 6), rc(3, 3), rc(5, 4), rc(9, 5)),
            coachingPrompt = "One Chute Flank 8 is missing, so plug the lone open Cage Line (R2C6 = 5) alongside three Chute Flank 8s.",
            mechanismInsight = "Trading 1 Chute Flank beam for 1 Cage Line occupant stays at Par 4. Every solved cell admits 6 Par-4 Cage Squeezes and exactly 4 irreducible Par-5 Cage Squeezes."
        ),

        // 3. Tier II · Line Squeeze (Par 6) — stage2Solved R1C1 = 4
        TacticsDrill(
            id = "drill_line_squeeze",
            patternClass = ProofPatternClass.LINE_SQUEEZE,
            title = "Cross-Cage Line Squeeze",
            par = 6,
            theoremIndex = rc(1, 1),
            theoremDigit = 4,
            givens = TutorialCatalog.stage2Spec.givens,
            solved = TutorialCatalog.stage2Spec.solved,
            canonicalWitnesses = TutorialCatalog.stage2Spec.witnessIndices,
            coachingPrompt = "Home Cage 1 stays open (Row 2 is unblocked), so seal Row 1 instead using 3 Line Rays in Cage 2 plus 3 Chute Flank 4s.",
            mechanismInsight = "Pure single-digit Line Cross-Hatch is mathematically UNSAT in 9×9 Sudoku — every Line Squeeze needs at least 1 occupant, and Par 6 admits exactly 64 irreducible Line Squeeze orbits."
        ),

        // 4. Tier II · Peer Sweep (Par 8) — chronicle R5C5 = 5 (Naked Single)
        TacticsDrill(
            id = "drill_peer_sweep",
            patternClass = ProofPatternClass.PEER_SWEEP,
            title = "Center-Seat Peer Sweep",
            par = 8,
            theoremIndex = rc(5, 5),
            theoremDigit = 5,
            givens = boardFromEntries(
                listOf(
                    // Par-8 Witnesses: all 8 non-5 digits across Cage Lines + Line Rays (0 target-digit clues!)
                    Triple(5, 9, 1), Triple(6, 5, 2), Triple(5, 6, 3), Triple(5, 1, 4),
                    Triple(4, 5, 6), Triple(1, 5, 7), Triple(5, 4, 8), Triple(2, 5, 9),
                    // Scenic clues (no 5s anywhere so Par stays strictly 8!)
                    Triple(1, 2, 3), Triple(3, 3, 8), Triple(4, 1, 8), Triple(6, 9, 6),
                    Triple(7, 7, 2), Triple(8, 4, 4), Triple(9, 8, 7)
                )
            ),
            solved = chronicleSolved,
            canonicalWitnesses = setOf(
                rc(5, 9), rc(6, 5), rc(5, 6), rc(5, 1),
                rc(4, 5), rc(1, 5), rc(5, 4), rc(2, 5)
            ),
            coachingPrompt = "No 5s appear on the board at all. Sweep all 8 distinct other digits along R5C5's Cage Lines and Line Rays.",
            mechanismInsight = "Textbooks call Naked Singles 'easy', yet Clingo 6 proves any zero-target-digit proof is UNSAT at Par ≤ 7 — Peer Sweep costs twice as many Witnesses as a Par-4 Cross-Hatch!"
        ),

        // 5. Tier III · Ghost Lock (Par 7) — chronicle R3C9 = 7 (Double Ghost Lock, extraForced = 0)
        TacticsDrill(
            id = "drill_ghost_lock",
            patternClass = ProofPatternClass.GHOST_LOCK,
            title = "Double Ghost Lock",
            par = 7,
            theoremIndex = rc(3, 9),
            theoremDigit = 7,
            givens = boardFromEntries(
                listOf(
                    // Clingo-verified Par-7 Atomic Double Ghost Lock (extraForced = 0, bivalue = 0)
                    Triple(1, 5, 7), Triple(3, 2, 9), Triple(3, 3, 8),
                    Triple(4, 9, 3), Triple(5, 9, 1), Triple(6, 1, 7), Triple(9, 8, 7),
                    // Scenic clues preserving Par 7 (omit other 7s and Cage-3 occupants)
                    Triple(1, 1, 5), Triple(2, 1, 6), Triple(4, 5, 6),
                    Triple(7, 2, 6), Triple(8, 6, 9), Triple(9, 5, 8)
                )
            ),
            solved = chronicleSolved,
            canonicalWitnesses = setOf(rc(1, 5), rc(3, 2), rc(3, 3), rc(4, 9), rc(5, 9), rc(6, 1), rc(9, 8)),
            coachingPrompt = "Neither Cage 3, Row 3, nor Col 9 closes directly. Lock 7 into Row 2 of Cage 1 AND Col 7 of Cage 6 to project two virtual ghost beams onto R3C9.",
            mechanismInsight = "Clingo 6 proved strictly atomic Ghost Locks are UNSAT at Par ≤ 6. Par 7 is the true global floor: Cage 1 beams a virtual Row-2 '7' and Cage 6 beams a virtual Col-7 '7' with zero forced intermediaries."
        ),

        // 6. Tier III · Subset Lock (Par 8) — chronicle R4C3 = 9 (Atomic Hidden Pair {3,6})
        TacticsDrill(
            id = "drill_subset_lock",
            patternClass = ProofPatternClass.SUBSET_LOCK,
            title = "Hidden Pair Subset Lock",
            par = 8,
            theoremIndex = rc(4, 3),
            theoremDigit = 9,
            givens = boardFromEntries(
                listOf(
                    // Clingo-verified Par-8 Atomic Subset Lock (forms bivalue pair R5C3={3,6}, R6C3={3,6})
                    Triple(1, 2, 3), Triple(3, 2, 9), Triple(4, 1, 8), Triple(4, 5, 6),
                    Triple(4, 9, 3), Triple(5, 1, 4), Triple(6, 1, 7), Triple(7, 2, 6),
                    // Scenic clues preserving Par 8 (no extra 9s sealing Row 5/6)
                    Triple(1, 1, 5), Triple(2, 4, 1), Triple(5, 9, 1),
                    Triple(7, 7, 2), Triple(8, 5, 1), Triple(9, 8, 7)
                )
            ),
            solved = chronicleSolved,
            canonicalWitnesses = setOf(
                rc(1, 2), rc(3, 2), rc(4, 1), rc(4, 5),
                rc(4, 9), rc(5, 1), rc(6, 1), rc(7, 2)
            ),
            coachingPrompt = "Cite Cage 4's column blockers alongside the 3s and 6s to lock {3, 6} exclusively into R5C3 & R6C3 — squeezing 9 into R4C3.",
            mechanismInsight = "Watch Clingo 6 drop R5C3 and R6C3 to Ambiguity 2 ({3,6}) simultaneously without forcing either cell! That bivalue Subset Lock seals both spots against 9."
        ),

        // 7. Tier IV · Micro-Domino (Par 6) — dominoSolved R9C5 = 4 (forces stepping-stone R7C5 = 7)
        TacticsDrill(
            id = "drill_micro_domino",
            patternClass = ProofPatternClass.MICRO_DOMINO,
            title = "Compressed Micro-Domino",
            par = 6,
            theoremIndex = rc(9, 5),
            theoremDigit = 4,
            givens = boardFromEntries(
                listOf(
                    // Clingo-verified Par-6 Micro-Domino (+1 forced stepping-stone R7C5 = 7!)
                    Triple(2, 4, 4), Triple(3, 4, 7), Triple(4, 6, 4),
                    Triple(6, 6, 7), Triple(8, 5, 5), Triple(9, 3, 7),
                    // Scenic clues preserving Par 6 (no Row-7 4 or extra Cage-8 occupants)
                    Triple(1, 1, 3), Triple(2, 9, 6), Triple(4, 2, 9),
                    Triple(5, 8, 3), Triple(7, 9, 3), Triple(8, 1, 1)
                )
            ),
            solved = dominoSolved,
            canonicalWitnesses = setOf(rc(2, 4), rc(3, 4), rc(4, 6), rc(6, 6), rc(8, 5), rc(9, 3)),
            coachingPrompt = "There is no Row-7 '4' to seal R7C5. Instead, force stepping-stone R7C5 = 7 first so the two 4s can lock R9C5 = 4!",
            mechanismInsight = "Two Par-4 Cage Squeezes share R8C5 = 5 and compress from 8 down to Par 6! Clingo 6 proved every solved cell admits exactly 4 non-direct Par-6 proofs — all 4 are Micro-Dominoes."
        ),

        // 8. Tier IV · Domino Cascade (Par 9) — dominoSolved R8C9 = 4 (forces R7C5 = 7 -> R9C5 = 4 -> R8C9 = 4)
        TacticsDrill(
            id = "drill_domino_cascade",
            patternClass = ProofPatternClass.DOMINO_CASCADE,
            title = "Cross-Cage Domino Cascade",
            par = 9,
            theoremIndex = rc(8, 9),
            theoremDigit = 4,
            givens = boardFromEntries(
                listOf(
                    // Clingo-verified Par-9 Cross-Cage Domino Cascade (+2 forced: R7C5=7 -> R9C5=4 -> R8C9=4!)
                    Triple(2, 4, 4), Triple(3, 4, 7), Triple(4, 6, 4), Triple(6, 6, 7),
                    Triple(8, 5, 5), Triple(9, 3, 7),
                    Triple(1, 7, 4), Triple(6, 8, 4), Triple(7, 9, 3),
                    // Scenic clues preserving Par 9 (no Row-7/8 4s sealing Cage 9 directly)
                    Triple(1, 1, 3), Triple(3, 9, 8), Triple(4, 2, 9), Triple(5, 5, 8)
                )
            ),
            solved = dominoSolved,
            canonicalWitnesses = setOf(
                rc(2, 4), rc(3, 4), rc(4, 6), rc(6, 6),
                rc(8, 5), rc(9, 3), rc(1, 7), rc(6, 8), rc(7, 9)
            ),
            coachingPrompt = "Trigger the 6-Witness Micro-Domino in Cage 8 (R7C5 = 7 → R9C5 = 4), then combine R9C5's virtual Row-9 beam with Cage 9's two Chute Flank 4s and Cage Line occupant R7C9 = 3!",
            mechanismInsight = "Four Far Field Witnesses power a two-step stepping-stone engine in Cage 8 (R7C5 = 7 → R9C5 = 4) whose output beams horizontally across Band 3 to seal R9C9 and prove R8C9 = 4."
        )
    )

    fun byId(id: String): TacticsDrill? = drills.firstOrNull { it.id == id }

    fun byPatternClass(patternClass: ProofPatternClass): TacticsDrill =
        drills.first { it.patternClass == patternClass }
}
