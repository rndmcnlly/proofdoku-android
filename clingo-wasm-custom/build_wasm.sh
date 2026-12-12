#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
WORK_DIR="${WORK_DIR:-${SCRIPT_DIR}/build}"
CLINGO_SRC="${WORK_DIR}/clingo-src"
BUILD_DIR="${WORK_DIR}/build-wasm"
ASSETS_OUT="${ROOT_DIR}/app/src/main/assets/clingo"

if ! command -v emcmake >/dev/null 2>&1; then
  echo "Error: emcmake not found in PATH. Activate emsdk first (source /path/to/emsdk_env.sh)." >&2
  exit 1
fi

mkdir -p "${WORK_DIR}"

if [ ! -d "${CLINGO_SRC}/.git" ]; then
  echo "Cloning potassco/clingo (branch wip-20, Clingo 6.0.0)..."
  git clone --depth 1 --branch wip-20 https://github.com/potassco/clingo.git "${CLINGO_SRC}"
fi

echo "Applying incremental Embind wrapper and portable size-optimized web CMakeLists..."
cp "${SCRIPT_DIR}/web_incremental.cc" "${CLINGO_SRC}/web/main.cc"
cp "${SCRIPT_DIR}/web_CMakeLists.txt" "${CLINGO_SRC}/web/CMakeLists.txt"

emcmake cmake -S "${CLINGO_SRC}" -B "${BUILD_DIR}" \
  -DCMAKE_BUILD_TYPE=Release \
  -DCLINGO_BUILD_WEB=On \
  -DCLINGO_BUILD_APPS=Off \
  -DCMAKE_INTERPROCEDURAL_OPTIMIZATION=ON

cmake --build "${BUILD_DIR}" --target clingo-web --parallel "$(nproc 2>/dev/null || echo 4)"

OUT_JS="$(find "${BUILD_DIR}" -name "clingo.js" | head -n 1)"
OUT_WASM="$(find "${BUILD_DIR}" -name "clingo.wasm" | head -n 1)"

if [ -z "${OUT_JS}" ] || [ -z "${OUT_WASM}" ]; then
  echo "Build succeeded but failed to locate clingo.js / clingo.wasm in ${BUILD_DIR}." >&2
  exit 1
fi

if command -v wasm-opt >/dev/null 2>&1; then
  echo "Optimizing clingo.wasm with wasm-opt -Oz..."
  wasm-opt -Oz "${OUT_WASM}" -o "${OUT_WASM}.opt" && mv "${OUT_WASM}.opt" "${OUT_WASM}"
fi

echo "Verifying IncrementalSession export in Node.js..."
if command -v node >/dev/null 2>&1; then
  OUT_DIR="$(dirname "${OUT_JS}")"
  node -e '
    const path = require("path");
    const Module = require(path.resolve(process.argv[1]));
    (async () => {
      const m = await Module({ locateFile: f => path.resolve(process.argv[2], f) });
      if (typeof m.IncrementalSession !== "function") {
        throw new Error("IncrementalSession missing from Embind exports");
      }
      const args = new m.StringVec();
      args.push_back("--enum-mode=brave");
      args.push_back("--project");
      args.push_back("0");
      args.push_back("--quiet=1");
      const sess = new m.IncrementalSession(args);
      args.delete();
      const prog = "num(1..9). cage(I,J,((((I-1)/3)*3)+((J-1)/3))+1):-num(I);num(J). 1{fill(I,J,D):num(D)}1:-num(I);num(J). 1{fill(I,J,D):num(I)}1:-num(D);num(J). 1{fill(I,J,D):num(J)}1:-num(I);num(D). 1{fill(I,J,D):cage(I,J,C)}1:-num(C);num(D). #external clue(I,J,D):num(I),num(J),num(D). fill(I,J,D):-clue(I,J,D). #show fill/3.";
      if (!sess.parseString(prog) || !sess.groundBase()) {
        throw new Error("Grounding failed: " + sess.lastError());
      }
      const exts = sess.indexExternalAtoms("clue", 3);
      exts.delete();
      const active = new m.StringVec();
      active.push_back("clue(1,1,5)");
      const res = JSON.parse(sess.solveWithAssumptions(active, true));
      active.delete();
      sess.close();
      sess.delete();
      if (res.Result !== "SATISFIABLE") {
        throw new Error("Unexpected solve result: " + JSON.stringify(res));
      }
      console.log("Node smoke test passed! Solve time (ms):", (res.Time.Total * 1000).toFixed(2));
    })();
  ' "${OUT_JS}" "${OUT_DIR}"
fi

cp "${OUT_JS}" "${ASSETS_OUT}/clingo.js"
cp "${OUT_WASM}" "${ASSETS_OUT}/clingo.wasm"

WASM_BYTES=$(wc -c < "${ASSETS_OUT}/clingo.wasm")
JS_BYTES=$(wc -c < "${ASSETS_OUT}/clingo.js")
echo "Updated ${ASSETS_OUT}/clingo.js (${JS_BYTES} bytes) and clingo.wasm (${WASM_BYTES} bytes)."
echo "Total APK size budget target: <= 3,113,437 bytes (official clingo.wasm + 2%)."
