package org.designreasoning.proofdoku.engine

data class CellCoord(val row: Int, val col: Int) {
    init {
        require(row in 0..8 && col in 0..8) { "Cell coordinates out of bounds: ($row, $col)" }
    }

    val index: Int get() = row * 9 + col
    val band: Int get() = row / 3
    val stack: Int get() = col / 3
    val cage: Int get() = VerifiedLeanKernel.cageOf(row, col)
    val box: Int get() = cage
    val label: String get() = "R${row + 1}C${col + 1}"

    val seatInCage: CageSeat get() = CageSeat.fromLocal(row % 3, col % 3)
    val cageSeatOnBoard: CageSeat get() = CageSeat.fromLocal(band, stack)

    fun isPeerOf(other: CellCoord): Boolean =
        VerifiedLeanKernel.isPeer(row, col, other.row, other.col)

    /**
     * Maps any non-self [witness] cell to its exact symmetry-invariant WitnessLocus orbit
     * relative to this Theorem cell (4 Cage Line + 4 Cage Diagonal + 12 Line Ray + 24 Chute Flank + 36 Far Field = 80).
     * Delegated directly to the Lean 4.16.0 extracted [VerifiedLeanKernel.witnessLocusCode].
     */
    fun witnessLocusOf(witness: CellCoord): WitnessLocus =
        WitnessLocus.entries[VerifiedLeanKernel.witnessLocusCode(row, col, witness.row, witness.col)]

    companion object {
        fun fromIndex(index: Int): CellCoord = CellCoord(index / 9, index % 9)
        val ALL: List<CellCoord> = (0 until 81).map { fromIndex(it) }
    }
}

enum class ProofPhase {
    STRATEGY,
    TACTICS,
    VICTORY
}

data class ProvedStepRecord(
    val stepNumber: Int,
    val cellIndex: Int,
    val digit: Int,
    val evidenceIndices: List<Int>,
    val par: Int,
    val solveTimeMs: Double,
    val aspProgram: String,
    val patternName: String = "",
    val locusSummary: String = "",
    val seatSummary: String = ""
) {
    val cellLabel: String get() = CellCoord.fromIndex(cellIndex).label
    val deltaFromPar: Int get() = evidenceIndices.size - par
}

data class InferenceBoard(
    val candidatesByIndex: List<Set<Int>>,
    val solveTimeMs: Double,
    val aspProgram: String
) {
    fun ambiguityAt(index: Int): Int = candidatesByIndex.getOrElse(index) { emptySet() }.size
    fun candidatesAt(index: Int): Set<Int> = candidatesByIndex.getOrElse(index) { emptySet() }

    /**
     * Ranks all still-unknown blank cells on [knownBoard] using Clingo 6's exact semantic
     * brave Ambiguity (MRV) with tie-breaking by known-peer degree, delegated directly to
     * Lean 4's strict partial-order comparator [VerifiedLeanKernel.mrvCellStrictlyTighter].
     */
    fun rankBlankCellsBySemanticMrv(knownBoard: List<Int>): List<Int> {
        val blanks = (0 until 81).filter { knownBoard.getOrElse(it) { 0 } == 0 }
        val peerDegree = IntArray(81) { idx ->
            val cell = CellCoord.fromIndex(idx)
            var count = 0
            for (otherIdx in 0 until 81) {
                if (knownBoard.getOrElse(otherIdx) { 0 } in 1..9 &&
                    cell.isPeerOf(CellCoord.fromIndex(otherIdx))
                ) {
                    count++
                }
            }
            count
        }
        return blanks.sortedWith { a, b ->
            val ambA = ambiguityAt(a)
            val ambB = ambiguityAt(b)
            when {
                VerifiedLeanKernel.mrvCellStrictlyTighter(ambA, peerDegree[a], ambB, peerDegree[b]) -> -1
                VerifiedLeanKernel.mrvCellStrictlyTighter(ambB, peerDegree[b], ambA, peerDegree[a]) -> 1
                else -> a.compareTo(b)
            }
        }
    }

    companion object {
        val FULL_AMBIGUITY: InferenceBoard = InferenceBoard(
            candidatesByIndex = List(81) { (1..9).toSet() },
            solveTimeMs = 0.0,
            aspProgram = ""
        )
    }
}

data class StrategyHintResult(
    val optimalConclusions: Set<Int>,
    val minPar: Int,
    val solveTimeMs: Double,
    val aspProgram: String
)

data class TacticsHintResult(
    val conclusionIndex: Int,
    val par: Int,
    val optimalPremises: Set<Int>,
    val solveTimeMs: Double,
    val aspProgram: String
)

sealed class PuzzleValidationResult {
    data class ValidUnique(
        val solution: List<Int>,
        val solveTimeMs: Double
    ) : PuzzleValidationResult()

    data class MultipleSolutions(
        val firstSolution: List<Int>,
        val solveTimeMs: Double
    ) : PuzzleValidationResult()

    data class Invalid(val message: String) : PuzzleValidationResult()
}
