package com.example.engine

data class CellCoord(val row: Int, val col: Int) {
    init {
        require(row in 0..8 && col in 0..8) { "Cell coordinates out of bounds: ($row, $col)" }
    }

    val index: Int get() = row * 9 + col
    val box: Int get() = (row / 3) * 3 + (col / 3)
    val label: String get() = "R${row + 1}C${col + 1}"

    fun isPeerOf(other: CellCoord): Boolean =
        this != other && (row == other.row || col == other.col || box == other.box)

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
    val aspProgram: String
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
