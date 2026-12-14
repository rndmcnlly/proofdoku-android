package org.designreasoning.proofdoku.engine

/**
 * Interactive engineering exhibits embedded inside the AI Engine Monograph chapters.
 */
enum class EngineExhibitType {
    ASP_PIPELINE_INSPECTOR,
    LIVE_MRV_COMPARATOR,
    SATURATION_TRACE_EXPLORER,
    INCREMENTAL_SESSIONS_MAP,
    DETECTOR_VALIDATION_PIPELINE,
    LIVE_LEAN_EXTRACTION_WORKBENCH,
    NEUROSYMBOLIC_ARCHITECTURE_MAP
}

data class EngineCodeSnippet(
    val title: String,
    val languageTag: String,
    val sourcePath: String,
    val code: String
)

data class EngineCallout(
    val label: String,
    val statement: String,
    val footnote: String
)

data class EngineSection(
    val heading: String,
    val paragraphs: List<String>,
    val snippet: EngineCodeSnippet? = null,
    val callout: EngineCallout? = null
)

data class EngineChapter(
    val id: String,
    val numeral: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val readingMinutes: Int,
    val isInterlude: Boolean = false,
    val vignetteTitle: String? = null,
    val vignetteBody: String? = null,
    val epigraph: String,
    val sections: List<EngineSection>,
    val exhibit: EngineExhibitType
)

data class AspSessionBlueprint(
    val id: String,
    val name: String,
    val complexityClass: String,
    val flags: String,
    val externals: List<String>,
    val assumeFalsePolicy: String,
    val roleSummary: String
)

data class ExtractedFunctionShowcase(
    val id: String,
    val name: String,
    val signature: String,
    val theoremName: String,
    val theoremSummary: String,
    val leanSource: String,
    val kotlinGenerated: String,
    val productionCaller: String
)

/**
 * Companion mini-book for the software engineer turned aspirational AI researcher:
 * an accurate, systems-level field guide to the on-device symbolic AI inside Proofdoku,
 * culminating in genuine Lean 4.16.0 -> Kotlin AST extraction.
 */
object EngineMonographCatalog {

    const val BOOK_TITLE = "Engine Monograph"
    const val BOOK_SUBTITLE = "On-Device Symbolic AI: ASP, Pattern Engines & Verified Lean 4 Extraction"
    const val BOOK_EDITION = "Systems Edition · Clingo 6.0.0 WASM + Lean ${VerifiedLeanKernel.LEAN_VERSION}"

    /**
     * Live Clingo-verified Par-7 Double Ghost Lock board (Theorem R3C9 = 7, index 26)
     * used in Chapter II's interactive Local MRV vs. Clingo Semantic MRV exhibit.
     *
     * Under these 7 Witnesses alone:
     *   - Local peer elimination sees only {9, 8, 3, 1} among R3C9's 20 peers, leaving
     *     R3C9 with 5 locally legal digits ({2, 4, 5, 6, 7}) — completely invisible to local MRV!
     *   - Clingo 6 brave consequence reasoning (`--enum-mode=brave,query`) discovers the
     *     double cross-Cage virtual pointing beams and collapses R3C9's semantic Ambiguity to 1 ({7}).
     */
    val mrvDemoTheoremIndex: Int = ProofMonographCatalog.platePar7GhostLock.theoremIndex
    val mrvDemoTheoremDigit: Int = ProofMonographCatalog.platePar7GhostLock.theoremDigit
    val mrvDemoKnownBoard: List<Int> = List(81) { idx ->
        ProofMonographCatalog.platePar7GhostLock.witnesses[idx] ?: 0
    }

    /**
     * Computes classical local peer-elimination candidate counts (Naive Local MRV)
     * using ONLY the 20 direct Sudoku peers of each cell (zero cross-Cage inference).
     */
    fun computeLocalPeerCandidates(board: List<Int>): List<Set<Int>> {
        return List(81) { idx ->
            val known = board.getOrElse(idx) { 0 }
            if (known in 1..9) {
                setOf(known)
            } else {
                val cell = CellCoord.fromIndex(idx)
                val usedByPeers = mutableSetOf<Int>()
                for (otherIdx in 0 until 81) {
                    val d = board.getOrElse(otherIdx) { 0 }
                    if (d in 1..9 && cell.isPeerOf(CellCoord.fromIndex(otherIdx))) {
                        usedByPeers.add(d)
                    }
                }
                (1..9).filterTo(mutableSetOf()) { it !in usedByPeers }
            }
        }
    }

