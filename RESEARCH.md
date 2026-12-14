# Proofdoku Research Log (`RESEARCH.md`)

A living, incremental record of recreational-mathematics and Answer Set Programming (ASP) experiments conducted with our on-device **Potassco Clingo 6.0.0 (`wip-20`)** engine to understand, classify, and surface the structure of minimal Sudoku proofs.

---

## Entry 1 — Minimal Proof Taxonomy, Par Thresholds & Symmetry Orbits (2026-12-12)

### 1. Research Question
Given a 9×9 Sudoku proof $(E, T)$ where $E$ is a minimal set of $k = |E|$ known Witness clues that uniquely force a blank Theorem cell $T = (r, c, d)$ under the 4 Sudoku axioms ($E \models_{\text{Sudoku}} \text{fill}(r,c,d)$):
1. What is the **global minimum Par ($k$)** of any valid Sudoku proof?
2. Which **structural proof classes** exist at each Par level ($k = 4, 5, 6, 7, 8, \dots$)?
3. What is the cleanest **symmetry-invariant coordinate vocabulary** for describing where Witnesses sit relative to a Theorem?

### 2. Experimental Method
All experiments were executed on the host using Node.js against the exact same custom **Clingo 6.0.0 (`wip-20`)** incremental WASM binary shipped in `app/src/main/assets/clingo/clingo.wasm.lzma`:
- **Minimal Witness Discovery (`opt` / `optN`)**: Disjunctive saturation encoding (`ClingoProgramBuilder.TACTICS_ARGUMENTS_TEMPLATE`) minimizing `#minimize { 1,I,J : premise(I,J) }`.
- **Brave Consequence / Cascade Inspection (`brave,query`)**: `SUDOKU_BASE_CODE` with `--enum-mode=brave,query --project --models=0` on ONLY the minimal Witness set $E$, measuring:
  - Direct Cage / Row / Column elimination openness
  - Peer-digit coverage (`isPeerSweep`)
  - Number of **extra forced blank cells** ($c_{\text{forced}}$ with ambiguity $= 1$ outside $T \cup E$)
  - Number of **bivalue locked cells** (ambiguity $= 2$ outside $T \cup E$)
- **Corpus**: Four uniquely solvable puzzles spanning classic newspaper and hard technical positions:
  - `chronicle` (30 givens, classic newspaper)
  - `paper2` (32 givens, medium newspaper)
  - `mid_rich` (36 givens, mid-game rich)
  - `hard_tech` (24 givens, hard technical)

---

### 3. Findings & Formal Results

#### Finding A — Global Par Floor & Full-Grid Par-4 Completeness (Experiment 0)
Running `--opt-mode=optN --models=0` for Theorem `R1C1` with **all 80 other cells** of a solved 9×9 grid available as candidate premises:
- **Global Minimum Par**: **$k = 4$** (Par $\le 3$ is UNSAT).
- **Exact Count on Any Solved Grid**: Every cell admits **exactly 7** optimal Par-4 proofs, partitioning cleanly into **3 Home Cage configurations**:
  1. **Four-Beam Cross-Hatch (`4d + 0occ`)** — `1×` per cell: 4 copies of $d$ in `Chute Flank` sealing the 2 flanking rows and 2 flanking columns of the Home Cage.
  2. **Three-Beam Cage Squeeze (`3d + 1occ`)** — `4×` per cell: drop any 1 of the 4 beams, leaving 1 open cell in the Home Cage plugged by its occupant.
  3. **Two-Beam Cage Squeeze (`2d + 2occ`)** — `2×` per cell: keep either both row beams or both column beams, and plug the 2 remaining chute cells inside the Home Cage.

#### Finding B — Par-5 Non-Direct Impossibility Theorem (Experiment 2)
To test whether *any* Ghost Lock, Subset Lock, or Domino proof can occur at **Par 5**, we added explicit ASP constraints forbidding direct Hidden Singles in the Theorem's Home Cage, Row, and Column, and solved for any 5-clue proof of `R1C1` on a full solved grid:
- **Clingo 6 Result**: **`UNSATISFIABLE` (`0` models, `4,191.1 ms`)**.
- **Consequence**: Every Par-4 and Par-5 proof in 9×9 Sudoku is strictly a **Direct Cage** deduction (`Four-Beam Cross-Hatch` or `Cage Squeeze`).

#### Finding C — The Par-6 Phase Transition (Experiment 1)
Mining all initial blank cells up to Par 10 across `chronicle`, `paper2`, `mid_rich`, and `hard_tech` revealed that **Par 6** is the exact structural phase transition of Sudoku logic:

| Par | Observed Proof Classes | Frequency (4-Puzzle Sample) | Notable Witness Example |
|---:|---|---:|---|
| **4** | `Cage Squeeze` (`3d+1occ`, `2d+2occ`) | 26× | `chronicle R1C6=8 <= R2C6=5, R3C3=8, R5C4=8, R9C5=8` |
| **4** | `Four-Beam Cross-Hatch` (`4d+0occ`) | 4× | `chronicle R5C3=6 <= R2C1=6, R4C5=6, R6C9=6, R7C2=6` |
| **5** | `Cage Squeeze` (`2d+3occ`) | 5× | `chronicle R9C7=1 <= R5C9=1, R7C7=2, R7C8=8, R8C5=1, R9C8=7` |
| **6** | `Line Squeeze` (`4d+2occ`, `3d+3occ`, `2d+4occ`) | 19× | `chronicle R1C8=1 <= R2C4=1, R3C8=6, R5C9=1, R7C8=8, R8C5=1, R9C8=7` (also Tutorial Stage 2 `R1C1=4`) |
| **6** | `Micro-Domino` (`+1` forced stepping-stone) | 1× (4 exact on full grid) | `hard_tech R9C5=4 <= R2C4=4, R3C4=7, R4C6=4, R6C6=7, R8C5=5, R9C3=7` (forces `R7C5=7` en route!) |
| **7** | `Ghost Lock` (Atomic cross-Cage pointing/claiming) | 1× | `chronicle R3C9=7 <= R1C5=7, R3C2=9, R3C3=8, R4C9=3, R5C9=1, R6C1=7, R9C8=7` (Double Ghost Lock, `extraForced=0`) |
| **7** | `Micro-Domino` / `Domino Cascade` (`+1..+3`) | 19× | `chronicle R1C4=6` (`+1`), `paper2 R2C8=2` (`+2`), `chronicle R2C9=8` (`+3`) |
| **8** | `Peer Sweep` (Naked Single) | 9× | `chronicle R5C5=5 <= 8 distinct direct peers` |
| **8** | `Subset Lock` (Atomic Hidden Pair `{3,6}`) | 3× | `chronicle R4C3=9 <= R1C2=3, R3C2=9, R4C1=8, R4C5=6, R4C9=3, R5C1=4, R6C1=7, R7C2=6` (creates bivalue pair `R5C3={3,6}, R6C3={3,6}`!) |
| **8–10** | `Domino Cascade` (`+1..+4` forced) | 25× | Multi-step logical chains spanning 3–6 Cages |

**Recreational-Math Surprise #1 (Naked Single Is Expensive!)**:
Traditional Sudoku courses teach *Naked Single* as the most elementary move, yet in information-theoretic **Par** terms it requires **8 Witnesses (`Par 8`)**—twice the evidence of a Par-4 `Four-Beam Cross-Hatch` and more than a Par-6 `Micro-Domino` or Par-7 `Ghost Lock`!

