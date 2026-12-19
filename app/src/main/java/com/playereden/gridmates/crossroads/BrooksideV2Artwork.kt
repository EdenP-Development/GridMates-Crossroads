package com.playereden.gridmates.crossroads

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

private val brooksideSprites = listOf("oak", "pine", "leafy_shrub", "berry_bush",
    "grass_tuft", "white_wildflowers", "yellow_wildflowers", "moss_boulder",
    "cottage", "watermill", "inn")

@Composable
internal fun rememberBrooksideV2(enabled: Boolean): Map<String, ImageBitmap> {
    val context = LocalContext.current.applicationContext
    val images by produceState(emptyMap<String, ImageBitmap>(), context, enabled) {
        value = if (!enabled) emptyMap() else withContext(Dispatchers.IO) {
            runCatching {
                brooksideSprites.associateWith { id ->
                    context.assets.open("art/v2/brookside/$id.png").use {
                        requireNotNull(BitmapFactory.decodeStream(it)).asImageBitmap()
                    }
                }
            }.getOrDefault(emptyMap())
        }
    }
    return if (enabled) images else emptyMap()
}

private data class Prop(val id: String, val x: Float, val y: Float, val scale: Float)

// Provisional authored scenery positions in the same normalized world as the
// fixed course graph. Gameplay ink and hit targets are rendered afterwards.
private val props = listOf(
    // Meadow: loose groves and small flower clusters, open space near the fork.
    Prop("oak", .09f, .12f, .15f), Prop("oak", .17f, .09f, .12f),
    Prop("leafy_shrub", .15f, .18f, .075f), Prop("berry_bush", .24f, .12f, .065f),
    Prop("white_wildflowers", .09f, .36f, .065f), Prop("yellow_wildflowers", .15f, .39f, .05f),
    Prop("grass_tuft", .10f, .46f, .05f), Prop("grass_tuft", .17f, .45f, .045f),
    Prop("yellow_wildflowers", .18f, .91f, .065f), Prop("berry_bush", .10f, .94f, .075f),
    Prop("white_wildflowers", .24f, .96f, .055f), Prop("grass_tuft", .27f, .89f, .045f),
    // Forest canopy at upper and lower margins; keep both forks open.
    Prop("pine", .42f, .08f, .17f), Prop("pine", .51f, .11f, .16f),
    Prop("oak", .59f, .07f, .16f), Prop("pine", .59f, .18f, .12f),
    Prop("leafy_shrub", .46f, .18f, .08f), Prop("moss_boulder", .51f, .20f, .06f),
    Prop("pine", .42f, .94f, .15f), Prop("pine", .49f, .91f, .16f),
    Prop("oak", .55f, .97f, .14f), Prop("leafy_shrub", .59f, .91f, .09f),
    Prop("moss_boulder", .44f, .48f, .065f), Prop("grass_tuft", .34f, .52f, .06f),
    // Village: buildings grouped into recognizable settlement pockets.
    Prop("cottage", .81f, .09f, .13f), Prop("inn", .92f, .10f, .15f),
    Prop("berry_bush", .86f, .17f, .065f), Prop("white_wildflowers", .95f, .16f, .05f),
    Prop("cottage", .91f, .88f, .14f), Prop("watermill", .67f, .93f, .14f),
    Prop("yellow_wildflowers", .82f, .90f, .07f), Prop("berry_bush", .96f, .65f, .07f),
    Prop("leafy_shrub", .95f, .96f, .07f), Prop("grass_tuft", .78f, .96f, .05f)
)
private val orderedProps = props.sortedBy { it.y }

// Shift only the artwork's creek, not the playable graph. The old bend ran
// almost through L4; this centreline crosses two actual edges away from nodes.
internal val brooksideV2StreamCurve = listOf(
    Offset(.31f, -.03f), Offset(.24f, .31f), Offset(.42f, .41f),
    Offset(.43f, .62f), Offset(.43f, .78f), Offset(.62f, .82f), Offset(.67f, 1.03f)
)

internal fun brooksideV2Bridges(nodes: List<com.playereden.crossroads.core.BoardNode>): List<OverheadBridge> =
    OverheadScenery.bridges(nodes, brooksideV2StreamCurve)

