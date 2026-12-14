# Proofdoku — Architectural Constitution & Ubiquitous Language (AGENTS.md)

This document establishes the **Domain-Driven Design (DDD) Ubiquitous Language**, **Bounded Contexts**, **Anti-Corruption Layers (ACL)**, and **stigmergic invariants** for Proofdoku. Every engineer and coding agent working on this codebase must preserve these terms and boundaries across Kotlin code, UI copy, tests, and solver encodings.

---

## 1. Ubiquitous Language (Canonical Glossary)

Use **only** the canonical term on the left in domain models, ViewModels, Composables, and user-facing strings. Avoid the drift synonyms on the right.

| Canonical Term | Definition | Avoid / Drift Synonyms |
|---|---|---|
| **Theorem** | The blank cell selected as the target conclusion to prove (`conclusionIndex`). | target box, guess cell, answer slot |
| **Witness** (or **Premise**) | A known clue cell cited as evidence to force the Theorem (`evidenceIndices`). | hint cell, selected number, pick |
| **Proof** | A verified logical deduction (`ProvedStepRecord`) where cited Witnesses uniquely force the Theorem's digit under the 4 Sudoku axioms. | move, fill, placement, guess |
| **Par** | The mathematical minimum number of Witnesses required to prove a Theorem from the currently known board. Global minimum in 9×9 Sudoku is **Par 4**. | score, moves, best count |
| **Cage** | One of the nine 3×3 Sudoku sub-grids (`cage` 0..8). | box, block, square, region, sector |
| **Home Cage** | The 3×3 Cage containing the Theorem. | target box, local block |
| **Chute** | A 3-Cage horizontal **Band** (`row / 3`) or vertical **Stack** (`col / 3`) containing the Home Cage. | strip, floor, tower |
| **Cage Seat** (`CageSeat`) | Spatial position of a cell within its Cage — and symmetrically of a Cage within the 3×3 board: **`Corner`**, **`Edge`**, or **`Center`**. | side, middle, inner, outer |
| **Witness Locus** (`WitnessLocus`) | The exact symmetry-invariant relative location class of a Witness with respect to the Theorem (5 orbits summing to 80 cells). | nearby, far, peer, non-peer |
| **Ambiguity** | The count (1..9) of digits still consistent with the currently cited Witnesses under Clingo 6 brave consequence enumeration. | pencil marks, options, possibilities count |
| **Strategy Phase** | Choosing which blank cell becomes the next Theorem. | board mode, selection mode |
| **Tactics Phase** | Citing Witnesses until the Theorem's Ambiguity collapses to `1`. | solving mode, clue mode |

---

## 2. Symmetry-Invariant Board Geometry

### 2.1 Cage Seats (`CageSeat`)
Within any 3×3 unit (cells inside a Cage, or Cages inside the 9×9 board), dihedral symmetry $D_4$ yields **3 positional orbits**:
- **`Center`** `(1, 1)` — 1 seat, flanked on all four sides.
- **`Corner`** `(0, 0), (0, 2), (2, 0), (2, 2)` — 4 seats, on two outer edges.
- **`Edge`** `(0, 1), (1, 0), (1, 2), (2, 1)` — 4 seats, on one outer edge and one central spine.

### 2.2 The Five Exact Witness Loci (`WitnessLocus`)
Under the stabilizer of any Theorem cell $T$ in the full 9×9 Sudoku symmetry group (order $\approx 1.218 \times 10^{12}$), the 80 non-Theorem cells decompose into **exactly 5 symmetry orbits**:

| `WitnessLocus` | Orbit Size | Geometry Relative to Theorem $T$ | Primary Deductive Role |
|---|---:|---|---|
| **`Cage Line`** | 4 | Inside Home Cage, sharing $T$'s row or column | Direct peer; plugs $T$'s immediate chute inside Home Cage |
| **`Cage Diagonal`** | 4 | Inside Home Cage, off $T$'s row and column | Direct peer; plugs off-axis corner of Home Cage |
| **`Line Ray`** | 12 | Outside Home Cage, along $T$'s row or column | Direct peer; fuels Peer Sweeps, Line Squeezes, and adjacent-Cage Ghost Locks |
| **`Chute Flank`** | 24 | Outside Home Cage, in $T$'s Band or Stack on a parallel flanking line | Cross-hatch beams sweeping through Home Cage; pointing/claiming beams |
| **`Far Field`** | 36 | Outside both Band and Stack of Home Cage | Pure remote evidence; acts via perpendicular Line Squeezes, Subsets, Fish, or Dominoes |
| **Total** | **80** | Exact partition: $20\text{ direct peers} + 60\text{ remote cells} = 80$ | 100% invariant under rotations, mirrors, band/stack/line permutations, and digit relabelings |

---

## 3. Clingo-Verified Proof Pattern Taxonomy (`ProofPatternClass`)

Derived empirically and formally via Potassco Clingo 6.0.0 Answer Set Programming on 9×9 Sudoku:

