/-
  Proofdoku Lean 4 -> Kotlin Verified Kernel Extractor
  ====================================================
  Reads the compiled Lean 4 kernel environment (`proofs/ProofdokuKernel.olean`),
  audits every theorem with `Lean.CollectAxioms.collect` (failing hard if any
  `sorryAx` or `Lean.ofReduceBool` is present), walks the kernel-typechecked
  `Lean.Expr` ASTs of exported pure definitions, and emits production Kotlin:
    app/src/main/java/org/designreasoning/proofdoku/engine/VerifiedLeanKernel.kt

  Run from repository root:
    LEAN_PATH=proofs lean --run proofs/ExtractKotlin.lean
-/

import Lean

open Lean
open Lean.Meta

namespace ProofdokuExtractor

/-- Exported Lean definitions in `ProofdokuKernel` to extract to Kotlin. -/
private def exportedDefs : List (Name × String) :=
  [ (`ProofdokuKernel.cageOf,
      "Maps a 0-indexed board coordinate (r, c) to its 3x3 Cage index 0..8.")
  , (`ProofdokuKernel.cageSeatCode,
      "Maps local 3x3 coordinates (lr, lc) to D4 seat code: 0=CORNER, 1=EDGE, 2=CENTER.")
  , (`ProofdokuKernel.isPeer,
      "True iff (r1, c1) and (r2, c2) are distinct Sudoku peers (same row, col, or Cage).")
  , (`ProofdokuKernel.witnessLocusCode,
      "Maps Witness (wr, wc) relative to Theorem (tr, tc) to orbit code 0..4 (4+4+12+24+36=80).")
  , (`ProofdokuKernel.classifyPatternCode,
      "Total decision core for the 8-class Proof Pattern Taxonomy (ordinals 0..7).")
  , (`ProofdokuKernel.mrvCellStrictlyTighter,
      "Verified strict partial-order MRV + Degree comparator on semantic brave Ambiguity.")
  , (`ProofdokuKernel.par7ProofCountFromChirality,
      "Par-7 exhaustive minimal-proof formula: 208 + chi(T) for Chute-Chirality chi in 0..4.")
  ]

/-- Kernel theorems audited for zero `sorryAx` before extraction proceeds. -/
private def auditedTheorems : List Name :=
  [ `ProofdokuKernel.cageOf_lt_nine
  , `ProofdokuKernel.cageSeatCode_lt_three
  , `ProofdokuKernel.cageSeatCode_partition
  , `ProofdokuKernel.isPeer_irrefl
  , `ProofdokuKernel.isPeer_symm
  , `ProofdokuKernel.isPeer_count_20_all81
  , `ProofdokuKernel.witnessLocusCode_orbits_all81
  , `ProofdokuKernel.isPeer_iff_locus_le_two_all81
  , `ProofdokuKernel.classifyPatternCode_lt_eight
  , `ProofdokuKernel.classifyPatternCode_peerSweep_priority
  , `ProofdokuKernel.classifyPatternCode_atomic_iff_virtual
  , `ProofdokuKernel.mrvCellStrictlyTighter_irrefl
  , `ProofdokuKernel.mrvCellStrictlyTighter_asymm
  , `ProofdokuKernel.mrvCellStrictlyTighter_trans
  , `ProofdokuKernel.par7ProofCount_bounds
  ]

/-- Trusted standard Lean 4 axioms permitted in machine-checked proofs. -/
private def allowedAxioms : List Name :=
  [ `propext, `Classical.choice, `Quot.sound ]

/-- Converts a Lean primitive type expression into its Kotlin equivalent. -/
private def leanTypeToKotlin (e : Expr) : MetaM String := do
  let e ← whnf e
  match e with
  | .const `Nat _ => return "Int"
  | .const `Bool _ => return "Boolean"
  | _ => throwError s!"Unsupported type for Kotlin extraction: {← ppExpr e}"

/-- Converts a Lean local or constant name to its short Kotlin identifier. -/
private def shortName (n : Name) : String :=
  match n with
  | .str _ s => s
  | _ => n.toString

/-- Unwraps `OfNat.ofNat`, `Nat.zero`, `Nat.succ`, or raw literal into a numeric string if constant. -/
private partial def tryNatLit (e : Expr) : Option Nat :=
  match e with
  | .lit (.natVal n) => some n
  | .const `Nat.zero _ => some 0
  | .app (.const `Nat.succ _) inner => (tryNatLit inner).map (· + 1)
  | _ =>
    let fn := e.getAppFn
    let args := e.getAppArgs
    if fn.isConstOf `OfNat.ofNat && args.size >= 2 then
      tryNatLit args[1]!
    else
      none

/-- Emits a Prop comparison (`a = b`, `a ≤ b`, `a < b`) as a Kotlin Boolean expression. -/
private partial def emitProp (emitExpr : Expr → MetaM String) (p : Expr) : MetaM String := do
  let fn := p.getAppFn
  let args := p.getAppArgs
  if fn.isConstOf `Eq && args.size == 3 then
    let lhs := args[1]!
    let rhs := args[2]!
    -- Collapse `(b = true)` directly to `b`
    if rhs.isConstOf `Bool.true then
      emitExpr lhs
    else if lhs.isConstOf `Bool.true then
      emitExpr rhs
    else if rhs.isConstOf `Bool.false then
      return s!"!({← emitExpr lhs})"
    else
      return s!"({← emitExpr lhs} == {← emitExpr rhs})"
  else if fn.isConstOf `LE.le && args.size == 4 then
    return s!"({← emitExpr args[2]!} <= {← emitExpr args[3]!})"
  else if fn.isConstOf `LT.lt && args.size == 4 then
    return s!"({← emitExpr args[2]!} < {← emitExpr args[3]!})"
  else if fn.isConstOf `Nat.le && args.size == 2 then
    return s!"({← emitExpr args[0]!} <= {← emitExpr args[1]!})"
  else if fn.isConstOf `Nat.lt && args.size == 2 then
    return s!"({← emitExpr args[0]!} < {← emitExpr args[1]!})"
  else
    throwError s!"Unsupported Prop expression inside decide/ite: {← ppExpr p}"

/-- Recursively translates a kernel-typechecked Lean `Expr` AST into Kotlin source code. -/
private partial def emitExpr (e : Expr) : MetaM String := do
  if let some n := tryNatLit e then
    return toString n
  match e with
  | .fvar fvarId =>
    let ldecl ← fvarId.getDecl
    return shortName ldecl.userName
  | .const `Bool.true _ => return "true"
  | .const `Bool.false _ => return "false"
  | .letE name _ val body _ =>
    let valStr ← emitExpr val
    withLocalDeclD name (← inferType val) fun fvar => do
      let bodyStr ← emitExpr (body.instantiate1 fvar)
      return s!"run \{ val {shortName name} = {valStr}; {bodyStr} }"
  | .mdata _ inner => emitExpr inner
  | _ =>
    let fn := e.getAppFn
    let args := e.getAppArgs
    match fn with
    | .const fnName _ =>
      -- Arithmetic operators (HAdd, HSub, HMul, HDiv, HMod)
      if fnName == `HAdd.hAdd && args.size == 6 then
        return s!"({← emitExpr args[4]!} + {← emitExpr args[5]!})"
      else if fnName == `HMul.hMul && args.size == 6 then
        return s!"({← emitExpr args[4]!} * {← emitExpr args[5]!})"
      else if fnName == `HDiv.hDiv && args.size == 6 then
        return s!"({← emitExpr args[4]!} / {← emitExpr args[5]!})"
      else if fnName == `HMod.hMod && args.size == 6 then
        return s!"({← emitExpr args[4]!} % {← emitExpr args[5]!})"
      else if fnName == `Nat.add && args.size == 2 then
        return s!"({← emitExpr args[0]!} + {← emitExpr args[1]!})"
      else if fnName == `Nat.mul && args.size == 2 then
        return s!"({← emitExpr args[0]!} * {← emitExpr args[1]!})"
      else if fnName == `Nat.div && args.size == 2 then
        return s!"({← emitExpr args[0]!} / {← emitExpr args[1]!})"
      else if fnName == `Nat.mod && args.size == 2 then
        return s!"({← emitExpr args[0]!} % {← emitExpr args[1]!})"
      -- Boolean equality & logic
      else if fnName == `BEq.beq && args.size == 4 then
        return s!"({← emitExpr args[2]!} == {← emitExpr args[3]!})"
      else if fnName == `Nat.beq && args.size == 2 then
        return s!"({← emitExpr args[0]!} == {← emitExpr args[1]!})"
      else if fnName == `Nat.ble && args.size == 2 then
        return s!"({← emitExpr args[0]!} <= {← emitExpr args[1]!})"
      else if fnName == `Nat.blt && args.size == 2 then
        return s!"({← emitExpr args[0]!} < {← emitExpr args[1]!})"
      else if (fnName == `and || fnName == `Bool.and) && args.size == 2 then
        return s!"({← emitExpr args[0]!} && {← emitExpr args[1]!})"
      else if (fnName == `or || fnName == `Bool.or) && args.size == 2 then
        return s!"({← emitExpr args[0]!} || {← emitExpr args[1]!})"
      else if (fnName == `not || fnName == `Bool.not) && args.size == 1 then
        return s!"!({← emitExpr args[0]!})"
      -- Decidable boolean reflection (`decide (a < b)`)
      else if fnName == `decide && args.size == 2 then
        emitProp emitExpr args[0]!
      else if fnName == `Decidable.decide && args.size == 2 then
        emitProp emitExpr args[0]!
      -- Conditional branching (`ite` / `dite`)
      else if fnName == `ite && args.size == 5 then
        let condStr ← emitProp emitExpr args[1]!
        let thenStr ← emitExpr args[3]!
        let elseStr ← emitExpr args[4]!
        return s!"(if ({condStr}) {thenStr} else {elseStr})"
      else if fnName == `dite && args.size == 5 then
        let condStr ← emitProp emitExpr args[1]!
        let thenBody := match args[3]! with
          | .lam _ _ b _ => b
          | other => other
        let elseBody := match args[4]! with
          | .lam _ _ b _ => b
          | other => other
        let thenStr ← emitExpr thenBody
        let elseStr ← emitExpr elseBody
        return s!"(if ({condStr}) {thenStr} else {elseStr})"
      -- Calls to sibling functions inside `ProofdokuKernel`
      else if exportedDefs.any (fun (d, _) => d == fnName) then
        let argStrs ← args.toList.mapM emitExpr
        return s!"{shortName fnName}({String.intercalate ", " argStrs})"
      else
        throwError s!"Unsupported Lean.Expr constant in AST extraction: `{fnName}` in `{← ppExpr e}`"
    | _ =>
      throwError s!"Unsupported Lean.Expr head in AST extraction: `{← ppExpr e}`"

/-- Extracts one Lean definition into a Kotlin `fun` declaration. -/
private def extractFunction (declName : Name) (kdoc : String) : MetaM String := do
  let env ← getEnv
  let some (.defnInfo info) := env.find? declName
    | throwError s!"Expected definition for `{declName}`"
  lambdaTelescope info.value fun params body => do
    let mut paramDecls : List String := []
    for fvar in params do
      let ldecl ← fvar.fvarId!.getDecl
      let kType ← leanTypeToKotlin ldecl.type
      paramDecls := paramDecls ++ [s!"{shortName ldecl.userName}: {kType}"]
    let retType ← leanTypeToKotlin (← inferType body)
    let bodyKotlin ← emitExpr body
    let fnId := shortName declName
    let sig := s!"    fun {fnId}({String.intercalate ", " paramDecls}): {retType} ="
    return s!"    /**\n     * {kdoc}\n     * Extracted verbatim from Lean 4 kernel definition `{declName}`.\n     */\n{sig}\n        {bodyKotlin}"

/-- Audits every theorem in `auditedTheorems`, failing hard if any forbidden axiom appears. -/
private def auditAllTheorems : CoreM (List String) := do
  let mut collected : List Name := []
  for thm in auditedTheorems do
    let (_, st) := (Lean.CollectAxioms.collect thm).run (← getEnv) {}
    for ax in st.axioms do
      if !allowedAxioms.contains ax then
        throwError s!"AUDIT FAILED: Theorem `{thm}` depends on forbidden axiom `{ax}`!"
      if !collected.contains ax then
        collected := collected ++ [ax]
  return collected.map (·.toString)

/-- Builds the complete Kotlin file string from the verified Lean 4 environment. -/
private def generateKotlinFile : MetaM String := do
  let axioms ← auditAllTheorems
  let mut fnBlocks : List String := []
  for (declName, kdoc) in exportedDefs do
    let block ← extractFunction declName kdoc
    fnBlocks := fnBlocks ++ [block]

  let theoremListKotlin :=
    String.intercalate ",\n        " (auditedTheorems.map fun t => s!"\"{shortName t}\"")
  let axiomListKotlin :=
    String.intercalate ", " (axioms.map fun a => s!"\"{a}\"")

  let header :=
    "// ============================================================================\n" ++
    "// AUTO-GENERATED BY LEAN 4.16.0 VERIFIED KERNEL EXTRACTOR — DO NOT HAND-EDIT!\n" ++
    "// Source proofs: proofs/ProofdokuKernel.lean\n" ++
    "// AST extractor: proofs/ExtractKotlin.lean (walks Lean.Environment / Lean.Expr)\n" ++
    "// Regenerate:    LEAN_PATH=proofs lean --run proofs/ExtractKotlin.lean\n" ++
    "// ============================================================================\n" ++
    "package org.designreasoning.proofdoku.engine\n\n" ++
    "/**\n" ++
    " * Machine-verified pure domain kernel extracted directly from Lean 4.16.0.\n" ++
    " *\n" ++
    " * Every function below was translated automatically from its kernel-typechecked\n" ++
    " * `Lean.Expr` AST after `Lean.CollectAxioms.collect` confirmed zero `sorryAx`\n" ++
    " * and zero `ofReduceBool` axioms across all 15 kernel theorems.\n" ++
    " */\n" ++
    "object VerifiedLeanKernel {\n\n" ++
    "    const val LEAN_VERSION: String = \"" ++ Lean.versionString ++ "\"\n" ++
    "    const val SOURCE_MODULE: String = \"proofs/ProofdokuKernel.lean\"\n" ++
    "    const val EXTRACTOR_SCRIPT: String = \"proofs/ExtractKotlin.lean\"\n\n" ++
    "    val AUDITED_THEOREMS: List<String> = listOf(\n" ++
    "        " ++ theoremListKotlin ++ "\n" ++
    "    )\n\n" ++
    "    val AUDITED_AXIOMS: List<String> = listOf(" ++ axiomListKotlin ++ ")\n\n"

  return header ++ String.intercalate "\n\n" fnBlocks ++ "\n}\n"

end ProofdokuExtractor

def main : IO Unit := do
  initSearchPath (← findSysroot) ["proofs"]
  let env ← importModules #[{ module := `ProofdokuKernel }] {} 0
  let coreCtx : Core.Context := { fileName := "ExtractKotlin.lean", fileMap := default }
  let coreState : Core.State := { env := env }
  let (kotlinCode, _) ← (ProofdokuExtractor.generateKotlinFile.run' {} {}).toIO coreCtx coreState
  let outPath : System.FilePath := "app/src/main/java/org/designreasoning/proofdoku/engine/VerifiedLeanKernel.kt"
  IO.FS.writeFile outPath kotlinCode
  IO.println s!"[Lean {Lean.versionString}] Audited {ProofdokuExtractor.auditedTheorems.length} theorems (0 sorryAx)."
  IO.println s!"[Lean {Lean.versionString}] Extracted {ProofdokuExtractor.exportedDefs.length} verified functions -> {outPath}"