internal fun DrawScope.drawBrooksideV2(
    images: Map<String, ImageBitmap>, left: Float, top: Float, width: Float, height: Float,
    bridges: List<OverheadBridge>, minimumDeckWidth: Float
) {
    if (width <= 0f || height <= 0f) return
    drawRect(brush = Brush.horizontalGradient(listOf(Color(0xFFB9CA91),
        Color(0xFF91B184), Color(0xFFD4C49A)), startX = left, endX = left + width),
        topLeft = Offset(left, top), size = Size(width, height))
    val unit = min(width, height)
    fun at(x: Float, y: Float) = Offset(left + width * x, top + height * y)
    clipRect(left, top, left + width, top + height) {
        // Broad, softly feathered terrain pockets, not hard region boundaries.
        listOf(Triple(.16f, .28f, Color(0xFFDFDEA5)),
            Triple(.50f, .12f, Color(0xFF587A4D)),
            Triple(.50f, .93f, Color(0xFF587A4D)),
            Triple(.88f, .14f, Color(0xFFE8D6A3)),
            Triple(.88f, .92f, Color(0xFFE8D6A3))).forEach { (x,y,tint) ->
            val center = at(x,y)
            drawCircle(brush = Brush.radialGradient(listOf(tint.copy(alpha = .45f),
                tint.copy(alpha = 0f)), center, unit * .23f), radius = unit * .23f, center = center)
        }
        // Quiet deterministic ground flecks; no randomness or per-frame bitmap decode.
        for (i in 0 until 220) {
            val x = ((i * 73 + 19) % 997) / 997f
            val y = ((i * 137 + 41) % 991) / 991f
            drawCircle(Color(0xFF536C3B).copy(alpha = .08f),
                radius = unit * (.0012f + (i % 3) * .0006f), center = at(x,y))
        }
        // Stream beneath all route ink. Curved banks and nested water tones.
        val brook = Path().apply {
            val p = brooksideV2StreamCurve.map { at(it.x, it.y) }
            moveTo(p[0].x, p[0].y)
            cubicTo(p[1].x, p[1].y, p[2].x, p[2].y, p[3].x, p[3].y)
            cubicTo(p[4].x, p[4].y, p[5].x, p[5].y, p[6].x, p[6].y)
        }
        drawPath(brook, Color(0xFF7B9563), style = Stroke(unit * .073f, cap = StrokeCap.Round))
        drawPath(brook, Color(0xFF6D9B91), style = Stroke(unit * .054f, cap = StrokeCap.Round))
        drawPath(brook, Color(0xFF9AC4B2), style = Stroke(unit * .034f, cap = StrokeCap.Round))
        drawPath(brook, Color(0xFFCCE0C5).copy(alpha = .5f), style = Stroke(unit * .009f, cap = StrokeCap.Round))
        drawOverheadBridgeDecks(bridges, left, top, width, height, minimumDeckWidth)
        orderedProps.forEach { prop ->
            val image = images[prop.id] ?: return@forEach
            val side = (unit * prop.scale).toInt().coerceAtLeast(1)
            val x = left + prop.x * width - side / 2f
            val y = top + prop.y * height - side / 2f
            drawImage(image, dstOffset = IntOffset(x.toInt(), y.toInt()),
                dstSize = IntSize(side, side), filterQuality = FilterQuality.High)
        }
    }
}

/** Seat order is presentation-only and stays stable across saved races. */
private val v2TravelerIds = listOf("fox", "owl", "rabbit", "badger")

@Composable
internal fun rememberV2Travelers(enabled: Boolean): List<ImageBitmap> {
    val context = LocalContext.current.applicationContext
    val images by produceState(emptyList<ImageBitmap>(), context, enabled) {
        value = if (!enabled) emptyList() else withContext(Dispatchers.IO) {
            runCatching {
                v2TravelerIds.map { id ->
                    context.assets.open("art/v2/brookside/traveler_$id.png").use {
                        requireNotNull(BitmapFactory.decodeStream(it)).asImageBitmap()
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
    return if (enabled) images else emptyList()
}

/** The asset selector uses the same clamped display value as the pip fallback. */
internal fun v2DiceFaceAsset(face: Int): String =
    "art/v2/brookside/die_${face.coerceIn(1, 6)}.png"

/** Decode once per composition, never on each preview-frame change. */
@Composable
internal fun rememberV2DiceFaces(enabled: Boolean): List<ImageBitmap> {
    val context = LocalContext.current.applicationContext
    val images by produceState(emptyList<ImageBitmap>(), context, enabled) {
        value = if (!enabled) emptyList() else withContext(Dispatchers.IO) {
            runCatching {
                (1..6).map { face ->
                    context.assets.open(v2DiceFaceAsset(face)).use {
                        requireNotNull(BitmapFactory.decodeStream(it, null,
                            BitmapFactory.Options().apply { inSampleSize = 2 })).asImageBitmap()
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
    return if (enabled) images else emptyList()
}