**Recreational-Math Surprise #2 (Par-6 Compressed Micro-Domino)**:
In `hard_tech`, two sequential Par-4 Cage Squeezes (`R7C5 = 7` followed by `R9C5 = 4`) share an occupant (`R8C5 = 5`) and compress from $4 + 4 = 8$ down to **Par 6**—proving two cells simultaneously with only 6 clues!

---

#### Finding D — Exact Symmetry Orbit Decomposition of Witness Locations
Under the stabilizer of any Theorem cell $T$ in the full 9×9 Sudoku symmetry group (order $\approx 1.218 \times 10^{12}$), the 80 non-Theorem cells partition into **exactly 5 symmetry orbits (`WitnessLocus`)**:

$$4 \text{ (Cage Line)} + 4 \text{ (Cage Diagonal)} + 12 \text{ (Line Ray)} + 24 \text{ (Chute Flank)} + 36 \text{ (Far Field)} = \mathbf{80}$$

- **Direct Peers (20 cells)**: `Cage Line (4)` $\cup$ `Cage Diagonal (4)` $\cup$ `Line Ray (12)`.
- **Remote Cells (60 cells)**: `Chute Flank (24)` $\cup$ `Far Field (36)`.
- **Spatial Seats (`CageSeat`)**: Inside its 3×3 Home Cage (and symmetrically, the Home Cage inside the 3×3 board), dihedral symmetry $D_4$ yields 3 seats: **`Corner`** (4), **`Edge`** (4), **`Center`** (1).

---

## Entry 2 — Experiment 3: Par-6 Atomic Ghost Lock Impossibility & The Exact 4-Micro-Domino Theorem (2026-12-12)

### 1. Trigger (Self-Correction via Domain Test)
While unit-testing `ProofTaxonomyClassifier` on Tutorial Stage 2 (`R1C1=4 <= R1C4=6, R1C5=7, R1C6=8, R3C7=4, R5C2=4, R8C3=4`), the classifier flagged that `R3C7=4` sits inside Cage 3, simultaneously blocking `R1C7, R1C8, R1C9` along Row 1—making Stage 2 a **Direct Row-1 `Line Squeeze`** (`rowOpen = 1`) rather than a strictly non-direct `Ghost Lock`.

This raised an immediate mathematical question: **Does ANY strictly non-direct atomic `Ghost Lock` (`cageOpen >= 2`, `rowOpen >= 2`, `colOpen >= 2`, `extraForced == 0`) exist at Par 6?**

### 2. Clingo 6 Exhaustive Enumeration (Experiment 3)
We ran Clingo 6 disjunctive saturation on the full 80-clue solved grid for Theorem `R1C1 = 4` with `{ premise(I,J) } = 6` and explicit integrity constraints forbidding direct Hidden Singles in Home Cage 1, Row 1, and Column 1 (`--models=20`, exhaustive search completed in **`10,402 ms`**):
- **Total non-direct Par-6 proofs found**: **Exactly `4` models** (2 horizontal + 2 vertical):
  1. `[R1C3=3, R2C4=4, R2C7=2, R3C5=2, R3C7=4, R7C1=2]` $\to$ `extraForced = 1` (`R1C2 = 2`)
  2. `[R1C2=2, R2C4=4, R2C5=3, R3C7=4, R3C9=3, R9C1=3]` $\to$ `extraForced = 1` (`R1C3 = 3`)
  3. `[R1C5=7, R2C1=1, R5C2=4, R5C3=7, R7C2=7, R8C3=4]` $\to$ `extraForced = 1` (`R3C1 = 7`)
  4. `[R1C8=1, R3C1=7, R4C2=1, R5C2=4, R8C3=4, R9C3=1]` $\to$ `extraForced = 1` (`R2C1 = 1`)
- **Atomic (`extraForced == 0`) non-direct proofs at Par 6**: **`0` (`UNSAT`)**!

### 3. Formal Theorems Established
1. **Exact 4-Micro-Domino Theorem (Par 6)**: Every cell on a solved 9×9 grid admits **exactly 4** strictly non-direct Par-6 proofs, and **100% of them are `Micro-Domino (+1)`** (two horizontal stepping-stones inside Home Cage + two vertical stepping-stones inside Home Cage).
2. **Par-7 Atomic Ghost Lock Floor**: No strictly non-direct atomic `Ghost Lock` exists at Par $\le 6$. The exact global Par floor for a genuine atomic `Ghost Lock` is **Par 7**, realized cleanly by `chronicle R3C9 = 7` (`R1C5=7, R3C2=9, R3C3=8, R4C9=3, R5C9=1, R6C1=7, R9C8=7`, verified `extraForced = 0, bivalue = 0`, where Cage 1 projects a virtual Row-2 `7` and Cage 6 projects a virtual Col-7 `7` simultaneously onto Home Cage 3).

---

## Entry 3 — Exhaustive Irreducible Classification & Boundary Theorems (2026-12-12)

To close all remaining open taxonomy questions, we ran exhaustive Clingo 6 `--models=0` enumerations on a full solved 9×9 grid (`chronicle_solved`, Theorem `R1C1 = 5`) while explicitly blocking all supersets of lower-Par proofs (`forbidP4`, `forbidP5`) to isolate **strictly irreducible minimal proofs** at every Par boundary.

### 1. Exact Exhaustive Irreducible Counts Per Cell (Par 4 – Par 6)

| Par | Mechanism Class | Exact Irreducible Count / Cell | Exact `(sameD+occ) [WitnessLocus]` Orbits | Clingo 6 Time |
|---:|---|---:|---|---:|
| **≤ 3** | *None* | **0** | `UNSAT` (Global Par Floor Theorem) | — |
| **4** | `Four-Beam Cross-Hatch` | **1** | `4d+0occ [4CF]: 1` | < 100 ms |
| **4** | `Cage Squeeze` | **6** | `3d+1occ [1CL+3CF]: 4`, `2d+2occ [2CL+2CF]: 2` | < 100 ms |
| **5** | `Cage Squeeze` | **4** | `2d+3occ [2CL+1CD+2CF]: 4` *(100% single orbit!)* | 2,196 ms |
| **5** | *All non-Cage classes* | **0** | `UNSAT` (Par-5 Non-Direct Impossibility Theorem) | 4,191 ms |
| **6** | `Cage Squeeze` | **4** | `1d+5occ [3CL+2CD+1CF]: 4` *(100% single orbit!)* | 94 ms |
| **6** | `Line Squeeze` | **64** ($= 2^6$) | 9 exact orbits (`5d+1occ`: 4, `4d+2occ`: 16, `3d+3occ`: 24, `2d+4occ`: 16, `1d+5occ`: 4) | 469 ms |
| **6** | `Micro-Domino (+1)` | **4** | 2 horizontal + 2 vertical stepping-stones in Home Cage | 10,402 ms |
| **6** | *Atomic `Ghost Lock` / `Subset Lock`* | **0** | `UNSAT` (Par-7 Atomic Ghost Lock Floor) | 10,402 ms |

**Complete Par-6 Irreducible Spectrum**: Every cell on any solved 9×9 Sudoku admits **exactly `72` irreducible Par-6 proofs** (`4 Cage Squeeze + 64 Line Squeeze + 4 Micro-Domino`), **`4` irreducible Par-5 proofs**, and **`7` irreducible Par-4 proofs**.

### 2. Two New Formal Impossibility Theorems (Clingo 6 Verified)

