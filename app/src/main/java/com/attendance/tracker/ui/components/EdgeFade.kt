package com.attendance.tracker.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val EdgeFadeWidth = 20.dp

private val FadeInMask = listOf(Color.Transparent, Color.Black)
private val FadeOutMask = listOf(Color.Black, Color.Transparent)

fun Modifier.edgeFade(
    length: Dp,
    hiddenAtStart: () -> Float,
    hiddenAtEnd: () -> Float,
    orientation: Orientation = Orientation.Horizontal
): Modifier = clipToBounds()
    .graphicsLayer {
        compositingStrategy = if (hiddenAtStart() > 0f || hiddenAtEnd() > 0f) {
            CompositingStrategy.Offscreen
        } else {
            CompositingStrategy.Auto
        }
    }
    .drawWithContent {
        drawContent()
        val extent = if (orientation == Orientation.Horizontal) size.width else size.height
        val maxLength = length.toPx().coerceAtMost(extent / 2f)
        if (maxLength <= 0f) return@drawWithContent
        val startIsFirst = orientation == Orientation.Vertical || layoutDirection != LayoutDirection.Rtl
        fadeEdge(orientation, atFirst = startIsFirst, length = hiddenAtStart().coerceAtMost(maxLength))
        fadeEdge(orientation, atFirst = !startIsFirst, length = hiddenAtEnd().coerceAtMost(maxLength))
    }

fun Modifier.horizontalScrollFade(scrollState: ScrollState, length: Dp = EdgeFadeWidth): Modifier =
    edgeFade(
        length = length,
        hiddenAtStart = { scrollState.value.toFloat() },
        hiddenAtEnd = { (scrollState.maxValue - scrollState.value).toFloat() },
        orientation = Orientation.Horizontal
    )

fun Modifier.verticalScrollFade(scrollState: ScrollState, length: Dp = EdgeFadeWidth): Modifier =
    edgeFade(
        length = length,
        hiddenAtStart = { scrollState.value.toFloat() },
        hiddenAtEnd = { (scrollState.maxValue - scrollState.value).toFloat() },
        orientation = Orientation.Vertical
    )

fun ScrollableState.hiddenAtStart(): Float = when (this) {
    is ScrollState -> value.toFloat()
    is LazyListState -> if (firstVisibleItemIndex > 0) Float.MAX_VALUE else firstVisibleItemScrollOffset.toFloat()
    is LazyGridState -> if (firstVisibleItemIndex > 0) Float.MAX_VALUE else firstVisibleItemScrollOffset.toFloat()
    else -> if (canScrollBackward) Float.MAX_VALUE else 0f
}

private fun DrawScope.fadeEdge(
    orientation: Orientation,
    atFirst: Boolean,
    length: Float
) {
    if (length <= 0f) return
    val colors = if (atFirst) FadeInMask else FadeOutMask

    if (orientation == Orientation.Horizontal) {
        val left = if (atFirst) 0f else size.width - length
        drawRect(
            brush = Brush.horizontalGradient(colors, startX = left, endX = left + length),
            topLeft = Offset(left, 0f),
            size = Size(length, size.height),
            blendMode = BlendMode.DstIn
        )
    } else {
        val top = if (atFirst) 0f else size.height - length
        drawRect(
            brush = Brush.verticalGradient(colors, startY = top, endY = top + length),
            topLeft = Offset(0f, top),
            size = Size(size.width, length),
            blendMode = BlendMode.DstIn
        )
    }
}
