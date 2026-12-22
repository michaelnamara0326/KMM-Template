package com.michaelnamara.kmmtemplate.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.savedstate.serialization.SavedStateConfiguration

/**
 * 底部 tab 的導航狀態：每個 tab 各有一條 [NavBackStack]，切換 tab 不會清掉其他 tab 的頁面。
 *
 * 返回規則依平台（見 [PlatformNavigation.backNavigatesToStartTab]）：
 * - 先退目前 tab 的 stack
 * - 已在 tab 第一頁時：Android 回到起始 tab；iOS 不處理（交給系統，iOS 的 tab 第一頁本來就沒有返回）
 *
 * Feature 不直接拿到這個物件，而是透過 callback（如 `onOpenDetail`）往外丟，
 * 由 App 層（navigation/AppNavigation.kt）決定實際要跳去哪裡，這樣 feature 之間不會互相依賴。
 */
@Stable
class NavigationState(
    val startTab: NavKey,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
    currentTabState: MutableState<NavKey>,
    private val backNavigatesToStartTab: Boolean = PlatformNavigation.backNavigatesToStartTab,
) {
    init {
        require(startTab in backStacks) { "startTab $startTab must be one of the tabs" }
        require(backStacks.values.none { it.isEmpty() }) { "Every tab back stack needs a root key" }
    }

    private var currentTabValue by currentTabState

    /** 目前選中的 tab（即該 tab 根頁面的 key）。 */
    val currentTab: NavKey get() = currentTabValue

    /** 最近一次狀態變化是否為「切換 tab」，用來決定轉場動畫。 */
    var lastChangeWasTabSwitch: Boolean by mutableStateOf(false)
        private set

    val currentBackStack: NavBackStack<NavKey> get() = backStacks.getValue(currentTab)

    val currentKey: NavKey get() = currentBackStack.last()

    /**
     * 畫面上要串接顯示的 tab（依序）。
     * Android 在非起始 tab 時會把起始 tab 墊在下面，返回手勢就能自然退回起始 tab。
     */
    val visibleTabs: List<NavKey>
        get() = if (backNavigatesToStartTab && currentTab != startTab) {
            listOf(startTab, currentTab)
        } else {
            listOf(currentTab)
        }

    /** 在目前的 tab 內推進新頁面。 */
    fun navigate(key: NavKey) {
        currentBackStack.add(key)
        lastChangeWasTabSwitch = false
    }

    /** 點擊底部 tab：切換過去；若點的是目前的 tab，則回到該 tab 的第一頁。 */
    fun selectTab(tab: NavKey) {
        requireTab(tab)
        if (tab == currentTab) {
            popToRoot(tab)
        } else {
            currentTabValue = tab
            lastChangeWasTabSwitch = true
        }
    }

    /** 跨 tab 跳轉：切到 [tab] 並在它的 stack 上推進 [key]（保留該 tab 原有的頁面）。 */
    fun navigateInTab(tab: NavKey, key: NavKey) {
        requireTab(tab)
        val switched = tab != currentTab
        currentTabValue = tab
        backStacks.getValue(tab).add(key)
        lastChangeWasTabSwitch = switched
    }

    /** @return 是否有處理返回；回傳 false 代表應交給系統（例如離開 App）。 */
    fun goBack(): Boolean {
        val stack = currentBackStack
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            lastChangeWasTabSwitch = false
            return true
        }
        if (backNavigatesToStartTab && currentTab != startTab) {
            currentTabValue = startTab
            lastChangeWasTabSwitch = false
            return true
        }
        return false
    }

    private fun popToRoot(tab: NavKey) {
        val stack = backStacks.getValue(tab)
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        lastChangeWasTabSwitch = false
    }

    private fun requireTab(tab: NavKey) {
        require(tab in backStacks) { "$tab is not a top-level tab" }
    }
}

/**
 * 建立可在設定變更 / process death 後還原的 [NavigationState]。
 *
 * @param configuration 必須在 serializersModule 註冊所有 NavKey 子類別（iOS 沒有反射可用），
 *   用 [navKeySavedStateConfiguration] 建立。
 * @param tabs 所有 tab 的根頁面 key，順序固定；必須包含 [startTab]。
 */
@Composable
fun rememberNavigationState(
    configuration: SavedStateConfiguration,
    startTab: NavKey,
    tabs: List<NavKey>,
): NavigationState {
    val backStacks = LinkedHashMap<NavKey, NavBackStack<NavKey>>()
    for (tab in tabs) {
        // key(tab)：讓每條 stack 有獨立的保存位置
        key(tab) {
            backStacks[tab] = rememberNavBackStack(configuration, tab)
        }
    }

    // 目前的 tab 以索引保存（Int 在各平台都可直接保存）
    val currentTab = rememberSaveable(
        saver = Saver<MutableState<NavKey>, Int>(
            save = { tabs.indexOf(it.value) },
            restore = { index -> mutableStateOf(tabs.getOrElse(index) { startTab }) },
        ),
    ) { mutableStateOf(startTab) }

    return remember(currentTab, *backStacks.values.toTypedArray()) {
        NavigationState(startTab, backStacks, currentTab)
    }
}
