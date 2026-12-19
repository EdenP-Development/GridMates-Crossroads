package com.playereden.gridmates.crossroads

import androidx.compose.ui.geometry.Offset
import com.playereden.crossroads.core.Phase
import com.playereden.crossroads.core.DecisionLab

/** Shared, presentation-only labels. Never rename board IDs or saved-game data. */
internal object CrossroadsCourse {
    const val CLASSIC_ID = "woodland_woven_trail_v02"
    const val QUICK_ID = "woodland_brookside_quick_v01"
    const val LONG_ID = "woodland_cedarwood_long_v01"
    const val CONVERGENCE_ID = "woodland_woven_trail_v02_convergence_candidate_v02"
    const val REGIONAL_ID = "woodland_woven_trail_v05_varied_prototype"

    fun title(boardId: String): String = when (DecisionLab.baseId(boardId)) {
        QUICK_ID -> "Brookside Dash"
        LONG_ID -> "Cedarwood Expedition"
        REGIONAL_ID -> "Woven Trail: Regional Journey"
        CONVERGENCE_ID -> "Woven Balance Preview"
        CLASSIC_ID -> "Woven Trail"
        else -> "Woodland Crossing"
    }

    fun compactTitle(boardId: String): String =
        if (DecisionLab.baseId(boardId) == REGIONAL_ID) "Regional Journey" else title(boardId)

    fun subtitle(boardId: String): String = if (boardId.endsWith(DecisionLab.V5_SUFFIX))
        "Gameplay 2.0 · Lab v5"
    else if (boardId.endsWith(DecisionLab.V4_SUFFIX))
        "Gameplay 2.0 · Lab v4"
    else if (boardId.endsWith(DecisionLab.V3_SUFFIX))
        "Gameplay 2.0 · Lab v3"
    else if (boardId.endsWith(DecisionLab.V2_SUFFIX))
        "Gameplay 2.0 · Lab v2"
    else if (boardId.endsWith(DecisionLab.SUFFIX))
        "Gameplay 2.0 · Experimental"
    else when (boardId) {
        QUICK_ID -> "Quick race"
        LONG_ID -> "Long race"
        REGIONAL_ID -> "Experimental regional race"
        CONVERGENCE_ID -> "QA balance preview"
        CLASSIC_ID -> "Classic race"
        else -> "Woodland race"
    }

    fun resultLine(boardId: String): String {
        // A Lab v5 winner may reach Finish AFTER the first arrival.
        // Calling that winner "first across" would be factually incorrect.
        val headline = if (boardId.endsWith(DecisionLab.V5_SUFFIX))
            "Fair finish on ${title(boardId)}" else "First across ${title(boardId)}"
        val playtest = if (boardId.endsWith(DecisionLab.SUFFIX) ||
            boardId.endsWith(DecisionLab.V2_SUFFIX) ||
            boardId.endsWith(DecisionLab.V3_SUFFIX) ||
            boardId.endsWith(DecisionLab.V4_SUFFIX) ||
            boardId.endsWith(DecisionLab.V5_SUFFIX)) " · Playtest" else ""
        return headline + playtest
    }
}

/** New-match selection only. Existing checkpoints always supply their own board ID. */
internal object CrossroadsExperimentalMode {
    fun boardId(baseId: String, tactical: Boolean, fairFinish: Boolean): String =
        if (baseId == CrossroadsCourse.CONVERGENCE_ID) baseId + DecisionLab.V5_SUFFIX
        else if (!tactical) baseId
        else baseId + if (fairFinish) DecisionLab.V5_SUFFIX else DecisionLab.V4_SUFFIX
}

/**
 * Cinematic camera presets for the active, portrait game world.
 *
 * Owner QA1614: the player repeatedly pinched IN because the default
 * 1.82–2.12x view still made the woodland scenery feel too small to enjoy.
 * Bring the scenery closer automatically, without making a route choice an
 * extreme close-up. Route framing stays wider than ordinary traveling.
 *
 * Manual pinch/pan and the independent unanimated 1x Full Map are unchanged.
 * Camera affects presentation only; no dice, movement, graph or save changes.
 */
internal object CrossroadsCameraPreset {
    fun followZoom(phase: Phase, turn: Int, animated: Boolean): Float {
        if (!animated || phase == Phase.FINISHED) return 1.0f
        return when (phase) {
            Phase.ROLL -> if (turn <= 1) 2.42f else 2.52f
            Phase.ROUTE -> 2.16f // preserve context around fork exits and the route-choice dock
            Phase.ENCOUNTER -> 2.62f // enjoy the region art while reading the event card
            Phase.TARGET -> 2.48f
            Phase.FINISHED -> 1.0f
        }
    }

