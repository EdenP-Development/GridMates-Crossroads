package com.playereden.crossroads.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class EncounterConsequencePresentationTest {
    private val board = BoardDefinition("consequence_fixture", "START", "FINISH",
        listOf(
            BoardNode("START", "forest", "start", listOf("E"), 0f, 0f),
            BoardNode("E", "forest", "event", listOf("FINISH"), 1f, 0f, eventPool = "hazard"),
            BoardNode("FINISH", "forest", "finish", emptyList(), 2f, 0f)
        ))
    private val seed = (0..1000).first { Random(it).nextInt(1, 7) == 1 }
    private fun catalogue(type: String) = EventCatalogue(listOf(
        EventDefinition("fixture", listOf("forest"), 1, EventEffect(type, 2),
            listOf("hazard"), "Fixture encounter")
    ))

    @Test fun hazardUsesActualSetbackAndRetainsHistoricalSnapshot() {
        val events = catalogue("retreat")
        val game = GameSession(board, events, seed = seed)
        game.roll()
        val state = game.snapshot()
        val note = state.encounters.last()
        assertEquals("START", state.players[0].position)
        assertEquals("Moved back 2 spaces", note.outcome)
        assertEquals("Moved back 1 space", game.presentedEncounter(note).outcome)
        assertTrue(game.presentedNarrative(state).endsWith("Moved back 1 space."))
        val checkpoint = game.checkpoint("hazard-presentation", 1L)
        val restored = GameSession.restore(board, events, checkpoint)
        assertEquals(checkpoint, restored.checkpoint("hazard-presentation", 1L))
        assertEquals(game.presentedEncounter(note), restored.presentedEncounter(note))
        assertEquals(game.presentedNarrative(state), restored.presentedNarrative(restored.snapshot()))
    }

    @Test fun bonusIsNotClaimedAsActualDistanceWhenFinishIsCloser() {
        val events = catalogue("advance")
        val game = GameSession(board, events, seed = seed)
        game.roll()
        val state = game.snapshot()
        assertEquals(Phase.FINISHED, state.phase)
        assertEquals("FINISH", state.players[0].position)
        val note = state.encounters.last()
        assertEquals("Moved ahead 2 spaces", note.outcome)
        assertEquals("Bonus movement: +2 spaces", game.presentedEncounter(note).outcome)
        assertEquals(state.lastMessage, game.presentedNarrative(state))
    }
}
