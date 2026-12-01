# BETA-VIS-01.05 — Standard CI green; native evidence running

Exact PR #125 head ac7e78b009cc8f8038271b35fc4135e1ff904586 passed rules #525 (46570076241) and Android QA #1110 (46570076236); QA artifact 15450541669, 20338843 bytes, provider SHA256 fdd8bb739fc47bce3bd894f5799639fbfcfeaafa26c1c026873f42d9a2d4183c, expires Dec15 03:44 UTC; QA package, not owner public upgrade. Native visual run 46570076326 job 142378751878 completed exact-head build and is still executing emulator step, no artifacts yet. No additional runtime changes needed before inspecting evidence. Existing permanent signing workflow 0cb9bb0 on release/beta-1-signing-execution succeeded for 3002; for next candidate reuse same proven two-job structure, exact new reviewed source, short label, version strictly greater than 3002, existing certificate, existing read-only Actions lookup. Do not use QA APK as public upgrade or retrigger old 3002. Need visual acceptance and actual artifact inspection first; manual zoom/long course/four-player comfort remain handset review unless evidenced. No new signing triggered, no merge or publication.

---

# BETA-VIS-01.04 — Interface clearance and native visual validation

Exact head 2296af5 passed rules #523 (46568995318) and Android QA #1108 (46568995263). Appearance dialog options now use 16dp corner radius and 16dp horizontal/12dp vertical padding (3fc15305862f3ef9481f887c11b1c0504599d94f). Compact utility button inset increased 10dp to 18dp (67fbdfc81c35708272bcb383dc33f1242f692e18); check narrow labels and wrapping on handset. New visual refinement workflow ac7e78b009cc8f8038271b35fc4135e1ff904586 reuses exact proven smoke harness 4fdf27d, builds exact PR #125 head and captures native QA evidence. No signing secrets or public release. Latest tests/evidence pending; inspect actual captures before claiming appearance improvement. This harness covers a normal standard race, not comprehensive all-course or manual pinch comparisons. Next review CI and actual archive, assess dense-course/zoom appearance and narrow-button text, then consolidate same-signer higher-version owner APK rather than extend automation indefinitely. Preserve build 3002 and feedback-driven passive-maintenance goal.

---

# BETA-VIS-01.03 — Manual camera exploration

Exact head 8d02ccc passed rules #521 (46567939143) and Android QA #1106 (46567939133), all jobs successful. Camera helpers found in CrossroadsPresentation.kt and core CameraGeometry.kt; existing manual 1–4x zoom retained, full map independent. Commits 8892ca14cd6d155f6f5de3217e5e47bbe012458c adds overlay-aware manual vertical bounds; ff6ac3a35a965354d768308371dafb107f090885 wires these into render and gesture clamping using live measured overlay values, increases recenter tap radius 32dp to 40dp. 2296af5eb5b0277fe03755d8f2ee64a3f0e6988d adds regression for edge visibility at 1/2/4x and nonimmersive/invalid-overlay fallback. No rules, graph, saves, signing, zoom limits or follow presets changed. Latest test head unverified until CI finishes. Manual pan change targets previously obscured world edges; actual handset comfort and marker overlap not yet verified. Next check CI and capture comparative native screenshots across courses/zoom, assess whether manual zoom range/framing needs further tuning, then button/dialog spacing and consolidated signed upgrade. Preserve 3002 and existing organization key; no merge/public release.

---

# BETA-VIS-01.02 — Launcher checks and bounded marker scaling

Active PR #125, feature/beta-vis-01-board-scale. Rules #518 (46565698234) passed on 3774f24; Android #1103 (46565698200) compiled and reached unsigned public APK badging but failed old full-brand label grep. Actual badging showed Crossroads. Updated three existing workflow badging expectations only: Android QA 66754fd, beta signing 783a126, beta rehearsal 42836f9; no signing triggered or frozen branch changed. Renderer commit 8d02ccc516cd7d18c89d6e6be12ca6223ad5d78c adds density-aware target screen radius 10dp fork/start/finish, 8dp event, 5dp ordinary, converted through current zoom and capped at 34% nearest normalized node spacing times world width (2px cap lower bound). These are targets not guarantees; dense geometry may reduce sizes, decorative extents and token overlap still require review. All changes provisional pending exact-head CI and visual evidence. Camera actual zoom bounds/framing, button/dialog spacing and signed upgrade not yet changed/tested. Next check latest CI, locate camera helper definitions, validate dense course spacing, collect comparable native board screenshots before signing a higher-version owner candidate. Preserve known signed 3002 and permanent identity; no release/merge.

