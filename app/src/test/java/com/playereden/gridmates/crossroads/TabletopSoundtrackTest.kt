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
}
