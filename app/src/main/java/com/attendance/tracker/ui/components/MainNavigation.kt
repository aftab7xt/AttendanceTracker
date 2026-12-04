package com.attendance.tracker.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

enum class MainTab(val title: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.CalendarToday),
    SUBJECTS("Subjects", Icons.Rounded.MenuBook),
    HISTORY("History", Icons.Rounded.History),
    SYNC("Sync", Icons.Rounded.Sync),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

suspend fun PagerState.turnTo(tab: MainTab) {
    val distance = tab.ordinal - currentPage
    if (abs(distance) > 1) {
        scrollToPage(tab.ordinal - distance.sign)
    }
    animateScrollToPage(tab.ordinal)
}

@Composable
fun MainPagerScaffold(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    swipeEnabled: Boolean = true,
    page: @Composable (tab: MainTab, bottomBarHeight: Dp) -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentTab = { MainTab.entries[pagerState.currentPage] }
    val selectTab: (MainTab) -> Unit = { target ->
        scope.launch { pagerState.turnTo(target) }
    }

    BackHandler(enabled = currentTab() != MainTab.TODAY) {
        selectTab(MainTab.TODAY)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isLandscape()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                MainNavigationSidebar(
                    current = currentTab,
                    onSelect = selectTab,
                    modifier = Modifier.statusBarsPadding()
                )
                VerticalDivider(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(vertical = 20.dp)
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    userScrollEnabled = swipeEnabled,
                    key = { index -> MainTab.entries[index] }
                ) { index ->
                    page(MainTab.entries[index], 0.dp)
                }
            }
        } else {
            val barHaze = rememberHazeState()
            FloatingBarsLayout(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    val activeTab = currentTab()
                    CompositionLocalProvider(LocalBackdropHaze provides barHaze) {
                        FloatingPillBar(
                            items = MainTab.entries.map { tab ->
                                FloatingPillItem(
                                    icon = tab.icon,
                                    label = tab.title,
                                    onClick = { selectTab(tab) },
                                    selected = tab == activeTab
                                )
                            }
                        )
                    }
                }
            ) { _, bottomBarHeight ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(barHaze),
                    userScrollEnabled = swipeEnabled,
                    key = { index -> MainTab.entries[index] }
                ) { index ->
                    page(MainTab.entries[index], bottomBarHeight)
                }
            }
        }
    }
}

@Composable
private fun MainNavigationSidebar(
    current: () -> MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = current()
    Column(
        modifier = modifier
            .width(210.dp)
            .fillMaxHeight()
            .padding(horizontal = Defaults.SpaceMedium, vertical = Defaults.SpaceExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Defaults.SpaceMedium, Alignment.CenterVertically)
    ) {
        MainTab.entries.forEach { tab ->
            GlassButton(
                icon = tab.icon,
                label = tab.title,
                selected = tab == activeTab,
                onClick = { onSelect(tab) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
