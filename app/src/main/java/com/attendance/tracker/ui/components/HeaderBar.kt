package com.attendance.tracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.attendance.tracker.ui.theme.attendanceColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Immutable
data class PageInsets(
    val top: Dp,
    val bottom: Dp,
    val horizontal: Dp
) {
    fun contentPadding(
        extraTop: Dp = Defaults.SpaceMedium,
        extraBottom: Dp = Defaults.SpaceLarge
    ): PaddingValues = PaddingValues(
        start = horizontal,
        top = top + extraTop,
        end = horizontal,
        bottom = bottom + extraBottom
    )
}

private val HeaderBandFadeDistance = Defaults.SpaceMedium

/**
 * Blurred glass backdrop behind a pinned header, transparent at rest and fading in smoothly
 * over [HeaderBandFadeDistance] as content scrolls beneath it without triggering recomposition.
 */
@Composable
fun BoxScope.HeaderBand(
    glass: Color,
    shape: Shape = RectangleShape,
    scrolledPast: () -> Float,
    haze: HazeState? = LocalBackdropHaze.current
) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer {
                alpha = (scrolledPast() / HeaderBandFadeDistance.toPx()).coerceIn(0f, 1f)
            }
            .glassFill(glass = glass, shape = shape, haze = haze)
    )
}

@Composable
fun HeaderBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    Layout(
        contents = listOf(
            { if (navigation != null) navigation() },
            title,
            {
                if (actions != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        ),
        modifier = modifier
    ) { (navMeasurables, titleMeasurables, actionsMeasurables), constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gap = Defaults.SpaceMedium.roundToPx()

        val navPlaceable = navMeasurables.firstOrNull()?.measure(loose)
        val actionsPlaceable = actionsMeasurables.firstOrNull()?.measure(loose)

        val navWidth = navPlaceable?.let { it.width + gap } ?: 0
        val actionsWidth = actionsPlaceable?.let { it.width + gap } ?: 0
        val titleWidth = (width - navWidth - actionsWidth).coerceAtLeast(0)
        val titlePlaceable = titleMeasurables.firstOrNull()?.measure(
            Constraints.fixedWidth(titleWidth).copy(maxHeight = constraints.maxHeight)
        )

        val height = listOfNotNull(navPlaceable, titlePlaceable, actionsPlaceable)
            .maxOfOrNull { it.height }
            ?.coerceIn(constraints.minHeight, constraints.maxHeight)
            ?: constraints.minHeight

        layout(width, height) {
            fun centeredY(itemHeight: Int) = (height - itemHeight) / 2
            navPlaceable?.placeRelative(0, centeredY(navPlaceable.height))
            titlePlaceable?.placeRelative(navWidth, centeredY(titlePlaceable.height))
            actionsPlaceable?.placeRelative(width - actionsPlaceable.width, centeredY(actionsPlaceable.height))
        }
    }
}

@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    HeaderBar(
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier
                        .semantics { heading() }
                        .marquee()
                )
                if (!subtitle.isNullOrBlank()) {
                    PageSubtitle(subtitle)
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
        navigation = onBack?.let { back ->
            {
                TitleAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = back,
                    style = TitleActionStyle.Neutral
                )
            }
        },
        actions = actions
    )
}

@Composable
fun PageSubtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.marquee()
    )
}

/**
 * Pins [header] over scrolling [content], transitioning its frosted glass backdrop smoothly
 * once scrolled and reporting measured [PageInsets] on the first layout pass.
 */
@Composable
fun PinnedHeaderPage(
    header: @Composable ColumnScope.() -> Unit,
    scrollState: ScrollableState,
    modifier: Modifier = Modifier,
    bottomBarHeight: Dp = 0.dp,
    onHeaderHeightChange: (Dp) -> Unit = {},
    content: @Composable BoxScope.(insets: PageInsets) -> Unit
) {
    val haze = rememberHazeState()
    val gutter = rememberWindowSize().contentPadding
    val headerTint = if (MaterialTheme.attendanceColors.isDark) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
    }

    FloatingBarsLayout(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Box(modifier = Modifier.fillMaxWidth()) {
                HeaderBand(
                    glass = headerTint,
                    shape = RectangleShape,
                    scrolledPast = { scrollState.hiddenAtStart() },
                    haze = haze
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .contentColumn()
                        .padding(
                            start = gutter,
                            top = Defaults.SpaceLarge,
                            end = gutter,
                            bottom = Defaults.SpaceMedium
                        ),
                    content = header
                )
            }
        }
    ) { headerHeight, _ ->
        SideEffect { onHeaderHeightChange(headerHeight) }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(haze)
        ) {
            val horizontal = centeredGutter(maxWidth, gutter)
            val insets = remember(headerHeight, bottomBarHeight, horizontal) {
                PageInsets(
                    top = headerHeight,
                    bottom = bottomBarHeight,
                    horizontal = horizontal
                )
            }
            content(insets)
        }
    }
}