1. **Pure Single-Digit Collapse Theorem (Experiment C — `UNSAT` in `627 ms`)**:
   Restricting Witnesses exclusively to copies of the Theorem's digit $d$ (`0` occupants) for ANY witness count $k \in \{1..8\}$ while forbidding a direct Home Cage hidden single is **`UNSATISFIABLE`**.
   - **Consequence 1**: Pure same-digit **`Line Cross-Hatch`** does **not** exist as a minimal proof class—every pure same-digit row/column proof is strictly a superset of the unique Par-4 **`Four-Beam Cross-Hatch`**! We therefore **retired `LINE_CROSS_HATCH`** from the taxonomy so every class in Proofdoku is mathematically realizable.
   - **Consequence 2**: Pure single-digit Fish (**X-Wing / Swordfish / Jellyfish**) with zero non-target occupants cannot force a Theorem cell on their own; every fish-based proof in Sudoku necessarily relies on non-target occupant Witnesses.
2. **Zero-Target-Digit Par-8 Floor Theorem (`UNSAT` in `4,611 ms`)**:
   Proving a Theorem without citing **any** copy of its digit $d$ (`sameDigit == 0`) is **`UNSATISFIABLE` at Par $\le 7$**. Thus **Par 8** is the exact global floor for both **`Peer Sweep`** (Naked Single) and zero-target-digit **`Subset Lock`**.

### 3. Complete Final Taxonomy (8 Realizable Classes Across 4 Tiers)

| Tier | `ProofPatternClass` | Global Par Floor | Defining Invariant |
|---|---|---:|---|
| **Tier I · Direct Cage** | `Four-Beam Cross-Hatch` | **Par 4** | Direct Home Cage, `0` occupants (`4 Chute Flanks`) |
| **Tier I · Direct Cage** | `Cage Squeeze` | **Par 4** | Direct Home Cage, `≥ 1` Home Cage occupants (Par 4: 6, Par 5: 4, Par 6: 4, Par 7–8: degenerate) |
| **Tier II · Line & Peer** | `Line Squeeze` | **Par 6** | Not Direct Cage; Direct Row or Column (Par 6: exactly 64 irreducible orbits) |
| **Tier II · Line & Peer** | `Peer Sweep` | **Par 8** | All 8 distinct non-target digits placed across direct peers (Naked Single) |
| **Tier III · Virtual Atomic** | `Ghost Lock` | **Par 7** | Non-direct, `extraForced == 0`, includes target digit (virtual pointing/claiming beam across Cages) |
| **Tier III · Virtual Atomic** | `Subset Lock` | **Par 8** | Non-direct, `extraForced == 0`, locked bivalue/subset cells (`bivalue >= 2` or `sameDigit == 0`) |
| **Tier IV · Composite Chain** | `Micro-Domino` | **Par 6** | Non-direct, `extraForced == 1` (exactly 4 irreducible proofs/cell at Par 6) |
| **Tier IV · Composite Chain** | `Domino Cascade` | **Par 7+** | Non-direct, `extraForced >= 2` (multi-step chain forcing 2+ intermediate cells) |

---

### 4. Product & Engineering Application
- **Zero-Overhead Live Classifier**: `ProofTaxonomyClassifier` classifies any proved cell into the exact 8-class taxonomy in **< 0.1 ms** directly from Clingo 6's brave `InferenceBoard`.
- **Tactics Lab & Proof Codex**: Dedicated interactive mode housing Clingo-verified micro-drills for all **8 realizable classes**, an interactive **Witness Orbit Lens** rendering the 5 symmetry orbits (`4 + 4 + 12 + 24 + 36 = 80`) live on the 9×9 grid, live dihedral/digit **Symmetry Transforms** (`Rotate 90°`, `Mirror`, `Shift +1`), and automatic discovery tracking across all puzzles.
- **DDD Ubiquitous Language**: Codified across `AGENTS.md`, `ProofTaxonomy.kt`, `SudokuBoard.kt`, `TacticsLabCatalog.kt`, `GameScreen.kt`, `TutorialScreen.kt`, `TacticsLabScreen.kt`, and `GuideScreen.kt`.

---

## Entry 4 — Theorizing Higher-Par Tiers (`Par 9 – 40`): Formal Bounds, Atomic Fish/Wings & The Par-17 Collapse Horizon (2026-12-12)

### 1. Research Question
Entries 1–3 exhaustively classified all low-Par proofs (`Par 4 – 8`). Beyond `Par 8`, exhaustive enumeration over an 80-clue solved grid becomes combinatorially explosive ($\binom{80}{k}$). Instead, we combine **formal combinatorial proof theory** (with a Lean 4 formalization blueprint) and targeted **host Clingo 6.0.0 (`wip-20`)** incremental verifications to answer:
1. What are the sharp **Par floors** of higher-order atomic deductions (`Hidden Triple`, `X-Wing`, `Swordfish`, `XY-Wing`)?
2. Why does **Par alone** fail to stratify proofs for $\text{Par} \ge 9$, and what invariants separate genuinely deep logic from long singles chains?
3. What happens mathematically at the **Par-17 boundary** (the McGuire–Tugemann–Civario minimum Sudoku clue threshold), and what is the **theoretical upper bound** on irreducible Par?

---

### 2. Formal Theorems (Combinatorial Proofs & Clingo 6 Verifications)

#### Theorem 4.1 — The Mandatory Core Lower Bound (`Core Theorem`)
Let $P$ be a valid clue set and $T = (r, c, d)$ a blank Theorem cell with $P \models_{\text{Sudoku}} T$. Define the **Mandatory Core** of $T$ in $P$:
$$\operatorname{Core}_P(T) := \{\, x \in P \mid (P \setminus \{x\}) \not\models_{\text{Sudoku}} T \,\}$$
- **Proof**: Suppose $W \subseteq P$ satisfies $W \models T$ and $x \in \operatorname{Core}_P(T)$. If $x \notin W$, then $W \subseteq P \setminus \{x\}$; by monotonicity of classical entailment, $P \setminus \{x\} \models T$, contradicting $x \in \operatorname{Core}_P(T)$. Hence $\operatorname{Core}_P(T) \subseteq W$ for every valid proof $W \subseteq P$ of $T$, giving:
  $$|\operatorname{Core}_P(T)| \le \operatorname{Par}_P(T) \le |P|$$
- **Exactness Corollary**: Whenever $|\operatorname{Core}_P(T)| = |P|$, **$\operatorname{Par}_P(T) = |P|$ exactly** with a unique irreducible Witness set $W = P$. Using incremental Clingo 6 (`--enum-mode=brave,query`), computing $\operatorname{Core}_P(T)$ for **all $81 - |P|$ blank cells simultaneously** requires only $|P|$ fast assumption solves (~250–1,550 ms total).

#### Theorem 4.2 — Unavoidable-Set Residual Bound & The Par-17 Collapse Discontinuity
Let $(W, T)$ be any minimal 9×9 Sudoku proof with Witness mass $p = |W| \le 16$, and let $\operatorname{extraForced}(W, T)$ denote the count of blank cells outside $W \cup \{T\}$ whose Ambiguity collapses to `1` under $W$. Then:
$$\operatorname{extraForced}(W, T) \le 81 - p - 1 - 4 = \mathbf{76 - p} \qquad (\forall\, p \le 16)$$
- **Proof**:
  1. By McGuire, Tugemann & Civario (2014), no 16-clue 9×9 Sudoku admits a unique completion. Since $|W| = p \le 16$ and $W$ is satisfiable, there exist at least two distinct valid completions $S_1 \neq S_2$ extending $W$.
  2. Every cell in $W \cup \{T\} \cup \operatorname{ExtraForced}(W, T)$ takes the same digit in all completions extending $W$, so the symmetric difference $\Delta(S_1, S_2) := \{c \in \{1..9\}^2 \mid S_1(c) \neq S_2(c)\}$ is disjoint from $W \cup \{T\} \cup \operatorname{ExtraForced}(W, T)$.
  3. Because $S_1$ and $S_2$ are Latin squares, every row and column intersecting $\Delta(S_1, S_2)$ must differ in at least `2` cells (if a row differed in only `1` cell, both grids would place the same remaining 8 digits in that row, forcing the 9th cell to match). Pick any $c_0 = (r_0, c_0) \in \Delta$; row $r_0$ contains a second cell $(r_0, c_1) \in \Delta$, and each of columns $c_0, c_1$ contains at least one other cell in $\Delta$, yielding $|\Delta(S_1, S_2)| \ge \mathbf{4}$ (a $2\times 2$ deadly rectangle / intercalate).
  4. Therefore at least `4` cells retain $\text{Ambiguity} \ge 2$, leaving at most $81 - p - 1 - 4 = 76 - p$ extra forced cells. $\blacksquare$
