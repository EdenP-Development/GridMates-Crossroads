# BETA-ENGAGE-01E.5 — Cozy / Brisk acceptance

Source baseline: 32a323bfe04f69cbd4ee2ff837a60d12c57b0f72.
Rules #581 (47297811356) and Android QA #1172 (47297811336) completed successfully; native visual #42 skipped. Physical acceptance is OPEN. No owner APK replacement or publication authorization.

## Timing contract

PresentationPacing.kt: Cozy/Brisk movement 360/95 ms per actual graph step; landing 500/80 ms; encounter gate 1200/110 ms; human die preview 1852/680 ms; AI opening 650/90 ms; AI route, target and encounter decisions 250/50 ms. Encounter ribbon minimum 2100/1250 ms, or scheduled transition +1000/650 ms, whichever is longer. Ribbon does not gate turns.

### Illustrative scheduled delays

| Scenario | Cozy ms | Brisk ms |
|---|---:|---:|
| Human roll, 3 spaces | 3432 | 1045 |
| Human roll, 6 spaces + encounter | 5712 | 1440 |
| AI roll, 3 spaces | 2230 | 455 |
| AI roll + route, 6 spaces + encounter | 4760 | 900 |

These are arithmetic examples, not benchmark measurements or end-to-end match durations. The last case assumes one movement-bearing transition per action sequence in total; actual split actions can each add landing pauses. Excludes human thinking, rendering overhead, menu pauses, networking and other overlapping visual effects.

## Physical acceptance matrix

Run each row in both modes; record device, APK version/hash, course, seats, observation, pass/fail and evidence. All rows pending.
| ID | Scenario | Acceptance |
|---|---|---|
| PACE-01 | Quick, human roll, short and long travel | Die settles once; pawn follows actual graph; input unlocks after transition |
| PACE-02 | Classic, consecutive forks | Camera settles on options; route choice remains reachable |
| PACE-03 | Long, 4 seats with bots | AI opening and continuation feel distinct; no skipped turn or unreadable outcome |
| PACE-04 | Hazard retreat and rival prank | Camera follows affected pawn; accurate consequence in HUD and journal |
| PACE-05 | Shelter bonus and Finish | No false travel claim; results accessible |
| PACE-06 | Compact and expanded HUD; consecutive encounters | Readable notification; no stale feedback obscuring next decision; journal available |
| PACE-07 | Manual pan, zoom, map inspection | No unexpected camera jump; AI pauses while reading |
| PACE-08 | Change speed during travel; background/resume | No lost action, duplicate roll, stranded animation or premature readiness |
| PACE-09 | Save and resume; rematch | Exact restored gameplay; no replayed old encounter cue |
| PACE-10 | Nearby host/guest; disconnect/reconnect | Host alone advances bots; guest catches up; no duplicate action |
| PACE-11 | Small phone and tablet; enlarged font | Action controls reachable; compact status readable |
| PACE-12 | Sound on/off | Cues match action; no distracting overlap; no forced audio |

## Disposition
Source acceptance passed at baseline; human enjoyment, motion comfort, readability and physical acceptance are not established. Timings are provisional. Keep signed owner build 3004 unchanged until private soundtrack and signing gates are satisfied. Next ENGAGE-01E.6: consolidated source and acceptance review; ENGAGE-01F results/rematch can proceed independently of physical gates.

## ENGAGE-01E.6 / ENGAGE-01F.1 handoff

Consolidated pacing source baseline remains 32a323b (rules #581 and Android #1172 passed). All twelve physical acceptance scenarios remain open; no physical sign-off implied. ENGAGE-01E source work is closed provisionally, subject to physical findings.

Results audit: CrossroadsResultsContent already supplies a finish seal, optional artwork, round/time/player counts, last encounter, honest traveler statuses, and a scrollable receipt with fixed rematch/return controls. The results caller still supplied historical encounter text. Commit 1a53eb196b8de3355e8ba014605ad6e376d594e0 passes a presentation-only snapshot copy with replay-derived encounter notes, retaining authoritative snapshots and save validation unchanged. New source requires CI. Next: inspect result headline by mode, actual finish receipt and rematch configuration preservation; do not manufacture rankings or change gameplay rules.
