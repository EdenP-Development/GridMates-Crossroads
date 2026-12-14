package com.playereden.gridmates.crossroads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossroadsPlaybackGateTest {
    @Test fun allBooleanCombinationsRequireEveryPermission() {
        for (foreground in listOf(false, true))
            for (focused in listOf(false, true))
                for (paused in listOf(false, true))
                    for (volume in listOf(0f, .35f, 1f)) {
                        val expected = foreground && focused && !paused && volume > 0f
                        assertEquals("foreground=$foreground focused=$focused paused=$paused volume=$volume",
                            expected, CrossroadsPlaybackGate.mayPlay(foreground, focused, volume, paused))
                    }
    }

    @Test fun silentStartupThenEligiblePlayback() {
        assertFalse(CrossroadsPlaybackGate.mayPlay(false, false, .35f, false))
        assertFalse(CrossroadsPlaybackGate.mayPlay(true, false, .35f, false))
        assertTrue(CrossroadsPlaybackGate.mayPlay(true, true, .35f, false))
    }

    @Test fun playbackIntentRevokedWithoutDependingOnDecoderState() {
        assertTrue(CrossroadsPlaybackGate.mayPlay(true, true, .35f, false))
        assertFalse(CrossroadsPlaybackGate.mayPlay(false, true, .35f, false))
        assertFalse(CrossroadsPlaybackGate.mayPlay(true, false, .35f, false))
        assertFalse(CrossroadsPlaybackGate.mayPlay(true, true, 0f, false))
        assertFalse(CrossroadsPlaybackGate.mayPlay(true, true, .35f, true))
        assertTrue(CrossroadsPlaybackGate.mayPlay(true, true, .35f, false))
    }
}
