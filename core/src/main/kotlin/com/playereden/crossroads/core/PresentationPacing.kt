package com.playereden.crossroads.core

/**
 * UI timing only: a pace setting never changes dice, route choices,
 * encounter weights, winners, or game state.
 */
enum class PresentationSpeed(
    val stepMillis: Int,
    val landingMillis: Int,
    val encounterMillis: Int,
    val aiBreathMillis: Long,
    val dieFrameMillis: Long,
    val dieFrames: Int
) {
    // Original preview was 450 ms (Cozy) and 100 ms (Brisk), too fast
    // for someone to perceive a satisfying roll on an actual phone.
    COZY(360, 500, 1200, 650L, 70L, 12),
    BRISK(95, 80, 110, 90L, 50L, 8);

    /**
     * A die starts briskly and visibly settles rather than flashing every
     * frame at a constant rate. Total preview: Cozy 1852ms, Brisk 680ms.
     * UI timing only; neither value nor delay touches GameSession's PRNG.
     */
    fun dieFrameDelayMillis(frame: Int): Long {
        require(frame in 0 until dieFrames)
        return dieFrameMillis + 2L * frame * frame
    }

    fun diePreviewDurationMillis(): Long =
        (0 until dieFrames).sumOf(::dieFrameDelayMillis)
}

/** Shared timing math keeps the animated board and turn gating in sync. */
object PresentationPacing {
    /** Nonblocking reveal lifetime, including a reading window after travel. */
    fun encounterRevealMillis(speed: PresentationSpeed, transitionMillis: Long): Long {
        val normal = if (speed == PresentationSpeed.COZY) 2100L else 1250L
        val afterTravel = if (speed == PresentationSpeed.COZY) 1000L else 650L
        return maxOf(normal, transitionMillis.coerceAtLeast(0L) + afterTravel)
    }

    /** Keep turn-opening anticipation; shorten only within-turn bot decisions. */
    fun aiDecisionDelay(phase: Phase, speed: PresentationSpeed): Long =
        when (phase) {
            Phase.ROUTE, Phase.ENCOUNTER, Phase.TARGET ->
                if (speed == PresentationSpeed.COZY) 250L else 50L
            else -> speed.aiBreathMillis
        }

    /** Keep the camera on the person who just moved, even if their turn ended. */
    fun mover(before: Snapshot, after: Snapshot): Int =
        before.players.indices.maxByOrNull { index ->
            MoveTrail.steps(before.players[index].traversed,
                after.players[index].traversed).size
        }?.takeIf { index ->
            before.players[index].traversed != after.players[index].traversed
        } ?: before.playerIndex

    fun stepsMoved(before: Snapshot, after: Snapshot): Int =
        before.players.indices.maxOfOrNull { index ->
            MoveTrail.steps(before.players[index].traversed, after.players[index].traversed).size
        } ?: 0

    fun waitForMovement(before: Snapshot, after: Snapshot, speed: PresentationSpeed): Long {
        val count = stepsMoved(before, after)
        val newEncounter = before.encounters.lastOrNull() != after.encounters.lastOrNull()
        val movement = count.toLong() * speed.stepMillis
        val landing = if (count > 0) speed.landingMillis.toLong() else 0L
        val reveal = if (newEncounter) speed.encounterMillis.toLong() else 0L
        return movement + landing + reveal
    }
}