    /**
     * Frame the hub and the opening 60% of each authentic exit. The close
     * travel camera is intentionally unchanged. At a broad fork the player
     * gets more context instead of a large close-up of a single road.
     * The lower zoom bound preserves the illustrated pawn treatment.
     */
    data class ForkPreview(val focus: Offset, val zoom: Float)

    fun forkPreview(
        source: Offset,
        exits: List<Offset>,
        frame: BoardSceneFrame,
        viewportWidth: Float,
        viewportHeight: Float
    ): ForkPreview {
        val preset = followZoom(Phase.ROUTE, 1, true)
        if (exits.isEmpty() || viewportWidth <= 0f || viewportHeight <= 0f ||
            frame.width <= 0f || frame.height <= 0f) {
            return ForkPreview(forkAnchor(source, exits, true), preset)
        }
        val points = exits.map { source + (it - source) * .60f } + source
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val focus = Offset((minX + maxX) * .5f, (minY + maxY) * .5f)
        val spanX = (maxX - minX) * frame.width
        val spanY = (maxY - minY) * frame.height
        val fitX = if (spanX > 0f) viewportWidth * .78f / spanX else preset
        val fitY = if (spanY > 0f) viewportHeight * .32f / spanY else preset
        return ForkPreview(focus, minOf(preset, fitX, fitY).coerceAtLeast(1.65f))
    }

    /**
     * On narrow portrait screens the old cinematic preset crops almost all
     * adjacent scenery. Keep its close detail on wider displays, but cap
     * normal follow zoom using the actual viewport aspect ratio.
     * Manual zoom and the Full Map are independent.
     */
    fun portraitContextZoom(preset: Float, width: Float, height: Float): Float {
        if (preset <= 1f || !width.isFinite() || !height.isFinite() ||
            width <= 0f || height <= 0f) return preset
        val aspect = width / height
        val blend = ((aspect - .44f) / .26f).coerceIn(0f, 1f)
        // QA1734 owner review: normal live framing must show the route, not magnify scenery.
        val cap = 1.15f + (minOf(preset, 1.65f) - 1.15f).coerceAtLeast(0f) * blend
        return minOf(preset, cap)
    }

    /** Manual exploration may bring either world edge into the usable area,
     * instead of trapping it beneath the fixed HUD or bottom action dock. */
    fun boundManualVertical(desired: Float, height: Float, worldTop: Float,
        worldBottom: Float, zoom: Float, topOverlay: Float, bottomOverlay: Float,
        immersive: Boolean): Float {
        val ordinary = com.playereden.crossroads.core.CameraGeometry.boundTranslation(
            desired, height, worldTop, worldBottom, zoom)
        if (!immersive || height <= 0f || worldBottom <= worldTop ||
            !topOverlay.isFinite() || !bottomOverlay.isFinite() ||
            topOverlay < 0f || bottomOverlay < 0f ||
            topOverlay + bottomOverlay >= height * .90f) return ordinary
        val center = height * .5f
        val min = height - bottomOverlay - (center + (worldBottom - center) * zoom)
        val max = topOverlay - (center + (worldTop - center) * zoom)
        return if (min <= max) desired.coerceIn(min, max) else (min + max) * .5f
    }

    // Centre of the decision's visible area between HUD and route dock.
    const val FORK_PREVIEW_HEIGHT = .36f

    /** Keep the piece above the context dock, not at the viewport's covered midpoint. */
    fun focusHeightFraction(phase: Phase, immersive: Boolean): Float =
        if (!immersive) 0.50f else when (phase) {
            Phase.ENCOUNTER -> 0.38f
            Phase.ROUTE -> 0.30f // keep the junction above the tall route-choice sheet
            Phase.TARGET -> 0.40f
            else -> 0.43f
        }

    /** Measured HUD/dock insets are screen pixels, not board coordinates.
     * Fall back to the existing preset before layout or when overlays collide. */
    fun visibleFocusY(height: Float, top: Float, bottom: Float, fallback: Float): Float {
        if (!height.isFinite() || height <= 0f || !top.isFinite() || !bottom.isFinite() ||
            top <= 0f || bottom <= 0f || top + bottom >= height * .90f)
            return height * fallback
        return (top + height - bottom) * .5f
    }

