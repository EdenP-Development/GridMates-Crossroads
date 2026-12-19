package com.playereden.gridmates.crossroads

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class CrossroadsPieceEdgePlacementTest {
    @Test fun interiorClustersKeepOriginalPlacement() {
        for (count in 1..4) {
            assertEquals(Offset.Zero, CrossroadsPiecePlacement.edgeShift(
                Offset(200f, 200f), count, 1.5f, 400f, 400f))
        }
    }

    @Test fun clustersFitAtEveryCornerWithoutChangingRelativeSpacing() {
        for (count in 1..4) for (scale in listOf(1f, 1.55f)) {
            for (anchor in listOf(Offset.Zero, Offset(400f, 0f),
                Offset(0f, 400f), Offset(400f, 400f))) {
                val shift = CrossroadsPiecePlacement.edgeShift(anchor, count, scale, 400f, 400f)
                for (rank in 0 until count) {
                    val point = anchor + CrossroadsPiecePlacement.offset(rank, count, scale) + shift
                    val margin = 24f * scale
                    assertTrue(point.x >= margin - .001f && point.x <= 400f - margin + .001f)
                    assertTrue(point.y >= margin - .001f && point.y <= 400f - margin + .001f)
                }
            }
        }
    }

    @Test fun unmeasuredViewportDoesNotShiftTokens() {
        assertEquals(Offset.Zero, CrossroadsPiecePlacement.edgeShift(
            Offset.Zero, 4, 1f, 0f, 0f))
    }
}
