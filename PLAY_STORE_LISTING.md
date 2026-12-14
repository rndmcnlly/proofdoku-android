# Proofdoku — Google Play Store Listing & Release Kit

This document holds everything Google Play Console requires to publish **Proofdoku**, drafted to comply with both standard **Google Play Developer Program Policies** and **Google Play Creator Program** rules (no emojis, no ALL CAPS, no promotional buzzwords like "Free"/"Best"/"#1", no ads, no broad storage permissions, and truthful claims backed by live app code).

---

## 1. Store Listing Copy (Ready to Paste)

### App Name (Max 30 characters — **9 / 30**)
```
Proofdoku
```
*(Matches `app_name` in `app/src/main/res/values/strings.xml` and `name` in `metadata.json`.)*

### Short Description (Max 80 characters — **78 / 80**)
```
Prove Sudoku digits with an offline ASP solver, Lean 4 code & deep monographs.
```

> **Alternate Short Descriptions (all ≤ 80 chars, policy-clean):**
> - `Sudoku as formal proof: offline Clingo ASP, Lean 4 extracted code & theory.` *(75 chars)*
> - `Cite minimal clues to prove cells. Powered by offline Clingo ASP & Lean 4.` *(74 chars)*

### Full Description (Max 4,000 characters — **~2,850 / 4,000**)

```
You never type a digit in Proofdoku. You prove why it belongs.

Pick any blank cell as your Theorem, then tap known clues to cite them as Witnesses. On every tap, an offline Answer Set Programming (ASP) solver running natively on your device recomputes the exact logical Ambiguity of the entire grid under only the clues you cited. When Ambiguity collapses from 9 down to 1, your proof is airtight—and the digit locks into place.

Every cell has a mathematical Par: the fewest clues in the entire puzzle capable of proving it. Beat your own intuition, match Par, or ask the on-device solver to reveal minimal proofs that no classic Sudoku trickbook has a name for.

A DIFFERENT KIND OF ON-DEVICE AI
Most puzzle apps wrap a handful of hardcoded rules or a basic backtracker. Proofdoku embeds Potassco Clingo 6 (WebAssembly) inside a zero-network sandbox with no cloud calls, no accounts, and no internet permission at all.
- Basic & Brave ASP: Four first-order Sudoku rules compute exact logical entailment across all completions on every tap.
- Disjunctive Saturation & Optimization: Encodes second-level polynomial-hierarchy (Sigma_2^P) minimal-proof search directly inside Clingo to compute Par-optimal Theorems and Witnesses in a single solve.
- Multi-Shot Incremental Solving: Grounds rules once and flips #external assumptions per tap so learned conflict clauses persist across moves.
- Verified Lean 4 Extraction: Core domain geometry, 5-orbit Witness Loci, 8-class proof classification, and semantic MRV ranking run Kotlin code extracted directly from machine-checked Lean 4.16.0 proofs (zero sorrys).
- Tactile 9x9 Grid Composer: Enter any custom Sudoku with auto-step cursor navigation, live Lean-verified peer conflict detection, 81-digit string paste, and instant Clingo 6 uniqueness verification—requiring zero device permissions.

TWO ILLUSTRATED MONOGRAPHS BUILT IN
Proofdoku pairs the game with two interactive mini-books born from an unusual collaboration between classical symbolic AI (ASP), formal verification (Lean 4), and agentic autoformalization—exploring combinatorial frontiers too vast for manual analysis or brute force alone:
1. Proof Monograph (8 Chapters · Par 4 to Par 40): Interactive live-Clingo plates covering the 5 symmetry-invariant Witness Loci, exhaustive Par 4–7 classification, the Chute-Chirality law (208 + chi minimal Par-7 proofs), Atomic Fish & Wings, and the Par-17 Collapse Horizon.
2. Engine Monograph (7 Chapters · ASP & Lean 4): For software engineers and curious AI builders—inspect the actual ASP encodings, compare local peer-MRV against live Clingo brave consequences on a Par-7 Ghost Lock, and execute the Lean-extracted Kotlin kernel live on-device.

ALSO INCLUDED
- Interactive 4-Step Proof Tour to learn the rules in minutes
- Tactics Lab with symmetry-transform drills (rotate, mirror, relabel digits) across all 8 proof pattern classes
- 36 Clingo-graded unique puzzles spanning Tutorial through Master (Par 4 to Par 23), covering all 8 proof pattern classes, with one-tap Symmetry Remix across 1.2 trillion isomorphic variants
- Tactile 9x9 Grid Composer and 81-digit string import with offline uniqueness verification
- 100% offline, zero Android permissions, no ads, no tracking, no accounts
```

