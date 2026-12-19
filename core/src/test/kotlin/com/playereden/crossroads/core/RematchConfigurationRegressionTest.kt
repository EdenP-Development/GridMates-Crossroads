package com.playereden.crossroads.core

import org.junit.Assert.*
import org.junit.Test

class RematchConfigurationRegressionTest {
    private val board = BoardDefinition("rematch_fixture", "START", "FINISH", listOf(
        BoardNode("START", "forest", "start", listOf("FINISH"), 0f, 0f),
        BoardNode("FINISH", "forest", "finish", emptyList(), 1f, 0f)
    ))
    private val catalogue = EventCatalogue(emptyList())

    @Test fun soloRematchRetainsBotPolicyOverridesAndResetsProgress() {
        val game = GameSession(board, catalogue, seats = 4, seed = 12,
            humanIndices = setOf(0), botPolicy = BotPolicyVersion.GUARDIAN_V1,
            botSeatPolicies = mapOf(2 to BotPolicyVersion.LEGACY_V1))
        game.roll()
        assertEquals(Phase.FINISHED, game.phase)
        val original = game.checkpoint("original", 1L)
        val next = game.freshRematch(24)
        val fresh = next.checkpoint("rematch", 2L)
        assertEquals(original.boardId, fresh.boardId)
        assertEquals(original.contentFingerprint, fresh.contentFingerprint)
        assertEquals(original.seats, fresh.seats)
        assertEquals(original.humanIndices, fresh.humanIndices)
        assertEquals(original.botPolicy, fresh.botPolicy)
        assertEquals(original.botSeatPolicies, fresh.botSeatPolicies)
        assertEquals(original.startingSeat, fresh.startingSeat)
        assertEquals(24, fresh.seed)
        assertEquals(Phase.ROLL, next.phase)
        assertNull(next.winnerIndex)
        assertTrue(fresh.actions.isEmpty())
        assertTrue(next.snapshot().encounters.isEmpty())
        assertTrue(next.snapshot().players.all { it.position == board.start &&
            it.traversed == listOf(board.start) && !it.shield })
        assertEquals(original, game.checkpoint("original", 1L))
        assertEquals(fresh, GameSession.restore(board, catalogue, fresh).checkpoint("rematch", 2L))
    }

    @Test fun preservesSharedAndNearbyHumanSeats() {
        for (humans in listOf(setOf(0, 1), setOf(0, 1, 2, 3))) {
            val game = GameSession(board, catalogue, seats = 4, seed = 1, humanIndices = humans)
            game.roll()
            val next = game.freshRematch(2)
            assertEquals(humans, next.snapshot().players.indices.filter {
                !next.snapshot().players[it].isBot
            }.toSet())
        }
    }

    @Test fun cannotRematchUnfinishedRace() {
        val game = GameSession(board, catalogue)
        try {
            game.freshRematch(2)
            fail("Unfinished race must not rematch")
        } catch (_: IllegalArgumentException) {
            assertEquals(Phase.ROLL, game.phase)
        }
    }
}
