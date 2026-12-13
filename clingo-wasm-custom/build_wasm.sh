#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
WORK_DIR="${WORK_DIR:-${TMPDIR:-/tmp}/clingo-wasm-build}"
CLINGO_SRC="${WORK_DIR}/clingo-src"
BUILD_DIR="${WORK_DIR}/build-wasm"
ASSETS_OUT="${ROOT_DIR}/app/src/main/assets/clingo"

if ! command -v emcmake >/dev/null 2>&1; then
  echo "Error: emcmake not found in PATH. Activate emsdk first (source /path/to/emsdk_env.sh)." >&2
  exit 1
fi

mkdir -p "${WORK_DIR}"

if [ ! -d "${CLINGO_SRC}/.git" ]; then
  echo "Cloning potassco/clingo (branch wip-20, Clingo 6.0.0) with submodules..."
  git clone --depth 1 --branch wip-20 --recurse-submodules --shallow-submodules https://github.com/potassco/clingo.git "${CLINGO_SRC}"
fi
git -C "${CLINGO_SRC}" submodule update --init --recursive --depth 1

echo "Applying incremental Embind wrapper and portable size-optimized web CMakeLists..."
cp "${SCRIPT_DIR}/web_incremental.cc" "${CLINGO_SRC}/web/main.cc"
cp "${SCRIPT_DIR}/web_CMakeLists.txt" "${CLINGO_SRC}/web/CMakeLists.txt"

CMAKE_GEN=()
if command -v ninja >/dev/null 2>&1; then
  CMAKE_GEN=(-G Ninja)
fi

emcmake cmake -S "${CLINGO_SRC}" -B "${BUILD_DIR}" "${CMAKE_GEN[@]}" \
  -DCMAKE_BUILD_TYPE=Release \
  -DCLINGO_BUILD_WEB=On \
  -DCLINGO_BUILD_APP=Off \
  -DCLINGO_BUILD_TESTS=Off \
  -DCLINGO_BUILD_EXAMPLES=Off \
  -DCMAKE_INTERPROCEDURAL_OPTIMIZATION=ON

cmake --build "${BUILD_DIR}" --target clingo-web --parallel "$(nproc 2>/dev/null || echo 4)"

OUT_JS="$(find "${BUILD_DIR}" -name "clingo.js" | head -n 1)"
OUT_WASM="$(find "${BUILD_DIR}" -name "clingo.wasm" | head -n 1)"

if [ -z "${OUT_JS}" ] || [ -z "${OUT_WASM}" ]; then
  echo "Build succeeded but failed to locate clingo.js / clingo.wasm in ${BUILD_DIR}." >&2
  exit 1
fi

# Note: Emscripten's -Oz link pass already runs Binaryen wasm-opt with the exact
# WebAssembly feature flags supported by WebView/V8. Avoid --all-features post-passes.

echo "Verifying IncrementalSession export in Node.js..."
if command -v node >/dev/null 2>&1; then
  OUT_DIR="$(dirname "${OUT_JS}")"
  node -e '
    const path = require("path");
    const Module = require(path.resolve(process.argv[1]));
    (async () => {
      const m = await Module({ locateFile: f => path.resolve(process.argv[2], f) });
      if (typeof m.IncrementalSession !== "function" || typeof m.clingoVersion !== "function") {
        throw new Error("IncrementalSession/clingoVersion missing from Embind exports");
      }
      const args = new m.StringVec();
      args.push_back("--enum-mode=brave,query");
      args.push_back("--project");
      args.push_back("--models=0");
      const sess = new m.IncrementalSession(args);
      args.delete();
      const prog = "num(1..9). cage(I,J,((((I-1)/3)*3)+((J-1)/3))+1):-num(I);num(J). 1{fill(I,J,D):num(D)}1:-num(I);num(J). 1{fill(I,J,D):num(I)}1:-num(D);num(J). 1{fill(I,J,D):num(J)}1:-num(I);num(D). 1{fill(I,J,D):cage(I,J,C)}1:-num(C);num(D). #show fill/3.";
      if (!sess.isValid() || !sess.parseString(prog) || !sess.groundBase()) {
        throw new Error("Grounding failed: " + sess.lastError());
      }
      const indexed = sess.indexAtoms("fill", 3, false);
      if (indexed !== 729) {
        throw new Error("Expected 729 fill/3 atoms, got " + indexed);
      }
      const active = new m.StringVec();
      active.push_back("fill(1,1,5)");
      const res = JSON.parse(sess.solveWithAssumptions(active, true, false));
      active.delete();
      sess.close();
      sess.delete();
      if (res.Result !== "SATISFIABLE" || !res.Call?.[0]?.Witnesses?.[0]?.Value?.length) {
        throw new Error("Unexpected solve result: " + JSON.stringify(res));
      }
      console.log(m.clingoVersion(), "incremental brave,query smoke test passed! Solve time (ms):", (res.Time.Total * 1000).toFixed(2));
    })();
  ' "${OUT_JS}" "${OUT_DIR}"
fi

cp "${OUT_JS}" "${ASSETS_OUT}/clingo.js"
cp "${OUT_WASM}" "${ASSETS_OUT}/clingo.wasm"

WASM_BYTES=$(wc -c < "${ASSETS_OUT}/clingo.wasm")
JS_BYTES=$(wc -c < "${ASSETS_OUT}/clingo.js")
echo "Updated ${ASSETS_OUT}/clingo.js (${JS_BYTES} bytes) and clingo.wasm (${WASM_BYTES} bytes)."
echo "Total APK size budget target: <= 3,113,437 bytes (official clingo.wasm + 2%)."