    val sessions: List<AspSessionBlueprint> = listOf(
        AspSessionBlueprint(
            id = "validate",
            name = "SESSION_VALIDATE",
            complexityClass = "NP (SAT / Uniqueness)",
            flags = "--models=2",
            externals = listOf("#external fill(I,J,D) : cell(I,J), num(D)."),
            assumeFalsePolicy = "assumeFalseWhenAbsent = false (open blanks remain free)",
            roleSummary = "Proves whether a composed or pasted 81-cell grid has 0, 1 (ValidUnique), or ≥2 completions."
        ),
        AspSessionBlueprint(
            id = "inferences",
            name = "SESSION_INFERENCES",
            complexityClass = "co-NP / Brave Union",
            flags = "--enum-mode=brave,query --project --models=0",
            externals = listOf("#external fill(I,J,D) : cell(I,J), num(D)."),
            assumeFalsePolicy = "assumeFalseWhenAbsent = false · lastWitnessOnly = true",
            roleSummary = "Runs on every Witness tap to compute exact semantic Ambiguity (1..9 candidates) across ALL completions."
        ),
        AspSessionBlueprint(
            id = "strategy",
            name = "SESSION_STRATEGY",
            complexityClass = "Σ₂ᴾ Disjunctive + OptN",
            flags = "--opt-mode=optN --enum-mode=brave --project --models=0",
            externals = listOf("#external clued(I,J) : cell(I,J)."),
            assumeFalsePolicy = "assumeFalseWhenAbsent = true (only known cells may be premises)",
            roleSummary = "Finds ALL blank cells achieving the global minimum Par over the current board using Eiter–Gottlob saturation."
        ),
        AspSessionBlueprint(
            id = "tactics",
            name = "SESSION_TACTICS",
            complexityClass = "Σ₂ᴾ Disjunctive + OptN",
            flags = "--opt-mode=optN --enum-mode=brave --project --models=0",
            externals = listOf(
                "#external clued(I,J) : cell(I,J).",
                "#external conclusion(I,J) : cell(I,J).",
                "#external forced_premise(I,J) : cell(I,J)."
            ),
            assumeFalsePolicy = "assumeFalseWhenAbsent = true (pins Theorem & active Witnesses)",
            roleSummary = "Given a chosen Theorem, computes exact Par and the union of all Par-optimal Witnesses in a single solve."
        )
    )

