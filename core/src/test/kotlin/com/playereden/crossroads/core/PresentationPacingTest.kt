package com.playereden.crossroads.core

import org.junit.Assert.*
import org.junit.Test

class PresentationPacingTest {
    private fun state(route: List<String>, events: List<EncounterNote> = emptyList()): Snapshot =
        Snapshot(
            revision = 1, phase = Phase.ROLL, playerIndex = 0,
            players = listOf(Player("You", false, route.last(), route.toMutableList())),
            remainingSteps = 0, die = null, lastMessage = "", winnerIndex = null,
            turn = 1, lastEventId = events.lastOrNull()?.title, encounters = events
        )

    @Test fun cameraTracksPreviousTurnMoverNotNewActivePlayer() {
        val before = state(listOf("S", "A")).copy(
            players = listOf(
                Player("You", false, "A", mutableListOf("S", "A")),
                Player("Bot", true, "S", mutableListOf("S"))
            ), playerIndex = 0
        )
        val after = before.copy(
            players = listOf(
                Player("You", false, "B", mutableListOf("S", "A", "B")),
                Player("Bot", true, "S", mutableListOf("S"))
            ), playerIndex = 1
        )
        assertEquals(0, PresentationPacing.mover(before, after))
        assertEquals(1, PresentationPacing.mover(after,
            after.copy(players = listOf(
                after.players[0],
                Player("Bot", true, "C", mutableListOf("S", "C"))
            ))))
    }

    @Test fun movementIsTimedPerActualNodeNotTheRolledNumber() {
        val first = state(listOf("S"))
        val last = state(listOf("S", "A", "B", "C"))
        assertEquals(3, PresentationPacing.stepsMoved(first, last))
        assertEquals(3L * 360L + 500L,
            PresentationPacing.waitForMovement(first, last, PresentationSpeed.COZY))
    }

    @Test fun setbacksHaveTheSameVisibleStepCount() {
        val before = state(listOf("S", "A", "B", "C", "D"))
        val after = state(listOf("S", "A", "B"))
        assertEquals(2, PresentationPacing.stepsMoved(before, after))
    }

    @Test fun eventRevealAddsVisualTimeWithoutTouchingGameState() {
        val a = state(listOf("S", "A"))
        val event = EncounterNote(1, "You", "Friendly scarecrow", "Gained a shield", "benefit")
        val b = state(listOf("S", "A"), listOf(event))
        assertEquals(1200L, PresentationPacing.waitForMovement(a, b, PresentationSpeed.COZY))
        assertEquals(0L, PresentationPacing.waitForMovement(a, a, PresentationSpeed.COZY))
    }

    @Test fun cozyDiePreviewIsHumanReadableAndSlowsAsItSettles() {
        val cozy = PresentationSpeed.COZY
        val brisk = PresentationSpeed.BRISK

        assertEquals(12, cozy.dieFrames)
        assertEquals(1852L, cozy.diePreviewDurationMillis())
        assertEquals(8, brisk.dieFrames)
        assertEquals(680L, brisk.diePreviewDurationMillis())
        assertTrue(brisk.diePreviewDurationMillis() < cozy.diePreviewDurationMillis())
        assertTrue(cozy.diePreviewDurationMillis() > 1000L)
        for (pace in PresentationSpeed.values()) {
            val frames = (0 until pace.dieFrames).map(pace::dieFrameDelayMillis)
            assertTrue(frames.all { it > 0L })
            assertEquals(pace.diePreviewDurationMillis(), frames.sum())
            assertTrue(frames.zipWithNext().all { (a, b) -> b > a })
            assertTrue(frames.last() > frames.first() * 2L)
        }
    }

    @Test fun encounterRevealRetainsReadingWindowAfterLongMovement() {
        assertEquals(2100L, PresentationPacing.encounterRevealMillis(PresentationSpeed.COZY, 0L))
        assertEquals(1250L, PresentationPacing.encounterRevealMillis(PresentationSpeed.BRISK, 0L))
        assertEquals(4500L, PresentationPacing.encounterRevealMillis(PresentationSpeed.COZY, 3500L))
        assertEquals(1650L, PresentationPacing.encounterRevealMillis(PresentationSpeed.BRISK, 1000L))
        assertEquals(2100L, PresentationPacing.encounterRevealMillis(PresentationSpeed.COZY, -1L))
    }

    @Test fun botTurnOpeningAndWithinTurnDecisionsHaveDistinctPacing() {
        for (speed in PresentationSpeed.values()) {
            assertEquals(speed.aiBreathMillis, PresentationPacing.aiDecisionDelay(Phase.ROLL, speed))
            for (phase in listOf(Phase.ROUTE, Phase.ENCOUNTER, Phase.TARGET)) {
                val pause = PresentationPacing.aiDecisionDelay(phase, speed)
                assertEquals(if (speed == PresentationSpeed.COZY) 250L else 50L, pause)
                assertTrue(pause > 0L && pause < speed.aiBreathMillis)
            }
        }
    }

    @Test fun briskModeIsFasterButCannotChangeRoutesOrEvents() {
        val before = state(listOf("S", "A"))
        val note = EncounterNote(1, "You", "Shortcut", "Moved ahead 2 spaces", "benefit")
        val after = state(listOf("S", "A", "B", "C"), listOf(note))
        val cozy = PresentationPacing.waitForMovement(before, after, PresentationSpeed.COZY)
        val brisk = PresentationPacing.waitForMovement(before, after, PresentationSpeed.BRISK)
        assertTrue(brisk < cozy)
        assertEquals(after.players[0].traversed, listOf("S", "A", "B", "C"))
        assertEquals(listOf(note), after.encounters)
    }
}