    /** Keep an actual painted pawn inside a safe interval after ordinary bounds.
     * Only used for automatic following, never manual pan or full map. */
    fun revealPawn(translation: Float, pawnScreen: Float, low: Float, high: Float): Float {
        if (!translation.isFinite() || !pawnScreen.isFinite() ||
            !low.isFinite() || !high.isFinite() || low > high) return translation
        return translation + (pawnScreen.coerceIn(low, high) - pawnScreen)
    }

    /** Focus the actual fork first; leave just enough room to preview exits. */
    fun forkAnchor(
        source: Offset,
        exits: List<Offset>,
        immersive: Boolean
    ): Offset {
        if (exits.isEmpty()) return source
        val mean = Offset(exits.map { it.x }.average().toFloat(),
            exits.map { it.y }.average().toFloat())
        val originWeight = if (immersive) 0.79f else 1f / (exits.size + 1f)
        return source * originWeight + mean * (1f - originWeight)
    }

    /**
     * The bottom dock covers part of the world. When a player reaches Start
     * or Finish, let the world extend UNDER that dock instead of clamping the
     * player behind it. No board coordinate or movement is changed.
     */
    fun boundFollowVertical(
        desired: Float,
        viewportHeight: Float,
        worldTop: Float,
        worldBottom: Float,
        zoom: Float,
        phase: Phase,
        immersive: Boolean
    ): Float {
        if (!immersive || viewportHeight <= 0f || zoom <= 1f) {
            return com.playereden.crossroads.core.CameraGeometry.boundTranslation(
                desired, viewportHeight, worldTop, worldBottom, zoom
            )
        }
        val center = viewportHeight * 0.5f
        val scaledTop = center + (worldTop - center) * zoom
        val scaledBottom = center + (worldBottom - center) * zoom
        val safeTop = viewportHeight * 0.18f
        val safeBottom = viewportHeight * when (phase) {
            Phase.ENCOUNTER -> 0.65f
            Phase.TARGET -> 0.63f
            else -> 0.80f
        }
        val min = safeBottom - scaledBottom
        val max = safeTop - scaledTop
        return if (min <= max) desired.coerceIn(min, max)
            else (min + max) * 0.5f
    }

    /**
     * Trails, traveler pawns and node art must grow WITH the bigger painted
     * world. Otherwise increasing the backing scene size spreads nodes out
     * while leaving their symbols and wooden roads unnaturally thin.
     * Full Map continues to render its original 1x compact graphic.
     */
    fun trailScale(immersive: Boolean): Float =
        if (immersive) 1.58f * BoardWorldViewport.LIVE_ART_SCALE else 1f
    fun tokenScale(immersive: Boolean): Float =
        if (immersive) 1.91f * BoardWorldViewport.LIVE_ART_SCALE else 1f
    fun markerScale(immersive: Boolean): Float =
        if (immersive) 1.55f * BoardWorldViewport.LIVE_ART_SCALE else 1f
}

/**
 * Original tabletop seating arrangement. Use the *same* offsets in hit-testing
 * and rendering so clustered pieces stay individually identifiable/tappable.
 * Coordinates are pixels in the untransformed board canvas.
 */
internal object CrossroadsPiecePlacement {
    /** Move the entire display cluster inward together, preserving seat spacing.
     * Never modifies authored nodes, movement history, or route hit targets. */
    fun edgeShift(anchor: Offset, count: Int, scale: Float, width: Float, height: Float): Offset {
        if (width <= 0f || height <= 0f || count !in 1..4 || scale <= 0f) return Offset.Zero
        val offsets = (0 until count).map { offset(it, count, scale) }
        val margin = 24f * scale
        fun shift(origin: Float, minOffset: Float, maxOffset: Float, extent: Float): Float {
            val low = margin - minOffset
            val high = extent - margin - maxOffset
            return if (low <= high) origin.coerceIn(low, high) - origin else 0f
        }
        return Offset(
            shift(anchor.x, offsets.minOf { it.x }, offsets.maxOf { it.x }, width),
            shift(anchor.y, offsets.minOf { it.y }, offsets.maxOf { it.y }, height)
        )
    }

    fun offset(rank: Int, count: Int, scale: Float): Offset {
        require(count in 1..4 && rank in 0 until count)
        val spread = 20f * scale
        val lift = -17f * scale
        return when (count) {
            1 -> Offset(0f, -14f * scale)
            2 -> Offset(if (rank == 0) -spread else spread, lift)
            3 -> when (rank) {
                0 -> Offset(-spread, lift)
                1 -> Offset(spread, lift)
                else -> Offset(0f, lift - 34f * scale)
            }
            else -> Offset(
                if (rank % 2 == 0) -spread else spread,
                if (rank < 2) lift else lift - 37f * scale
            )
        }
    }
}