    val extractedFunctions: List<ExtractedFunctionShowcase> = listOf(
        ExtractedFunctionShowcase(
            id = "cageOf",
            name = "cageOf",
            signature = "cageOf(r: Int, c: Int): Int",
            theoremName = "cageOf_lt_nine",
            theoremSummary = "∀ r < 9, ∀ c < 9, cageOf r c < 9 (range safety across all 81 cells).",
            leanSource = """def cageOf (r c : Nat) : Nat :=
  (r / 3) * 3 + (c / 3)""",
            kotlinGenerated = """fun cageOf(r: Int, c: Int): Int =
    (((r / 3) * 3) + (c / 3))""",
            productionCaller = "CellCoord.cage (SudokuBoard.kt)"
        ),
        ExtractedFunctionShowcase(
            id = "cageSeatCode",
            name = "cageSeatCode",
            signature = "cageSeatCode(lr: Int, lc: Int): Int",
            theoremName = "cageSeatCode_partition",
            theoremSummary = "Total in 0..2 and partitions the 3×3 local grid into strictly 4 Corners, 4 Edges, 1 Center.",
            leanSource = """def cageSeatCode (lr lc : Nat) : Nat :=
  if lr == 1 && lc == 1 then 2
  else if (lr == 0 || lr == 2) && (lc == 0 || lc == 2) then 0
  else 1""",
            kotlinGenerated = """fun cageSeatCode(lr: Int, lc: Int): Int =
    (if (((lr == 1) && (lc == 1))) 2 else (if ((((lr == 0) || (lr == 2)) && ((lc == 0) || (lc == 2)))) 0 else 1))""",
            productionCaller = "CageSeat.fromLocal (ProofTaxonomy.kt)"
        ),
        ExtractedFunctionShowcase(
            id = "isPeer",
            name = "isPeer",
            signature = "isPeer(r1: Int, c1: Int, r2: Int, c2: Int): Boolean",
            theoremName = "isPeer_count_20_all81",
            theoremSummary = "Proved irreflexive, symmetric, and strictly 20 peers for every one of the 81 cells.",
            leanSource = """def isPeer (r1 c1 r2 c2 : Nat) : Bool :=
  (!(r1 == r2 && c1 == c2)) &&
    (r1 == r2 || c1 == c2 || cageOf r1 c1 == cageOf r2 c2)""",
            kotlinGenerated = """fun isPeer(r1: Int, c1: Int, r2: Int, c2: Int): Boolean =
    (!(((r1 == r2) && (c1 == c2))) && (((r1 == r2) || (c1 == c2)) || (cageOf(r1, c1) == cageOf(r2, c2))))""",
            productionCaller = "CellCoord.isPeerOf (SudokuBoard.kt)"
        ),
        ExtractedFunctionShowcase(
            id = "witnessLocusCode",
            name = "witnessLocusCode",
            signature = "witnessLocusCode(tr: Int, tc: Int, wr: Int, wc: Int): Int",
            theoremName = "witnessLocusCode_orbits_all81",
            theoremSummary = "Partitions the 80 non-self cells into exact 4+4+12+24+36 orbits for all 81 Theorems; code ≤ 2 ↔ isPeer.",
            leanSource = """def witnessLocusCode (tr tc wr wc : Nat) : Nat :=
  if cageOf tr tc == cageOf wr wc then
    if tr == wr || tc == wc then 0 else 1
  else if tr == wr || tc == wc then 2
  else if tr / 3 == wr / 3 || tc / 3 == wc / 3 then 3
  else 4""",
            kotlinGenerated = """fun witnessLocusCode(tr: Int, tc: Int, wr: Int, wc: Int): Int =
    (if ((cageOf(tr, tc) == cageOf(wr, wc))) (if (((tr == wr) || (tc == wc))) 0 else 1) else (if (((tr == wr) || (tc == wc))) 2 else (if ((((tr / 3) == (wr / 3)) || ((tc / 3) == (wc / 3)))) 3 else 4)))""",
            productionCaller = "CellCoord.witnessLocusOf (SudokuBoard.kt)"
        ),
        ExtractedFunctionShowcase(
            id = "classifyPatternCode",
            name = "classifyPatternCode",
            signature = "classifyPatternCode(isPeerSweep, isDirectCage, isDirectLine, sameDigitCount, otherDigitCount, extraForced, bivalueCells): Int",
            theoremName = "classifyPatternCode_atomic_iff_virtual",
            theoremSummary = "Total in 0..7; Peer Sweep has top priority; extraForced = 0 ↔ Virtual Atomic (Ghost/Subset Lock).",
            leanSource = """def classifyPatternCode
    (isPeerSweep isDirectCage isDirectLine : Bool)
    (sameDigitCount otherDigitCount extraForced bivalueCells : Nat) : Nat :=
  if isPeerSweep then 3
  else if isDirectCage && otherDigitCount == 0 then 0
  else if isDirectCage then 1
  else if isDirectLine then 2
  else if extraForced == 0 && (2 ≤ bivalueCells || sameDigitCount == 0) then 5
  else if extraForced == 0 then 4
  else if extraForced == 1 then 6
  else 7""",
            kotlinGenerated = """fun classifyPatternCode(isPeerSweep: Boolean, isDirectCage: Boolean, isDirectLine: Boolean, sameDigitCount: Int, otherDigitCount: Int, extraForced: Int, bivalueCells: Int): Int =
    (if (isPeerSweep) 3 else (if ((isDirectCage && (otherDigitCount == 0))) 0 else (if (isDirectCage) 1 else (if (isDirectLine) 2 else (if (((extraForced == 0) && ((2 <= bivalueCells) || (sameDigitCount == 0)))) 5 else (if ((extraForced == 0)) 4 else (if ((extraForced == 1)) 6 else 7)))))))""",
            productionCaller = "ProofTaxonomyClassifier.classify (ProofTaxonomy.kt)"
        ),
        ExtractedFunctionShowcase(
            id = "mrvCellStrictlyTighter",
            name = "mrvCellStrictlyTighter",
            signature = "mrvCellStrictlyTighter(ambA: Int, degA: Int, ambB: Int, degB: Int): Boolean",
            theoremName = "mrvCellStrictlyTighter_trans",
            theoremSummary = "Proved irreflexive, asymmetric, and transitive — a mathematically sound strict partial order for JVM TimSort.",
            leanSource = """def mrvCellStrictlyTighter (ambA degA ambB degB : Nat) : Bool :=
  (ambA < ambB) || (ambA == ambB && degB < degA)""",
            kotlinGenerated = """fun mrvCellStrictlyTighter(ambA: Int, degA: Int, ambB: Int, degB: Int): Boolean =
    ((ambA < ambB) || ((ambA == ambB) && (degB < degA)))""",
            productionCaller = "InferenceBoard.rankBlankCellsBySemanticMrv (SudokuBoard.kt)"
        ),
        ExtractedFunctionShowcase(
            id = "par7ProofCountFromChirality",
            name = "par7ProofCountFromChirality",
            signature = "par7ProofCountFromChirality(chi: Int): Int",
            theoremName = "par7ProofCount_bounds",
            theoremSummary = "For valid Chute-Chirality χ(T) ∈ 0..4, guarantees 208 ≤ count ≤ 212.",
            leanSource = """def par7ProofCountFromChirality (chi : Nat) : Nat :=
  208 + chi""",
            kotlinGenerated = """fun par7ProofCountFromChirality(chi: Int): Int =
    (208 + chi)""",
            productionCaller = "Par-7 Chute-Chirality invariant (ProofMonograph & EngineMonograph)"
        )
    )