---

# BETA-VIS-01 initial CI correction

PR #125 initial Android QA run 46565602525 failed release surface preflight solely on old full-brand launcher label expectation. Corrected scripts/check_release_surface.py at 3774f246951a8f79a6640bb5e446b55900b07fa2 to assert Crossroads; QA label assertion preserved. Fresh CI not yet verified. Next check this exact head, locate all remaining release badging expectations, then camera/spacing refinement and visual tests. No signed replacement yet.

---

# BETA-VIS-01 — Active visual refinement branch (2026-11-30 local)

Owner requested launcher label Crossroads and larger board details following 11 physical screenshots. Active draft PR #125, branch feature/beta-vis-01-board-scale, based on immutable signed build 3002 source f99409374beb652f3661e872813c8bd392e57427. Commits 6c62f3301e690403998d7df0558711b97e17cf39 public Gradle app_name Crossroads (QA unchanged); fe20ba02d5d497d1f02fa3e249f47b986eae9b26 initial renderer scale experiment. Live token/trail scale x1.45, event radius x1.8, fork/plain x1.5, start/finish x1.4; overview tokens x1.15, trails/nodes x1.2; glyph font proportional to marker radius. No graph/save/background/package/key changes. Initial multipliers are provisional, NOT final acceptance; inspect existing spacing caps, cluster/hit geometry, camera margins, screen-space minimums and all course/zoom overlap. Camera freedom and dialog/button spacing not yet changed. Update release label guards before signing; inspect PR CI, add bounded visual validation and compare captures. Preserve original 3002, use higher version and same permanent signing identity only after validated candidate, reuse read-only Actions lookup if required. No merge/public release. Owner strategy remains stable Beta 1 then passive maintenance and feedback-driven Beta 2.

---

# Owner launcher naming requirement — BETA-VIS-01 (2026-11-30)

Owner handset folder screenshot shows truncated GridMates launcher labels. Explicit requirement: public Android launcher label must be exactly Crossroads, matching Sudoku and Word Search short-name convention. Retain GridMates: Crossroads storefront/product branding, package ID com.playereden.gridmates.crossroads, existing launcher artwork and permanent signing certificate. Include in next BETA-VIS-01 visual candidate; update release badging checks and relevant receipts/tests to expect Crossroads rather than full brand. Keep QA distinguishable. Verify on handset via same-signer higher-version install-over, preserving saves. No runtime change in this documentation checkpoint.

---

# Owner physical review — final screenshot and refinement scope (2026-11-30)

Final owner screenshot completes the 11-image review in context of signed build 3002. Woven Trail JOURNEY COMPLETE shows human first, 6 rounds, 1m25s including pauses/map inspection, 2 players, last encounter Open market road moved ahead 3 spaces, Race Again/View course/Main menu visible. Physical Solo completion observed; exact installed build, rematch execution, stat increment, restart, Pass & Play and upgrade not established by screenshots. Minor visual issue: leaves crowd View course/Main menu labels. Combined owner feedback prioritizes board legibility and spatial comfort: larger tokens, trail width, ordinary nodes, encounter and fork markers, better camera framing/zoom with bounded screen-space sizing and overlap checks; preserve background, route geometry, rules, persistence and signed identity. Secondary polish: appearance dialog and decorative button spacing. Proposed focused visual-only refinement before Beta 1; no feature expansion, no runtime change at this checkpoint. Next inspect actual board renderer and camera implementation, tune together, test all zoom levels and courses, produce same-signer higher-version candidate for owner install-over. Physical release acceptance remains open.

---

# Owner physical Beta 1 review — batch 1 (2026-11-30)

Owner supplied ten handset screenshots in context of signed build 3002 playtest; exact installed version not visible in captures. Home, expanded options, appearance dialog, Woven Trail solo board, panning/zoom, dice/movement, round progression and Last Crossroads route comparison observed. Local record visibly 7 solo wins / 10 finished matches; origin and increment not independently established. Owner reports trail, tokens, icons and details feel too tiny even zoomed in, board feels contained; background good. Treat as pre-release usability issue, not feature expansion. Proposed investigation: independent screen-space minimums for ordinary nodes, encounter/fork glyphs, player pieces and trail thickness; camera usable range and framing, avoid simply increasing default zoom; preserve route geometry, rules, saves and illustrated background. Review remaining owner screenshot batches before choosing changes. Appearance dialog pill corners crowd lower text; secondary observation only. No physical completion, upgrade or full acceptance inferred, no runtime change yet. Release remains pending owner acceptance.

---

