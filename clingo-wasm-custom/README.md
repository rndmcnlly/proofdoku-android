# Custom Portable Clingo 6 Incremental WASM Build

This directory builds a portable, size-optimized **Clingo 6 (`wip-20`)** WebAssembly binary (`clingo.wasm` + `clingo.js`) with Embind support for **assumption-based incremental solving** (`IncrementalSession`) alongside standard CLI exports (`run` and `run_default`).

## Why?
Official `clingo.wasm` only exposes `run()` / `run_default()`, requiring Android to re-parse and re-ground the Sudoku ASP rules (~50-150 ms) on every tapped evidence cell.

With `IncrementalSession`:
1. The Android bridge parses and grounds the Sudoku program with `#external clue(I,J,D) : num(I), num(J), num(D).` **once** per session.
2. Each evidence toggle passes `+clue(r,c,d)` / `-clue(r,c,d)` solver assumptions directly to Clasp without re-grounding.
3. Compiled with `-Oz -flto` and `-s ENVIRONMENT=web,webview,worker`, it runs across Android WebView, browsers, Web Workers, and Node.js while keeping the APK under the 2% solver-binary budget (`3,113,437` bytes).

## Local Build (requires Emscripten `emsdk`)
```bash
source /path/to/emsdk/emsdk_env.sh
chmod +x clingo-wasm-custom/build_wasm.sh
./clingo-wasm-custom/build_wasm.sh
```
This builds `clingo.js` + `clingo.wasm`, runs a Node.js verification of `IncrementalSession`, and installs both files into `app/src/main/assets/clingo/`.

## GitHub Actions Build
Trigger the **"Build Custom Clingo 6 Incremental WASM"** workflow (`workflow_dispatch`) from the Actions tab in GitHub to compile on Ubuntu with `emsdk` + `wasm-opt` and download `clingo.js` / `clingo.wasm` as a build artifact.
