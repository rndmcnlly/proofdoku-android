package org.designreasoning.proofdoku.engine

/**
 * Spatial seat within a 3x3 unit (a cell within its Home Cage, or a Cage within the 9x9 Board).
 * Dihedral symmetry D4 partitions any 3x3 square into exactly 3 positional orbits.
 */
enum class CageSeat(val label: String) {
    CORNER("Corner"),
    EDGE("Edge"),
    CENTER("Center");

    companion object {
        fun fromLocal(localRow: Int, localCol: Int): CageSeat =
            entries[VerifiedLeanKernel.cageSeatCode(localRow, localCol)]
    }
}

/**
 * The 5 exact symmetry-invariant location classes (orbits) of the 80 non-Theorem cells
 * relative to any Theorem cell under the full 9x9 Sudoku symmetry group.
 * Orbit sizes sum strictly to: 4 + 4 + 12 + 24 + 36 = 80.
 */
enum class WitnessLocus(
    val singular: String,
    val plural: String,
    val orbitSize: Int,
    val shortDescription: String
) {
    CAGE_LINE(
        singular = "Cage Line",
        plural = "Cage Lines",
        orbitSize = 4,
        shortDescription = "Inside Home Cage on the Theorem's row or column"
    ),
    CAGE_DIAGONAL(
        singular = "Cage Diagonal",
        plural = "Cage Diagonals",
        orbitSize = 4,
        shortDescription = "Inside Home Cage off the Theorem's row and column"
    ),
    LINE_RAY(
        singular = "Line Ray",
        plural = "Line Rays",
        orbitSize = 12,
        shortDescription = "Outside Home Cage directly along the Theorem's row or column"
    ),
    CHUTE_FLANK(
        singular = "Chute Flank",
        plural = "Chute Flanks",
        orbitSize = 24,
        shortDescription = "Same Band or Stack as Home Cage, on a parallel flanking line"
    ),
    FAR_FIELD(
        singular = "Far Field",
        plural = "Far Fields",
        orbitSize = 36,
        shortDescription = "Outside both Band and Stack of Home Cage (pure remote evidence)"
    );

    fun countLabel(count: Int): String = "$count ${if (count == 1) singular else plural}"
}

enum class ProofTier(val label: String, val parRange: String) {
    DIRECT_CAGE("Tier I · Direct Cage", "Par 4–5"),
    DIRECT_LINE_OR_PEER("Tier II · Line & Peer", "Par 6–8"),
    VIRTUAL_ATOMIC("Tier III · Virtual Atomic", "Par 7+"),
    COMPOSITE_CHAIN("Tier IV · Composite Chain", "Par 6+")
}

/**
 * Clingo-verified Sudoku Proof Pattern Taxonomy ordered by Par threshold and deductive mechanism.
 */
enum class ProofPatternClass(
    val displayName: String,
    val tier: ProofTier,
    val typicalPar: String,
    val explanation: String
) {
    FOUR_BEAM_CROSS_HATCH(
        displayName = "Four-Beam Cross-Hatch",
        tier = ProofTier.DIRECT_CAGE,
        typicalPar = "Par 4",
        explanation = "Four target-digit Chute Flank beams seal all 8 other cells of the Home Cage."
    ),
    CAGE_SQUEEZE(
        displayName = "Cage Squeeze",
        tier = ProofTier.DIRECT_CAGE,
        typicalPar = "Par 4–6",
        explanation = "Chute Flank beams combined with Home Cage occupants leave only the Theorem open."
    ),
    LINE_SQUEEZE(
        displayName = "Line Squeeze",
        tier = ProofTier.DIRECT_LINE_OR_PEER,
        typicalPar = "Par 6–8",
        explanation = "Target-digit clues plus Line Ray or Cage Line occupants seal the Theorem's Row or Column."
    ),
    PEER_SWEEP(
        displayName = "Peer Sweep",
        tier = ProofTier.DIRECT_LINE_OR_PEER,
        typicalPar = "Par 8",
        explanation = "All 8 distinct other digits sit on Cage Lines, Cage Diagonals, and Line Rays (Naked Single)."
    ),
    GHOST_LOCK(
        displayName = "Ghost Lock",
        tier = ProofTier.VIRTUAL_ATOMIC,
        typicalPar = "Par 7+",
        explanation = "Atomic cross-Cage deduction projecting virtual pointing or claiming beams with zero forced intermediaries."
    ),
    SUBSET_LOCK(
        displayName = "Subset Lock",
        tier = ProofTier.VIRTUAL_ATOMIC,
        typicalPar = "Par 8+",
        explanation = "Atomic locked subset (bivalue/pair/triple) eliminates competing digits without forcing intermediate cells."
    ),
    MICRO_DOMINO(
        displayName = "Micro-Domino",
        tier = ProofTier.COMPOSITE_CHAIN,
        typicalPar = "Par 6–8",
        explanation = "Compact two-step proof forcing 1 stepping-stone cell on the way to the Theorem."
    ),
    DOMINO_CASCADE(
        displayName = "Domino Cascade",
        tier = ProofTier.COMPOSITE_CHAIN,
        typicalPar = "Par 7+",
        explanation = "Multi-step logical cascade forcing 2+ intermediate cells simultaneously."
    )
}

