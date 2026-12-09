package com.playereden.crossroads.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class OriginalRouteForecastTest {
    private fun node(id: String, next: List<String>, kind: String = "path",
                     pool: String = "all") =
        BoardNode(id, "forest", kind, next, 0f, 0f, eventPool = pool)

    private val board = BoardDefinition("forecast_fixture", "START", "FINISH", listOf(
        node("START", listOf("F1"), "start"),
        node("F1", listOf("H", "S", "M", "Q", "F2", "FINISH"), "fork"),
        node("H", listOf("F2"), "event", "hazard"),
        node("S", listOf("F2"), "event", "shelter"),
        node("M", listOf("F2"), "event", "mischief"),
        node("Q", listOf("F2")),
        node("F2", listOf("E", "FINISH"), "fork"),
        node("E", listOf("FINISH"), "event", "hazard"),
        node("FINISH", emptyList(), "finish")
    ))
    private val catalogue = EventCatalogue(listOf(
        EventDefinition("hazard", listOf("forest"), 1, EventEffect("retreat", 1), listOf("hazard")),
        EventDefinition("shelter", listOf("forest"), 1, EventEffect("advance", 2), listOf("shelter")),
        EventDefinition("mischief", listOf("forest"), 1, EventEffect("prank", 1), listOf("mischief"))
    ))
    private fun atFork(roll: Int, events: EventCatalogue = catalogue): GameSession {
        val seed = (0..1000).first { Random(it).nextInt(1, 7) == roll }
        return GameSession(board, events, seed = seed).apply {
            roll()
            assertEquals(Phase.ROUTE, phase)
            assertEquals(roll - 1, remainingSteps)
        }
    }

    @Test fun forecastsAllLandingPoolsAndFinish() {
        val game = atFork(2)
        assertEquals("Hazard landing this move", game.originalRouteForecast("H"))
        assertEquals("Shelter landing this move", game.originalRouteForecast("S"))
        assertEquals("Mischief landing this move", game.originalRouteForecast("M"))
        assertEquals("Quiet landing this move", game.originalRouteForecast("Q"))
        assertEquals("Reach Finish this move", game.originalRouteForecast("FINISH"))
        assertEquals("Quiet landing this move", game.originalRouteForecast("F2"))
    }

    @Test fun stopsAtSubsequentUnresolvedCrossroads() {
        val game = atFork(3)
        assertEquals("Another crossroads this move", game.originalRouteForecast("F2"))
        assertEquals("Quiet landing this move", game.originalRouteForecast("H"))
    }

    @Test fun suppressesIneligibleEventsAndInvalidQueries() {
        val game = atFork(2, EventCatalogue(emptyList()))
        assertEquals("Quiet landing this move", game.originalRouteForecast("H"))
        assertNull(game.originalRouteForecast("E"))
        assertNull(game.originalRouteForecast("missing"))
        assertNull(GameSession(board, catalogue).originalRouteForecast("H"))
    }

    @Test fun suppressesSecondEncounterAfterBonusMovement() {
        val game = atFork(2)
        game.chooseRoute("S")
        assertEquals(Phase.ROUTE, game.phase)
        assertEquals(1, game.remainingSteps)
        assertEquals("Quiet landing this move", game.originalRouteForecast("E"))
    }

    @Test fun repeatedForecastsLeaveCheckpointAndRandomOutcomeUnchanged() {
        val game = atFork(2)
        val checkpoint = game.checkpoint("forecast-test", 1L)
        val control = GameSession.restore(board, catalogue, checkpoint)
        repeat(20) {
            game.availableRoutes().forEach { game.originalRouteForecast(it.id) }
        }
        assertEquals(checkpoint, game.checkpoint("forecast-test", 1L))
        game.chooseRoute("H")
        control.chooseRoute("H")
        assertEquals(control.snapshot(), game.snapshot())
        assertEquals(control.checkpoint("forecast-test", 1L), game.checkpoint("forecast-test", 1L))
    }
}