    val chapters: List<EngineChapter> = listOf(
        EngineChapter(
            id = "ch_basic_asp",
            numeral = "I",
            title = "Basic ASP: Four Rules, Zero Backtrackers",
            subtitle = "Declarative stable-model programming vs. imperative search trees",
            tag = "Basic ASP · NP",
            readingMinutes = 4,
            epigraph = "\"State what a valid solution is; let a conflict-driven solver decide how to search.\"",
            sections = listOf(
                EngineSection(
                    heading = "Why Proofdoku Has No Kotlin Backtracking Loop",
                    paragraphs = listOf(
                        "When most software engineers build a Sudoku engine, they write a recursive depth-first search in Kotlin with bitmasks, candidate arrays, and a hand-coded heuristic. That works fine for filling in 81 digits — and collapses the moment you ask harder questions like: 'Which subset of 5 clues proves R4C6 without leaking into the rest of the puzzle?'",
                        "Proofdoku takes a declarative AI route: Answer Set Programming (ASP). Instead of telling the phone HOW to search, we give Potassco Clingo 6 four first-order cardinality rules declaring WHAT a 9×9 Sudoku is. Clingo's grounder compiles those 4 rules into 729 propositional fill(I,J,D) atoms and 324 uniqueness constraints; Clingo's internal CDCL solver (clasp) then handles unit propagation, conflict analysis, clause learning, and restarts natively in WebAssembly."
                    ),
                    snippet = EngineCodeSnippet(
                        title = "The Complete Sudoku Axiom Base",
                        languageTag = "ASP (Clingo 6)",
                        sourcePath = "ClingoProgramBuilder.kt · SUDOKU_BASE_CODE",
                        code = """num(1..9). cell(1..9, 1..9).
1 { fill(I,J,D) : num(D) } 1 :- cell(I,J).
1 { fill(I,J,D) : num(J) } 1 :- num(I), num(D).
1 { fill(I,J,D) : num(I) } 1 :- num(J), num(D).
1 { fill(I,J,D) : cell(I,J), (I-1)/3==BI, (J-1)/3==BJ } 1
    :- BI=0..2, BJ=0..2, num(D)."""
                    )
                ),
                EngineSection(
                    heading = "Uniqueness Checking in One Flag (--models=2)",
                    paragraphs = listOf(
                        "Because ASP is model-based rather than algorithm-specific, validating a manually composed or pasted puzzle requires zero extra logic. We feed the clues into SESSION_VALIDATE and ask Clingo for at most two stable models (`--models=2`): 0 models means contradictory clues, 1 model proves a unique Sudoku solution (`ValidUnique`), and 2 models immediately halts and flags `MultipleSolutions`."
                    ),
                    callout = EngineCallout(
                        label = "Systems Takeaway",
                        statement = "One 5-line declarative axiom base powers puzzle validation, live Ambiguity heatmaps, Par optimization, and Tactics hints.",
                        footnote = "No named-trick rulebook (`if xWing() ... else if swordfish() ...`) exists anywhere in Proofdoku's engine."
                    )
                )
            ),
            exhibit = EngineExhibitType.ASP_PIPELINE_INSPECTOR
        ),

        EngineChapter(
            id = "ch_brave_mrv",
            numeral = "II",
            title = "Brave Consequences & Semantic MRV",
            subtitle = "Exact logical entailment beats local arc-consistency heuristics",
            tag = "Brave ASP · MRV",
            readingMinutes = 5,
            epigraph = "\"Local MRV counts what immediate neighbors forbid. Brave reasoning computes what logic itself permits.\"",
            sections = listOf(
                EngineSection(
                    heading = "Honest Accounting: Where Is MRV in Proofdoku?",
                    paragraphs = listOf(
                        "If you inspect Proofdoku's Kotlin engine looking for a classical CSP MRV (Minimum Remaining Values) backtracker, you won't find one — and that is deliberate. Inside Clingo 6, the `clasp` CDCL engine already maintains watched literals, unit propagation, and VSIDS/LBD activity heuristics that vastly outperform naïve MRV backtracking on hard combinatorial boards.",
                        "Instead, MRV reappears at a *higher semantic layer*: guiding the human player and ranking cells by true logical freedom! On every Witness tap, Proofdoku queries `SESSION_INFERENCES` with `--enum-mode=brave,query --project --models=0`."
                    ),
                    snippet = EngineCodeSnippet(
                        title = "Brave Consequence Projection",
                        languageTag = "ASP + Clingo Flags",
                        sourcePath = "ClingoProofService.kt · computeInferences()",
                        code = """% Flags: --enum-mode=brave,query --project --models=0
% Option: lastWitnessOnly = true (returns union of all models)
#show fill/3.
% Result: fill(I,J,D) appears iff SOME valid Sudoku completion
% agreeing with the cited Witnesses places digit D at (I,J)."""
                    )
                ),
                EngineSection(
                    heading = "Why Brave Ambiguity Is Strictly Stronger Than Local MRV",
                    paragraphs = listOf(
                        "A classical local MRV heuristic eliminates only digits visible in a cell's 20 direct peers. That misses every cross-Cage Ghost Lock, naked pair, X-Wing, and forcing chain. Clingo's brave union computes the exact semantic candidate set across ALL valid completions: when `ambiguityAt(cell) == 1`, the cell is mathematically proved — even if 5 digits are still locally legal among its direct peers!",
                        "When Proofdoku ranks blanks (`InferenceBoard.rankBlankCellsBySemanticMrv`), it orders cells by semantic brave Ambiguity first and breaks ties by known-peer degree using our Lean-4-verified strict partial order `VerifiedLeanKernel.mrvCellStrictlyTighter`."
                    ),
                    callout = EngineCallout(
                        label = "Interactive Experiment Below",
                        statement = "Toggle between Local Peer-MRV and Clingo 6 Brave Semantic MRV on a real Par-7 Double Ghost Lock board.",
                        footnote = "Watch Theorem R3C9 drop from 5 locally legal digits ({2,4,5,6,7}) straight to semantic Ambiguity 1 ({7})."
                    )
                )
            ),
            exhibit = EngineExhibitType.LIVE_MRV_COMPARATOR
        ),

        EngineChapter(
            id = "ch_disjunctive_opt",
            numeral = "III",
            title = "Disjunctive Saturation (Σ₂ᴾ) & Optimization",
            subtitle = "Encoding ∃W ∀S' minimal-proof search inside a single ASP program",
            tag = "Disjunctive ASP · OptN",
            readingMinutes = 6,
            epigraph = "\"A single NP call asks whether one solution exists. Finding Par asks whether a clue set rules out EVERY counterexample.\"",
            sections = listOf(
                EngineSection(
                    heading = "Why Par Exceeds NP: The ∃∀ Quantifier Alternation",
                    paragraphs = listOf(
                        "Checking whether a Witness set `W` proves `T = d` is co-NP (no completion may place `d' ≠ d` at `T`). Asking for the *smallest* Witness set `W` that proves `T = d` adds an outer existential quantifier: `∃W (|W| ≤ k ∧ ∀S' (Sudoku(S') ∧ S' ⊨ W ⇒ S'(T) = d))`. That places Strategy & Tactics hint synthesis squarely in Σ₂ᴾ — the second level of the Polynomial Hierarchy!",
                        "Naive software architectures try to solve this with an outer loop guessing subsets `W` and calling a solver per subset — combinatorial death when 30+ clues exist (`C(30,7) > 2,000,000`). Clingo 6 solves Σ₂ᴾ natively via **Disjunctive ASP** and the **Eiter–Gottlob Saturation** technique."
                    ),
                    snippet = EngineCodeSnippet(
                        title = "Eiter–Gottlob Saturation + Par Minimization",
                        languageTag = "Disjunctive ASP",
                        sourcePath = "ClingoProgramBuilder.kt · buildTacticsHintBaseProgram()",
                        code = """% 1. Existential guess of Witnesses among known clues:
{ premise(I,J) } :- clued(I,J).
premise(I,J) :- forced_premise(I,J).

% 2. Universal counterexample via disjunctive head:
alt_fill(I,J,D) : num(D) :- cell(I,J).
bot :- premise(I,J), sol(I,J,D), not alt_fill(I,J,D).
bot :- conclusion(I,J), sol(I,J,D), alt_fill(I,J,D).
bot :- alt_fill(I,J,D1), alt_fill(I,J,D2), D1 < D2.
% ... (row, column, and Cage conflict rules into bot) ...

% 3. Saturate all atoms when counterexample fails; forbid non-saturated models:
alt_fill(I,J,D) :- bot, cell(I,J), num(D).
:- not bot.

% 4. Optimize minimal Par across all optimal answer sets (--opt-mode=optN):
#minimize { 1,I,J : premise(I,J) }."""
                    )
                ),
                EngineSection(
                    heading = "How Saturation Works — And a Real Clingo 6 Pitfall",
                    paragraphs = listOf(
                        "Read those last two lines twice: if ANY valid Sudoku counterexample `alt_fill` agrees with all chosen `premise(I,J)` while placing a *different* digit at `conclusion(I,J)`, it avoids triggering `bot` — producing a strictly smaller subset of atoms that violates the ASP minimality check for the saturated model! Therefore, the saturated model survives **if and only if every single counterexample hits `bot`**.",
                        "Adding `#minimize { 1,I,J : premise(I,J) }` with `--opt-mode=optN --enum-mode=brave` instructs Clingo to return the exact union of all Par-optimal Witnesses (or Par-optimal Theorems in `SESSION_STRATEGY`).",
                        "Real production war story: during development we discovered that combining `--enum-mode=brave,query` (which works great for `SESSION_INFERENCES`) with `--opt-mode=optN` on disjunctive saturation programs drops valid optimal Witnesses! Proofdoku explicitly uses `--enum-mode=brave` for optN sessions and locks that invariant in `ClingoProofServiceTest.kt`."
                    ),
                    callout = EngineCallout(
                        label = "Complexity Payoff",
                        statement = "One disjunctive saturation + optN solve replaces millions of subset-enumeration calls.",
                        footnote = "Par-4 through Par-9 Tactics hints typically finish in tens of milliseconds on a mid-range phone."
                    )
                )
            ),
            exhibit = EngineExhibitType.SATURATION_TRACE_EXPLORER
        ),

        EngineChapter(
            id = "ch_incremental_wasm",
            numeral = "IV",
            title = "Incremental Multi-Shot ASP in WASM",
            subtitle = "Zero re-grounding, #external atoms, LZMA1 streaming & CDCL reuse",
            tag = "Multi-Shot · WASM",
            readingMinutes = 5,
            epigraph = "\"Ground once at boot; flip truth values on #external assumptions for every tap.\"",
            sections = listOf(
                EngineSection(
                    heading = "Why Single-Shot Solving Fails Mobile Latency",
                    paragraphs = listOf(
                        "If Proofdoku passed a brand-new text string to Clingo every time you tapped a clue, Clingo would re-parse, re-ground 729 fill atoms and thousands of disjunctive rules, and throw away every learned CDCL conflict clause on every single tap.",
                        "Instead, Proofdoku uses Clingo 6's C++/WASM multi-shot Control API (`clingo_bridge.html` + `AspSolver.kt`). At startup — or once per opened puzzle for Strategy/Tactics — we ground a base program containing `#external` predicates (`fill/3`, `clued/2`, `conclusion/2`, `forced_premise/2`), call `indexAtoms()` to cache every ground atom's integer solver literal, and solve every subsequent tap via `solveWithAssumptions`."
                    ),
                    snippet = EngineCodeSnippet(
                        title = "Multi-Shot Assumption Vector",
                        languageTag = "Kotlin + JS/WASM Bridge",
                        sourcePath = "AspSolver.kt · IncrementalSession.solve()",
                        code = """// Grounded ONCE per puzzle; zero re-grounding per tap!
// Clued cells -> positive literals; absent #externals -> negative literals
session.solve(
    assumptions = activeClues.map { "clued(${'$'}r,${'$'}c)" }
                + "conclusion(${'$'}tr,${'$'}tc)",
    options = listOf("--opt-mode=optN", "--enum-mode=brave", "--project", "--models=0"),
    assumeFalseWhenAbsent = true
)"""
                    )
                ),
                EngineSection(
                    heading = "Zero-Network WebView Sandbox & LZMA1 Asset Compression",
                    paragraphs = listOf(
                        "Shipping a full C++ ASP grounder + CDCL solver inside a ~2.5 MB Android APK required systems discipline. Both `clingo.wasm` and `clingo.js` are packed as LZMA1-compressed assets (`~75%` smaller). On startup, a pure-Kotlin `LzmaDecoder` decompresses them off the main thread and feeds them to a headless WebView via `WebViewClient.shouldInterceptRequest` with `blockNetworkLoads = true` — 100% offline, zero sockets, zero cloud calls."
                    ),
                    callout = EngineCallout(
                        label = "CDCL Nogood Reuse",
                        statement = "Because `solveWithAssumptions` keeps the same Clingo Control instance alive, learned conflict clauses survive across taps.",
                        footnote = "Switching Witnesses on a hard puzzle reuses prior solver deductions rather than starting cold."
                    )
                )
            ),
            exhibit = EngineExhibitType.INCREMENTAL_SESSIONS_MAP
        ),

        EngineChapter(
            id = "ch_detectors_validation",
            numeral = "V",
            title = "Pattern Detectors & Symbolic Validation",
            subtitle = "Sub-millisecond geometry piggybacked on Clingo + zero-permission Grid Composer",
            tag = "Detectors · Validation",
            readingMinutes = 5,
            epigraph = "\"Never call a heavy solver — or request a device permission — when pure geometry and declarative validation give you exactness for free.\"",
            sections = listOf(
                EngineSection(
                    heading = "How ProofTaxonomyClassifier Runs in Under 0.1 Milliseconds",
                    paragraphs = listOf(
                        "Every time you prove a cell, Proofdoku labels the tactic (Four-Beam Cross-Hatch, Cage Squeeze, Line Squeeze, Peer Sweep, Ghost Lock, Subset Lock, Micro-Domino, or Domino Cascade) and decomposes your Witnesses into the 5 symmetry-invariant Witness Loci. Crucially, `ProofTaxonomyClassifier` makes **zero extra Clingo calls**.",
                        "How? By piggybacking on the brave `InferenceBoard` Clingo *already* computed on your last tap! Direct Cage/Line/Peer-Sweep checks require tiny constant-time loops over the 20 peers and 9 house cells. Everything beyond direct single-house logic is cleanly separated by inspecting `extraForced` (other blank cells with brave Ambiguity 1) and `bivalueCells` (blanks with Ambiguity 2) straight from the cached inference board."
                    )
                ),
                EngineSection(
                    heading = "Why We Cut Camera OCR: Tactile Grid Composer + Clingo 6 Gate",
                    paragraphs = listOf(
                        "An earlier prototype of Proofdoku included a camera OCR scanner, and we intentionally removed it. Heuristic pixel parsing sat uneasily beside a formally verified symbolic stack — and worse, declaring `android.permission.CAMERA` introduced hardware permission friction for a purely mathematical instrument.",
                        "Instead, Proofdoku ships a tactile **9×9 Grid Composer** (`PuzzleComposerScreen.kt`) paired with a two-stage symbolic gate: every tapped digit runs `VerifiedLeanKernel.isPeer` in O(1) to flag immediate row, column, or Cage collisions, while `SESSION_VALIDATE --models=2` proves global 0 / 1 / 2+ solution uniqueness (enforcing Sudoku's 17-clue uniqueness floor) before a custom or 81-digit pasted puzzle enters your library. The entire app now declares **zero Android permissions** — no camera, no storage, no internet."
                    ),
                    callout = EngineCallout(
                        label = "Pure Symbolic Stack · Zero Permissions",
                        statement = "Instant Lean peer checks catch typos as you tap; Clingo 6 proves global uniqueness; O(1) geometry classifies every proof.",
                        footnote = "Result: zero Android permissions, zero heuristic perception noise, and zero external ML runtimes."
                    )
                )
            ),
            exhibit = EngineExhibitType.DETECTOR_VALIDATION_PIPELINE
        ),

        EngineChapter(
            id = "ch_engineering_precipice",
            numeral = "VI",
            title = "Interlude · At the Engineering Precipice",
            subtitle = "Pushing past hand-ported code: genuine Lean 4 → Kotlin AST extraction",
            tag = "Interlude · Lean 4 Extraction",
            readingMinutes = 6,
            isInterlude = true,
            vignetteTitle = "THE SECOND PRECIPICE — VERIFIED THEORY VS. HAND-TYPED PRODUCTION CODE",
            vignetteBody = "In Proof Monograph we reached a mathematical precipice at Par 7 and pushed past it with Clingo 6 + Lean 4. Here we hit a software-engineering precipice: we had machine-checked Lean 4 theorems on one side of the repository, and hand-written Kotlin copies of those same geometric, taxonomy, and MRV functions on the other. Could we close that trust gap for real — compiling Lean 4 kernel ASTs directly into production Kotlin running inside this Android app? We tried it. It worked — cleanly, honestly, and with an illuminating architectural boundary.",
            epigraph = "\"Beware of bugs in the above code; I have only proved it correct, not tried it — unless the compiler itself extracts the code you run.\"",
            sections = listOf(
                EngineSection(
                    heading = "What We Actually Built: proofs/ExtractKotlin.lean",
                    paragraphs = listOf(
                        "We did not fake extraction with string templates or hand-copied comments. We wrote a standalone Lean 4.16.0 metaprogram (`proofs/ExtractKotlin.lean`) that imports the `Lean` compiler library, loads the compiled kernel environment `proofs/ProofdokuKernel.olean`, and runs a strict two-stage pipeline:",
                        "1. Axiom Gate: It runs `Lean.CollectAxioms.collect` over all **15 machine-checked theorems** in `ProofdokuKernel.lean`. If ANY theorem depends on `sorryAx` or `Lean.ofReduceBool`, extraction aborts with a non-zero exit code. Only standard Lean foundations (`propext`, `Quot.sound`, `Classical.choice`) are permitted.",
                        "2. Kernel AST Translation: For each of the 7 exported functions (`cageOf`, `cageSeatCode`, `isPeer`, `witnessLocusCode`, `classifyPatternCode`, `mrvCellStrictlyTighter`, `par7ProofCountFromChirality`), it opens the kernel-typechecked `ConstantInfo.defnInfo` lambda via `Meta.lambdaTelescope`, walks the actual `Lean.Expr` tree, and emits `app/src/main/java/org/designreasoning/proofdoku/engine/VerifiedLeanKernel.kt`."
                    ),
                    snippet = EngineCodeSnippet(
                        title = "Real Lean 4.16.0 Extraction Command & Output",
                        languageTag = "Lean 4 Compiler Pipeline",
                        sourcePath = "proofs/ExtractKotlin.lean",
                        code = """$ lean -o proofs/ProofdokuKernel.olean proofs/ProofdokuKernel.lean
$ LEAN_PATH=proofs lean --run proofs/ExtractKotlin.lean
[Lean 4.16.0] Audited 15 theorems (0 sorryAx).
[Lean 4.16.0] Extracted 7 verified functions
    -> app/src/main/java/org/designreasoning/proofdoku/engine/VerifiedLeanKernel.kt"""
                    )
                ),
                EngineSection(
                    heading = "The Optimistic Truth — And Where Extraction Honestly Stops",
                    paragraphs = listOf(
                        "Every single function in `VerifiedLeanKernel.kt` is live in production right now: `CellCoord.cage`, `CellCoord.isPeerOf`, `CellCoord.witnessLocusOf`, `CageSeat.fromLocal`, `ProofTaxonomyClassifier.classify`, and `InferenceBoard.rankBlankCellsBySemanticMrv` all delegate straight to the Lean-extracted object. For example, Lean proved that our MRV comparator is irreflexive, asymmetric, and transitive — eliminating an entire class of subtle JVM `TimSort` `IllegalArgumentException` comparator crashes by mathematical construction!",
                        "Equally important is honesty about where extraction stops: we did **not** try to extract Clingo 6 from Lean 4. Extracting a conflict-driven C++ ASP solver from a proof assistant would sacrifice orders of magnitude in speed and years of engineering. Instead, Proofdoku adopts the classic **Trusted Kernel vs. Untrusted Solver** architecture: Clingo 6 is a fast, untrusted witness-finder in WASM, while the pure, total domain logic that interprets coordinates, partitions orbits, classifies tactics, and ranks semantic MRV is extracted directly from Lean 4."
                    ),
                    callout = EngineCallout(
                        label = "Trusted Computing Base (TCB)",
                        statement = "Small verified Lean→Kotlin kernel for semantics & invariants; industrial CDCL WASM solver for NP/Σ₂ᴾ search.",
                        footnote = "Use the Live Extraction Workbench below to inspect every Lean definition, its theorem, its generated Kotlin, and run it live on-device."
                    )
                )
            ),
            exhibit = EngineExhibitType.LIVE_LEAN_EXTRACTION_WORKBENCH
        ),

        EngineChapter(
            id = "ch_neurosymbolic_loop",
            numeral = "VII",
            title = "The On-Device Neurosymbolic Stack",
            subtitle = "How offline agentic discovery crystallizes into zero-cloud classical AI",
            tag = "Synthesis · Architecture",
            readingMinutes = 4,
            epigraph = "\"Use frontier neurosymbolic intelligence at research time to distill rock-solid, zero-latency symbolic intelligence for runtime.\"",
            sections = listOf(
                EngineSection(
                    heading = "Two Time Scales of Artificial Intelligence",
                    paragraphs = listOf(
                        "Stepping back across both mini-books reveals a striking architectural pattern. On your phone, Proofdoku executes **100% deterministic classical AI**: zero cloud API calls, zero hallucinations, predictable millisecond latency, and complete airplane-mode reliability. Every digit is guaranteed by Clingo 6's stable-model semantics; every orbit, seat, taxonomy label, and MRV ranking is guaranteed by Lean 4's kernel.",
                        "Yet behind the scenes at design time, a second layer of AI was at work: an **agentic neurosymbolic research loop** proposing conjectures (Par-7's Direct-Elimination Vacuum, Rank Ceiling ≤ 2, Chute-Chirality `208 + χ(T)`), stress-testing them against exhaustive Clingo 6 enumerations, formalizing them into zero-`sorry` Lean 4 proofs, and compiling the verified core straight into Kotlin."
                    )
                ),
                EngineSection(
                    heading = "What an Aspirational AI Researcher Takes Home",
                    paragraphs = listOf(
                        "Modern AI is not a binary choice between opaque neural models and brittle hand-coded rules. By combining declarative logic programming (ASP + disjunctive saturation + multi-shot assumptions), zero-overhead geometric pattern detection, and machine-checked code extraction (Lean 4 → Kotlin), a single zero-permission mobile app becomes a live laboratory for trustworthy reasoning.",
                        "Whenever you prove a cell on the board, compose a custom puzzle in the Grid Composer, open Tactics Lab, or flip back to Proof Monograph's Par-40 Horizon, you are watching all four layers — Tactile UI & Persistence, CDCL/ASP, Pattern Geometry, and Verified Lean Extraction — working together in silence inside your pocket."
                    ),
                    callout = EngineCallout(
                        label = "Closing Synthesis",
                        statement = "Classical on-device AI gives you determinism and speed; formal extraction gives you certainty; offline neurosymbolic exploration expands the frontier.",
                        footnote = "Return to Proof Monograph for the mathematical frontier (Par 4–40), or jump into Tactics Lab to test the engine live."
                    )
                )
            ),
            exhibit = EngineExhibitType.NEUROSYMBOLIC_ARCHITECTURE_MAP
        )
    )

    fun chapterById(id: String): EngineChapter =
        chapters.firstOrNull { it.id == id } ?: chapters.first()
}
