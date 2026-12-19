package com.playereden.gridmates.crossroads

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class TabletopIconArt(val stem: String) {
    HOME("home"), MULTIPLAYER("multiplayer"), MAP("map"), JOURNAL("journal"),
    SETTINGS("settings"), SOUND("sound"), MUSIC("music"), DICE("dice"),
    ZOOM_IN("zoom_in"), ZOOM_OUT("zoom_out"), EXPAND("expand"), COLLAPSE("collapse");

    val filename: String get() = "icon_$stem.png"
    val packagedPath: String get() = "art/ui/v1/$filename"
    fun validDimensions(width: Int, height: Int): Boolean = width == 128 && height == 128

    fun qaOriginal(debug: Boolean): OriginalNavigationArt? = if (!debug) null else when (this) {
        HOME -> OriginalNavigationArt("nav_home.png", 518, 419)
        SETTINGS -> OriginalNavigationArt("nav_settings.png", 464, 429)
        JOURNAL -> OriginalNavigationArt("nav_journal.png", 518, 419)
        MAP -> OriginalNavigationArt("nav_map.png", 484, 422)
        else -> null
    }
}

internal data class OriginalNavigationArt(val filename: String, val width: Int, val height: Int) {
    val packagedPath: String get() = "art/v2/brookside/$filename"
    fun validDimensions(actualWidth: Int, actualHeight: Int): Boolean =
        actualWidth == width && actualHeight == height
}

/** Decorative only: parent controls retain their native labels and click semantics. */
@Composable
internal fun OptionalTabletopIcon(
    icon: TabletopIconArt,
    modifier: Modifier,
    fallback: @Composable () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val image = key(context, icon) {
        val bitmap by produceState<ImageBitmap?>(null, context, icon) {
            value = withContext(Dispatchers.IO) {
                val original = icon.qaOriginal(BuildConfig.DEBUG)
                val preview = original?.let { art ->
                    runCatching {
                        context.assets.open(art.packagedPath).use { stream ->
                            BitmapFactory.decodeStream(stream)
                                ?.takeIf { art.validDimensions(it.width, it.height) }
                                ?.asImageBitmap()
                        }
                    }.getOrNull()
                }
                preview ?: runCatching {
                    context.assets.open(icon.packagedPath).use { stream ->
                        BitmapFactory.decodeStream(stream)
                            ?.takeIf { icon.validDimensions(it.width, it.height) }
                            ?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
        bitmap
    }
    // Reserve the same caller-defined space before and after decoding.
    // Decorative artwork must never move native labels or touch targets.
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (image == null) fallback()
        else Image(bitmap = image, contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}
