package com.attendance.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.attendance.tracker.ui.theme.appearanceTokens
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

val LocalBackdropHaze = staticCompositionLocalOf<HazeState?> { null }

fun glassBlurStyle(tint: Color, background: Color, blurRadiusDp: Float): HazeBlurStyle {
    val solid = tint.compositeOver(background)
    return HazeBlurStyle {
        backgroundColor(background)
        blurRadius(blurRadiusDp.dp)
        colorEffects(listOf(HazeColorEffect.tint(solid.copy(alpha = 0.65f))))
        fallbackColorEffect(HazeColorEffect.tint(solid))
    }
}

/**
 * Applies blurred frosted glass over scrolling content when [haze] is present and blur > 0,
 * falling back cleanly to an opaque composited surface tint when disabled.
 */
@Composable
fun Modifier.glassFill(
    glass: Color,
    shape: Shape,
    haze: HazeState? = LocalBackdropHaze.current
): Modifier {
    val screen = MaterialTheme.colorScheme.background
    val blurAmount = MaterialTheme.appearanceTokens.blurAmount
    if (haze == null || blurAmount <= 0f) {
        return background(glass.compositeOver(screen), shape)
    }
    val style = remember(glass, screen, blurAmount) { glassBlurStyle(glass, screen, blurAmount) }
    return clip(shape).hazeBlur(HazeInput.Sources(haze), style)
}
