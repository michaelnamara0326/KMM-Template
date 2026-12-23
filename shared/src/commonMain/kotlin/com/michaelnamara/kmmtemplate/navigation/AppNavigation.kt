package com.michaelnamara.kmmtemplate.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.defaultPopTransitionSpec
import androidx.navigation3.ui.defaultTransitionSpec
import com.michaelnamara.kmmtemplate.core.navigation.HideTabBar
import com.michaelnamara.kmmtemplate.core.navigation.NavigationState
import com.michaelnamara.kmmtemplate.core.navigation.PlatformNavigation
import com.michaelnamara.kmmtemplate.core.navigation.navKeySavedStateConfiguration
import com.michaelnamara.kmmtemplate.core.navigation.rememberNavigationState
import com.michaelnamara.kmmtemplate.core.navigation.rememberVisibleEntries
import com.michaelnamara.kmmtemplate.feature.detail.navigation.DetailKey
import com.michaelnamara.kmmtemplate.feature.detail.navigation.detailEntry
import com.michaelnamara.kmmtemplate.feature.detail.navigation.detailNavKeys
import com.michaelnamara.kmmtemplate.feature.home.navigation.homeEntry
import com.michaelnamara.kmmtemplate.feature.home.navigation.homeNavKeys
import com.michaelnamara.kmmtemplate.feature.settings.navigation.AboutKey
import com.michaelnamara.kmmtemplate.feature.settings.navigation.settingsEntries
import com.michaelnamara.kmmtemplate.feature.settings.navigation.settingsNavKeys
import org.jetbrains.compose.resources.stringResource

/**
 * 新增 feature 時要改的地方：
 * 1. 這裡註冊它的 NavKey（否則 iOS 會在儲存狀態時 crash）
 * 2. 下方 entryProvider 加上它的 entry，並把 callback 接到要去的頁面
 * 3. 如果它是一個底部 tab，在 TopLevelDestination 加一項
 */
internal val AppNavKeyConfiguration = navKeySavedStateConfiguration {
    homeNavKeys()
    detailNavKeys()
    settingsNavKeys()
}

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val navigationState = rememberNavigationState(
        configuration = AppNavKeyConfiguration,
        startTab = TopLevelDestination.start.key,
        tabs = TopLevelDestination.entries.map { it.key },
    )

    // 所有 callback 都在這裡決定去向；navigate() 會推進「目前的 tab」
    val entryProvider = remember(navigationState) {
        entryProvider<NavKey> {
            homeEntry(
                onOpenDetail = { itemId -> navigationState.navigate(DetailKey(itemId)) },
            )
            detailEntry(
                onBack = { navigationState.goBack() },
            )
            settingsEntries(
                onOpenAbout = { navigationState.navigate(AboutKey) },
                onBack = { navigationState.goBack() },
            )
        }
    }
    val entries = navigationState.rememberVisibleEntries(entryProvider)
    val showTabBar = entries.last().metadata[HideTabBar] != true

    Scaffold(
        modifier = modifier,
        // 系統列的 inset 交給 NavigationBar 與各頁面自己的 Scaffold 處理
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = showTabBar,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                AppTabBar(navigationState)
            }
        },
    ) { padding ->
        NavDisplay(
            entries = entries,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // tab 列已經處理了底部系統列，避免頁面內的 Scaffold 再加一次
                .consumeWindowInsets(padding),
            onBack = { navigationState.goBack() },
            transitionSpec = tabAwareTransition(navigationState, defaultTransitionSpec()),
            popTransitionSpec = tabAwareTransition(navigationState, defaultPopTransitionSpec()),
        )
    }
}

@Composable
private fun AppTabBar(navigationState: NavigationState) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = navigationState.currentTab == destination.key,
                onClick = { navigationState.selectTab(destination.key) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
            )
        }
    }
}

/**
 * 一律使用 Nav3 的預設轉場；唯一例外是 iOS 切換 tab 時不做動畫
 * （iOS 預設是推頁的滑動，用在切 tab 會像進入下一頁）。
 */
private fun tabAwareTransition(
    navigationState: NavigationState,
    default: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform,
): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
    if (navigationState.lastChangeWasTabSwitch && !PlatformNavigation.animateTabSwitch) {
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        default()
    }
}
