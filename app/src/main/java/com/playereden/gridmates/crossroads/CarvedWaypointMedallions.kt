package com.playereden.gridmates.crossroads

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Physical start/finish sockets for miniature travelers. All decoration sits
 * UNDER the existing engine-authored S/F letter and player pieces.
 */
internal object CarvedWaypointGeometry {
    // Decorative rim only: preserve the central S/F label and existing socket footprint.
    private val finishMarks = listOf(30f, 90f, 150f, 210f, 270f, 330f)
    private val startMarks = listOf(35f, 145f, 215f, 325f)
    fun rimMarks(isFinish: Boolean): List<Float> = if (isFinish) finishMarks else startMarks

    private fun directions(marks: List<Float>) = marks.map { degrees ->
        val radians = degrees * kotlin.math.PI / 180.0
        Offset(kotlin.math.cos(radians).toFloat(), kotlin.math.sin(radians).toFloat())
    }
    private val finishDirections = directions(finishMarks)
    private val startDirections = directions(startMarks)
    fun rimDirections(isFinish: Boolean): List<Offset> =
        if (isFinish) finishDirections else startDirections

    fun socketRadius(
        baseRadius: Float,
        neighborDistanceNormalized: Float,
        worldSide: Float
    ): Float {
        if (!baseRadius.isFinite() || baseRadius <= 0f) return 0f
        val desired = baseRadius * 1.7f
        if (!neighborDistanceNormalized.isFinite() ||
            neighborDistanceNormalized <= 0f ||
            !worldSide.isFinite() || worldSide <= 0f) return desired
        return minOf(desired, neighborDistanceNormalized * worldSide * 0.29f)
            .coerceAtLeast(baseRadius * 0.72f)
    }
}

internal fun DrawScope.drawCarvedStartFinishBase(
    center: Offset,
    radius: Float,
    isFinish: Boolean
) {
    if (!radius.isFinite() || radius <= 0f) return
    val paint = if (isFinish) Color(0xFFC99D57) else Color(0xFF73936C)
    // Raised wooden socket with a warm metallic rim. Result is not a
    // new selectable node, only a better legible starting/destination place.
    drawCircle(
        Color(0xFF203329).copy(alpha = 0.37f),
        radius = radius * 1.11f,
        center = center + Offset(0f, radius * 0.26f)
    )
    drawCircle(Color(0xFF493D30), radius = radius * 1.05f, center = center)
    // A beveled timber/brass rim, lit from the same upper-left direction
    // as the scenery. Keep every layer within the established footprint.
    drawCircle(
        brush = androidx.compose.ui.graphics.Brush.linearGradient(
            colors = if (isFinish) listOf(Color(0xFFF2D490), Color(0xFFC39A51), Color(0xFF79532E))
                else listOf(Color(0xFFE0C799), Color(0xFFA88A58), Color(0xFF6A5034)),
            start = center - Offset(radius, radius),
            end = center + Offset(radius, radius)
        ), radius = radius * .98f, center = center
    )
    drawCircle(Color(0xFFEEE0BD), radius = radius * .84f, center = center)
    drawCircle(
        brush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = listOf(paint, if (isFinish) Color(0xFF95622F) else Color(0xFF36583E)),
            center = center - Offset(radius * .24f, radius * .24f),
            radius = radius * .92f
        ), radius = radius * .66f, center = center
    )
    // A fine reflected highlight describes the raised rim, not a new space.
    drawArc(Color(0xFFFFF0CF).copy(alpha = .72f), startAngle = 195f,
        sweepAngle = 100f, useCenter = false,
        topLeft = center - Offset(radius * .92f, radius * .92f),
        size = androidx.compose.ui.geometry.Size(radius * 1.84f, radius * 1.84f),
        style = Stroke(width = radius * .045f, cap = StrokeCap.Round))
    drawCircle(
        Color(0xFFFFF5D9).copy(alpha = 0.91f),
        radius = radius * 0.72f,
        center = center,
        style = Stroke(width = radius * 0.07f)
    )
    drawCircle(
        Color(0xFF3B4936).copy(alpha = 0.33f),
        radius = radius * 0.90f,
        center = center,
        style = Stroke(width = radius * 0.055f)
    )
    // Trailhead: four leaf-like engravings; destination: six brass sunburst marks.
    // All ink remains within the existing ring, behind the authoritative label.
    CarvedWaypointGeometry.rimDirections(isFinish).forEach { direction ->
        val tangent = Offset(-direction.y, direction.x)
        val at = center + direction * (radius * .82f)
        val ink = if (isFinish) Color(0xFF9A682D) else Color(0xFF426446)
        drawLine(ink, at - tangent * (radius * .07f), at + tangent * (radius * .07f),
            strokeWidth = radius * .065f, cap = StrokeCap.Round)
        if (!isFinish) {
            drawLine(ink, at, at + direction * (radius * .075f),
                strokeWidth = radius * .045f, cap = StrokeCap.Round)
        }
    }
}
