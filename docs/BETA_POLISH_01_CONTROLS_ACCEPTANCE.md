# BETA-POLISH-01C — Gameplay controls acceptance

## Source evidence
- e4e899d: HUD AI badge follows displayed traveler; rules #600 (47535639869), Android #1203 (47535639871) passed.
- 0d35eee: synchronous repeated-action guards for roll, route and target; tactical choice queue protected; rules #601 (47580132293), Android #1205 (47580132213) passed. No dedicated callback test or rapid-tap physical acceptance yet.
- 0378d2b: route sheet max height 94% when available height <480dp or font scale >=1.3, otherwise 76%; compact spacing and viewport cap. Rules #602 (47580916930), Android #1207 (47580917045) passed.
- 1cfdf49: suppress zero-step movement row; Android #1209 (47582047276) passed; rules #603 (47582047224) failed dependency resolution HTTP 429 Maven Central, job 145868486188. No gameplay assertion failure established. Native #63 skipped. This documentation commit permits fresh integrated CI without runtime changes.

## Physical acceptance (all OPEN)
1. Rapidly tap Roll in Cozy and Brisk: one accepted roll, one authoritative action and no duplicate haptic.
2. Tap route/target twice during transition; no skipped turn, extra action or erroneous state.
3. Pass & Play 2–4 humans; handoff prompt, roll availability and correct traveler identity.
4. Human-to-AI and AI-to-human animation; badge/color/name consistent with mover.
5. Two/three-route comparison on short phone and enlarged text: all choices scroll, Board and Full map reachable.
6. Inspect full map mid-decision; return with identical legal choices and remaining movement.
7. Completed roll: no zero-step row; actual settled die and encounter feedback still readable.
8. Positive remaining steps: counter accurate; route forecast agrees with eventual immediate landing (when deterministic).
9. Encounter and rival choices: all legal controls reachable at large font; no clipped primary action.
10. Pause/resume during dice preview: no double authoritative roll; verify save/reopen after movement.
11. QA-only Steady/Push rapid alternating taps: first accepted selection wins; release excludes experimental controls.
12. QA Nearby pending/connection loss: no duplicate submission or unauthorized seat action.

Record exact APK, device, font scale, pace, course, mode, observed result, and reproduction evidence. Do not equate compile success with visual or interaction acceptance. Existing physical pacing, results, home and board gates remain open; overlap scenarios where practical. No new owner APK, merge, or publication. Next POLISH-01D first-time guide/accessibility, pending integrated CI. Preserve owner 3004, signing, public offline boundaries and saves.