- **Global Par Floor Theorem**: Par $\le 3$ is UNSAT; the minimum valid Sudoku proof requires **4 Witnesses**.
- **Exhaustive Irreducible Counts (Par 4–7)**: On any solved 9×9 board, every cell $T$ admits:
  - **Par 4 (`7` proofs)**: `1` Four-Beam Cross-Hatch (`4CF`) + `4` Three-Beam Cage Squeezes (`1CL+3CF`) + `2` Two-Beam Cage Squeezes (`2CL+2CF`).
  - **Par 5 (`4` proofs)**: Strictly `4` Cage Squeezes (`2CL+1CD+2CF`); all non-Cage proofs are `UNSAT`.
  - **Par 6 (`72` proofs)**: `4` Cage Squeezes (`3CL+2CD+1CF`) + `64` Line Squeezes (9 orbits) + `4` Micro-Dominoes (`+1` forced); atomic Ghost Locks are `UNSAT`.
  - **Par 7 (`208 + χ(T)` proofs, `208..212` — first grid-dependent Par!)**: **`0` Direct proofs** (`Par-7 Direct-Elimination Vacuum`, machine-checked in Lean 4) + **`52` universal Rank-1 proofs** (`4` Atomic `Double Ghost Locks` [the ONLY atomic / non-singles Par-7 proofs!], `28` Remote `+1` Dominoes, `8` `+2` Cascades, `12` `+3` Complete-Template Sweeps) + **`156 + χ(T)` Rank-2 `+1` Micro-Dominoes**, where $\chi(T) \in \{0..4\}$ is $T$'s $S_3$ **Chute-Chirality** (`∑ χ(T) ≡ 0 mod 4` across all 81 cells); Rank 3 & Rank 4 are `UNSAT`.
- **Pure Single-Digit Collapse & Sharp Floors**: No pure same-digit proof (`0` occupants) exists outside Par-4 `Four-Beam Cross-Hatch` (`6d+1occ` is also `UNSAT` at Par 7). Zero-target-digit proofs (`Peer Sweep`) AND all `Subset Locks` (even with target digit $d$) are `UNSAT` at Par $\le 7$ (exact sharp floor **Par 8**).

| Tier | `ProofPatternClass` | Global Par Floor | Structural Signature |
|---|---|---:|---|
| **Tier I · Direct Cage** | `Four-Beam Cross-Hatch` | Par 4 | 4 target-digit Witnesses in `Chute Flank`, 0 other-digit occupants |
| **Tier I · Direct Cage** | `Cage Squeeze` | Par 4 | Target-digit `Chute Flank` beams + Home Cage (`Cage Line`/`Cage Diagonal`) occupants (Par 4–6) |
| **Tier II · Line & Peer** | `Line Squeeze` | Par 6 | Target-digit Witnesses + `Line Ray`/`Cage Line` occupants sealing $T$'s row or column (64 irreducible Par-6 orbits) |
| **Tier II · Line & Peer** | `Peer Sweep` | Par 8 | 8 distinct non-target digits placed across `Cage Line`, `Cage Diagonal`, and `Line Ray` (Naked Single) |
| **Tier III · Virtual Atomic** | `Ghost Lock` | Par 7 | Atomic (`0` extra forced cells), strictly non-direct, includes target digit (virtual pointing/claiming beams across Cages) |
| **Tier III · Virtual Atomic** | `Subset Lock` | Par 8 | Atomic (`0` extra forced cells), non-direct, creates locked bivalue/subset cells squeezing $T$ |
| **Tier IV · Composite Chain** | `Micro-Domino` | Par 6 | Forces exactly `+1` stepping-stone cell on the way to proving $T$ (4 exact per cell on a full grid at Par 6) |
| **Tier IV · Composite Chain** | `Domino Cascade` | Par 7+ | Forces `+2` or more intermediate cells simultaneously before locking $T$ |

> **Theoretical Higher-Par Extension (`Par 9 – 40`, see `RESEARCH.md` Entry 4)**: Beyond the 8 core in-game classes above, higher-Par proofs stratify along Witness mass ($p$), deductive width ($\omega$), and collapse ratio ($\rho = \text{extraForced}/(80 - p)$) into four theoretical tiers: **Tier V · Atomic Subsets, Fish & Wings** (`Par 9–15`, `extraForced = 0`, e.g., `Hidden Triple` Par 9, `Cross-Band X-Wing` Par 11, `XY-Wing` Par 15), **Tier VI · Deep Constraint Webs & Forcing Nets** (`Par 10–20+`, $0 < \rho < 1$, bounded by $\text{extraForced} \le 76 - p$ below Par 17), **Tier VII · Global Singles Avalanche** (`Par 12–17+`, $\omega = 1$, `singlesOnly = true`), and **Tier VIII · Total-Board Entailment / Irreducible Global Core** (`Par 17–40`, $\rho = 1.0$, e.g., `easter_monster` Par 21, `ai_escargot` Par 23).

