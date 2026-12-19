# Crossroads — Visual redevelopment V2
Owner authorization: December 14, 2026. Commercial presentation rejected after QA2342 review; technical baseline preserved. This is a product-level redesign, not a checklist of minor padding changes.

## Commander's intent
A cozy illustrated woodland racing board game with its own recognizable GridMates identity. Real board first: paths, pieces, dice and encounter cards are physical-looking elements of one coherent world. Target commercial mobile quality, not imitation of another game's protected assets. No new gameplay scope, accounts, network, economy, engine migration or signing unless separately justified and authorized.

## Competitive review protocol
Inspect actual mobile screenshots and official product listings for Everdell, Root, Talisman Digital Edition and at least one simpler portrait-native casual board game. Compare home, gameplay, decision overlays, game pieces, typography, visual hierarchy, texture, feedback and legibility at matching phone size. Record links and concrete observations; references are not source assets. No unsupported parity claims.

## Design contract (proposed, subject to owner review)
- Original hand-painted storybook woodland; warm natural light, grounded props, varied terrain and coherent palette. Avoid isolated stickers on blank flat green terrain.
- Map authored as a composed scene around exact immutable graph coordinates, not image-generated playable paths. Runtime graph remains authoritative. Clear negative space at junctions and event spaces. Use layered terrain, scenery, trails, tokens and overlays; never bake interactive labels or hit targets into illustration.
- Portrait-first, board occupies primary area; contextual action dock, small player pieces, readable risk/choice cards, expandable secondary info. Landscape and large fonts remain usable. No fixed-height text clipping, decorative controls that do nothing, or excessive permanent chrome.
- Family art direction: animals, imaginative creatures, objects or anonymous characters rather than identifiable humans. Distinct seat color plus shape/number for accessible recognition.
- Consistent illustrated material system: walnut, muted brass, ivory parchment, deep evergreen; one typography hierarchy, icon family, lighting direction, contact shadows and interaction language. Don't solve all surfaces with identical boxes.
- Use existing original approved assets when compatible; new art follows hub ARTWORK_PIPELINE.md with master/runtime separation, manifests, independent checksums and visual approval. No competitor assets in runtime.
- Motion is brief, purposeful, reduced-motion compatible; no delay to authoritative actions. Preserve existing audio and settings.

## Work sequence
V2-01 competitive screenshot audit + concrete quality rubric.
V2-02 one coherent visual concept sheet (home, live board, encounter) and component spec; owner selects direction before large asset generation.
V2-03 one vertical slice: Brookside Dash fully composed terrain with actual route graph, recognizable landmarks and pieces; prove rendering/hit testing, device layout and frame performance.
V2-04 reusable player piece, dice, route and event art kit.
V2-05 home/course selection and V2-06 gameplay HUD implementation.
V2-07 encounter/route/results treatment and V2-08 motion/atmosphere.
V2-09 extend approved slice to Woven and Cedarwood, optimize and run real native QA.
V2-10 compare actual runtime screenshots side by side against rubric; owner aesthetic approval, physical play, save upgrade and signing remain separate gates.

## Quality rubric (no percentage theatre)
For each category mark not demonstrated / needs revision / accepted with exact runtime screenshot evidence: coherent scene composition; original visual identity; readable routes and pieces; game-like interface; consistent illustrated assets; clear decisions; touch/large-font fit; smooth motion and responsiveness; complete race loop. No numerical average overrides an unacceptable category. Concept renders never substitute for native screenshots. Technical CI required but not sufficient.
## Architecture decision
Retain Compose/Canvas for first vertical slice. Measure real device frame behavior, asset memory, scaling, hit accuracy and maintainability; compare dedicated rendering options only if concrete deficiencies persist. Do not port functioning engine/saves speculatively.
