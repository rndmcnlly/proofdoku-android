# Custom Portable Clingo 6 Incremental WASM Build

This directory builds a portable, size-optimized **Clingo 6 (`wip-20`)** WebAssembly binary (`clingo.wasm` + `clingo.js`) exposing **multi-shot assumption-based incremental solving** (`IncrementalSession`) and `clingoVersion()`.

## Design
Legacy one-shot CLI entry points (`run`, `run_default`, virtual filesystem `FS`) have been retired to cut ~300 KB off `clingo.wasm` and eliminate re-grounding across all four Proofdoku solver tasks:
1. **Validation (`--models=2`)** & **Live Inferences (`--enum-mode=brave,query --project --models=0`)**: ground the Sudoku rules once and assume active `fill(r,c,d)` literals directly using `clingo_solve_handle_last` (zero intermediate witness serialization).
2. **Strategy Hints (`--trans-ext=all --opt-mode=optN --enum-mode=brave`)** & **Tactics Hints (`--enum-mode=brave --opt-mode=optN`)**: ground once per puzzle and toggle `#external clued/2`, `conclusion/2`, and `forced_premise/2` assumptions across steps while retaining Clasp learned clauses.

## Local Build (requires Emscripten `emsdk`)
```bash
source /path/to/emsdk/emsdk_env.sh
chmod +x clingo-wasm-custom/build_wasm.sh
./clingo-wasm-custom/build_wasm.sh
```

## GitHub Actions Build
Trigger **Build Custom Clingo 6 Incremental WASM** (`workflow_dispatch`) in GitHub Actions to compile on Ubuntu and upload `clingo.js` + `clingo.wasm` as artifacts.