- **The Par-17 Phase Discontinuity**: At $p = 16$, $\operatorname{extraForced}(W, T) \le \mathbf{60}$. At **$p = 17$**, the upper bound jumps discontinuously up to **$\mathbf{63} = 80 - 17$** (`Global Collapse`, $\rho = 1.0$), where a single Theorem's Witness set collapses the entire 81-cell grid.

#### Theorem 4.3 — Sharp Constructive Par Floors for Atomic Subsets, Fish & Wings (Clingo 6 Verified)
We constructed minimal proofs and verified each under Clingo 6 (`brave,query`, 1-drop minimality check `redundant == []`, plus independent Singles + Pointing/Claiming solver `locked == false`):

| Atomic Higher-Order Mechanism | Verified Par | Exact Clingo 6 Witness Set (`Theorem`) | `extraForced` | `bv / tv` | `locked` (Singles+BoxLine) | Irreducible (`red=[]`) |
|---|---:|---|---:|---:|---:|---:|
| **`Atomic Hidden Pair`** *(Tier III baseline)* | **Par 8** | `R4C3=9` $\Leftarrow$ `R1C2=3, R3C2=9, R4C1=8, R4C5=6, R4C9=3, R5C1=4, R6C1=7, R7C2=6` | `0` | `2 / 6` | `false` | **Yes** |
| **`Atomic Hidden Triple`** (`{2,3,6}` in Cage 4 C3) | **Par 9** | `R4C2=9` $\Leftarrow$ `R1C1=2, R2C1=3, R3C1=6, R7C2=6, R8C2=2, R9C2=3, R7C1=9, R5C9=9, R6C5=9` | `0` | `0 / 3` | `false` | **Yes** |
| **`Cyclic 3×3 Swordfish`** *(self-collapsing)* | **Par 10** | `R9C9=1` $\Leftarrow$ `R2C8=1, R5C2=1, R8C5=1, R1C3=2, R1C6=3, R4C6=4, R4C9=5, R7C3=6, R7C9=7, R9C3=8` | `5` *(full loop)* | `0 / 1` | `true` | **Yes** |
| **`Atomic Cross-Band X-Wing`** (`{R1,R4}×{C1,C4}`) | **Par 11** | `R9C6=1` $\Leftarrow$ `R2C7=1, R5C8=1, R7C2=1, R8C9=1, R1C3=2, R4C3=3, R1C5=4, R4C5=5, R1C6=6, R4C6=7, R9C5=8` | `0` | `0 / 0` | `false` | **Yes** |
| **`Atomic Naked Triple`** (Box-Line Claim) | **Par 11** | `R1C4=4` $\Leftarrow$ `R2C1=4, R2C2=5, R2C3=6, R3C1=7, R3C2=8, R3C3=9, R4C4=5, R5C4=6, R6C4=7, R7C4=8, R8C4=9` | `0` | `0 / 6` | `true` | **Yes** |
| **`Atomic XY-Wing`** (`R1C1={1,2}, R1C4={1,3}, R4C1={2,3}`) | **Par 15** | `R4C4=9` $\Leftarrow$ `R1C2=4, R1C3=5, R1C5=6, R1C6=7, R1C7=8, R1C8=9, R4C2=8, R4C3=7, R4C5=5, R4C6=4, R4C7=6, R4C8=1, R5C1=9, R2C2=3, R2C4=2` | `0` | `4 / 1` | `false` | **Yes** |

**Three Structural Surprises Uncovered by Clingo 6**:
1. **Hidden Triple Costs Only `+1` Over Hidden Pair (`Par 8` $\to$ `Par 9`)**: Locking 3 digits `{2,3,6}` into a 3-cell Cage-Column uses 6 Witnesses (`3` in `C1`, `3` in `C2`), sealing the entire column of Home Cage 4 with zero extra plug clues (`6 + 3 = 9`).
2. **Band/Stack X-Wing Anti-Collapse Geometry (`Par 11`)**: A same-band X-Wing collapses into a Par-7 Pointing Pair (`Ghost Lock`), while a cross-band X-Wing on `{R1,R4}×{C1,C4}` cannot place 4 same-digit beams in Cages `{3,6,7,8}` without triggering an involuntary Par-4 `Four-Beam Cross-Hatch` in Cage 9 (`extraForced >= 1`). Keeping `extraForced == 0` forces placement in `{3,6,7,9}` (`4` beams) + `6` occupants sealing `{C3,C5,C6}` in `{R1,R4}` + `1` closer in Cage 8 = **`Par 11`**.
3. **Direct-Peer Atomic XY-Wing Sharp Bound (`Par 15`)**: In any non-degenerate XY-Wing `(Pivot P, Pincers A, B)` eliminating `z` from `T`, pincers `A` and `B` share no house (otherwise `{P,A,B}` collapses to a single-house Naked Triple). When `A` and `B` lie in different Cages (`R1C4, R4C1`), their only common peers are `P` and `T` themselves (both blank). Hence each of the 6 excluded digits $d \notin \{x,y,z\}$ requires $\ge 2$ Witnesses ($6 \times 2 = 12$) plus `1` each for eliminating `z` from `P`, `y` from `A`, and `x` from `B`, giving a sharp floor of **$12 + 3 = \mathbf{15}$ Witnesses** — achieved with **zero closing overhead** by `Atomic-XYWing-15`.

---

### 3. Empirical Mandatory-Core Spectrum of Famous Minimal & Brutal Puzzles (Clingo 6)

Using Theorem 4.1 (`Core Theorem`) with our incremental Clingo 6 WASM engine, we measured the **complete opening Mandatory-Core distribution** across all blank cells of five famous 17–23-clue benchmarks:

