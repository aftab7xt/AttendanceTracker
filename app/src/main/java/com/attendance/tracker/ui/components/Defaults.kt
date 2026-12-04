package com.attendance.tracker.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Shared spacing, sizing, and timing constants across every screen. */
object Defaults {
    val CornerExtraSmall = 4.dp
    val CornerSmall = 8.dp
    val CornerMedium = 12.dp
    val CornerLarge = 16.dp
    val CornerLargeIncreased = 20.dp
    val CornerExtraLarge = 28.dp

    val IconSize = 22.dp
    val IconSizeSmall = 18.dp
    val HeaderActionSize = 40.dp
    val MinTouchTarget = 48.dp
    val ButtonHeight = 48.dp
    val PillShape = RoundedCornerShape(50)

    val ContentMaxWidth = 560.dp

    val SpaceExtraSmall = 4.dp
    val SpaceSmall = 8.dp
    val SpaceMedium = 12.dp
    val SpaceLarge = 16.dp
    val SpaceExtraLarge = 24.dp
    val SpaceExtraExtraLarge = 32.dp

    const val ANIMATION_DURATION = 220
    const val ANIMATION_DURATION_SHORT = 160
    const val DISABLED_ALPHA = 0.38f
}
