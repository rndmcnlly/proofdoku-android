package org.designreasoning.proofdoku.engine

import kotlin.random.Random

/**
 * Element of the full 9x9 Sudoku automorphism group of order
 *   2 * (3!)^8 * 9! = 1,218,998,108,160.
 *
 * Applying any [SudokuAutomorphism] to a valid Sudoku board strictly preserves:
 *  - Global uniqueness of the solution (Golden Rule invariant),
 *  - All peer relations (`VerifiedLeanKernel.isPeer`),
 *  - Exact 5-orbit [WitnessLocus] structure (`4 + 4 + 12 + 24 + 36 = 80`),
 *  - Minimum Witness count (Par) and [ProofPatternClass] at every step of the proof tree.
 */
class SudokuAutomorphism(
    val transpose: Boolean,
    val bandPerm: IntArray,
    val stackPerm: IntArray,
    val rowPerms: Array<IntArray>,
    val colPerms: Array<IntArray>,
    val digitPerm: IntArray
) {
    init {
        require(bandPerm.size == 3 && stackPerm.size == 3)
        require(rowPerms.size == 3 && colPerms.size == 3)
        require(digitPerm.size == 10 && digitPerm[0] == 0)
    }

    fun transformIndex(index: Int): Int {
        val rawRow = index / 9
        val rawCol = index % 9
        val r = if (transpose) rawCol else rawRow
        val c = if (transpose) rawRow else rawCol
        val band = r / 3
        val stack = c / 3
        val newRow = bandPerm[band] * 3 + rowPerms[band][r % 3]
        val newCol = stackPerm[stack] * 3 + colPerms[stack][c % 3]
        return newRow * 9 + newCol
    }

    fun transformDigit(digit: Int): Int =
        if (digit in 1..9) digitPerm[digit] else 0

    fun transformBoard(board: List<Int>): List<Int> {
        require(board.size == 81) { "Expected 81-cell Sudoku board, got ${board.size}" }
        val result = IntArray(81)
        for (i in 0 until 81) {
            result[transformIndex(i)] = transformDigit(board[i])
        }
        return result.toList()
    }

    companion object {
        fun random(random: Random = Random.Default): SudokuAutomorphism {
            fun perm3(): IntArray {
                val arr = intArrayOf(0, 1, 2)
                for (i in 2 downTo 1) {
                    val j = random.nextInt(i + 1)
                    val tmp = arr[i]; arr[i] = arr[j]; arr[j] = tmp
                }
                return arr
            }

            val digits = IntArray(10) { it }
            for (i in 9 downTo 2) {
                val j = 1 + random.nextInt(i)
                val tmp = digits[i]; digits[i] = digits[j]; digits[j] = tmp
            }

            return SudokuAutomorphism(
                transpose = random.nextBoolean(),
                bandPerm = perm3(),
                stackPerm = perm3(),
                rowPerms = Array(3) { perm3() },
                colPerms = Array(3) { perm3() },
                digitPerm = digits
            )
        }
    }
}
