package com.playereden.gridmates.crossroads

import org.junit.Assert.*
import org.junit.Test

class ResultsPerspectiveTest {
    @Test fun localVictoryDoesNotDependOnDisplayName() {
        assertEquals("You won the race!", CrossroadsFinishCopy.perspectiveHeadline("Player 2", true))
        assertEquals("You won the race!", CrossroadsFinishCopy.perspectiveHeadline("You", true))
    }

    @Test fun defeatAndSharedDeviceNameActualWinner() {
        assertEquals("AI 1 wins!", CrossroadsFinishCopy.perspectiveHeadline("AI 1", false))
        assertEquals("Player 2 wins!", CrossroadsFinishCopy.perspectiveHeadline("Player 2", null))
    }

    @Test fun eachPerspectiveHasDistinctEncouragement() {
        assertEquals(3, listOf(true, false, null).map(CrossroadsFinishCopy::perspectiveMessage).toSet().size)
    }
}
