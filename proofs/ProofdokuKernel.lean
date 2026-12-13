/-
  Proofdoku Verified Executable Domain Kernel (Lean 4.16.0)
  =========================================================
  Pure, total, kernel-verified domain functions extracted directly from Lean 4
  `Lean.Expr` ASTs into production Android Kotlin (`VerifiedLeanKernel.kt`) via
  `proofs/ExtractKotlin.lean`.

  Design boundary ("Trusted Kernel vs. Untrusted Solver"):
    - We extract pure, total geometric, classification, and MRV-scoring logic
      from Lean 4 into Kotlin with zero `sorry`s.
    - Combinatorial NP/Sigma_2^P solving remains in Potassco Clingo 6 (WASM),
      treated as an untrusted witness finder audited against this kernel.
-/

namespace ProofdokuKernel

/-! ## 1. Executable Domain Functions (Extracted to Kotlin) -/

/-- Maps a 0-indexed board coordinate `(r, c)` to its 3x3 Cage index `0..8`. -/
def cageOf (r c : Nat) : Nat :=
  (r / 3) * 3 + (c / 3)

/--
  Maps a 0-indexed local coordinate `(lr, lc)` inside a 3x3 grid to its
  D4 symmetry seat ordinal:
    0 = CORNER, 1 = EDGE, 2 = CENTER.
-/
def cageSeatCode (lr lc : Nat) : Nat :=
  if lr == 1 && lc == 1 then 2
  else if (lr == 0 || lr == 2) && (lc == 0 || lc == 2) then 0
  else 1

/-- True iff `(r1, c1)` and `(r2, c2)` are distinct Sudoku peers (same row, col, or Cage). -/
def isPeer (r1 c1 r2 c2 : Nat) : Bool :=
  (!(r1 == r2 && c1 == c2)) && (r1 == r2 || c1 == c2 || cageOf r1 c1 == cageOf r2 c2)

/--
  Maps a non-self Witness `(wr, wc)` relative to Theorem `(tr, tc)` into its
  exact symmetry-invariant WitnessLocus orbit code:
    0 = CAGE_LINE     (orbit size 4)
    1 = CAGE_DIAGONAL (orbit size 4)
    2 = LINE_RAY      (orbit size 12)
    3 = CHUTE_FLANK   (orbit size 24)
    4 = FAR_FIELD     (orbit size 36)
-/
def witnessLocusCode (tr tc wr wc : Nat) : Nat :=
  if cageOf tr tc == cageOf wr wc then
    if tr == wr || tc == wc then 0 else 1
  else if tr == wr || tc == wc then 2
  else if tr / 3 == wr / 3 || tc / 3 == wc / 3 then 3
  else 4

/--
  Pure decision core for Proofdoku's 8-class Proof Pattern Taxonomy:
    0 = FOUR_BEAM_CROSS_HATCH
    1 = CAGE_SQUEEZE
    2 = LINE_SQUEEZE
    3 = PEER_SWEEP
    4 = GHOST_LOCK
    5 = SUBSET_LOCK
    6 = MICRO_DOMINO
    7 = DOMINO_CASCADE
-/
def classifyPatternCode
    (isPeerSweep isDirectCage isDirectLine : Bool)
    (sameDigitCount otherDigitCount extraForced bivalueCells : Nat) : Nat :=
  if isPeerSweep then 3
  else if isDirectCage && otherDigitCount == 0 then 0
  else if isDirectCage then 1
  else if isDirectLine then 2
  else if extraForced == 0 && (2 ≤ bivalueCells || sameDigitCount == 0) then 5
  else if extraForced == 0 then 4
  else if extraForced == 1 then 6
  else 7

/--
  Strict total-tie-breaking MRV + Degree comparator for ranking blank cells
  using Clingo 6's semantic brave Ambiguity (`amb`) and known peer degree (`deg`):
  Cell A is strictly tighter than Cell B iff A has strictly fewer remaining
  semantic candidates, or ties on Ambiguity with strictly higher peer degree.
-/
def mrvCellStrictlyTighter (ambA degA ambB degB : Nat) : Bool :=
  (ambA < ambB) || (ambA == ambB && degB < degA)

/--
  Par-7 exhaustive minimal-proof formula from Entry 5:
  every Theorem cell `T` admits exactly `208 + chi(T)` minimal Par-7 proofs,
  where `chi(T) in 0..4` is the Chute-Chirality invariant.
-/
def par7ProofCountFromChirality (chi : Nat) : Nat :=
  208 + chi

