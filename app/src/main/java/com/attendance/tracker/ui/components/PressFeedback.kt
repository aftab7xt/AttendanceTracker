package com.attendance.tracker.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.util.lerp

const val PressedScale = 0.97f
private const val PressedCornerScale = 0.5f

@Composable
fun rememberPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = PressedScale,
    label: String = "press_scale"
): State<Float> {
    val isPressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = label
    )
}

@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = PressedScale,
    label: String = "press_scale"
): Modifier {
    val scale = rememberPressScale(interactionSource, enabled, pressedScale, label)
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
fun rememberPressShape(
    interactionSource: InteractionSource,
    shape: Shape,
    enabled: Boolean = true
): Shape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (enabled && isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
        label = "press_shape"
    )
    return remember(shape, progress) { shape.pressed(progress) }
}

fun Shape.pressed(progress: Float): Shape {
    if (this !is CornerBasedShape || progress == 0f) return this
    val scale = lerp(1f, PressedCornerScale, progress)
    return copy(
        topStart = ScaledCornerSize(topStart, scale),
        topEnd = ScaledCornerSize(topEnd, scale),
        bottomEnd = ScaledCornerSize(bottomEnd, scale),
        bottomStart = ScaledCornerSize(bottomStart, scale)
    )
}

private data class ScaledCornerSize(val base: CornerSize, val scale: Float) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = base.toPx(shapeSize, density) * scale
}

@Composable
fun rememberHapticClick(onClick: () -> Unit): () -> Unit {
    val view = LocalView.current
    return remember(view, onClick) {
        {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        }
    }
}

fun shapedIndication(shape: Shape, press: Boolean = true): IndicationNodeFactory = ripple(
    focusRingShape = shape,
    enablePressIndication = press,
    enableDragIndication = press,
    enableHoverIndication = press
)

fun Modifier.shapedClickable(
    shape: Shape,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    press: Boolean = true,
    onClick: () -> Unit
): Modifier = clip(shape).clickable(
    interactionSource = interactionSource,
    indication = shapedIndication(shape, press),
    enabled = enabled,
    role = role,
    onClick = onClick
)
