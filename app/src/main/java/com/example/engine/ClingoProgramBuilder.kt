package com.example.engine

object ClingoProgramBuilder {

    const val INFERENCES_CODE = """
num(1..9).
cage(I,J, ((((I-1) / 3) * 3) + ((J-1) / 3)) + 1) :- num(I); num(J).

1 { fill(I,J, D): num(D) } 1 :- num(I); num(J). % one per cell
1 { fill(I,J, D): num(I) } 1 :- num(D); num(J). % one per row
1 { fill(I,J, D): num(J) } 1 :- num(I); num(D). % one per col
1 { fill(I,J, D): cage(I,J,C) } 1 :- num(C); num(D). % one per cage

fill(I,J, D) :- clue(I,J, D).

#show fill/3.
"""

    const val INCREMENTAL_INFERENCES_CODE = """
num(1..9).
cage(I,J, ((((I-1) / 3) * 3) + ((J-1) / 3)) + 1) :- num(I); num(J).

1 { fill(I,J, D): num(D) } 1 :- num(I); num(J). % one per cell
1 { fill(I,J, D): num(I) } 1 :- num(D); num(J). % one per row
1 { fill(I,J, D): num(J) } 1 :- num(I); num(D). % one per col
1 { fill(I,J, D): cage(I,J,C) } 1 :- num(C); num(D). % one per cage

#external clue(I,J, D) : num(I), num(J), num(D). [free]
fill(I,J, D) :- clue(I,J, D).

#show fill/3.
"""

    const val ARGUMENTS_CODE = """
num(1..9).
cage(I,J, ((((I-1) / 3) * 3) + ((J-1) / 3)) + 1) :- num(I); num(J).

clued(I,J) :- clue(I,J,D).

% guess a premise set and conclusion cell
1 { premise(I,J): clued(I,J) }.
1 { conclusion(I,J): num(I), num(J), not clued(I,J) } 1.

% deny the existence of an alternative solution that would violate the
% conclusion when the premises hold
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

    fun convertBoardToAtomNames(board: List<Int>, predicate: String): List<String> = buildList {
        for (i in 0 until 81) {
            val v = board[i]
            if (v in 1..9) {
                val r = 1 + (i / 9)
                val c = 1 + (i % 9)
                add("$predicate($r,$c,$v)")
            }
        }
    }

    fun convertBoardToFacts(board: List<Int>, predicate: String): String = buildString {
        for (i in 0 until 81) {
            val v = board[i]
            if (v in 1..9) {
                val r = 1 + (i / 9)
                val c = 1 + (i % 9)
                append(predicate)
                append('(')
                append(r)
                append(',')
                append(c)
                append(',')
                append(v)
                append(").\n")
            }
        }
    }

    fun buildSolvePuzzleProgram(knownBoard: List<Int>): String =
        INFERENCES_CODE + "\n" + convertBoardToFacts(knownBoard, "clue")

    fun buildComputeInferencesProgram(evidenceBoard: List<Int>): String =
        INFERENCES_CODE + "\n" + convertBoardToFacts(evidenceBoard, "clue")

    fun buildIncrementalInspectionProgram(evidenceBoard: List<Int>): String =
        INCREMENTAL_INFERENCES_CODE + "\n% Active #external assumptions (no re-grounding):\n" +
            convertBoardToFacts(evidenceBoard, "% assume +clue")
                .ifBlank { "% No active assumptions\n" }

    fun buildStrategyHintsProgram(knownBoard: List<Int>, solvedBoard: List<Int>): String =
        ARGUMENTS_CODE + "\n" +
            convertBoardToFacts(knownBoard, "clue") +
            convertBoardToFacts(solvedBoard, "fill")

    fun buildTacticsHintsProgram(
        knownBoard: List<Int>,
        solvedBoard: List<Int>,
        evidenceBoard: List<Int>,
        conclusionIndex: Int
    ): String {
        val r = 1 + (conclusionIndex / 9)
        val c = 1 + (conclusionIndex % 9)
        val conclusionConstraint = """
            :- not conclusion($r,$c).
            premise(I,J) :- premise_tag(I,J,V).
            #show premise/2.
        """.trimIndent()
        return ARGUMENTS_CODE + "\n" +
            convertBoardToFacts(knownBoard, "clue") +
            convertBoardToFacts(solvedBoard, "fill") +
            convertBoardToFacts(evidenceBoard, "premise_tag") +
            conclusionConstraint + "\n"
    }
}
