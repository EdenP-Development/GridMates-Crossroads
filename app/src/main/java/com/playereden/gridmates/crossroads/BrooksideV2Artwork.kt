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
    Prop("oak", .12f, .12f, .13f), Prop("leafy_shrub", .23f, .18f, .075f),
    Prop("white_wildflowers", .09f, .36f, .055f),
    Prop("grass_tuft", .12f, .49f, .055f),
    Prop("yellow_wildflowers", .18f, .91f, .055f),
    Prop("berry_bush", .10f, .94f, .07f),
    Prop("pine", .45f, .12f, .15f), Prop("pine", .55f, .14f, .13f),
    Prop("oak", .60f, .09f, .12f), Prop("pine", .49f, .91f, .14f),
    Prop("leafy_shrub", .58f, .93f, .09f),
    Prop("moss_boulder", .44f, .48f, .06f),
    Prop("grass_tuft", .34f, .52f, .06f),
    Prop("cottage", .88f, .12f, .15f), Prop("inn", .94f, .89f, .13f),
    Prop("watermill", .66f, .91f, .13f),
    Prop("yellow_wildflowers", .82f, .90f, .07f),
    Prop("berry_bush", .96f, .65f, .07f)
)

internal fun DrawScope.drawBrooksideV2(
    images: Map<String, ImageBitmap>, left: Float, top: Float, width: Float, height: Float
) {
    if (width <= 0f || height <= 0f) return
    drawRect(brush = Brush.horizontalGradient(listOf(Color(0xFFB9CA91),
        Color(0xFF91B184), Color(0xFFD4C49A)), startX = left, endX = left + width),
        topLeft = Offset(left, top), size = Size(width, height))
    val unit = min(width, height)
    props.sortedBy { it.y }.forEach { prop ->
        val image = images[prop.id] ?: return@forEach
        val side = (unit * prop.scale).toInt().coerceAtLeast(1)
        val x = left + prop.x * width - side / 2f
        val y = top + prop.y * height - side / 2f
        drawImage(image, dstOffset = IntOffset(x.toInt(), y.toInt()),
            dstSize = IntSize(side, side), filterQuality = FilterQuality.High)
    }
}