# BETA-ITCH-08E.06 — Permanent signed Beta 1 candidate ready for owner testing

Original execution 46127844807 failed before jobs; corrected YAML workflow commit 0cb9bb0d7b87c99d0f93e040a1a43f6a964c00b3, lookup commit 1c7ed9dc22188d05babc04bfbd972d62bbf2b961, lookup run 46230175683 located execution 46230169012. Build job 141243985129 and sign job 141244833455 both successful. Existing organization signing secrets worked without changes. Frozen source f99409374beb652f3661e872813c8bd392e57427; public package com.playereden.gridmates.crossroads, version 0.1.0 code3002, permanent cert e13d5b336c01a7ca4f29e83072ac304adc3a4233cf484b43268a88aec3f28914; CI apksigner v2/v3 passed. Artifact https://github.com/EdenP-Development/GridMates-Crossroads/actions/runs/46230169012/artifacts/15296524967 expires Dec13 05:44 UTC. Independently downloaded ZIP, SHA256 93619483b1ce94d4c81e641e9fe869a7318406508a3840e451fe2c56e56bfa6e matched provider, ZIP CRC clean, receipt source/cert matched and extracted APK SHA256 199aa0f8c96c93ac410ad2d31133546c266e561c42bf26d9cd118e108714f490 matched receipt (17150025 bytes). Local hash verification not independent cryptographic signature verification; CI performed signature checks. Owner acceptance and public install-over remain false. Next physical testing, screenshots, privacy and explicit publication approval; no public release or merge. No new signing keys or secrets. Avoid further signing infrastructure work.

---

# Owner product direction — Beta 1 stabilization and feedback-led Beta 2 (2026-11-28)

Owner explicitly identifies Crossroads as a lower-priority, fun side project relative to the wider game portfolio. Take sufficient time to deliver a good, self-sustaining itch.io Beta 1, then intentionally pause active feature development so the owner can focus on other projects while gathering player feedback. No fixed Beta 2 date or required feedback count. Beta 1 should offer a complete satisfying standard offline gameplay loop, understandable onboarding, stable local persistence, coherent artwork and practical physical acceptance. Remaining release gates: current permanent signed APK verification/retrieval, owner physical playtest, authentic public screenshots, final privacy details/publication and explicit storefront release approval. Avoid scope creep, redundant infrastructure and unnecessary polish cycles. Proposed passive maintenance policy: triage crashes, save loss, security/privacy or serious playability defects as needed; otherwise collect, deduplicate and defer feedback, balance observations and feature requests to a future Beta 2 backlog. Use existing Spudacus weekly portfolio analytics workflow where applicable; no new monitoring schedule requested. Reopen active development when owner chooses based on accumulated useful feedback and portfolio priorities. This is product direction, not a release authorization, fixed maintenance SLA or promise of updates. Frozen source remains unchanged.

---

# Release handoff — BETA-ITCH-08E (2026-11-28 local)

Independently inspected actual run 11 ZIP bytes: SHA256 a23a0f8326ee7d0a301c7a54a8d9eb685b711321621f1ba1a7fbb416c8821fa9 matches provider, CRC clean, 26 PNGs decode at 1080x2400, source.txt exact frozen f99409374beb652f3661e872813c8bd392e57427, display API35 density420. Compared actual XML 09-pre-restart and 12-resumed-action: identical visible text, Round 1 Your turn, Meadow Fork, 1 step, 2 paths, COMPARE OR CHOOSE PATHS. Receipt and XML confirm Brook Walk selected, Round 2 dice-ready, JOURNEY COMPLETE human first in 4 rounds (3m9s), fresh Round 1 rematch. Contact sheet visually inspected those five scenes. This establishes pending-route resume as well as earlier dice-ready resume. No exhaustive persistence, public APK, physical or upgrade claims. Signing execution commit 936ab202e74a792549148c1b27f94a3e7aeaee40 still returns no runs from connector; frozen release head unchanged. Next obtain existing signing run ID via Actions UI/API, inspect receipt and archive; do not blindly retrigger. Practical physical acceptance and authentic public screenshots remain next. No merge or release authorized.

---

# Native gameplay acceptance complete — BETA-ITCH-08D.18 (2026-11-28 local)

