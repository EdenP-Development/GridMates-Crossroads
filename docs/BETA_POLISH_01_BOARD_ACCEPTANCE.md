# BETA-POLISH-01B.1 — Board presentation audit

Home source baseline 4e14bd14aa05ea6faa046b85adab2376dbc14776: rules #596 (47495726342) and Android #1196 (47495726343) passed; native #56 skipped. Home physical acceptance remains open.

## Source findings
MainActivity.kt BoardCanvas draws backdrop/overhead artwork, groundcover, region labels, graph edges, earthen junction hubs, node markers and then player pieces. Other gameplay overlays occur between markers and pawns. The tabletop rim is outside the world camera transform. Groundcover and backdrop are below navigable routes; this does not independently prove bridge visibility or actual visual contrast. Node radii have zoom-aware screen minimums limited by nearest authored spacing. Dense courses (100+ nodes) use reduced nominal plain/event radii. Illustrated and fallback markers share graph centers. Clustered pawns use animated displayed coordinates for placement. No redesign or graph changes justified by source inspection alone.

## Physical checks (all OPEN)
- BOARD-01: all three public courses, storybook default; route continuous and readable across scenery.
- BOARD-02: river crossings and bridge visibility; check road layers do not hide bridge details.
- BOARD-03: forks and event symbols identifiable in follow and overview cameras; verify actual tap targets.
- BOARD-04: dense Long course, zoomed out and zoomed in; adjacent markers remain distinguishable.
- BOARD-05: 2–4 clustered pawns, active player and seat numbers readable, arrival animation clear.
- BOARD-06: manual pan/zoom, map inspection and return; stable frame and no obscured action.
- BOARD-07: missing optional artwork fallback in QA; no missing gameplay markers.
- BOARD-08: phone and tablet, sustained Long race; observe frame pacing and memory, record device and actual measurements where available.

Record exact APK identity, course, camera/zoom, display size, screenshot and observed result. Do not use compile success as visual proof. Next POLISH-01B.2 inspect actual bridge and terrain rendering paths, especially differences between Storybook and QA-only overhead. Preserve owner build 3004, original graph, saves, public feature boundaries and signing identity. No physical or publication approval.