---

## 2. Play Console Store Settings & Categorization

| Play Console Field | Recommended Value | Notes |
|---|---|---|
| **App or Game** | Game | Puzzle logic game with interactive monographs |
| **Category** | Puzzle | Primary Google Play category |
| **Tags (up to 5)** | `Sudoku`, `Logic`, `Offline`, `Single player`, `Abstract` | Select from Play Console tag picker |
| **Default Language** | English (United States) — `en-US` | Matches `res/values/strings.xml` |
| **Developer Email** | *(Your public support email)* | Required on Play listing |
| **Website / Repo URL** | *(Optional public repo or project page)* | Great place to link `proofs/ProofdokuKernel.lean` & `RESEARCH.md` |
| **Privacy Policy URL** | *(Optional — zero permissions & zero data collected; Section 6 ready if needed)* | No sensitive permissions (`CAMERA` removed; zero `<uses-permission>` entries) |
| **Pricing** | Free (no IAP, no ads) | Do not mention "Free" in the App Title |

---

## 3. Graphic Assets & Screenshot Storyboard

Google Play Console requires the following static assets before production release:

| Asset | Required Dimensions & Format | Status / Production Notes |
|---|---|---|
| **App Icon (Hi-res)** | `512 × 512 px`, 32-bit PNG (with alpha), max 1 MB | Export from custom adaptive icon (`app/src/main/res/mipmap-*`) |
| **Feature Graphic** | `1024 × 500 px`, PNG or JPEG (no alpha), max 15 MB | **Visual brief**: Archival paper & deep indigo grid showing a Par-7 Double Ghost Lock with crisp cobalt/emerald Witness rays + subtle monospace ASP snippet (`:- not bot.`) and Lean theorem badge (`0 sorryAx`) — editorial mathematical blueprint aesthetic, zero clickbait text |
| **Phone Screenshots** | Minimum 2 (recommended **6–8**), 16:9 or 9:16, min 320 px, max 3840 px, PNG/JPEG | Capture directly from device/emulator using the 6-frame storyboard below |
| **Tablet Screenshots (7" & 10")** | Optional but recommended (2+ per size) | Capture `MonographScreen` / `GameScreen` wide-width layouts (`widthIn(max = 680.dp)`) |

### 6-Screenshot Narrative Arc ("Seduce the Skeptic")
1. **Shot 1 — The Hook (Live Game Board)**: Active Tactics Phase showing a Par-4/Par-5 proof in progress with deep cobalt Ambiguity shading and live Clingo 6 ms timing badge.
   - *Caption*: `Don't type digits. Cite clues until Ambiguity collapses to 1.`
2. **Shot 2 — The Surprise (Unnamed Pattern + Local AI Hint)**: A Par-7 Double Ghost Lock solved on-device with Witnesses lit up and the `Inspect ASP` modal peeking out.
   - *Caption*: `Offline Clingo 6 ASP proves patterns no trickbook names.`
3. **Shot 3 — The Math Frontier (Proof Monograph)**: Chapter IV / Par-7 Chute-Chirality interactive plate (`208 + χ(T)`) and Par-40 Collapse Horizon chart.
   - *Caption*: `Original Sudoku proof theory, mechanically verified in Lean 4.`
4. **Shot 4 — The AI Under the Hood (Engine Monograph — Live MRV)**: Chapter II's interactive Local Peer-MRV vs. Clingo Brave Semantic MRV heatmap on a Par-7 Ghost Lock (`5 → 1`).
   - *Caption*: `Basic, Brave, Σ₂ᴾ Disjunctive & Multi-Shot ASP inside WASM.`
5. **Shot 5 — The Engineering Punchline (Lean 4 → Kotlin Workbench)**: Chapter VI's live Extraction Workbench showing Lean 4 source, audited `0 sorryAx` theorem, and generated `VerifiedLeanKernel.kt` executing live.
   - *Caption*: `Kotlin kernel extracted directly from Lean 4.16.0 proofs.`