/-! ## 2. Machine-Checked Theorems (Audited Zero-`sorry` Before Extraction) -/

/-- Theorem K1: `cageOf` always maps valid 9x9 coordinates into `0..8`. -/
theorem cageOf_lt_nine (r c : Nat) (hr : r < 9) (hc : c < 9) :
    cageOf r c < 9 := by
  unfold cageOf
  omega

/-- Theorem K2: `cageSeatCode` always returns a valid ordinal `0..2`. -/
theorem cageSeatCode_lt_three (lr lc : Nat) :
    cageSeatCode lr lc < 3 := by
  unfold cageSeatCode
  split
  · omega
  · split <;> omega

/-- Helper: exact seat partition across the 3x3 local grid is 4 Corner + 4 Edge + 1 Center. -/
private def seatPartitionCheck : Bool :=
  let coords := (List.range 3).flatMap fun r => (List.range 3).map fun c => (r, c)
  let c0 := coords.countP fun (r, c) => cageSeatCode r c == 0
  let c1 := coords.countP fun (r, c) => cageSeatCode r c == 1
  let c2 := coords.countP fun (r, c) => cageSeatCode r c == 2
  c0 == 4 && c1 == 4 && c2 == 1

/-- Theorem K3: D4 symmetry partition of a 3x3 grid into 4 Corners, 4 Edges, 1 Center. -/
theorem cageSeatCode_partition : seatPartitionCheck = true := by
  decide

/-- Theorem K4: Peer relation is irreflexive. -/
theorem isPeer_irrefl (r c : Nat) : isPeer r c r c = false := by
  simp [isPeer]

private theorem nat_beq_comm (a b : Nat) : (a == b) = (b == a) := by
  cases h : (a == b)
  · have hne : a ≠ b := by
      intro heq
      subst heq
      simp at h
    exact (beq_false_of_ne (Ne.symm hne)).symm
  · have heq : a = b := eq_of_beq h
    subst heq
    simp

/-- Theorem K5: Peer relation is symmetric. -/
theorem isPeer_symm (r1 c1 r2 c2 : Nat) :
    isPeer r1 c1 r2 c2 = isPeer r2 c2 r1 c1 := by
  unfold isPeer
  rw [nat_beq_comm r1 r2, nat_beq_comm c1 c2, nat_beq_comm (cageOf r1 c1) (cageOf r2 c2)]

private def all81Coords : List (Nat × Nat) :=
  (List.range 9).flatMap fun r => (List.range 9).map fun c => (r, c)

private def all81PeerCountCheck : Bool :=
  all81Coords.all fun (tr, tc) =>
    (all81Coords.countP fun (wr, wc) => isPeer tr tc wr wc) == 20

/-- Theorem K6: Every one of the 81 cells has strictly 20 Sudoku peers. -/
theorem isPeer_count_20_all81 : all81PeerCountCheck = true := by
  decide

private def all81OrbitPartitionCheck : Bool :=
  all81Coords.all fun (tr, tc) =>
    let others := all81Coords.filter fun (wr, wc) => !(tr == wr && tc == wc)
    let o0 := others.countP fun (wr, wc) => witnessLocusCode tr tc wr wc == 0
    let o1 := others.countP fun (wr, wc) => witnessLocusCode tr tc wr wc == 1
    let o2 := others.countP fun (wr, wc) => witnessLocusCode tr tc wr wc == 2
    let o3 := others.countP fun (wr, wc) => witnessLocusCode tr tc wr wc == 3
    let o4 := others.countP fun (wr, wc) => witnessLocusCode tr tc wr wc == 4
    o0 == 4 && o1 == 4 && o2 == 12 && o3 == 24 && o4 == 36

/--
  Theorem K7: For every one of the 81 Theorem cells, `witnessLocusCode` partitions
  the 80 non-self cells into exact symmetry orbits `4 + 4 + 12 + 24 + 36 = 80`.
-/
theorem witnessLocusCode_orbits_all81 : all81OrbitPartitionCheck = true := by
  decide

private def all81PeerIffLocusCheck : Bool :=
  all81Coords.all fun (tr, tc) =>
    all81Coords.all fun (wr, wc) =>
      if tr == wr && tc == wc then true
      else isPeer tr tc wr wc == (witnessLocusCode tr tc wr wc ≤ 2)

/--
  Theorem K8: Across all 81×80 distinct pairs, a Witness is a Sudoku peer of the
  Theorem iff its WitnessLocus code is `≤ 2` (Cage Line, Cage Diagonal, or Line Ray).
