package com.attendance.tracker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.attendance.tracker.ui.theme.attendanceColors
import kotlin.math.roundToInt

object GlassButtonDefaults {
    val IconSize = Defaults.IconSize
    val HorizontalPadding = 12.dp
    val IconLabelSpacing = 8.dp

    val labelStyle: TextStyle
        @Composable get() = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)

    @Composable
    fun containerColor(selected: Boolean = false): Color {
        val isDark = MaterialTheme.attendanceColors.isDark
        val base = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
        val alpha = if (selected) {
            if (isDark) 0.70f else 0.85f
        } else {
            if (isDark) 0.72f else 0.88f
        }
        return base.copy(alpha = alpha)
    }

    @Composable
    fun contentColor(selected: Boolean = false): Color =
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant

    @Composable
    fun borderColor(selected: Boolean = false): Color {
        val isDark = MaterialTheme.attendanceColors.isDark
        return if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.55f else 0.45f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.85f else 0.75f)
        }
    }
}

@Immutable
data class FloatingPillItem(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val selected: Boolean = false,
    val contentDescription: String? = null
)

/**
 * Floating frosted-glass pill navigation bar adapted from Morphe Manager's FloatingPillBar.
 * Displays an animated sliding [SelectionIndicator] and adapts between icon+label and icon+tooltip
 * based on available pill width.
 */
@Composable
fun FloatingPillBar(
    items: List<FloatingPillItem>,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = rememberWindowSize().contentPadding
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .contentColumn()
                .padding(horizontal = horizontalPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = Defaults.SpaceMedium),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = PillInset * 2 + PillSlotMaxWidth * items.size)
                    .fillMaxWidth()
                    .height(FloatingPillHeight)
                    .glassFill(GlassButtonDefaults.containerColor(), CircleShape),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, GlassButtonDefaults.borderColor())
            ) {
                BoxWithConstraints(modifier = Modifier.padding(horizontal = PillInset)) {
                    val weights = pillLabelWeights(items.map { it.label }, maxWidth)
                    val slots = remember { mutableStateMapOf<Int, IntRange>() }

                    SelectionIndicator(
                        span = slots[items.indexOfFirst { it.selected }],
                        modifier = Modifier.align(AbsoluteAlignment.CenterLeft)
                    )
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { index, item ->
                            PillAction(
                                item = item,
                                weight = weights?.get(index) ?: 1f,
                                showLabel = weights != null,
                                modifier = Modifier.onPlaced { coordinates ->
                                    val left = coordinates.positionInParent().x.roundToInt()
                                    slots[index] = left until (left + coordinates.size.width)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingBarsLayout(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable BoxScope.(topHeight: Dp, bottomHeight: Dp) -> Unit
) {
    val currentContent = rememberUpdatedState(content)
    val contentSlot = remember { HeightKeyedContent(currentContent) }
    val topSlot: @Composable () -> Unit = { Box(contentAlignment = Alignment.TopCenter) { topBar() } }
    val bottomSlot: @Composable () -> Unit = { Box(contentAlignment = Alignment.BottomCenter) { bottomBar() } }

    SubcomposeLayout(modifier) { constraints ->
        val barConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val topPlaceables = subcompose(FloatingBarsSlot.Top, topSlot).map { it.measure(barConstraints) }
        val bottomPlaceables = subcompose(FloatingBarsSlot.Bottom, bottomSlot).map { it.measure(barConstraints) }
        val topHeight = topPlaceables.maxOfOrNull { it.height } ?: 0
        val bottomHeight = bottomPlaceables.maxOfOrNull { it.height } ?: 0
        val contentPlaceables = subcompose(
            FloatingBarsSlot.Content,
            contentSlot.at(topHeight.toDp(), bottomHeight.toDp())
        ).map { it.measure(constraints) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            contentPlaceables.forEach { it.place(0, 0) }
            topPlaceables.forEach { it.place((constraints.maxWidth - it.width) / 2, 0) }
            bottomPlaceables.forEach {
                it.place((constraints.maxWidth - it.width) / 2, constraints.maxHeight - it.height)
            }
        }
    }
}

private enum class FloatingBarsSlot { Top, Bottom, Content }

private class HeightKeyedContent(
    private val content: State<@Composable BoxScope.(Dp, Dp) -> Unit>
) {
    private var heights: Pair<Dp, Dp>? = null
    private var slot: @Composable () -> Unit = {}

    fun at(top: Dp, bottom: Dp): @Composable () -> Unit {
        if (heights != top to bottom) {
            heights = top to bottom
            slot = {
                Box(modifier = Modifier.fillMaxSize()) {
                    content.value(this, top, bottom)
                }
            }
        }
        return slot
    }
}

@Composable
private fun SelectionIndicator(span: IntRange?, modifier: Modifier = Modifier) {
    span ?: return
    val left by animateIntAsState(span.first, Animations.listSpring(), label = "pill_indicator_left")
    val width by animateIntAsState(span.last + 1 - span.first, Animations.listSpring(), label = "pill_indicator_width")
    val density = LocalDensity.current
    val container = GlassButtonDefaults.containerColor(selected = true)
    val border = GlassButtonDefaults.borderColor(selected = true)

    Box(
        modifier = modifier
            .absoluteOffset { IntOffset(left, 0) }
            .width(with(density) { width.toDp() })
            .height(PillActionHeight)
            .background(container, CircleShape)
            .border(SelectedEdgeWidth, border, CircleShape)
    )
}

@Composable
private fun RowScope.PillAction(
    item: FloatingPillItem,
    weight: Float,
    showLabel: Boolean,
    modifier: Modifier = Modifier
) {
    val targetContent = GlassButtonDefaults.contentColor(selected = item.selected)
    val contentColor by animateColorAsState(targetContent, label = "pill_action_content")
    val description = item.contentDescription ?: item.label
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberPressShape(interactionSource, CircleShape)

    val action: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(PillActionHeight)
                .pressScale(interactionSource, label = "pill_action_press_scale")
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = shapedIndication(shape),
                    role = Role.Tab,
                    onClick = rememberHapticClick(item.onClick)
                )
                .semantics {
                    contentDescription = description
                    selected = item.selected
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
            if (showLabel) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = PillLabelPadding)
                        .clearAndSetSemantics {}
                )
            }
        }
    }

    IconTooltip(
        text = description.takeIf { !showLabel },
        modifier = modifier.weight(weight),
        content = action
    )
}

