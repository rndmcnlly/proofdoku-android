package org.designreasoning.proofdoku.engine

object ClingoProgramBuilder {

    const val SUDOKU_BASE_CODE = """
num(1..9).
cage(I,J, ((((I-1) / 3) * 3) + ((J-1) / 3)) + 1) :- num(I); num(J).

1 { fill(I,J, D): num(D) } 1 :- num(I); num(J). % one per cell
1 { fill(I,J, D): num(I) } 1 :- num(D); num(J). % one per row
1 { fill(I,J, D): num(J) } 1 :- num(I); num(D). % one per col
1 { fill(I,J, D): cage(I,J,C) } 1 :- num(C); num(D). % one per cage

#show fill/3.
"""

    private const val STRATEGY_ARGUMENTS_TEMPLATE = """
num(1..9).
cage(I,J, ((((I-1) / 3) * 3) + ((J-1) / 3)) + 1) :- num(I); num(J).

#external clued(I,J) : num(I), num(J). [free]

% guess a premise set from currently known cells and one blank conclusion cell
1 { premise(I,J): num(I), num(J) }.
:- premise(I,J), not clued(I,J).
1 { conclusion(I,J): num(I), num(J) } 1.
:- conclusion(I,J), clued(I,J).

% deny the existence of an alternative solution violating the conclusion when premises hold
alt_fill(I,J,D): num(D) :- num(I); num(J).
bot :- alt_fill(I,J,D); premise(I,J); not fill(I,J,D).
bot :- alt_fill(I,J,D); conclusion(I,J); fill(I,J,D).
bot :- 2 { alt_fill(I,J,D): num(D) }; num(I); num(J).
bot :- 2 { alt_fill(I,J,D): num(I) }; num(D); num(J).
bot :- 2 { alt_fill(I,J,D): num(J) }; num(I); num(D).
bot :- 2 { alt_fill(I,J,D): cage(I,J,C) }; num(C); num(D).
alt_fill(I,J,D) :- bot; num(I); num(J); num(D).
:- not bot.

#minimize { 1,I,J: premise(I,J) }.
#show conclusion/2.
"""

    private const val TACTICS_ARGUMENTS_TEMPLATE = """
num(1..9).
cage(I,J, ((((I-1) / 3) * 3) + ((J-1) / 3)) + 1) :- num(I); num(J).

#external clued(I,J) : num(I), num(J). [free]
#external conclusion(I,J) : num(I), num(J). [free]
#external forced_premise(I,J) : num(I), num(J). [free]

1 { premise(I,J): num(I), num(J) }.
:- premise(I,J), not clued(I,J).
premise(I,J) :- forced_premise(I,J).

% deny the existence of an alternative solution violating the target conclusion when premises hold
alt_fill(I,J,D): num(D) :- num(I); num(J).
bot :- alt_fill(I,J,D); premise(I,J); not fill(I,J,D).
bot :- alt_fill(I,J,D); conclusion(I,J); fill(I,J,D).
bot :- 2 { alt_fill(I,J,D): num(D) }; num(I); num(J).
bot :- 2 { alt_fill(I,J,D): num(I) }; num(D); num(J).
bot :- 2 { alt_fill(I,J,D): num(J) }; num(I); num(D).
bot :- 2 { alt_fill(I,J,D): cage(I,J,C) }; num(C); num(D).
alt_fill(I,J,D) :- bot; num(I); num(J); num(D).
:- not bot.

#minimize { 1,I,J: premise(I,J) }.
#show premise/2.
"""

    fun boardToFillAtoms(board: List<Int>): List<String> = buildList {
        for (i in 0 until 81) {
            val v = board[i]
            if (v in 1..9) {
                add("fill(${1 + (i / 9)},${1 + (i % 9)},$v)")
            }
        }
    }

    fun boardToCellAtoms(board: List<Int>, predicate: String): List<String> = buildList {
        for (i in 0 until 81) {
            if (board[i] in 1..9) {
                add("$predicate(${1 + (i / 9)},${1 + (i % 9)})")
            }
        }
    }

    fun cellAtom(index: Int, predicate: String): String =
        "$predicate(${1 + (index / 9)},${1 + (index % 9)})"

    fun convertBoardToFacts(board: List<Int>, predicate: String): String = buildString {
        for (i in 0 until 81) {
            val v = board[i]
            if (v in 1..9) {
                append(predicate)
                append('(')
                append(1 + (i / 9))
                append(',')
                append(1 + (i % 9))
                append(',')
                append(v)
                append(").\n")
            }
        }
    }

    fun buildStrategyHintsBaseProgram(solvedBoard: List<Int>): String =
        STRATEGY_ARGUMENTS_TEMPLATE + "\n" + convertBoardToFacts(solvedBoard, "fill")

    fun buildTacticsHintsBaseProgram(solvedBoard: List<Int>): String =
        TACTICS_ARGUMENTS_TEMPLATE + "\n" + convertBoardToFacts(solvedBoard, "fill")

    fun formatIncrementalInspection(
        baseProgram: String,
        modeSummary: String,
        activeAtoms: List<String>
    ): String = buildString {
        append(baseProgram.trim())
        append("\n\n% Solver mode: ")
        append(modeSummary)
        append("\n% Active assumptions (zero re-grounding):\n")
        if (activeAtoms.isEmpty()) {
            append("% (none)\n")
        } else {
            for (atom in activeAtoms) {
                append("% assume +")
                append(atom)
                append(".\n")
            }
        }
    }
}