| Benchmark Puzzle | Clues (`m`) | Blanks | Singles Solvable | 1-Drop Forced Range | Mandatory Core `|Core|` Histogram (Exact Par Floor per Blank Cell) | Key Structural Classification |
|---|---:|---:|---:|---:|---|---|
| **`royle_17_a`** (17-clue minimal) | 17 | 64 | **64 / 64** | `[2 .. 30]` | `5:2, 6:2, 7:2, 8:3, 9:1, 10:3, 11:3, 12:1, 13:1, 15:11, 16:4,` **`17:31`** | **Tier VII** (`Global Singles Avalanche`): 31 blanks require all 17 clues solely via sequential single-cell depth ($\omega=1$). |
| **`norvig_hard2`** (17-clue, in Proofdoku!) | 17 | 64 | 3 / 64 | `[1 .. 16]` | `4:1, 5:2, 10:1, 12:1, 14:1,` **`16:11`**, **`17:47`** | **Tier VI + Tier VIII**: 11 blanks form a **Par-16 Sub-Board Web** (`drop R5C7=4` $\to$ `forced=16, bv=16, tv=11`); 47 blanks hit **Par-17 Global Core**. |
| **`easter_monster`** (21-clue minimal) | 21 | 60 | 0 / 60 | **`[0 .. 0]`** | **`21:60`** *(100% of all 60 blank cells!)* | **Pure Tier VIII (`Global Min Opening Par = 21`)**: Deleting *any* single clue leaves **0** cells forced anywhere on the board! |
| **`inkala_2012`** ("World's Hardest") | 21 | 60 | 0 / 60 | `[0 .. 3]` | **`20:3`**, **`21:57`** | **Super-Horizon Tier VI + Tier VIII (`Global Min Opening Par = 20`)**: Dropping `R8C4=5` yields a **Par-20 Forcing Net** forcing *only* 3 cells (`R2C7=1, R3C8=8, R4C7=8`, `bv=13, tv=21`) with 58 ambiguous cells! |
| **`ai_escargot`** (23-clue minimal) | 23 | 58 | 1 / 58 | `[0 .. 1]` | `4:1`, **`23:57`** *(Move 2: `22:1, 23:56`)* | **Bimodal Par Cliff**: 1 trivial Par-4 cell (`R8C3=1`), then **57/58 blanks jump straight to Par 23** (`Global Collapse`, `extraForced=57`). |

**Super-Horizon Coexistence Theorem (Empirical Witness from `inkala_2012`)**:
Crossing the **Par-17 Collapse Horizon** *enables* Global Collapse ($\rho = 1.0$), **but does not force it**: `inkala_2012 \ {R8C4=5}` proves `R2C7 = 1` at **Par 20** with only `extraForced = 2` ($\rho = 2/60 = 3.3\%$), demonstrating that **Tier VI (Super-Horizon Forcing Nets)** and **Tier VIII (Total-Board Entailment)** coexist above Par 17.

---

### 4. The Complete Higher-Par Tier Lattice (Tiers V – VIII, `Par 9 – 40`)

Higher-Par proofs cannot be ranked by Par alone; they partition cleanly in the **3-invariant phase space**:
1. **Witness Mass** $p = |W|$ (Par)
2. **Deductive Width** $\omega \in \{1, 2, 3, \infty\}$ (Singles-only $\omega=1$, Atomic Subset/Fish/Wing $\omega=2$, Partial-Board Forcing Net / AIC $\omega=3$, Total-Board Global Core $\omega=\infty$)
3. **Collapse Fraction** $\rho = \dfrac{\operatorname{extraForced}(W, T)}{80 - p} \in [0, 1]$

| Theoretical Tier | Par Range | Deductive Width ($\omega$) | Collapse Ratio ($\rho$) | Defining Invariants | Canonical Examples |
|---|---:|---:|---:|---|---|
| **Tier V · Atomic Subsets, Fish & Wings** | **Par 9 – 15** | $\omega = 2$ | $\rho = 0$ (`extraForced = 0`) | Strictly atomic (`0` stepping stones), `singles = false`, `locked = false` | `Atomic Hidden Triple` (**Par 9**), `Atomic Cross-Band X-Wing` (**Par 11**), `Atomic XY-Wing` (**Par 15**), `Swordfish / Jellyfish` |
| **Tier VI · Deep Constraint Webs & Forcing Nets** | **Par 10 – 20+** | $\omega = 3$ | $0 < \rho < 1$ (for $p \le 16$: $\text{extra} \le 76-p$) | Non-singles partial-board collapse with residual bivalue/trivalue web (`bv > 0`) | `norvig_hard2` **Par-16** web (`extra=15, bv=16`), `inkala_2012` **Par-20** super-horizon net (`extra=2, bv=13`), `AIC / Nishio` |
| **Tier VII · Global Singles Avalanche** | **Par 12 – 17+** | $\omega = 1$ | High ($\rho$ up to $1.0$) | High Par caused purely by sequential depth (`singlesOnly = true`), zero branching | `royle_17_a` **Par-17** avalanche (`extra=63, singles=true`) |
| **Tier VIII · Total-Board Entailment (Global Core)** | **Par 17 – 40** | $\omega = \infty$ | **$\rho = 1.0$** (`extraForced = 80 - p`) | Shatters the Par-17 Horizon: $W$ is itself an irreducible minimal Sudoku collapsing all 81 cells (`bv = 0, singles = false`) | `norvig_hard2` (**Par 17**, 47/64 cells), `easter_monster` (**Par 21**, 60/60 cells), `inkala_2012` (**Par 21**, 57/60 cells), `ai_escargot` (**Par 23**, 57/58 cells) |

**Theoretical Irreducible Par Ceiling ($p_{\max}$)**:
If $(W, T)$ is an irreducible Tier-VIII proof where $W$ uniquely solves the grid, then deleting any clue $x \in W$ destroys uniqueness at $T$ (and therefore destroys global uniqueness), meaning **$W$ is necessarily a minimal 9×9 Sudoku puzzle**. Hence:
$$\sup_{(W, T)\text{ irreducible}} \operatorname{Par}(W, T) \;\ge\; m_{\max}(\text{minimal 9×9 Sudoku}) \;\ge\; \mathbf{40}$$
(Matching the largest known minimal 9×9 Sudoku constructions of 40 clues; exact conjecture $40 \le m_{\max} \le 45$.)

---

### 5. Machine-Checked Lean 4.16.0 Verification (`proofs/ProofdokuTheory.lean`)

We installed **Lean 4.16.0** (`leanprover/lean4:v4.16.0`, release `128a1e6b0a82`) and wrote a self-contained, **zero-`sorry`** formalization in `/proofs/ProofdokuTheory.lean` checking every core theorem of Entries 1–4 directly in the Lean 4 kernel (`lean proofs/ProofdokuTheory.lean` exited `0`):

| Machine-Checked Theorem (`Proofdoku.*`) | Claim Verified by Lean 4.16 Kernel | `#print axioms` Audit |
|---|---|---|
| `witnessLocus_orbit_counts` | For all 81 cells $T$, exact orbits `4 + 4 + 12 + 24 + 36 = 80` | `[propext, Quot.sound]` |
| `homeCage_three_witnesses_insufficient` | No triple of valid Witnesses covers Home Cage's 8 competing seats ($\text{Par} \ge 4$) | `[propext]` |
| `mandatoryCore_subset_proof` | Every valid proof $W \subseteq P$ of $T$ contains $\operatorname{Core}_P(T)$ | `[propext]` |
| `mandatoryCore_full_eq_par` | If $\operatorname{Core}_P(T) = P$ (dup-free), then $|W| \ge |P|$ ($\operatorname{Par}_P(T) = |P|$) | `[propext, Classical.choice, Quot.sound]` |
| `diff_card_ge_four` | Any two distinct valid 9×9 Sudokus disagree on $\ge 4$ cells (deadly rectangle) | `[propext, Classical.choice, Quot.sound]` |
| `sub17_extraForced_bound` | For all $p = |W| \le 16$, $\operatorname{extraForced}(W, T) \le 76 - p$ | `[propext, Classical.choice, Proofdoku.no_unique_sub17, Quot.sound]` |
| `par17_collapse_discontinuity` | Sharp jump at Par 17: $76 - 16 = 60 < 63 = 80 - 17$ | *(none — pure kernel computation)* |
| `xyWing_directPeer_par_ge_15` | Direct-peer cross-Cage Atomic XY-Wing strictly requires $|W| \ge 15$ | `[propext, Classical.choice, Quot.sound]` |