@Composable
private fun pillLabelWeights(labels: List<String>, width: Dp): List<Float>? {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelSmall
    val labelWidths = remember(labels, style, density, measurer) {
        labels.map { label ->
            with(density) { measurer.measure(label, style, maxLines = 1).size.width.toDp() }
        }
    }

    return remember(labelWidths, width) {
        if (labels.isEmpty()) return@remember null
        val needed = labelWidths.map { it + PillLabelPadding * 2 }
        val total = needed.fold(0.dp) { sum, labelWidth -> sum + labelWidth }
        when {
            needed.all { it <= width / labels.size } -> labels.map { 1f }
            total <= width -> needed.map { (it + (width - total) / labels.size).value }
            else -> null
        }
    }
}

@Composable
fun GlassButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    showLabel: Boolean = true,
    shape: Shape = Defaults.PillShape
) {
    val containerColor by animateColorAsState(
        targetValue = GlassButtonDefaults.containerColor(selected),
        animationSpec = tween(Defaults.ANIMATION_DURATION),
        label = "glass_btn_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = GlassButtonDefaults.contentColor(selected),
        animationSpec = tween(Defaults.ANIMATION_DURATION),
        label = "glass_btn_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = GlassButtonDefaults.borderColor(selected),
        animationSpec = tween(Defaults.ANIMATION_DURATION),
        label = "glass_btn_border"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressShape = rememberPressShape(interactionSource, shape, enabled)

    Surface(
        onClick = rememberHapticClick(onClick),
        modifier = modifier
            .height(Defaults.MinTouchTarget)
            .clip(pressShape)
            .pressScale(interactionSource, enabled)
            .semantics {
                role = Role.Tab
                this.selected = selected
            },
        color = containerColor,
        contentColor = contentColor,
        shape = pressShape,
        border = BorderStroke(1.dp, borderColor),
        interactionSource = interactionSource,
        enabled = enabled
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = GlassButtonDefaults.HorizontalPadding),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(GlassButtonDefaults.IconSize),
                    tint = contentColor
                )
            }
            AnimatedVisibility(visible = showLabel) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) Spacer(Modifier.width(GlassButtonDefaults.IconLabelSpacing))
                    Text(
                        text = label,
                        style = GlassButtonDefaults.labelStyle,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private val FloatingPillHeight = 64.dp
private val PillActionHeight = 52.dp
private val PillInset = 6.dp
private val PillSlotMaxWidth = 96.dp
private val PillLabelPadding = 4.dp
private val SelectedEdgeWidth = 1.dp
