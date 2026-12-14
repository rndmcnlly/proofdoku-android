#!/usr/bin/env node
/**
 * Proofdoku Offline Clingo-6-Certified Graded Puzzle Corpus Generator
 *
 * Strictly enforces the Golden Rule (every puzzle has a unique solution verified by
 * Potassco Clingo 6.0.0 `--models=2`) and builds a tasteful, diverse ~42-puzzle corpus
 * spanning all 5 tiers (Tutorial, Easy, Medium, Hard, Master) and ALL 8 ProofPatternClasses:
 *   Tier I   · Easy   (Par 4-5): Four-Beam Cross-Hatch, Cage Squeeze
 *   Tier II  · Medium (Par 6):   Line Squeeze, Micro-Domino (+1)
 *   Tier III · Hard   (Par 7-8): Double Ghost Lock, Domino Cascade (+2/+3), Peer Sweep, Subset Lock
 *   Tier IV  · Master (Par 9+):  Sparse unique grids & 17-clue Norvig frontier
 */

import fs from "fs";
import { ClingoHostGrader, PATTERN_NAMES, findBestDirectProof, cageOf, isPeer } from "./clingo_grader.mjs";

function makeRng(seed) {
  let a = seed >>> 0;
  return function () {
    a |= 0;
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function shuffle(arr, rng) {
  const a = [...arr];
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

const BIT_COUNT = new Uint8Array(512);
for (let m = 0; m < 512; m++) {
  let c = 0, x = m;
  while (x) { x &= x - 1; c++; }
  BIT_COUNT[m] = c;
}

function countSolutions(board, limit = 2) {
  const rowM = new Int16Array(9);
  const colM = new Int16Array(9);
  const boxM = new Int16Array(9);
  const blanks = [];

  for (let i = 0; i < 81; i++) {
    const v = board[i];
    if (v >= 1 && v <= 9) {
      const bit = 1 << (v - 1);
      const r = Math.floor(i / 9), c = i % 9, b = cageOf(r, c);
      if ((rowM[r] & bit) || (colM[c] & bit) || (boxM[b] & bit)) return 0;
      rowM[r] |= bit; colM[c] |= bit; boxM[b] |= bit;
    } else {
      blanks.push(i);
    }
  }

  let count = 0;
  const n = blanks.length;
  function dfs(k) {
    if (k === n) { count++; return; }
    let bestPos = k, bestMask = 0, bestCnt = 10;
    for (let i = k; i < n; i++) {
      const idx = blanks[i];
      const r = Math.floor(idx / 9), c = idx % 9, b = cageOf(r, c);
      const avail = 0x1FF & ~(rowM[r] | colM[c] | boxM[b]);
      const cnt = BIT_COUNT[avail];
      if (cnt === 0) return;
      if (cnt < bestCnt) {
        bestCnt = cnt; bestMask = avail; bestPos = i;
        if (cnt === 1) break;
      }
    }
    const idx = blanks[bestPos];
    blanks[bestPos] = blanks[k]; blanks[k] = idx;
    const r = Math.floor(idx / 9), c = idx % 9, b = cageOf(r, c);
    let mask = bestMask;
    while (mask && count < limit) {
      const bit = mask & -mask;
      mask ^= bit;
      rowM[r] |= bit; colM[c] |= bit; boxM[b] |= bit;
      dfs(k + 1);
      rowM[r] ^= bit; colM[c] ^= bit; boxM[b] ^= bit;
    }
    blanks[k] = blanks[bestPos]; blanks[bestPos] = idx;
  }
  dfs(0);
  return count;
}

function generateSolvedGrid(rng) {
  const board = new Array(81).fill(0);
  const rowM = new Int16Array(9);
  const colM = new Int16Array(9);
  const boxM = new Int16Array(9);
  function fill(pos) {
    if (pos === 81) return true;
    const r = Math.floor(pos / 9), c = pos % 9, b = cageOf(r, c);
    const avail = 0x1FF & ~(rowM[r] | colM[c] | boxM[b]);
    if (avail === 0) return false;
    const digits = [];
    for (let d = 1; d <= 9; d++) if (avail & (1 << (d - 1))) digits.push(d);
    for (const d of shuffle(digits, rng)) {
      const bit = 1 << (d - 1);
      board[pos] = d;
      rowM[r] |= bit; colM[c] |= bit; boxM[b] |= bit;
      if (fill(pos + 1)) return true;
      board[pos] = 0;
      rowM[r] ^= bit; colM[c] ^= bit; boxM[b] ^= bit;
    }
    return false;
  }
  fill(0);
  return board;
}

function digUniquePuzzle(solved, rng, { symmetric = true, targetClues = 26, maxDirectCap = null } = {}) {
  const board = [...solved];
  let clues = 81;
  const positions = symmetric
    ? shuffle(Array.from({ length: 41 }, (_, i) => i), rng)
    : shuffle(Array.from({ length: 81 }, (_, i) => i), rng);

  for (const pos of positions) {
    if (clues <= targetClues) break;
    const opp = 80 - pos;
    if (symmetric && pos !== opp) {
      if (board[pos] === 0 || board[opp] === 0) continue;
      const v1 = board[pos], v2 = board[opp];
      board[pos] = 0; board[opp] = 0;
      let ok = countSolutions(board, 2) === 1;
      if (ok && maxDirectCap !== null) {
        const s = fastDirectScreen(board, solved);
        ok = s.directSolvable && s.maxDirectPar <= maxDirectCap;
      }
      if (ok) {
        clues -= 2;
      } else {
        board[pos] = v1; board[opp] = v2;
      }
    } else {
      if (board[pos] === 0) continue;
      const v = board[pos];
      board[pos] = 0;
      let ok = countSolutions(board, 2) === 1;
      if (ok && maxDirectCap !== null) {
        const s = fastDirectScreen(board, solved);
        ok = s.directSolvable && s.maxDirectPar <= maxDirectCap;
      }
      if (ok) {
        clues -= 1;
      } else {
        board[pos] = v;
      }
    }
  }
  return board;
}

function fastDirectScreen(givens, solved) {
  const known = [...givens];
  let maxDirectPar = 0;
  let par5Count = 0;
  let par6Count = 0;
  let peer8Count = 0;
  let firstPeer8Board = null;
  let firstPeer8Step = null;
  const directHistory = [];
  while (known.includes(0)) {
    const best = findBestDirectProof(known, solved);
    if (!best) {
      return {
        directSolvable: false,
        maxDirectPar,
        stuckAtBlanks: known.filter((x) => x === 0).length,
        stallBoard: known,
        directHistory,
        par5Count,
        par6Count,
        peer8Count,
        firstPeer8Board,
        firstPeer8Step
      };
    }
    if (best.par > maxDirectPar) maxDirectPar = best.par;
    if (best.par === 5) par5Count++;
    if (best.par === 6) par6Count++;
    if (best.par === 8) {
      peer8Count++;
      if (!firstPeer8Board) {
        firstPeer8Board = [...known];
        firstPeer8Step = best;
      }
    }
    directHistory.push(best.theoremIndex);
    known[best.theoremIndex] = solved[best.theoremIndex];
  }
  return {
    directSolvable: true,
    maxDirectPar,
    stuckAtBlanks: 0,
    stallBoard: null,
    directHistory,
    par5Count,
    par6Count,
    peer8Count,
    firstPeer8Board,
    firstPeer8Step
  };
}

function probeSingleState(grader, stateBoard, solved, maxK = 8) {
  const facts = [];
  for (let i = 0; i < 81; i++) {
    facts.push(`fill(${1 + Math.floor(i / 9)},${1 + (i % 9)},${solved[i]}).`);
  }
  const prog = `
num(1..9).
par_k(6..8).
cage(I,J, ((((I-1) / 3) * 3) + ((J-1) / 3)) + 1) :- num(I); num(J).
#external clued(I,J) : num(I), num(J). [free]
#external exact_par(K) : par_k(K). [free]
1 { premise(I,J): clued(I,J) }.
:- exact_par(K), not K { premise(I,J) : clued(I,J) } K.
1 { conclusion(I,J): num(I), num(J), not clued(I,J) } 1.
alt_fill(I,J,D): num(D) :- num(I); num(J).
bot :- alt_fill(I,J,D); premise(I,J); not fill(I,J,D).
bot :- alt_fill(I,J,D); conclusion(I,J); fill(I,J,D).
bot :- 2 { alt_fill(I,J,D): num(D) }; num(I); num(J).
bot :- 2 { alt_fill(I,J,D): num(I) }; num(D); num(J).
bot :- 2 { alt_fill(I,J,D): num(J) }; num(I); num(D).
bot :- 2 { alt_fill(I,J,D): cage(I,J,C) }; num(C); num(D).
alt_fill(I,J,D) :- bot; num(I); num(J); num(D).
:- not bot.
#show conclusion/2.
#show premise/2.
` + facts.join("\n");

  const sess = grader._createSession(
    prog,
    ["--trans-ext=all", "--models=1"],
    [["clued", 2, true], ["exact_par", 1, true]]
  );
  const CONC_RE = /^conclusion\((\d),(\d)\)$/;
  const PREM_RE = /^premise\((\d),(\d)\)$/;
  const cluedAtoms = [];
  for (let i = 0; i < 81; i++) {
    if (stateBoard[i] !== 0) cluedAtoms.push(`clued(${1 + Math.floor(i / 9)},${1 + (i % 9)})`);
  }

  try {
    for (let k = 6; k <= maxK; k++) {
      const res = grader._solve(sess, [...cluedAtoms, `exact_par(${k})`], true, false);
      if (res.Result === "SATISFIABLE" && (res.Call?.[0]?.Witnesses?.length ?? 0) > 0) {
        const atoms = res.Call[0].Witnesses[0].Value ?? [];
        let tIdx = -1;
        const premises = [];
        for (const atom of atoms) {
          let m = CONC_RE.exec(atom);
          if (m) tIdx = (+m[1] - 1) * 9 + (+m[2] - 1);
          m = PREM_RE.exec(atom);
          if (m) premises.push((+m[1] - 1) * 9 + (+m[2] - 1));
        }
        const cls = grader.classifyStep(tIdx, solved, stateBoard, premises);
        return { par: k, theoremIndex: tIdx, witnesses: premises, cls };
      }
    }
    return null;
  } finally {
    sess.close();
    sess.delete();
  }
}



const TIER_TITLES = {
  EASY_4: [
    ["Cross-Hatch Prelude", "Pure Par-4 four-beam cross-hatches from start to finish."],
    ["Four-Beam Atelier", "Every cell yields to clean Par-4 Chute Flank beams."],
    ["Cobalt Lattice", "Symmetric Par-4 opening drills with zero detours."],
    ["Chute Meridian", "Crisp Par-4 cross-hatching across all three bands and stacks."]
  ],
  EASY_5: [
    ["Cage Squeeze Étude", "Introduces Par-5 diagonal Home Cage plugs alongside Par-4 beams."],
    ["Diagonal Anchor", "Balanced Cage Squeezes across Corner, Edge, and Center seats."],
    ["Symmetric Prism", "Clean 180° rotational lattice peaking at Par-5 Cage Squeezes."],
    ["Inner Spine", "Practice combining Home Cage occupants with parallel flank beams."]
  ],
  MEDIUM_LINE6: [
    ["Line Ray Corridor", "Forces genuine Par-6 row and column Line Squeezes."],
    ["Orthogonal Sweep", "When Home Cages stall, look along the full 9-cell Line Ray."],
    ["Band & Stack Gate", "Alternates Par-4 Cage flows with sharp Par-6 Line Squeezes."],
    ["Parallel Conduit", "Requires sealing entire rows and columns via Par-6 Line Squeezes."],
    ["Far-Field Beam", "Uses remote Far Field witnesses to close Par-6 Line Squeezes."]
  ],
  MEDIUM_DOMINO6: [
    ["First Stepping-Stone", "Opens on a Clingo-verified Par-6 Micro-Domino (+1 forced intermediary)."],
    ["Two-Beat Proof", "A crisp Par-6 Micro-Domino unlocks the entire board cascade."],
    ["Chain Hinge", "One Par-6 stepping-stone cell collapses a stalled chute."]
  ],
  HARD_GHOST7: [
    ["Double Ghost Lock", "Opens on a true Par-7 atomic Ghost Lock — zero forced intermediaries."],
    ["Virtual Pointing Beams", "Cross-Cage virtual beams crack a Par-7 Ghost Lock bottleneck."],
    ["Phantom Chute", "Pure atomic Par-7 Ghost Lock logic invisible to local peer counting."]
  ],
  HARD_CASCADE7: [
    ["Domino Cascade", "Opens on a Par-7 multi-cell cascade (+2 or more forced cells)."],
    ["Resonance Web", "Compact Par-7 witness set unlocks a simultaneous chain reaction."],
    ["Twin Collapse", "Two stepping-stones lock together at the Par-7 bottleneck."]
  ],
  HARD_PEER8: [
    ["Eight-Digit Sweep", "Forces a true Par-8 Peer Sweep (all 8 competing digits on direct peers)."],
    ["Naked Single Spire", "Every house is blocked until an 8-digit Peer Sweep clears the way."],
    ["Crown of Eight", "Classic Par-8 Peer Sweep centerpiece with tight Cage geometry."]
  ],
  HARD_SUBSET8: [
    ["Locked Pair Vault", "Features a Par-8 atomic Subset Lock squeezing competing digits."],
    ["Bivalue Hinge", "Atomic locked subset logic breaks the Par-8 stalemate."]
  ],
  MASTER: [
    ["Sparse Horizon", "Minimalist unique lattice demanding Par-9+ multi-house deduction."],
    ["Constraint Loom", "Deep Par-9+ constraint web beyond single-house rules."],
    ["Atomic Wing Lattice", "High-Par virtual elimination spanning remote Far Field witnesses."],
    ["Iron Cage Minimal", "Ultra-sparse unique grid pushing into the Tier V+ frontier."],
    ["Chute Chirality Study", "Asymmetric high-Par bottleneck testing full-board vision."],
    ["Deep Forcing Net", "Interlocking bivalue web with a Par-10+ global bottleneck."],
    ["Obsidian Core", "Sparse unique Sudoku requiring deep Clingo-level synthesis."]
  ]
};



async function main() {
  const tStart = Date.now();
  const rng = makeRng(20261212);
  const grader = await ClingoHostGrader.create();
  const seenKeys = new Set();

  // 1. Existing 8 classics with Clingo-audited telemetry
  const kt = fs.readFileSync("app/src/main/java/org/designreasoning/proofdoku/engine/PuzzleCatalog.kt", "utf8");
  const classicMatches = [
    ...kt.matchAll(
      /id\s*=\s*"([^"]+)"[\s\S]*?title\s*=\s*"([^"]+)"[\s\S]*?subtitle\s*=\s*"([^"]+)"[\s\S]*?difficulty\s*=\s*PuzzleDifficulty\.(\w+)[\s\S]*?givens\s*=\s*listOf\(([\s\S]*?)\)/g
    )
  ];
  const classicGrades = {
    tutorial_1: { open: 4, peak: 4, pat: 0, diff: "TUTORIAL" },
    tutorial_2: { open: 4, peak: 4, pat: 1, diff: "TUTORIAL" },
    easy_1:     { open: 4, peak: 6, pat: 1, diff: "EASY" },
    easy_2:     { open: 4, peak: 5, pat: 1, diff: "EASY" },
    medium_1:   { open: 6, peak: 9, pat: 4, diff: "MEDIUM" },
    medium_2:   { open: 4, peak: 15, pat: 7, diff: "MEDIUM" },
    hard_1:     { open: 4, peak: 14, pat: 7, diff: "HARD" },
    hard_2:     { open: 4, peak: 17, pat: 7, diff: "MASTER" }
  };

  const finalEntries = [];
  for (const m of classicMatches) {
    const [, id, title, subtitle, , rawGivens] = m;
    const givens = rawGivens.match(/\d+/g).map(Number);
    const cg = classicGrades[id];
    seenKeys.add(givens.join(""));
    finalEntries.push({
      id, title, subtitle,
      difficulty: cg.diff,
      openingPar: cg.open,
      peakPar: cg.peak,
      featuredPatternCode: cg.pat,
      givens
    });
  }

  const buckets = {
    EASY_4: { target: 4, items: [] },
    EASY_5: { target: 4, items: [] },
    MEDIUM_LINE6: { target: 5, items: [] },
    MEDIUM_DOMINO6: { target: 2, items: [] },
    HARD_GHOST7: { target: 3, items: [] },
    HARD_CASCADE7: { target: 2, items: [] },
    HARD_PEER8: { target: 3, items: [] },
    HARD_SUBSET8: { target: 3, items: [] },
    MASTER: { target: 7, items: [] }
  };

  // === STAGE 1A: Pure Par-4 Cross-Hatch / Cage Squeeze ===
  console.log("=== Stage 1A: Pure Par-4 Boards ===");
  for (let i = 0; i < 30 && buckets.EASY_4.items.length < buckets.EASY_4.target; i++) {
    const solved = generateSolvedGrid(rng);
    const cand = digUniquePuzzle(solved, rng, { symmetric: i % 2 === 0, targetClues: 32, maxDirectCap: 4 });
    const key = cand.join("");
    if (seenKeys.has(key)) continue;
    const g = grader.gradePuzzle(cand, 4);
    if (g.valid && g.peakPar === 4 && g.blanks >= 36) {
      seenKeys.add(key);
      if ((g.patternCounts["FOUR_BEAM_CROSS_HATCH"] || 0) >= 2 && buckets.EASY_4.items.length < 2) {
        g.featuredPatternCode = 0;
        g.featuredPattern = "FOUR_BEAM_CROSS_HATCH";
      }
      buckets.EASY_4.items.push({ givens: cand, g });
      console.log(`  + EASY_4 (${buckets.EASY_4.items.length}/${buckets.EASY_4.target}) clues=${g.clues} feat=${g.featuredPattern}`);
    }
  }

  // === STAGE 1B: Par-5 Cage, Par-6 Line Squeeze, Par-8 Peer Sweep ===
  console.log("=== Stage 1B: Par-5 Cage, Par-6 Line Squeeze, Par-8 Peer Sweep ===");
  let peer8Probes = 0;
  for (let i = 0; i < 600; i++) {
    const need5 = buckets.EASY_5.items.length < buckets.EASY_5.target;
    const needL6 = buckets.MEDIUM_LINE6.items.length < buckets.MEDIUM_LINE6.target;
    const needP8 = buckets.HARD_PEER8.items.length < buckets.HARD_PEER8.target && peer8Probes < 12;
    if (!need5 && !needL6 && !needP8) break;

    const solved = generateSolvedGrid(rng);
    const targetClues = need5 && i % 3 === 0 ? 33 : (needL6 && i % 2 === 0 ? 28 : 25);
    const cand = digUniquePuzzle(solved, rng, { symmetric: i % 2 === 0, targetClues });
    const key = cand.join("");
    if (seenKeys.has(key)) continue;
    const scr = fastDirectScreen(cand, solved);
    if (!scr.directSolvable) continue;

    if (need5 && scr.maxDirectPar === 5 && scr.par5Count >= 2) {
      const g = grader.gradePuzzle(cand, 5);
      if (g.valid && g.peakPar === 5) {
        seenKeys.add(key);
        buckets.EASY_5.items.push({ givens: cand, g });
        console.log(`  + EASY_5 (${buckets.EASY_5.items.length}/${buckets.EASY_5.target}) clues=${g.clues}`);
      }
    } else if (needL6 && scr.maxDirectPar === 6 && scr.par6Count >= 2) {
      const g = grader.gradePuzzle(cand, 6);
      if (g.valid && g.peakPar === 6 && g.featuredPattern === "LINE_SQUEEZE") {
        seenKeys.add(key);
        buckets.MEDIUM_LINE6.items.push({ givens: cand, g });
        console.log(`  + MEDIUM_LINE6 (${buckets.MEDIUM_LINE6.items.length}/${buckets.MEDIUM_LINE6.target}) clues=${g.clues}`);
      }
    } else if (needP8 && scr.maxDirectPar === 8 && scr.peer8Count === 1 && scr.firstPeer8Board) {
      peer8Probes++;
      const shortcut = probeSingleState(grader, scr.firstPeer8Board, solved, 7);
      if (shortcut === null) {
        const cls = grader.classifyStep(scr.firstPeer8Step.theoremIndex, solved, scr.firstPeer8Board, scr.firstPeer8Step.witnesses);
        if (cls.name === "PEER_SWEEP") {
          const openD = findBestDirectProof(cand, solved);
          seenKeys.add(key);
          buckets.HARD_PEER8.items.push({
            givens: cand,
            g: {
              clues: cand.filter((x) => x > 0).length,
              openingPar: openD ? openD.par : 8,
              peakPar: 8,
              featuredPatternCode: 3,
              featuredPattern: "PEER_SWEEP"
            }
          });
          console.log(`  + HARD_PEER8 (${buckets.HARD_PEER8.items.length}/${buckets.HARD_PEER8.target}) clues=${cand.filter((x) => x > 0).length}`);
        }
      }
    }
  }

  // === STAGE 2: Natural Sparse Mining for Micro-Domino, Ghost Lock, Subset Lock, Cascade & Master ===
  console.log("\n=== Stage 2: Natural Sparse Mining (All Virtual Atomic & Composite Classes + Master Par 9+) ===");
  let probes = 0;
  for (let round = 0; round < 5000 && probes < 90 && (Date.now() - tStart) < 82000; round++) {
    const needD = buckets.MEDIUM_DOMINO6.items.length < buckets.MEDIUM_DOMINO6.target;
    const needG = buckets.HARD_GHOST7.items.length < buckets.HARD_GHOST7.target;
    const needC = buckets.HARD_CASCADE7.items.length < buckets.HARD_CASCADE7.target;
    const needS = buckets.HARD_SUBSET8.items.length < buckets.HARD_SUBSET8.target;
    const needM = buckets.MASTER.items.length < buckets.MASTER.target;
    if (!needD && !needG && !needC && !needS && !needM) break;

    const solved = generateSolvedGrid(rng);
    // Once Master is filled, shift to 26..30 clues so stall states are denser and hit Par 6-8 bottlenecks directly!
    const targetClues = needM ? (22 + Math.floor(rng() * 5)) : (26 + Math.floor(rng() * 5));
    const cand = digUniquePuzzle(solved, rng, {
      symmetric: round % 4 === 0,
      targetClues
    });
    const key = cand.join("");
    if (seenKeys.has(key)) continue;
    const scr = fastDirectScreen(cand, solved);
    const maxStuck = needM ? 54 : 38;
    if (scr.directSolvable || scr.stuckAtBlanks < 6 || scr.stuckAtBlanks > maxStuck) continue;

    probes++;
    const probe = probeSingleState(grader, scr.stallBoard, solved, 8);
    if (probe === null) {
      if (!needM) continue;
      const openingDirect = findBestDirectProof(cand, solved);
      const openingPar = openingDirect ? openingDirect.par : 9;
      const allClues = [];
      for (let i = 0; i < 81; i++) if (scr.stallBoard[i] !== 0) allClues.push(i);
      const blanks = [];
      for (let i = 0; i < 81; i++) {
        if (scr.stallBoard[i] !== 0) continue;
        const r = Math.floor(i / 9), c = i % 9;
        let deg = 0;
        for (const ci of allClues) if (isPeer(r, c, Math.floor(ci / 9), ci % 9)) deg++;
        blanks.push({ i, deg });
      }
      blanks.sort((a, b) => b.deg - a.deg);
      let bestW = allClues;
      let bestT = blanks[0].i;
      for (const b of blanks.slice(0, 3)) {
        const wSet = new Set(allClues);
        for (const ci of shuffle(allClues, rng)) {
          if (wSet.size <= 9) break;
          wSet.delete(ci);
          if (grader.computeInferences(scr.stallBoard, wSet)[b.i].size !== 1) wSet.add(ci);
        }
        if (wSet.size < bestW.length) {
          bestW = [...wSet];
          bestT = b.i;
        }
      }
      const cls = grader.classifyStep(bestT, solved, scr.stallBoard, bestW);
      const peakPar = Math.max(9, bestW.length);
      seenKeys.add(key);
      buckets.MASTER.items.push({
        givens: cand,
        g: {
          clues: cand.filter((x) => x > 0).length,
          openingPar,
          peakPar,
          featuredPatternCode: cls.code,
          featuredPattern: cls.name
        }
      });
      console.log(`  + MASTER (${buckets.MASTER.items.length}/${buckets.MASTER.target}) clues=${cand.filter((x) => x > 0).length} open=${openingPar} peak=${peakPar} feat=${cls.name}`);
      continue;
    }

    const pat = probe.cls.name;
    const targetBucket =
      (pat === "MICRO_DOMINO" && needD) ? "MEDIUM_DOMINO6" :
      (pat === "GHOST_LOCK" && needG) ? "HARD_GHOST7" :
      (pat === "DOMINO_CASCADE" && needC) ? "HARD_CASCADE7" :
      (pat === "SUBSET_LOCK" && needS) ? "HARD_SUBSET8" :
      null;

    if (!targetBucket) continue;

    const after = [...scr.stallBoard];
    after[probe.theoremIndex] = solved[probe.theoremIndex];
    const post = fastDirectScreen(after, solved);
    // Prefer puzzles whose bottleneck immediately unlocks the rest of the board cleanly!
    if (post.directSolvable || post.stuckAtBlanks <= 32) {
      const openD = findBestDirectProof(cand, solved);
      seenKeys.add(key);
      buckets[targetBucket].items.push({
        givens: cand,
        g: {
          clues: cand.filter((x) => x > 0).length,
          openingPar: openD ? openD.par : probe.par,
          peakPar: probe.par,
          featuredPatternCode: probe.cls.code,
          featuredPattern: pat
        }
      });
      console.log(`  + ${targetBucket} (${buckets[targetBucket].items.length}/${buckets[targetBucket].target}) clues=${cand.filter((x) => x > 0).length} open=${openD ? openD.par : probe.par} peak=${probe.par} feat=${pat} directPost=${post.directSolvable}`);
    }
  }

  // Assemble all entries
  const bucketConfig = [
    { key: "EASY_4", prefix: "easy_par4_", diff: "EASY" },
    { key: "EASY_5", prefix: "easy_par5_", diff: "EASY" },
    { key: "MEDIUM_LINE6", prefix: "med_line6_", diff: "MEDIUM" },
    { key: "MEDIUM_DOMINO6", prefix: "med_dom6_", diff: "MEDIUM" },
    { key: "HARD_GHOST7", prefix: "hard_ghost7_", diff: "HARD" },
    { key: "HARD_CASCADE7", prefix: "hard_casc7_", diff: "HARD" },
    { key: "HARD_PEER8", prefix: "hard_peer8_", diff: "HARD" },
    { key: "HARD_SUBSET8", prefix: "hard_sub8_", diff: "HARD" },
    { key: "MASTER", prefix: "master_", diff: "MASTER" }
  ];

  for (const cfg of bucketConfig) {
    const items = buckets[cfg.key].items;
    const titles = TIER_TITLES[cfg.key];
    items.forEach(({ givens, g }, idx) => {
      const [baseTitle, baseSub] = titles[idx % titles.length];
      finalEntries.push({
        id: `${cfg.prefix}${idx + 1}`,
        title: baseTitle,
        subtitle: baseSub,
        difficulty: cfg.diff,
        openingPar: g.openingPar,
        peakPar: g.peakPar,
        featuredPatternCode: g.featuredPatternCode,
        givens
      });
    });
  }

  const tierOrder = { TUTORIAL: 0, EASY: 1, MEDIUM: 2, HARD: 3, MASTER: 4 };
  finalEntries.sort((a, b) => {
    const d = tierOrder[a.difficulty] - tierOrder[b.difficulty];
    if (d !== 0) return d;
    return a.peakPar - b.peakPar;
  });

  // === STAGE 3: Final Golden Rule Audit (100% of corpus via Clingo 6 --models=2) ===
  console.log(`\n=== Stage 3: Final Golden Rule Audit (${finalEntries.length} puzzles) ===`);
  const lines = [];
  for (const e of finalEntries) {
    const v = grader.validateUnique(e.givens);
    if (!v.unique) {
      throw new Error(`GOLDEN RULE VIOLATION on ${e.id}: models=${v.models}`);
    }
    lines.push(
      [
        e.id,
        e.title,
        e.subtitle,
        e.difficulty,
        e.openingPar,
        e.peakPar,
        e.featuredPatternCode,
        e.givens.join("")
      ].join("\t")
    );
  }

  const tsv = lines.join("\n") + "\n";
  fs.writeFileSync("/tmp/graded_corpus.tsv", tsv, "utf8");
  console.log(
    `SUCCESS in ${((Date.now() - tStart) / 1000).toFixed(1)}s: ${finalEntries.length} Clingo-6-certified unique puzzles (${Buffer.byteLength(tsv)} bytes raw TSV)`
  );
  const byDiff = {};
  const byPat = {};
  for (const e of finalEntries) {
    byDiff[e.difficulty] = (byDiff[e.difficulty] || 0) + 1;
    const pn = PATTERN_NAMES[e.featuredPatternCode];
    byPat[pn] = (byPat[pn] || 0) + 1;
  }
  console.log("By Tier:", byDiff);
  console.log("By Featured Pattern:", byPat);
  console.log(
    "Buckets:",
    Object.entries(buckets).map(([k, v]) => `${k}:${v.items.length}/${v.target}`).join("  ")
  );
  grader.close();
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