Only `sub17_extraForced_bound` relies on one explicitly cited literature axiom (`Proofdoku.no_unique_sub17`: McGuire, Tugemann & Civario 2014). Zero `sorryAx` appear anywhere.

### 6. Product Application — In-App `Proof Monograph` Mini-Book
All chapters of this theory — paired with interactive Clingo-verified puzzle plates (where tapping any Witness drops it live so on-device Clingo 6 proves irreducibility), the live 5-Orbit Witness Lens explorer, the Par-17 Collapse Horizon Canvas chart, the 5-benchmark Mandatory-Core Atlas (with direct jump into playable `norvig_hard2`), and the complete 8-Tier Lattice — are shipped inside Proofdoku under **`Proof Monograph`** (`ProofMonographCatalog.kt`, `MonographViewModel.kt`, `MonographDiagrams.kt`, `MonographScreen.kt`).

---

## Entry 5 — Crossing the Combinatorial Precipice: Exhaustive Par-7 Completion & The Chute-Chirality Theorem (2026-12-12)

### 1. Research Question & Neurosymbolic Method
Entries 1–3 achieved **100% exact orbit completeness** through Par 6 (`7`, `4`, and `72` irreducible proofs per cell — universal constants across every valid 9×9 Sudoku), while Entry 4 charted the macro-landscape of Par 9–40. Between them stood **Par 7**: the combinatorial precipice where naive 9-digit $\Sigma_2^P$ disjunctive saturation stalls.

To conquer Par 7 exhaustively — and to test whether new mathematical structure hides just past the boundary — we used a **neurosymbolic propose-and-verify loop**:
1. **Active-Digit Rank Decomposition**: Partition every Par-7 proof by its *active digit rank* $r$ — the number of digits whose identities actively interact (target digit $d$ plus any helper digits $x$ with multiplicity $m_x \ge 2$), treating singleton non-target clues as pure occupancy plugs (`¬has_d`). Because `0d+7occ`, `6d+1occ`, and `7d+0occ` are all `UNSAT`, every Par-7 proof satisfies $1 \le s_d \le 5$ and therefore has Active-Digit Rank $r \in \{1, 2, 3, 4\}$.
2. **Exhaustive Clingo 6 Enumeration per Rank** across 5 independent solved 9×9 grids (`royle_17_a`, `norvig_hard2`, `easter_monster`, `inkala_2012`, `ai_escargot`) plus a maximal-chirality cell (`norvig_hard2 R6C4`).
3. **Full 9-Digit Clingo 6 Cross-Verification** confirming validity, strict 1-drop irreducibility, `extraForced`, `singlesOnly`, and `lockedSolvable` on every single enumerated model (catching and correcting a human hypothesis along the way!).
4. **Machine-Checked Lean 4.16.0 Proofs** (`proofs/ProofdokuTheory.lean` Part 7, zero `sorry`s) certifying the structural impossibility and parity laws directly in the Lean kernel.

---

### 2. Four New Par-7 Theorems

#### Theorem 5.1 — The Par-7 Direct-Elimination Vacuum (`0` Direct Proofs!)
- **Clingo 6 Verification**: Forbidding Par-4/5/6 sub-proofs while requiring `direct_cage ∨ direct_row ∨ direct_col` at Par 7 yields **`0` models (`UNSAT` in `69 ms`)**.
- **Lean 4.16.0 Machine-Checked Proof** (`par7_directCage_vacuum_and_spectrum` & `par7_directLine_vacuum`):
  - Across all $2^{12} = 4{,}096$ subsets of valid Home-Cage coverage masks, minimal Direct-Cage covers occur **ONLY** at Par `{4, 5, 6, 8}` with exact counts **`(7, 4, 4, 0, 1)`** — **zero at Par 7**.
  - Across all $2^{10} = 1{,}024$ subsets of valid Row-0 coverage masks, minimal Direct-Line covers occur **ONLY** at Par `{4, 6, 8}` (`(1, 0, 2, 0, 1)` in mask space; Par 4 collapses to Direct Cage) — **zero at Par 5 and zero at Par 7**.
- **Consequence**: **100% of all irreducible Par-7 proofs in 9×9 Sudoku are strictly non-direct** (neither Direct Cage, Direct Row, Direct Column, nor Peer Sweep).

#### Theorem 5.2 — The Par-7 Active-Digit Rank Ceiling (`Rank ≤ 2`) & Exact Rank-1 Universality (`52` Orbits)
1. **`6d + 1occ` Impossibility**: Testing all $\binom{8}{6} \times 72 = 2{,}016$ candidate `6d+1occ` Witness sets in incremental Clingo 6 (`1,361 ms`) yields **`456` valid proofs, `0` irreducible**.
2. **Rank 3 & Rank 4 Collapse**: Exhaustive Clingo 6 enumeration yields **`0` Rank-3 models** across all $\binom{8}{2} = 28$ helper pairs `(x, y)` (both on `norvig_hard2` in `13,399 ms` and on maximal-chirality `R6C4`), and **`0` Rank-4 `(1; 2,2,2)` models** across all $\binom{8}{3} = 56$ helper triples (`71,293 ms`).
3. **Rank-1 Universality (`52` proofs across `8` exact orbits)**: Because every valid 9-cell single-digit Sudoku template is unique up to Sudoku symmetry, every cell of every valid 9×9 Sudoku admits **exactly `52` irreducible Rank-1 Par-7 proofs** (`108 ms` in Clingo 6):

| Count / Cell | Signature | `extraForced` | `singles` / `locked` | Witness Locus Orbit | Mechanism Name |
|---:|---|---:|:---:|---|---|
| **`4`** | `3d + 4occ` | **`0`** | `false` / `true` | `[4LR + 2CF + 1FF]` | **Atomic `Double Ghost Lock`** *(unique atomic Par-7 orbit!)* |
| `8` | `4d + 3occ` | `1` | `true` / `true` | `[3LR + 2CF + 2FF]` | Remote Single-Digit `Micro-Domino` |
| `8` | `4d + 3occ` | `1` | `true` / `true` | `[1LR + 3CF + 3FF]` | Remote Single-Digit `Micro-Domino` |
| `8` | `3d + 4occ` | `1` | `true` / `true` | `[1CL + 1LR + 2CF + 3FF]` | Remote Single-Digit `Micro-Domino` |
| `4` | `4d + 3occ` | `1` | `true` / `true` | `[1CL + 1LR + 3CF + 2FF]` | Remote Single-Digit `Micro-Domino` |
| `8` | `4d + 3occ` | `2` | `true` / `true` | `[1CL + 1LR + 2CF + 3FF]` | Single-Digit `Domino Cascade (+2)` |
| `8` | `5d + 2occ` | `3` | `true` / `true` | `[1LR + 3CF + 3FF]` | **Complete-Template Sweep** *(forces all 4 remaining copies of $d$!)* |
| `4` | `5d + 2occ` | `3` | `true` / `true` | `[2LR + 2CF + 3FF]` | **Complete-Template Sweep** *(forces all 4 remaining copies of $d$!)* |

