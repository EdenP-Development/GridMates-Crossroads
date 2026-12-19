# Current release evidence — December 14, 2026

Supersedes older source-only status below; historical restrictions remain unless explicitly superseded by owner authorization.

- Integrated CI source 28fc7e2e138a0f77d091edc88e3142a727299d95, PR merge checkout dd7389a61dd37a7a82d936d1b62d35b997f2e581. Rules #634 and Android #1266 passed; QA2266 artifact 16791584145; release evidence 16792791578. QA package is not an upgrade for owner3004.
- Six soundtrack files verified in compiled APKs; current transfer recipe reconstructs the pinned archive from 19 repository segments. Earlier source-only documentation does not describe this current CI. Confirm repository/artifact visibility and owner-approved distribution entitlement before further distribution; technical import approval is not commercial rights proof.
- Upstream license supplement and embedded notices passed APK byte verification. Remaining rights review: exact module-specific notices, soundtrack creation dates/plan entitlement and any input/remix rights, other packaged asset register and storefront art. No blanket clearance.
- Permanent signing remains manual-only on exact reviewed release branch, with isolated build/sign jobs and pinned original certificate. Available connector cannot dispatch or verify environment settings; do not bypass protection. Owner approval and exact version floor verification required.
- No permanent candidate signed, installed or accepted in this checkpoint. Retain original owner3004 and QA2266.

# BETA-AUDIO-02.06C — Owner build acceptance

Status: Android source QA and rules/design CI passed; full soundtrack packaging, owner signing and physical acceptance NOT confirmed.

## Baselines
- Runtime starting point: 4948e5d0cbd14cd6932db58c7ad0696ee7a99d9c.
- Previous signed owner build: 3004; preserve it and its original signing identity.
- Audio development branch: feature/beta-audio-02-runtime-soundtrack.
- Public QA trigger checkpoint: fe8c4b6312e19ff2636fd70d3211e65f2eaf5fad.
- Recovery documentation checkpoint: f83b7398add35834d3be3092b61aa3d0cfcc3246 (separate history; do not reset runtime to it).

## Evidence (2026-12-03)
Original private runtime ZIP recovered; 13548650 bytes; SHA-256 e8f5c886cedb81881d23a4a8075ed33aa803ff9be77ffa2d58bc276099875fcd. ZIP CRC and six pinned member hashes independently checked. Locally executed the APK checker logic with actual production audio in ZIP fixtures: valid accepted; missing, duplicate, extra, compressed, modified and empty soundtrack rejected (7/7). These are not compiled APKs. No Gradle or Android SDK available in current local execution environment. GitHub status and PR-workflow queries for fe8c4b6 returned empty; push workflow status not established by those results.

## Source QA
Use the existing Android QA workflow or configured JDK 17, Gradle 8.11.1, Android SDK 35 environment. Run core tests, Android debug unit tests, lint, and debug assembly without private assets. For unsigned release source-only validation add -PcrossroadsSourceValidationOnly=true. Never sign or distribute source-only artifacts as owner candidates. No private audio in public workflow artifacts.

## Private owner build
Use a controlled private workspace; do not put archives or keys in the public clone, logs, caches or public artifacts. Recover the original ZIP from the existing owner-only archive (private locators omitted). Supply its absolute local path using -PcrossroadsSoundtrackZip=<path> and a uniquely allocated versionCode greater than 3004. Do not enable source-validation mode. Run :core:test :app:testDebugUnitTest :app:lintRelease :app:assembleRelease with these properties. Run python3 tools/check_soundtrack_apk.py app/build/outputs/apk/release/app-release-unsigned.apk. Verify package com.playereden.gridmates.crossroads, label Crossroads, offline permissions, and unsigned identity. Sign only through an approved private environment using the existing owner certificate (SHA-256 e13d5b336c01a7ca4f29e83072ac304adc3a4233cf484b43268a88aec3f28914); do not create a replacement key. Check signed APK alignment, identity, version and six assets again; retain a checksum receipt privately. Existing public owner workflow is intentionally blocked on audio branch pending an approved private route. No public upload or merge authorization.

## Acceptance
Install over 3004 without uninstalling; verify in-progress and completed matches, settings, all six tracks offline, focus interruption, foreground/background, manual pause, volume, shuffle, repeat and track selection. Check dice, movement, encounters, junction and finish sound cues on phone/tablet. Review rights and publication readiness separately. Keep engagement and presentation audits after integrated acceptance.

## Source acceptance checkpoint — 2026-12-03
- Draft PR #126, source head 3b31033a8c660014b3a7d597ae4ad969abf12938; Android QA run 47073007989 (#1130) passed, including core and Android unit tests, debug lint, debug APK, unsigned release source-only validation and QA identity verification.
- Tested merge revision: babfbf288f4f16b0243d262506d8bac6deb8f361. QA 2130 artifact 15701704427, 20381070 bytes (archive), separate .qa package, no production soundtrack. Not an upgrade for owner build 3004.
- Rules/design run 47073008168 (#546) passed on retry after dependency-resolution failure. Native visual workflow skipped.
- The earlier fixture and archive verification claims are historical records; retain actual private byte-level evidence independently before owner signing. Do not infer soundtrack-equipped APK acceptance from source-only CI.
- Keep PR draft; no merge, signing or distribution authorization. Next: private archive import, exact APK verification, original certificate signing, install-over and device acceptance.
