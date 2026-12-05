package com.playereden.crossroads.core

import org.junit.Assert.*
import org.junit.Test

class TargetConsequenceTest {
    // Every first roll lands on a deterministic prank or shield space.
    // No private state mutation, reflection, or dependence on production boards.
    private fun board(shieldFirst: Boolean = false) = BoardDefinition(
        "target_fixture", "START", "FINISH",
        (0..13).map { i ->
            val id = when (i) { 0 -> "START"; 13 -> "FINISH"; else -> "N$i" }
            val next = when (i) { 13 -> emptyList(); 12 -> listOf("FINISH"); else -> listOf("N${i+1}") }
            BoardNode(id, "forest", if (i == 0) "start" else if (i == 13) "finish" else "event",
                next, 0f, 0f, eventPool = if (shieldFirst && i == 1) "shelter" else "mischief")
        }
    )
    private val events = EventCatalogue(listOf(
        EventDefinition("prank", listOf("forest"), 1, EventEffect("prank", 2), listOf("mischief")),
        EventDefinition("shield", listOf("forest"), 1, EventEffect("shield", 0), listOf("shelter"))
    ))
    private fun game(seed: Int, shieldFirst: Boolean = false) =
        GameSession(board(shieldFirst), events, seats = 3, seed = seed, humanIndices = setOf(0,1,2))

    @Test fun startAndInvalidTargets() {
        val g = game(1)
        assertNull(g.targetConsequence(1))
        g.roll()
        assertEquals(Phase.TARGET, g.phase)
        assertEquals("Already at Start", g.targetConsequence(1))
        assertNull(g.targetConsequence(0))
        assertNull(g.targetConsequence(-1))
        assertNull(g.targetConsequence(3))
        g.chooseTarget(1)
        assertEquals("START", g.snapshot().players[1].position)
        assertNull(g.targetConsequence(1))
    }

    private fun pendingAgainstFirstSeat(firstRoll: Int, shieldFirst: Boolean = false): GameSession {
        for (seed in 0..1000) {
            val g = game(seed, shieldFirst)
            g.roll()
            if (g.lastPresentedRoll != firstRoll) continue
            if (g.phase == Phase.TARGET) g.chooseTarget(2)
            if (g.phase != Phase.ROLL || g.currentIndex != 1) continue
            g.roll()
            if (g.phase == Phase.TARGET) return g
        }
        error("No deterministic fixture found")
    }

    @Test fun partialSetbackMatchesActualMovement() {
        val g = pendingAgainstFirstSeat(1)
        assertEquals("Back 1 space", g.targetConsequence(0))
        g.chooseTarget(0)
        assertEquals("START", g.snapshot().players[0].position)
    }

    @Test fun fullSetbackMatchesActualMovement() {
        val g = pendingAgainstFirstSeat(4)
        assertEquals("Back 2 spaces", g.targetConsequence(0))
        g.chooseTarget(0)
        assertEquals("N2", g.snapshot().players[0].position)
    }

    @Test fun shieldRemovedWithoutMovement() {
        val g = pendingAgainstFirstSeat(1, shieldFirst = true)
        assertTrue(g.snapshot().players[0].shield)
        assertEquals("Remove shield", g.targetConsequence(0))
        g.chooseTarget(0)
        assertFalse(g.snapshot().players[0].shield)
        assertEquals("N1", g.snapshot().players[0].position)
    }

    @Test fun correctedPresentationPreservesHistoricalReplayText() {
        val g = pendingAgainstFirstSeat(1)
        g.chooseTarget(0)
        val snapshot = g.snapshot()
        val note = snapshot.encounters.last()
        assertTrue(note.outcome.endsWith("back 2!"))
        assertTrue(g.presentedEncounter(note).outcome.endsWith("back 1 space!"))
        assertEquals(g.presentedEncounter(note).outcome, g.presentedNarrative(snapshot))
        val checkpoint = g.checkpoint("corrected-narrative", 1L)
        val restored = GameSession.restore(board(), events, checkpoint)
        assertEquals(checkpoint, restored.checkpoint("corrected-narrative", 1L))
        assertEquals(g.presentedEncounter(note), restored.presentedEncounter(note))
        assertEquals(g.presentedNarrative(snapshot), restored.presentedNarrative(restored.snapshot()))
    }

    @Test fun startBoundaryPresentationReportsNoMovement() {
        val g = game(1)
        g.roll()
        g.chooseTarget(1)
        val snapshot = g.snapshot()
        assertTrue(g.presentedEncounter(snapshot.encounters.last()).outcome.endsWith("already at Start."))
    }

    @Test fun previewsPreserveCheckpointAndReplay() {
        val g = pendingAgainstFirstSeat(4)
        val before = g.checkpoint("target-preview", 1L)
        val control = GameSession.restore(board(), events, before)
        repeat(20) { g.availableTargets().forEach { g.targetConsequence(it) } }
        assertEquals(before, g.checkpoint("target-preview", 1L))
        g.chooseTarget(0)
        control.chooseTarget(0)
        assertEquals(control.checkpoint("target-preview", 1L), g.checkpoint("target-preview", 1L))
        g.roll()
        control.roll()
        assertEquals(control.snapshot(), g.snapshot())
    }
}