-/
theorem isPeer_iff_locus_le_two_all81 : all81PeerIffLocusCheck = true := by
  decide

/-- Theorem K9: `classifyPatternCode` is total and always yields a valid enum ordinal `0..7`. -/
theorem classifyPatternCode_lt_eight
    (ps dc dl : Bool) (sd od ef bv : Nat) :
    classifyPatternCode ps dc dl sd od ef bv < 8 := by
  unfold classifyPatternCode
  split
  · omega
  · split
    · omega
    · split
      · omega
      · split
        · omega
        · split
          · omega
          · split
            · omega
            · split <;> omega

/-- Theorem K10: Peer Sweep takes top priority over every other classification branch. -/
theorem classifyPatternCode_peerSweep_priority
    (dc dl : Bool) (sd od ef bv : Nat) :
    classifyPatternCode true dc dl sd od ef bv = 3 := by
  simp [classifyPatternCode]

/--
  Theorem K11: For non-direct proofs (`ps = dc = dl = false`), zero extra forced
  cells characterizes Tier III Virtual Atomic (`4 = GHOST_LOCK` or `5 = SUBSET_LOCK`),
  while `extraForced ≥ 1` characterizes Tier IV Composite Chain (`6` or `7`).
-/
theorem classifyPatternCode_atomic_iff_virtual (sd od ef bv : Nat) :
    (ef = 0) ↔
      (classifyPatternCode false false false sd od ef bv = 4 ∨
       classifyPatternCode false false false sd od ef bv = 5) := by
  unfold classifyPatternCode
  simp only [Bool.false_eq_true, ↓reduceIte, Bool.false_and]
  by_cases hef : ef = 0
  · subst hef
    by_cases hsub : 2 ≤ bv ∨ sd = 0
    · rcases hsub with hbv | hsd
      · have hcond : (true && (decide (2 ≤ bv) || (sd == 0))) = true := by
          simp [hbv]
        simp [hcond]
      · subst hsd
        simp
    · have hbv : decide (2 ≤ bv) = false := by
        simp [decide_eq_false_iff_not]
        omega
      have hsd : (sd == 0) = false := beq_false_of_ne (fun h => hsub (Or.inr h))
      simp [hbv, hsd]
  · have hbeq : (ef == 0) = false := beq_false_of_ne hef
    by_cases hef1 : ef = 1
    · subst hef1
      simp
    · have hbeq1 : (ef == 1) = false := beq_false_of_ne hef1
      simp [hbeq, hbeq1, hef]

/-- Theorem K12: MRV comparator is irreflexive. -/
theorem mrvCellStrictlyTighter_irrefl (a d : Nat) :
    mrvCellStrictlyTighter a d a d = false := by
  simp [mrvCellStrictlyTighter]

/-- Theorem K13: MRV comparator is asymmetric (no mutual dominance). -/
theorem mrvCellStrictlyTighter_asymm (a1 d1 a2 d2 : Nat) :
    mrvCellStrictlyTighter a1 d1 a2 d2 = true →
    mrvCellStrictlyTighter a2 d2 a1 d1 = false := by
  unfold mrvCellStrictlyTighter
  simp only [Bool.or_eq_true, Bool.and_eq_true, decide_eq_true_eq, beq_iff_eq,
             Bool.or_eq_false_iff, Bool.and_eq_false_iff, decide_eq_false_iff_not, beq_eq_false_iff_ne]
  intro h
  omega

/-- Theorem K14: MRV comparator is transitive (forms a strict partial order). -/
theorem mrvCellStrictlyTighter_trans (a1 d1 a2 d2 a3 d3 : Nat) :
    mrvCellStrictlyTighter a1 d1 a2 d2 = true →
    mrvCellStrictlyTighter a2 d2 a3 d3 = true →
    mrvCellStrictlyTighter a1 d1 a3 d3 = true := by
  unfold mrvCellStrictlyTighter
  simp only [Bool.or_eq_true, Bool.and_eq_true, decide_eq_true_eq, beq_iff_eq]
  intro h12 h23
  omega

/-- Theorem K15: Par-7 proof count is bounded in `[208, 212]` for valid Chute-Chirality `chi ≤ 4`. -/
theorem par7ProofCount_bounds (chi : Nat) (h : chi ≤ 4) :
    208 ≤ par7ProofCountFromChirality chi ∧ par7ProofCountFromChirality chi ≤ 212 := by
  unfold par7ProofCountFromChirality
  omega

end ProofdokuKernel