6. **Shot 6 — Practical Magic (Tactics Lab & Grid Composer)**: Tactics Lab 5-Orbit Witness Lens + symmetry controls (or tactile 9×9 Grid Composer with live Clingo 6 uniqueness verification).
   - *Caption*: `Master all 8 proof classes—or compose any Sudoku offline.`

---

## 4. App Content, Data Safety & Policy Declarations

### A. Permissions Audit (`app/src/main/AndroidManifest.xml`)
- **Zero Android Permissions (`<uses-permission>` count = 0)**: Proofdoku declares **no** `CAMERA`, **no** `INTERNET`, **no** storage, and **no** location permissions in `AndroidManifest.xml`.
- **Zero-Network Sandbox**: Clingo 6 WebAssembly loads strictly from local LZMA1 assets inside a `blockNetworkLoads = true` WebView sandbox.
- **Custom Puzzle Entry**: Handled via the pure-Compose tactile 9×9 Grid Composer and clipboard/text 81-digit paste—zero camera or file permissions needed.

### B. Google Play Data Safety Form Answers
| Play Console Question | Exact Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | *(N/A — no data collected or transmitted)* |
| Do you provide a way for users to request that their data is deleted? | *(N/A — local Room database only; uninstalling or clearing app storage deletes everything)* |

### C. Remaining Play Console Questionnaires
- **Ads**: **No**, my app does not contain ads (and includes zero ad or mediation SDKs).
- **App Access**: All functionality is available without special access or login credentials.
- **Content Rating (IARC)**: Pure logic puzzle & educational math/CS reading — no violence, gambling, user-generated sharing, location, or purchases (rates **Everyone / PEGI 3**).
- **Target Audience**: Select **13–15, 16–17, 18 and over** (General Audience, not primarily directed at children under 13) to avoid unnecessary Families Policy review overhead for an advanced math/CS app.
- **News / COVID / Financial / Government / Health**: **No** to all.
- **AI-Generated Content Policy**: Proofdoku runs deterministic classical symbolic AI (Clingo 6 ASP) on-device with **no generative LLM outputs at runtime**; therefore it cannot generate harmful or offensive user-facing AI content.

---

## 5. Technical Release & Pre-Upload Checklist

- [x] **Package ID (`applicationId` & `namespace`)**: Configured to `org.designreasoning.proofdoku` in `app/build.gradle.kts`.
- [ ] **Version Code & Name**: Bump `versionCode` (integer) and `versionName` (e.g., `1.0.0`) before each Play upload.
- [ ] **Release Artifact**: Build signed Android App Bundle (`.aab`) via `./gradlew :app:bundleRelease` (or AI Studio Export → AAB).
- [ ] **Lean 4 Provenance Check**: Re-run `lean -o proofs/ProofdokuKernel.olean proofs/ProofdokuKernel.lean && LEAN_PATH=proofs lean --run proofs/ExtractKotlin.lean` and confirm `0 sorryAx` before tagging release.
- [ ] **Unit & Robolectric Suite**: Run `./gradlew :app:testDebugUnitTest` and verify 100% pass rate.
- [ ] **APK / AAB Size**: Confirm compact footprint (~2.5 MB with LZMA1-compressed Clingo 6 WASM assets).
- [ ] **Privacy Policy (Optional)**: Because Proofdoku declares zero Android permissions and collects zero data, no camera/permission privacy justification is required; if Play Console requests a URL anyway, publish Section 6 below at a public HTTPS URL.

---

## 6. Optional Ready-to-Host Privacy Policy (If Requested by Play Console)

> **Privacy Policy for Proofdoku**
> *Effective Date: [Insert Release Date]*
>
> Proofdoku is designed to run completely offline on your Android device.
>
> **1. Data We Collect**
> Proofdoku does **not** collect, transmit, store on external servers, or sell any personal information, analytics, crash telemetry, or usage data.
>
> **2. Device Permissions**
> Proofdoku declares **zero Android permissions** — it requests no internet, camera, microphone, storage, or location access, and makes zero network requests.
>
> **3. Local Storage**
> Your puzzle progress, proved steps, custom composed puzzles, and preferences are stored solely in an on-device local database (Android Room / SharedPreferences). You can remove all local data at any time by clearing app storage or uninstalling Proofdoku.
>
> **4. Third-Party Services & Ads**
> Proofdoku contains no advertisements, no third-party tracking SDKs, and no cloud accounts.
>
> **5. Contact**
> Questions about this Privacy Policy may be sent to: `[Your Support Email]`.
