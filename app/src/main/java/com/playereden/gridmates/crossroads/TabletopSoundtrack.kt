package com.playereden.gridmates.crossroads

/** Shared Tabletop Strategy v0.1 runtime identifiers; no private source locators. */
internal data class SoundtrackTrack(val id: String, val title: String, val filename: String)

internal object TabletopSoundtrack {
    val tracks = listOf(
        SoundtrackTrack("tabletop-05", "Tabletop Treasury", "tabletop_05.m4a"),
        SoundtrackTrack("tabletop-01", "Whimsy in the Woods", "tabletop_01.m4a"),
        SoundtrackTrack("tabletop-02", "Tabletop Adventure", "tabletop_02.m4a"),
        SoundtrackTrack("tabletop-03", "Race Across the Map", "tabletop_03.m4a"),
        SoundtrackTrack("tabletop-04", "Cozy Woodland Path", "tabletop_04.m4a"),
        SoundtrackTrack("tabletop-06", "Tabletop Discovery", "tabletop_06.m4a")
    )
    val defaultTrack get() = tracks.first()
    fun resolve(id: String?) = tracks.firstOrNull { it.id == id } ?: defaultTrack
    fun next(id: String): SoundtrackTrack {
        val index = tracks.indexOfFirst { it.id == id }
        return tracks[(index + 1) % tracks.size]
    }
}

internal enum class SoundtrackMode(val label: String) {
    SEQUENTIAL("In order"), SHUFFLE("Shuffle"), REPEAT_ONE("Repeat track");
    companion object {
        fun restore(value: String?) = values().firstOrNull { it.name == value } ?: SEQUENTIAL
    }
}

/** Session-local shuffle bag; never consumes gameplay RNG or repeats across cycle boundaries. */
internal class SoundtrackRotation(private val random: kotlin.random.Random = kotlin.random.Random.Default) {
    private val remaining = mutableListOf<String>()
    fun reset() { remaining.clear() }
    fun next(current: String, mode: SoundtrackMode): SoundtrackTrack = when (mode) {
        SoundtrackMode.SEQUENTIAL -> TabletopSoundtrack.next(current)
        SoundtrackMode.REPEAT_ONE -> TabletopSoundtrack.resolve(current)
        SoundtrackMode.SHUFFLE -> {
            remaining.remove(current)
            if (remaining.isEmpty()) {
                remaining.addAll(TabletopSoundtrack.tracks.map { it.id }.filter { it != current }.shuffled(random))
            }
            TabletopSoundtrack.resolve(remaining.removeAt(0))
        }
    }
}