#### Theorem 5.3 — Atomic Par-7 Uniqueness & The Singles-or-Ghost Dichotomy
Across **all** Rank-1 (`52`) and Rank-2 (`156..160`) irreducible Par-7 proofs:
- **Every single Rank-2 Par-7 proof (`100%`)** has `extraForced = 1`, `bv = 0`, and `singlesOnly = true` (including the newly discovered Chute-Chiral Domino, which mechanical verification caught as a **Remote Line-Ray Micro-Domino** rather than a pointing triple!).
- **Therefore, out of all `208 + χ(T)` irreducible Par-7 proofs per cell**:
  1. **Exactly `4`** are strictly atomic (`extraForced = 0`), and **all `4`** belong to the single `Double Ghost Lock` orbit (`2` horizontal virtual-beam choices $\times$ `2` vertical virtual-beam choices).
  2. **Exactly `4`** defeat pure Singles (`singlesOnly = false`) — the exact same `4` `Double Ghost Locks`.
  3. **Zero (`0`)** Par-7 proofs defeat `Singles + Box-Line` (`lockedSolvable = false`), proving **Par 8** is the **exact sharp global floor** for `Subset Lock` (`Hidden Pair` / `Naked Pair`), even when the target digit $d$ is cited!

#### Theorem 5.4 — The Chute-Chirality Symmetry-Breaking Law (`208 + χ(T)`) & Global Mod-4 Congruence
Whereas irreducible counts at Par 4 (`7`), Par 5 (`4`), and Par 6 (`72`) are **universal constants** identical across all valid 9×9 Sudokus, **Par 7 is the exact mathematical threshold where grid-invariance breaks!**

For any Theorem cell $T$ with digit $d$ and any of its 4 `Cage Line` neighbor digits $x$ (2 sharing $T$'s Stack, 2 sharing $T$'s Band), both $d$ and $x$ induce an $S_3$ permutation assigning the 3 Cages of that Chute to its 3 parallel lines. Since $d$ and $x$ occupy distinct lines inside Home Cage, their relative permutation $\sigma_d^{-1}\sigma_x \in S_3$ is either:
- A **deranged 3-cycle** (*Chute-Chiral*: $d$ and $x$ never share a line in any of the 3 Cages of the Chute) $\implies$ unlocks **`+1` Chute-Chiral Line-Ray Domino** (`22` Rank-2 proofs for $x$ instead of `21`!), e.g. `R1C1=4 <= R1C2=1, R2C8=4, R3C6=4, R5C3=1, R6C2=4, R7C1=2, R8C1=5` (forces `R9C1=1` inside Cage 7, sealing Column 1 for `4`).
- A **transposition / 2-cycle** (*Chute-Coplanar*: $d$ and $x$ share a line in the third Cage) $\implies$ **`0` bonus** (`21` Rank-2 proofs for $x$).

Defining the **Chute-Chirality** $\chi(T) \in \{0, 1, 2, 3, 4\}$ as the number of $T$'s 4 `Cage Line` neighbors that are Chute-Chiral with $d$:
$$\text{Irreducible Par-7 Proofs}(T) \;=\; \underbrace{52}_{\text{Rank 1}} \;+\; \underbrace{156 + \chi(T)}_{\text{Rank 2}} \;=\; \mathbf{208 + \chi(T)} \;\in\; \{208, 209, 210, 211, 212\}$$

**Exact Clingo 6 Empirical Verification (6 / 6 Grids & Cells — Zero Discrepancy)**:

| Solved Grid / Cell $T$ | Chute-Chirality $\chi(T)$ | Rank-1 | Rank-2 (`156 + χ`) | Total Par-7 (`208 + χ`) | Full 9-Digit Clingo Check |
|---|---:|---:|---:|---:|---|
| `easter_monster` (`R1C1 = 1`) | **`0`** | `52` | `156` | **`208`** | Exact match (`4×21 + 4×18`) |
| `ai_escargot` (`R1C1 = 1`) | **`1`** | `52` | `157` | **`209`** | Exact match (`1×22 + 3×21 + 4×18`) |
| `royle_17_a` (`R1C1 = 6`) | **`2`** | `52` | `158` | **`210`** | Exact match (`2×22 + 2×21 + 4×18`) |
| `inkala_2012` (`R1C1 = 8`) | **`2`** | `52` | `158` | **`210`** | Exact match (`2×22 + 2×21 + 4×18`) |
| `norvig_hard2` (`R1C1 = 4`) | **`3`** | `52` | `159` | **`211`** | Exact match (`3×22 + 1×21 + 4×18`) |
| `norvig_hard2` (`R6C4 = 9`) | **`4`** | `52` | `160` | **`212`** | **212 / 212 valid & strictly irreducible** |

**Global Board Congruence (Lean 4 Machine-Checked)**:
In any 3-cell Cage-line triple `(σ₀, σ₁, σ₂)`, parity of $S_3$ forces the trio's Chute-Chirality sum to be strictly **`2`** (split trio `1+1+0`) or **`6`** (chiral trio `2+2+2`) — always $\equiv 2 \pmod 4$ (`Proofdoku.chuteChirality_trio_mod4`, zero axioms!). Summing over all `54` Cage-lines (`27` Cage-columns + `27` Cage-rows) gives the universal conservation law (`Proofdoku.board_chirality_sum_mod4`):
$$\sum_{T=1}^{81} \chi(T) \;\equiv\; 54 \times 2 \;=\; 108 \;\equiv\; \mathbf{0 \pmod 4}$$
(Checked on `norvig_hard2`: 81-cell histogram `[4, 16, 30, 24, 7]` $\implies \sum \chi(T) = 176 = 44 \times 4 \equiv 0 \pmod 4$!)

### 3. Updated Lean 4.16.0 Audit (`proofs/ProofdokuTheory.lean` — 12 / 12 Theorems, Zero `sorry`s)
Added and verified 4 new kernel-checked theorems in Part 7 (`lean proofs/ProofdokuTheory.lean` exited `0`):
- `Proofdoku.par7_directCage_vacuum_and_spectrum` (`[propext]`): exact minimal Direct-Cage cover counts `(7, 4, 4, 0, 1, 0)` across all 4,096 mask subsets.
- `Proofdoku.par7_directLine_vacuum` (`[propext]`): exact minimal Direct-Line cover counts `(1, 0, 2, 0, 1, 0)` across all 1,024 mask subsets.
- `Proofdoku.chuteChirality_trio_mod4` *(zero axioms — pure kernel computation)*: every Cage-line trio sums to `2` or `6` (`% 4 = 2`).
- `Proofdoku.board_chirality_sum_mod4` (`[propext, Quot.sound]`): across all 54 Cage-lines of any valid 9×9 Sudoku, $\sum_{T=1}^{81} \chi(T) \equiv 0 \pmod 4$.

### 4. Product Integration (`Proof Monograph` Vignette & Par-7 Completion)
Added an editorial **Interlude Vignette at the Combinatorial Precipice** (reflecting on classical on-device ASP completeness vs. neurosymbolic theory discovery and mechanical self-correction) and upgraded **Chapter III / Interlude** in `ProofMonographCatalog.kt` with two newly Clingo-verified interactive Par-7 plates (`Plate 3.3: Chute-Chiral Domino` and `Plate 3.4: Complete-Template Sweep`), the `Par-7 Exact Spectrum (208 + χ(T))` theorem boxes, and the live **Precipice & Par-7 Frontier Diagram**.




---

## Entry 6 — Verified Lean 4.16.0 → Kotlin Code Extraction & The On-Device AI Engine Monograph (2026-12-12)

### 6.1 Motivation: Closing the Engineering Precipice
Having mechanically verified Proofdoku's combinatorial theorems in `proofs/ProofdokuTheory.lean` (12/12 zero-`sorry` theorems), a second, software-engineering precipice emerged: **the trust gap between verified proof-assistant mathematics and hand-ported production Kotlin**. Rather than merely claiming theoretical correspondence, we built a genuine, end-to-end **Lean 4.16.0 → Kotlin AST extractor** and wired its output directly into the live Android application.

