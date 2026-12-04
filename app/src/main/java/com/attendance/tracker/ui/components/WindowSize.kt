package com.attendance.tracker.ui.components

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

@Composable
fun isLandscape(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
}

enum class WindowWidthSizeClass {
    Compact,
    Medium,
    Expanded
}

data class WindowSize(
    val widthSizeClass: WindowWidthSizeClass
) {
    val contentPadding: Dp
        get() = when (widthSizeClass) {
            WindowWidthSizeClass.Compact -> Defaults.SpaceLarge
            WindowWidthSizeClass.Medium -> Defaults.SpaceExtraLarge
            WindowWidthSizeClass.Expanded -> Defaults.SpaceExtraExtraLarge
        }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun windowSizeDp(): DpSize {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val pixelsPerDp = Resources.getSystem().displayMetrics.density

    return with(density) {
        DpSize(
            (configuration.screenWidthDp * pixelsPerDp).toDp(),
            (configuration.screenHeightDp * pixelsPerDp).toDp()
        )
    }
}

@Composable
fun rememberWindowSize(): WindowSize {
    val (widthDp, _) = windowSizeDp()
    return remember(widthDp) {
        WindowSize(
            widthSizeClass = when {
                widthDp < 600.dp -> WindowWidthSizeClass.Compact
                widthDp < 840.dp -> WindowWidthSizeClass.Medium
                else -> WindowWidthSizeClass.Expanded
            }
        )
    }
}

fun Modifier.contentColumn(maxWidth: Dp = Defaults.ContentMaxWidth): Modifier =
    widthIn(max = maxWidth).fillMaxWidth()

fun centeredGutter(width: Dp, gutter: Dp): Dp =
    maxOf(gutter, (width - Defaults.ContentMaxWidth) / 2 + gutter)
