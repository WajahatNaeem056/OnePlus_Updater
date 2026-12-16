package com.wajahatnaeem.oneplusupdater.ui

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath

/**
 * Rounded rectangle with continuous (Apple-style) corners, the way Duck Detector draws its Glass cards
 * (Duck-Detector-Refactoring, ContinuousCornerShape.kt, Apache-2.0): the corner eases out of the edge
 * instead of meeting it in a circular arc. Smoothing 0.6 is Figma's value for Apple's continuous corner.
 */
class ContinuousCornerShape(
    topStart: CornerSize, topEnd: CornerSize, bottomEnd: CornerSize, bottomStart: CornerSize,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    override fun createOutline(
        size: Size, topStart: Float, topEnd: Float, bottomEnd: Float, bottomStart: Float, layoutDirection: LayoutDirection,
    ): Outline {
        if (size.isEmpty() || topStart + topEnd + bottomEnd + bottomStart == 0f) return Outline.Rectangle(size.toRect())
        val ltr = layoutDirection == LayoutDirection.Ltr
        val topLeft = if (ltr) topStart else topEnd
        val topRight = if (ltr) topEnd else topStart
        val bottomRight = if (ltr) bottomEnd else bottomStart
        val bottomLeft = if (ltr) bottomStart else bottomEnd
        val polygon = RoundedPolygon.rectangle(
            width = size.width, height = size.height,
            // graphics-shapes lists a rectangle's vertices starting from its bottom right corner.
            perVertexRounding = listOf(bottomRight, bottomLeft, topLeft, topRight).map { CornerRounding(radius = it, smoothing = 0.6f) },
            centerX = size.width / 2f, centerY = size.height / 2f,
        )
        return Outline.Generic(polygon.toPath().asComposePath())
    }

    override fun copy(topStart: CornerSize, topEnd: CornerSize, bottomEnd: CornerSize, bottomStart: CornerSize) =
        ContinuousCornerShape(topStart, topEnd, bottomEnd, bottomStart)
}

fun ContinuousCornerShape(radius: Dp): ContinuousCornerShape = CornerSize(radius).let { ContinuousCornerShape(it, it, it, it) }