---

## 4. Bounded Contexts & Anti-Corruption Layers (ACL)

Keep each bounded context cleanly decoupled:

1. **Proof Domain Core** (`org.designreasoning.proofdoku.engine`: `VerifiedLeanKernel.kt`, `SudokuBoard.kt`, `SudokuSymmetry.kt`, `ProofTaxonomy.kt`, `PuzzleCatalog.kt`, `TutorialCatalog.kt`, `ProofMonographCatalog.kt`, `EngineMonographCatalog.kt`)
   - Pure Kotlin mathematical types (`CellCoord`, `CageSeat`, `WitnessLocus`, `ProofPatternClass`, `ProofClassification`, `ProofTaxonomyClassifier`, `InferenceBoard`, `ProvedStepRecord`, `SudokuAutomorphism`) delegating core geometry, classification, and MRV ordering to the Lean 4.16.0 AST-extracted `VerifiedLeanKernel`.
   - **Rule**: No Compose, Room, WebView, or raw Clingo ASP atom parsing in domain classifiers. Never hand-edit `VerifiedLeanKernel.kt` — edit `proofs/ProofdokuKernel.lean`, verify zero `sorryAx`, and regenerate via `LEAN_PATH=proofs lean --run proofs/ExtractKotlin.lean`.
2. **Symbolic Solver ACL** (`ClingoProofService.kt`, `ClingoProgramBuilder.kt`, `AspSolver.kt`, `LzmaDecoder.kt`, `assets/clingo/*`, `assets/puzzles/graded_corpus.lzma`)
   - Translates Domain Boards/Theorems/Witnesses ↔ Potassco Clingo 6 ASP atoms (`fill/3`, `clued/2`, `conclusion/2`, `premise/2`, `alt_fill/3`, `bot`).
   - **Rule**: Never let raw ASP predicate strings leak into ViewModels or Compose UI (except read-only display in the ASP Inspector sheet).
   - **Solver Invariant**: Use `--enum-mode=brave,query --project --models=0` ONLY for `computeInferences`. NEVER combine `brave,query` with `--opt-mode=optN` on the disjunctive saturation encodings (`computeStrategyHints` / `computeTacticsHints` must stay on `--enum-mode=brave`).
3. **Persistence ACL** (`org.designreasoning.proofdoku.data`: `PuzzleRepository.kt`, `PuzzleDao.kt`, `PuzzleProgressEntity.kt`)
   - Translates Room CSV/JSON columns ↔ `SavedPuzzleState` and `ProvedStepRecord`.
   - **Rule**: Always deserialize newly added JSON step metadata with `optString` defaults so existing saved games never break.
4. **Puzzle Composer & Validation Context** (`PuzzleComposerScreen.kt`, `PuzzleComposerViewModel.kt`)
   - Provides a tactile 9×9 grid entry experience (auto-step cursor, row/col/Cage crosshair, instant `VerifiedLeanKernel.isPeer` conflict detection, and 81-digit string paste) and delegates global 0/1/2+ solution uniqueness verification to `ClingoProofService.solveAndValidatePuzzle`.
   - **Rule**: Keep `AndroidManifest.xml` at **zero `<uses-permission>` entries** (no `CAMERA`, no `INTERNET`, no storage).

---

## 5. Stigmergic Engineering Guardrails

- **Release APK Size Budget**: Keep the final Release APK **strictly under `3,113,437` bytes** (target `<= 2.2 MB`).
  - `clingo.wasm`, `clingo.js`, and `puzzles/graded_corpus.lzma` MUST ship as 7-Zip LZMA1 `.lzma` assets (`noCompress += listOf("lzma")`), decoded off-main-thread by `LzmaDecoder`.
  - Prefer procedural Compose `Canvas` vector artwork over raster PNG/WebP banners.
- **Zero Cloud / Zero Network / Zero Permissions**: All ASP reasoning, proof taxonomy classification, Lean-extracted geometry, and Grid Composer validation run 100% locally on-device with zero Android permissions declared.
- **Build & Signing Safety**: Never modify `signingConfigs`, `buildTypes.*.signingConfig`, or `debug.keystore*` in `app/build.gradle.kts`.
- **Living Research Log (`RESEARCH.md`)**: Whenever running host or on-device Clingo 6 experiments, discovering new proof pattern classes, or benchmarking solver encodings, append dated findings and exact measurements incrementally to `/RESEARCH.md`.
- **Verification**: Whenever changing domain geometry, taxonomy rules, Lean kernel definitions, LZMA assets, or solver ACL code, run `./gradlew :app:testDebugUnitTest` and verify `VerifiedLeanKernelTest`, `EngineMonographTest`, `ProofMonographTest`, `ProofTaxonomyTest`, `LzmaDecoderTest`, `GradedCorpusTest`, `ClingoProofServiceTest`, `TutorialPipelineTest`, `PuzzleComposerTest`, and `RichMonographTextTest` all pass.
