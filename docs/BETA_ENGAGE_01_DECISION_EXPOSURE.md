# BETA-ENGAGE-01A/B — Decision exposure audit
2026-12-03. Source QA head 3b31033a8c660014b3a7d597ae4ad969abf12938; tested merge babfbf288f4f16b0243d262506d8bac6deb8f361. PR #126 remains draft. No rules, save, audio or signing changes.

## Evidence
Android QA run 47073007989, job 144136952947, printed GAMEPLAY-104 summary and GAMEPLAY-109 tactical factorial summary. Artifacts 15702137945 and 15702342499 respectively. Values below transcribed from job log, not independent archive extraction. Original public rules and experimental v5 must remain distinct.

Four-seat original-rules sample (60 races per course):
| Course | Median rounds | Per-seat median rolls | Per-seat median forks | Zero-fork seat-races |
|---|---:|---|---|---|
| Brookside Quick | 3 | 3,3,3,2 | 2,2,2,2 | 1,2,3,3 / 60 each |
| Woven Classic | 4 | 4,4,4,4 | 4,4,4,3 | 0,0,0,0 / 60 each |
| Cedarwood Long | 15 | 15,15,15,14 | 6,6,6,6 | 0,0,0,0 / 60 each |

All three have median encounter and target choices of zero in each seat; this does not mean no encounters or targets ever occur. Quick has 9/240 zero-fork seat-races (3.75%), not necessarily nine distinct matches. Classic and Long have 0/240 each. Counts are simulated choice exposure, not observed human engagement. No inference of statistical significance or human fairness.

Experimental v5 four-seat medians: Quick 2 rounds, 2 forks per seat, 1 encounter choice per seat; Classic 3 rounds, 3–4 forks, 2–2.5 encounter choices; Long 11 rounds, 7 forks, 6–6.5 encounter choices. Not public rules; do not promote automatically. GAMEPLAY-109 uses 2160 synthetic races across three Woven variants, mirrored human seats, 20 fixed seeds and four travel/route policy combinations. It is a different diagnostic, not evidence of original-rule route value.

## Proposed priorities
Preserve original rules and signed baseline. Inspect actual route lengths, risk labels, event effects and available choice triggers before changing mechanics. Long has more absolute forks but lower fork-to-roll exposure than Classic (ratio of medians, not individual average). Quick zero-fork exposure merits observation, not automatic lengthening. Median zero encounter choices merits an event audit. Historical 34-second Quick device sample is not current pacing evidence. Do not pad animation or add grind to manufacture retention.

## Human acceptance
Use existing 12-game pilot requirement from QA_AND_PLAYTEST.md: each course x 2/3/4 seats (9 scenarios) plus three repeat sessions chosen to explore observed problems. Record device/build, mode, elapsed active play, rolls, forks, encounter choices, longest perceived idle stretch, clarity of risk, frustration, rematch willingness and notes. Proposed sampling allocation, not owner-approved thresholds. No telemetry or new save schema. Next ENGAGE-01C: source-backed original-rule route tradeoff audit; then encounter agency and pacing. Physical acceptance of full soundtrack owner APK remains open.