QA-only draft PR #124: run 46211738613 passed route selection and subsequent stable human decision (artifact 15290610209). Full natural race and rematch harness 4fdf27de8f8c104c962eb7a9bc5f636ada0b8e81 passed run 46217151101, job 141203731647. Artifact 15293050968, 28721574 bytes, provider SHA256 a23a0f8326ee7d0a301c7a54a8d9eb685b711321621f1ba1a7fbb416c8821fa9, expires Dec 13 02:52 UTC. Connector download successful; independent ZIP and image inspection not yet performed. Logs confirm bounded launcher recovery and fullscreen acknowledgment. Harness assertions include JOURNEY COMPLETE, RACE AGAIN, fresh Round 1 human turn, initial ready label and dice action. Initial 12-checkpoint QA smoke complete; not exhaustive movement, lifetime stats, public variant, physical-device or signed-upgrade acceptance. End this initial emulator expansion and prioritize existing permanent signed APK retrieval, practical physical playtest, authentic public screenshots, privacy publication and storefront readiness. No public launch or main merge authorized. Exact frozen release source f99409374beb652f3661e872813c8bd392e57427 unchanged. Existing permanent signing workflow execution still unresolved; do not blindly retrigger or rotate keys.

---

# Native acceptance checkpoint — BETA-ITCH-08D.14 (2026-11-28)

PR #124 remains QA-only, exact frozen release source f99409374beb652f3661e872813c8bd392e57427. Run 46208760607 failed the fixed Round 2 assumption; previous evidence review reported a pending Meadow Fork decision. Adaptive stable-round/action restart harness dcf635b48cb8be243b45e4d7f76025fa83b1c007 passed run 46209702685, job 141180415879. Artifact 15289856308, SHA256 9d1cd5678138dd7d91b01c0bf6a98b8e1dc1d2badf42ad7111771b163b278f80, expires Dec 13 01:14 UTC. Harness verifies matching round and action across process restart without clearing data; previous evidence review reported matching seven displayed fields for dice-ready state. Pending-route restoration and all saved fields not yet verified. Bounded natural route comparison harness 13a5128d4c1cfe2f4b4396d596be845a7a984d45, run 46210843238 job 141183972275 currently in progress at interactive emulator step; no artifact at inspection. Route selection, full race completion and rematch remain outstanding. Prefer practical playtest over indefinite automation expansion. Permanent signing execution result unresolved; no runtime edits, secret changes, main merge or public launch.

---

# Native gameplay checkpoint — BETA-ITCH-08D.11 (2026-11-28)

PR #124 remains QA-only. Run 46200727316 passed launch, selection, race entry and map tap after immersive overlay correction. Run 46204633180 failed startup (ADB offline and missing START RACE); bounded Pixel Launcher recovery committed 78a4c6de133fbb3a85c3c79524911d3a5f76826a. Run 46208192681 passed all workflow steps; job logs confirm exact launcher recovery and fullscreen acknowledgment, artifact 15288633662 (SHA256 485ef778ca0bc148881a35c11ce841a57230fc130fc99d9b8d5359b25c166f45, expires 2026-12-13 00:55 UTC). Previous evidence review reported Round 2 human turn after AI roll. Harness asserts initial ready state changed; full movement legality not established. Restart/resume harness b138a31d74883f23d4596e44b52f6e39ccec79f4, run 46208760607 job 141177454293 in progress at emulator interaction stage; no artifact yet. Force-stop only QA package, no data clear. New test expects Round 2 and dice action before/after restart; random route choices may interrupt this assumption. Next inspect outcome, tighten state continuity where useful, avoid excessive emulator infrastructure work; route decisions, completion and rematch remain outstanding. Frozen release unchanged; permanent signing result unresolved; no public launch or physical acceptance.

---

# Native acceptance checkpoint — BETA-ITCH-08D.06 (2026-11-28)

QA-only draft PR #124, branch qa/beta-1-native-acceptance, builds exact frozen source f99409374beb652f3661e872813c8bd392e57427 with public QA signer. No runtime changes or permanent signing. Run 46129374309 passed launch and native capture; artifact 15257108195. Runs 46130136851 and 46199845792 failed active-race selector; course selection evidence retained, diagnostic Android fullscreen education overlay identified in prior review. Run 3 artifact 15284729899, digest sha256:c7ccf2cf3f8cbc83ad006408e88fd86aa16384c11169a58292b0607ac972bbb3. Targeted overlay acknowledgment harness commit bc0acace0fea8436957b2d363b96f26dbd2f27d3. Run 46200727316 currently in progress at emulator interaction step, job 141152083377; no artifact or final result at inspection. Next inspect result, then ground map, dice and save/resume selectors in native evidence. Do not infer physical acceptance, public signing, or gameplay correctness from launch tests. Codex review unavailable does not prevent these Actions runs. Prior signing visibility blocker remains open.

---

# Latest checkpoint — BETA-ITCH-08C (2026-11-28)

