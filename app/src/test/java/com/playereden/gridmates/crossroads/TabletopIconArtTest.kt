package com.playereden.gridmates.crossroads

import org.junit.Assert.*
import org.junit.Test

class TabletopIconArtTest {
    @Test fun originalNavigationArtworkIsQaOnlyAndDimensionPinned() {
        val expected = mapOf(
            TabletopIconArt.HOME to OriginalNavigationArt("nav_home.png", 518, 419),
            TabletopIconArt.SETTINGS to OriginalNavigationArt("nav_settings.png", 464, 429),
            TabletopIconArt.JOURNAL to OriginalNavigationArt("nav_journal.png", 518, 419),
            TabletopIconArt.MAP to OriginalNavigationArt("nav_map.png", 484, 422)
        )
        for (icon in TabletopIconArt.entries) {
            assertNull(icon.qaOriginal(false))
            assertEquals(expected[icon], icon.qaOriginal(true))
            icon.qaOriginal(true)?.let { art ->
                assertEquals("art/v2/brookside/nav_${icon.stem}.png", art.packagedPath)
                assertTrue(art.validDimensions(art.width, art.height))
                assertFalse(art.validDimensions(art.width - 1, art.height))
            }
        }
    }

    @Test fun iconInventoryMatchesSourceLibrary() {
        val expected = setOf("home", "multiplayer", "map", "journal", "settings",
            "sound", "music", "dice", "zoom_in", "zoom_out", "expand", "collapse")
        assertEquals(expected, TabletopIconArt.entries.map { it.stem }.toSet())
        assertEquals(12, TabletopIconArt.entries.size)
        for (icon in TabletopIconArt.entries) {
            assertEquals("art/ui/v1/icon_${icon.stem}.png", icon.packagedPath)
            assertTrue(icon.validDimensions(128, 128))
            assertFalse(icon.validDimensions(127, 128))
            assertFalse(icon.validDimensions(128, 129))
        }
    }
}
