# BETA-POLISH-01A — Home acceptance

Engagement source baseline f8339ab passed rules #592 and Android #1189. Home cover a77fa77: Android #1191 passed, rules #593 failed Maven Central HTTP 429 dependency resolution. Music Corner entry aedfefa: rules #594 and Android #1193 passed. Adaptive course selector 2c3b616: rules #595 (47490166819) passed; Android #1195 (47490166810), job 145580839899, failed Gradle dependency resolution with HTTP 429 from Maven Central. No Android compile or lint acceptance established for this latest runtime. Native visual #55 skipped. This documentation commit triggers a fresh run without changing dependencies, build configuration or runtime.

## Physical checks (all open)
- HOME-01: normal and narrow phone, tablet; cover readable at 136/168dp.
- HOME-02: enlarged text, course cards stack below effective 280dp width; no clipping, selection retained.
- HOME-03: Solo and Pass & Play, all 2–4 seat choices; correct selected course and fixed Start action.
- HOME-04: Music Corner & sound directly reachable without expanding More options; no duplicate entry.
- HOME-05: short landscape / large text: scroll all setup, reach Start; no claim height-specific adaptation implemented.
- HOME-06: public release excludes experimental and Nearby controls; QA retains them.
- HOME-07: local record, backup and recovery warning remain accessible.
- HOME-08: return from race and audio dialog; no unintended settings or saved progress changes.

Provisional responsive thresholds: cover 136dp if width <340dp and font scale <1.3, otherwise 168dp; course effective width threshold 280dp. Confirm on real devices. Record APK identity, device, font scale, evidence and result. No physical sign-off. Preserve owner 3004 and original signing identity. Private soundtrack-equipped owner candidate remains blocked. Next POLISH-01B board presentation and scenery source audit, pending fresh Android verification.
