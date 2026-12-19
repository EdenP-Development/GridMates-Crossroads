package com.playereden.gridmates.crossroads

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class TabletopWaveTest {
    @Test fun everyCueIsBoundedDeterministicNonSilentPcm() {
        for (cue in TabletopCue.values()) {
            val a = TabletopWave.pcm(cue)
            assertEquals(22050 * cue.durationMs / 1000, a.size)
            assertArrayEquals(a, TabletopWave.pcm(cue))
            assertTrue(a.any { it.toInt() != 0 })
            assertTrue(a.all { kotlin.math.abs(it.toInt()) < 20000 })
            assertEquals(0, a.first().toInt())
            assertEquals(0, a.last().toInt())
            assertTrue(a.maxOf { kotlin.math.abs(it.toInt()) } < 19000)
            assertTrue(a.size < 22050)
        }
    }

    @Test fun generatedWaveHasCorrectPcmHeaderAndLength() {
        for (cue in TabletopCue.values()) {
            val bytes = TabletopWave.wav(cue)
            val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals("RIFF", String(bytes, 0, 4))
            assertEquals(bytes.size - 8, b.getInt(4))
            assertEquals("WAVEfmt ", String(bytes, 8, 8))
            assertEquals(16, b.getInt(16))
            assertEquals(1, b.getShort(20).toInt())
            assertEquals(1, b.getShort(22).toInt())
            assertEquals(22050, b.getInt(24))
            assertEquals(16, b.getShort(34).toInt())
            assertEquals("data", String(bytes, 36, 4))
            assertEquals(bytes.size - 44, b.getInt(40))
        }
    }
    @Test fun woodlandScoreIsDeterministicBoundedAndHasQuietLoopBoundary() {
        val score = WoodlandMusic.pcm()
        assertEquals(WoodlandMusic.RATE * WoodlandMusic.SECONDS, score.size)
        assertArrayEquals(score, WoodlandMusic.pcm())
        assertTrue(score.any { it.toInt() != 0 })
        assertTrue(score.all { kotlin.math.abs(it.toInt()) < 16000 })
        assertEquals(0, score.first().toInt())
        assertEquals(0, score.last().toInt())
        assertEquals(44 + score.size * 2, TabletopWave.wav(score).size)
    }
}