### 6.2 Machine-Checked Executable Kernel (`proofs/ProofdokuKernel.lean`)
We authored 7 pure, total domain functions in Lean 4.16.0 (`ProofdokuKernel` namespace) paired with **15 kernel-checked theorems** (`0 sorryAx`, `0 Lean.ofReduceBool`; strictly standard foundations `propext`, `Quot.sound`, `Classical.choice`):

| Extracted Function | Production Caller | Key Machine-Checked Invariants |
|---|---|---|
| `cageOf(r, c)` | `CellCoord.cage` (`SudokuBoard.kt`) | `cageOf_lt_nine`: $\forall r,c < 9,\; \text{cageOf}(r,c) < 9$ |
| `cageSeatCode(lr, lc)` | `CageSeat.fromLocal` (`ProofTaxonomy.kt`) | `cageSeatCode_lt_three`, `cageSeatCode_partition` (`4 Corner + 4 Edge + 1 Center`) |
| `isPeer(r1, c1, r2, c2)` | `CellCoord.isPeerOf` (`SudokuBoard.kt`) | `isPeer_irrefl`, `isPeer_symm`, `isPeer_count_20_all81` (all 81 cells have strictly 20 peers) |
| `witnessLocusCode(tr, tc, wr, wc)` | `CellCoord.witnessLocusOf` (`SudokuBoard.kt`) | `witnessLocusCode_orbits_all81` (`4+4+12+24+36=80` across all 81 Theorems), `isPeer_iff_locus_le_two_all81` |
| `classifyPatternCode(...)` | `ProofTaxonomyClassifier.classify` (`ProofTaxonomy.kt`) | `classifyPatternCode_lt_eight` (totality in `0..7`), `classifyPatternCode_peerSweep_priority`, `classifyPatternCode_atomic_iff_virtual` |
| `mrvCellStrictlyTighter(a1, d1, a2, d2)` | `InferenceBoard.rankBlankCellsBySemanticMrv` (`SudokuBoard.kt`) | `mrvCellStrictlyTighter_irrefl`, `asymm`, `trans` (strict partial order — prevents JVM TimSort comparator violations) |
| `par7ProofCountFromChirality(chi)` | `EngineMonograph` / Par-7 invariant | `par7ProofCount_bounds`: $\chi \le 4 \Rightarrow 208 \le 208 + \chi \le 212$ |

### 6.3 Genuine AST-Walking Extractor (`proofs/ExtractKotlin.lean`)
Using Lean 4's core `Lean` / `Lean.Meta` compiler API:
1. Loads `proofs/ProofdokuKernel.olean` via `Lean.importModules`.
2. Runs `Lean.CollectAxioms.collect` over all 15 theorems and **aborts extraction** if any forbidden axiom (`sorryAx`, `Lean.ofReduceBool`, etc.) is detected.
3. Unpacks each exported `ConstantInfo.defnInfo` lambda via `Meta.lambdaTelescope`, walks the kernel-typechecked `Lean.Expr` AST (`HAdd`, `HMul`, `HDiv`, `HMod`, `BEq`, `Bool.and`/`or`/`not`, `decide`/`LE`/`LT`, `ite`/`dite`, sibling calls), and writes `app/src/main/java/org/designreasoning/proofdoku/engine/VerifiedLeanKernel.kt`.

### 6.4 Architectural Boundary: Trusted Kernel vs. Untrusted Solver (and Zero Permissions)
We intentionally stop extraction at the pure domain/classification/ranking boundary and keep **Potassco Clingo 6 (WASM)** as our high-speed NP / $\Sigma_2^P$ witness finder. We also cut the earlier camera OCR scanner in favor of a tactile **9×9 Grid Composer** (`PuzzleComposerScreen.kt`) gated by `VerifiedLeanKernel.isPeer` and Clingo 6's `SESSION_VALIDATE --models=2`, eliminating the `CAMERA` permission so Proofdoku declares **zero Android permissions**. On-device AI in Proofdoku therefore unifies four cleanly separated layers — Tactile Grid Composer & Local Room Persistence, Basic/Brave/Disjunctive/Incremental ASP (`ClingoProofService`), `< 0.1 ms` piggybacked pattern geometry (`ProofTaxonomyClassifier`), and the Lean-extracted Kotlin kernel (`VerifiedLeanKernel`) — documented interactively in the 7-chapter **Engine Monograph** (`EngineMonographScreen.kt`) and teased for prospective users in `/PLAY_STORE_LISTING.md`.

---

## Entry 7 — Offline Clingo-6-Certified Graded Puzzle Corpus & $1.218 \times 10^{12}$ Symmetry Remix (2026-12-13)

### 7.1 Design Rationale: Offline Exact Grading + On-Device Isomorphic Infinite Replay
Because computing exact $\Sigma_2^P$ Peak Par and verifying non-direct bottlenecks (`Ghost Lock`, `Subset Lock`, `Micro-Domino`, `Domino Cascade`, `Master Par 9+`) across an entire 9×9 trajectory takes ~0.5–2 seconds per board in Clingo 6 WASM, generating and grading fresh high-Par puzzles live on a mobile CPU would create sluggish wait times. Instead, we combine:
1. **Offline Clingo-6-Certified Corpus (`tools/clingo_grader.mjs`, `tools/generate_corpus.mjs`)**: Generates unique Sudoku boards, audits **100% of puzzles against the Golden Rule** (`Clingo 6 --models=2` $\implies$ strictly `1` unique solution), classifies Opening Par, Peak Par, and Featured `ProofPatternClass` using our proved Par 4–5 direct-only theorems plus bounded iterative-deepening Clingo 6 $\Sigma_2^P$ probing (`exact_par(6..8)`), and compresses the catalog into **`app/src/main/assets/puzzles/graded_corpus.lzma`** via 7-Zip LZMA1 (`FORMAT_ALONE`), decoded at startup by the existing pure-Kotlin `LzmaDecoder`.
2. **On-Device Symmetry Remix (`SudokuAutomorphism.kt`)**: Applies uniformly random elements of the full $2 \times (3!)^8 \times 9! = 1{,}218{,}998{,}108{,}160$ Sudoku automorphism group (transpose, band/stack permutations, intra-chute row/col permutations, digit relabeling) in `< 1 ms`. By group invariance, every remixed board strictly preserves unique solvability, `VerifiedLeanKernel.isPeer`, the 5-orbit `WitnessLocus` counts (`4+4+12+24+36`), Par, and `ProofPatternClass` at every move.

### 7.2 Bundled Corpus Composition & Footprint
- **Total Clingo-6-Certified Unique Puzzles**: **`36`** (8 classic Proofdoku/Norvig boards + 28 freshly mined graded boards)
- **Raw UTF-8 TSV**: `6,605` bytes $\to$ **LZMA1 Asset (`graded_corpus.lzma`)**: **`2,631` bytes** (`39.8%`, `~2.6 KB` total APK overhead)
- **Tier Breakdown**: `Tutorial (2)` · `Easy (10, Par 4–5)` · `Medium (7, Par 6+)` · `Hard (9, Par 7–8)` · `Master (8, Par 11–23 & 17-clue Norvig)`
- **Featured Pattern Coverage (8 / 8 `ProofPatternClass` categories)**: `Four-Beam Cross-Hatch (3)`, `Cage Squeeze (9)`, `Line Squeeze (5)`, `Peer Sweep (3)`, `Ghost Lock (3)`, `Subset Lock (3)`, `Micro-Domino (2)`, `Domino Cascade (8)`.