Owner confirmed reuse of previously established organization signing secrets, no new credentials or environment setup requested. Historical signed build 2002 verified successful again. Separate one-time execution branch release/beta-1-signing-execution, commit 936ab202e74a792549148c1b27f94a3e7aeaee40, attempts signing exact frozen source f99409374beb652f3661e872813c8bd392e57427 with existing secrets and isolated signing job. Push-triggered result not returned by connector; public endpoint retrieval and browser connection unsuccessful. No actual success/failure inferred. Do not retrigger blindly. Registration PR #122 remains draft and not required for this attempted path. Independent backup and current secret scope remain unverified. Owner reports Codex review allowance unavailable; exact notice not inspected, no causal link to Actions established. Continue ordinary development and testing without Codex reviews. Next retrieve actual signing run ID and receipt when accessible; meanwhile use secret-free QA for supplementary acceptance evidence only, not public signed-build acceptance. No public release.

---

# Crossroads current recovery — BETA-ITCH-08A (2026-11-28)

START HERE when resuming Crossroads. Release source frozen at f99409374beb652f3661e872813c8bd392e57427 (release/beta-1-candidate, draft PR #121). Rehearsal #7 run 46124332268 and Android #1101 run 46124332236 passed. Marketing branch prior head 29f75401313e2efd25aa1d72d6623c6a6b77a26c passed media workflow #4 run 46126947355. Main remains 884170dd64d9ff21645dd662665eb3fb136c6fba. Development PR #120 remains separate. No main merge or public release.

## Product scope
Public Beta 1: standard Quick/Brookside, Classic/Woven, Long/Cedarwood; original rules, Solo AI, same-device 2–4 Pass & Play, map/journal, local progress/manual backup. Nearby and experimental rules/courses remain QA only. Release source-set Nearby stub fixes release lint; debug original preserved; reconcile before future development integration. Public package com.playereden.gridmates.crossroads, Android API26+, versionName 0.1.0. QA package separate; do not publish QA.

## Signing (actual blocker)
Historical signed build 2002 source 86120c37c1f175349b4ead4529e944e111b4347e run 45488059431 is not current. Existing permanent signer SHA256 e13d5b336c01a7ca4f29e83072ac304adc3a4233cf484b43268a88aec3f28914 must be preserved. No current private-signed candidate. Registration-only draft PR #122, one fail-closed manual workflow file, not merged. Sign job references crossroads-beta-signing; environment protections, secret scope, trusted action review and independent key custody unverified. Connector cannot configure environment or dispatch. See release branch docs/BETA_1_SIGNING_EXECUTION.md. Do not add automatic secret-bearing triggers, expose or rotate key, or merge runtime merely to dispatch. Obtain explicit owner approval and verify protections before signing.

## Marketing and website
Owner selected V2 woodland pieces cover; V1 retained. Eight PNGs plus receipt archived in owner Google Drive; metadata size 4832027 verified, remote byte hash pending. Recovery location in docs/BETA_1_MEDIA_KIT.md; no private archive or credentials in central registry. Original V2 run 46126155806 artifact 15255796880 expires Dec 12; SHA256 4b9fc5130a95d5affce5d1c77a10b813c90fb5ef0ece53c993412d4a6d19ff54. Renderer and CI preserved on marketing branch PR #123. Storefront theme and artwork selection approved direction, not in-game acceptance. See docs/BETA_1_PUBLIC_ACCEPTANCE.md and BETA_1_PLAYER_HELP.md. Website privacy draft staged in Eden-Development-Standards/website/drafts/crossroads-beta1-privacy.md, proposed path /privacy/crossroads/, not hosted. Central PORTFOLIO_REGISTRY.md and APP_REGISTRY.json synchronized; no live storefront edits.

## Next actual actions
1. Owner confirms independent signing key/password recovery without sending secrets. Verify actual environment/credential access restrictions, reviewed source and action trust. Approve registration-only PR separately; manual dispatch authorized exact release SHA.
2. Verify real signed candidate receipt, package, certificate, version, APK hash and offline permissions; archive privately.
3. Physical public tests P01–P12, screenshot S01–S05, update gates U01–U04 (two signed versions needed). All actual public physical tests NOT RUN. Do not infer from QA or disposable rehearsal.
4. Confirm publisher, contact, effective date, privacy host/URL and final storefront copy/price. Explicit launch approval required.
Do not rebuild or modify frozen release simply to advance milestone numbering. Parallel marketing docs do not alter release source. Prior release handoff is historical; this file and PR #121 supersede its current-status section.