data class ProofClassification(
    val patternClass: ProofPatternClass,
    val theoremSeat: CageSeat,
    val homeCageSeat: CageSeat,
    val locusCounts: Map<WitnessLocus, Int>,
    val sameDigitCount: Int,
    val otherDigitCount: Int,
    val extraForcedCount: Int,
    val bivalueCount: Int
) {
    val seatSummary: String
        get() = "${theoremSeat.label} cell · ${homeCageSeat.label} Cage"

    val locusSummary: String
        get() = WitnessLocus.entries
            .mapNotNull { locus ->
                val count = locusCounts[locus] ?: 0
                if (count > 0) locus.countLabel(count) else null
            }
            .joinToString(" + ")

    val badgeLabel: String
        get() = when (patternClass) {
            ProofPatternClass.MICRO_DOMINO -> "${patternClass.displayName} (+1)"
            ProofPatternClass.DOMINO_CASCADE -> "${patternClass.displayName} (+$extraForcedCount)"
            else -> patternClass.displayName
        }
}

/**
 * Pure domain classifier: analyzes any committed or live-proved Theorem + Witness set
 * in <0.1 ms with zero extra solver calls by combining board geometry with Clingo 6's
 * already-computed brave InferenceBoard.
 */
object ProofTaxonomyClassifier {

    fun classify(
        theoremIndex: Int,
        provedDigit: Int,
        knownBoard: List<Int>,
        witnessIndices: Set<Int>,
        inferenceBoard: InferenceBoard
    ): ProofClassification {
        val theorem = CellCoord.fromIndex(theoremIndex)
        val locusMap = mutableMapOf<WitnessLocus, Int>()
        var sameDigitCount = 0
        var otherDigitCount = 0
        val peerDigits = mutableSetOf<Int>()
        val sameDigitCoords = mutableListOf<CellCoord>()

        for (wIdx in witnessIndices) {
            val wCoord = CellCoord.fromIndex(wIdx)
            val wDigit = knownBoard[wIdx]
            val locus = theorem.witnessLocusOf(wCoord)
            locusMap[locus] = (locusMap[locus] ?: 0) + 1
            if (wDigit == provedDigit) {
                sameDigitCount++
                sameDigitCoords.add(wCoord)
            } else if (wDigit in 1..9) {
                otherDigitCount++
                if (theorem.isPeerOf(wCoord)) {
                    peerDigits.add(wDigit)
                }
            }
        }

        val isPeerSweep = peerDigits.size == 8

        fun isDirectlyOpenForTargetDigit(r: Int, c: Int): Boolean {
            val idx = r * 9 + c
            if (idx in witnessIndices) return false
            val candidate = CellCoord(r, c)
            return sameDigitCoords.none { dCoord ->
                dCoord == candidate || dCoord.isPeerOf(candidate)
            }
        }

        // Check direct Home Cage hidden single
        val cageRowStart = theorem.band * 3
        val cageColStart = theorem.stack * 3
        var cageOpen = 0
        for (r in cageRowStart until cageRowStart + 3) {
            for (c in cageColStart until cageColStart + 3) {
                if (isDirectlyOpenForTargetDigit(r, c)) cageOpen++
            }
        }
        val isDirectCage = cageOpen == 1

        // Check direct Row / Column hidden single
        var rowOpen = 0
        for (c in 0..8) if (isDirectlyOpenForTargetDigit(theorem.row, c)) rowOpen++
        var colOpen = 0
        for (r in 0..8) if (isDirectlyOpenForTargetDigit(r, theorem.col)) colOpen++
        val isDirectLine = rowOpen == 1 || colOpen == 1

        // Count intermediate forced cells & bivalue subset locks from Clingo 6's brave InferenceBoard
        var extraForced = 0
        var bivalueCells = 0
        for (idx in 0 until 81) {
            if (idx == theoremIndex || idx in witnessIndices) continue
            val amb = inferenceBoard.ambiguityAt(idx)
            if (amb == 1) extraForced++
            else if (amb == 2) bivalueCells++
        }

        val patternCode = VerifiedLeanKernel.classifyPatternCode(
            isPeerSweep = isPeerSweep,
            isDirectCage = isDirectCage,
            isDirectLine = isDirectLine,
            sameDigitCount = sameDigitCount,
            otherDigitCount = otherDigitCount,
            extraForced = extraForced,
            bivalueCells = bivalueCells
        )
        val patternClass = ProofPatternClass.entries[patternCode]

        return ProofClassification(
            patternClass = patternClass,
            theoremSeat = theorem.seatInCage,
            homeCageSeat = theorem.cageSeatOnBoard,
            locusCounts = locusMap,
            sameDigitCount = sameDigitCount,
            otherDigitCount = otherDigitCount,
            extraForcedCount = extraForced,
            bivalueCount = bivalueCells
        )
    }
}
