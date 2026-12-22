package com.michaelnamara.kmmtemplate.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * 產生要交給 `NavDisplay(entries = …)` 的 entries。
 *
 * 每個 tab（包含目前看不到的）都各自裝飾一次，且使用各自的 decorator：
 * - 切走再切回來時，捲動位置、rememberSaveable、ViewModel 都還在
 * - 不同 tab 開了相同的 key（例如兩邊都開了同一個 DetailKey）也不會共用狀態
 */
@Composable
fun NavigationState.rememberVisibleEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val entriesByTab = LinkedHashMap<NavKey, List<NavEntry<NavKey>>>()
    for ((tab, backStack) in backStacks) {
        key(tab) {
            val decorators = listOf(
                // 每個 entry 各自保存 rememberSaveable 狀態
                rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                // 每個 entry 各自擁有 ViewModelStore，pop 時自動清除 ViewModel
                rememberViewModelStoreNavEntryDecorator<NavKey>(),
            )
            entriesByTab[tab] = rememberDecoratedNavEntries(backStack, decorators, entryProvider)
        }
    }
    return visibleTabs.flatMap { entriesByTab.getValue(it) }
}
