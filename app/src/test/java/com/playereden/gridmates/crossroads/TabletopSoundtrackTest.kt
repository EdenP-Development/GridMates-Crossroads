package com.playereden.gridmates.crossroads

import org.junit.Assert.*
import org.junit.Test

class TabletopSoundtrackTest {
    @Test fun catalogHasSixUniqueStableIdentifiersAndAssets() {
        val tracks = TabletopSoundtrack.tracks
        assertEquals(6, tracks.size)
        assertEquals((1..6).map { "tabletop-0" + it }.toSet(), tracks.map { it.id }.toSet())
        assertEquals(6, tracks.map { it.filename }.toSet().size)
        assertTrue(tracks.all { it.filename.endsWith(".m4a") })
        assertEquals("tabletop-05", TabletopSoundtrack.defaultTrack.id)
    }

    @Test fun rotationVisitsEveryTrackOnceThenWraps() {
        var track = TabletopSoundtrack.defaultTrack
        val visited = mutableSetOf<String>()
        repeat(6) {
            assertTrue(visited.add(track.id))
            track = TabletopSoundtrack.next(track.id)
        }
        assertEquals(TabletopSoundtrack.defaultTrack, track)
    }

    @Test fun invalidSelectionRecoversToDefault() {
        assertEquals(TabletopSoundtrack.defaultTrack, TabletopSoundtrack.resolve(null))
        assertEquals(TabletopSoundtrack.defaultTrack, TabletopSoundtrack.resolve("unknown"))
        assertEquals(TabletopSoundtrack.defaultTrack, TabletopSoundtrack.next("unknown"))
        TabletopSoundtrack.tracks.forEach { assertEquals(it, TabletopSoundtrack.resolve(it.id)) }
    }

    @Test fun savedModeRestoresSafely() {
        SoundtrackMode.values().forEach { assertEquals(it, SoundtrackMode.restore(it.name)) }
        assertEquals(SoundtrackMode.SEQUENTIAL, SoundtrackMode.restore(null))
        assertEquals(SoundtrackMode.SEQUENTIAL, SoundtrackMode.restore("future-mode"))
    }

    @Test fun repeatKeepsSelectedTrack() {
        val rotation = SoundtrackRotation(kotlin.random.Random(42))
        TabletopSoundtrack.tracks.forEach { track ->
            repeat(12) { assertEquals(track, rotation.next(track.id, SoundtrackMode.REPEAT_ONE)) }
        }
    }

    @Test fun shuffleCoversAllTracksBeforeFirstCycleEndsAndNeverRepeatsImmediately() {
        repeat(100) { seed ->
            val rotation = SoundtrackRotation(kotlin.random.Random(seed))
            var current = TabletopSoundtrack.defaultTrack
            val visited = mutableSetOf(current.id)
            repeat(5) {
                val next = rotation.next(current.id, SoundtrackMode.SHUFFLE)
                assertTrue(visited.add(next.id))
                current = next
            }
            assertEquals(6, visited.size)
            repeat(60) {
                val next = rotation.next(current.id, SoundtrackMode.SHUFFLE)
                assertNotEquals(current.id, next.id)
                current = next
            }
        }
    }

    @Test fun resetStartsNewShuffleCycleFromManualSelection() {
        val rotation = SoundtrackRotation(kotlin.random.Random(7))
        rotation.next(TabletopSoundtrack.defaultTrack.id, SoundtrackMode.SHUFFLE)
        rotation.reset()
        var current = TabletopSoundtrack.resolve("tabletop-03")
        val visited = mutableSetOf(current.id)
        repeat(5) {
            current = rotation.next(current.id, SoundtrackMode.SHUFFLE)
            assertTrue(visited.add(current.id))
        }
        assertEquals(6, visited.size)
    }
}