enum class TitleActionStyle {
    Plain,
    Accent,
    Neutral,
    Destructive
}

@Composable
fun TitleAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TitleActionStyle = TitleActionStyle.Neutral,
    enabled: Boolean = true
) {
    val sizedModifier = modifier.size(Defaults.HeaderActionSize)
    val interactionSource = remember { MutableInteractionSource() }
    val isDark = MaterialTheme.attendanceColors.isDark

    if (style == TitleActionStyle.Plain) {
        IconTooltip(text = contentDescription) {
            IconButton(
                onClick = rememberHapticClick(onClick),
                modifier = sizedModifier.pressScale(interactionSource, enabled),
                enabled = enabled,
                interactionSource = interactionSource
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        return
    }

    val containerTarget = when (style) {
        TitleActionStyle.Accent -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.25f else 0.16f)
        TitleActionStyle.Destructive -> MaterialTheme.colorScheme.error.copy(alpha = if (isDark) 0.18f else 0.12f)
        TitleActionStyle.Neutral -> GlassButtonDefaults.containerColor(selected = false)
        TitleActionStyle.Plain -> Color.Transparent
    }
    val contentTarget = when (style) {
        TitleActionStyle.Accent -> MaterialTheme.colorScheme.onPrimaryContainer
        TitleActionStyle.Destructive -> MaterialTheme.colorScheme.error
        TitleActionStyle.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        TitleActionStyle.Plain -> MaterialTheme.colorScheme.onSurface
    }
    val borderTarget = when (style) {
        TitleActionStyle.Accent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        TitleActionStyle.Destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        TitleActionStyle.Neutral -> GlassButtonDefaults.borderColor(selected = false)
        TitleActionStyle.Plain -> Color.Transparent
    }

    val container by animateColorAsState(containerTarget, tween(Defaults.ANIMATION_DURATION), label = "ta_bg")
    val contentColor by animateColorAsState(contentTarget, tween(Defaults.ANIMATION_DURATION), label = "ta_fg")
    val shape = rememberPressShape(interactionSource, CircleShape, enabled)

    IconTooltip(text = contentDescription) {
        OutlinedIconButton(
            onClick = rememberHapticClick(onClick),
            modifier = sizedModifier.pressScale(interactionSource, enabled),
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            border = BorderStroke(1.dp, borderTarget),
            colors = IconButtonDefaults.outlinedIconButtonColors(
                containerColor = container,
                contentColor = contentColor,
                disabledContainerColor = container.copy(alpha = container.alpha * Defaults.DISABLED_ALPHA),
                disabledContentColor = contentColor.copy(alpha = Defaults.DISABLED_ALPHA)
            )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconTooltip(
    text: String?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier, propagateMinConstraints = true) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(text.orEmpty()) } },
            state = rememberTooltipState(),
            enableUserInput = text != null,
            content = content
        )
    }
}

private val MarqueeVelocity = 30.dp
private val MarqueePause = 1200.milliseconds

@Composable
fun Modifier.marquee(enabled: Boolean = true, iterations: Int = 2): Modifier {
    val scrollState = rememberScrollState()
    val pxPerSecond = with(LocalDensity.current) { MarqueeVelocity.toPx() }

    LaunchedEffect(enabled, scrollState.maxValue) {
        if (!enabled) {
            scrollState.scrollTo(0)
            return@LaunchedEffect
        }
        val distance = scrollState.maxValue
        if (distance <= 0) return@LaunchedEffect

        val durationMs = ((distance / pxPerSecond) * 1000f).toInt().coerceAtLeast(300)
        val spec = tween<Float>(durationMs, easing = LinearEasing)
        repeat(iterations) {
            delay(MarqueePause)
            scrollState.animateScrollTo(distance, spec)
            delay(MarqueePause)
            scrollState.animateScrollTo(0, spec)
        }
    }

    if (!enabled) return this
    return horizontalScrollFade(scrollState).horizontalScroll(scrollState, enabled = false)
}
