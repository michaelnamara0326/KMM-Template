package com.michaelnamara.kmmtemplate.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationStateTest {

    private data object TabA : NavKey
    private data object TabB : NavKey
    private data class Page(val id: Int) : NavKey

    private fun state(backNavigatesToStartTab: Boolean) = NavigationState(
        startTab = TabA,
        backStacks = linkedMapOf(
            TabA to NavBackStack<NavKey>(TabA),
            TabB to NavBackStack<NavKey>(TabB),
        ),
        currentTabState = mutableStateOf(TabA),
        backNavigatesToStartTab = backNavigatesToStartTab,
    )

    @Test
    fun navigatePushesOntoCurrentTabOnly() {
        val state = state(backNavigatesToStartTab = true)
        state.selectTab(TabB)
        state.navigate(Page(1))

        assertEquals(listOf<NavKey>(TabB, Page(1)), state.backStacks.getValue(TabB).toList())
        assertEquals(listOf<NavKey>(TabA), state.backStacks.getValue(TabA).toList())
        assertEquals(Page(1), state.currentKey)
    }

    @Test
    fun switchingTabsKeepsEachTabsStack() {
        val state = state(backNavigatesToStartTab = true)
        state.navigate(Page(1))
        state.selectTab(TabB)
        state.navigate(Page(2))
        state.selectTab(TabA)

        assertEquals(Page(1), state.currentKey)
        state.selectTab(TabB)
        assertEquals(Page(2), state.currentKey)
    }

    @Test
    fun reselectingCurrentTabPopsToRoot() {
        val state = state(backNavigatesToStartTab = true)
        state.navigate(Page(1))
        state.navigate(Page(2))
        state.selectTab(TabA)

        assertEquals(listOf<NavKey>(TabA), state.currentBackStack.toList())
        assertFalse(state.lastChangeWasTabSwitch)
    }

    @Test
    fun backPopsWithinTabFirst() {
        val state = state(backNavigatesToStartTab = true)
        state.selectTab(TabB)
        state.navigate(Page(1))

        assertTrue(state.goBack())
        assertEquals(TabB, state.currentTab)
        assertEquals(TabB, state.currentKey)
    }

    @Test
    fun androidBackFromTabRootReturnsToStartTabThenExits() {
        val state = state(backNavigatesToStartTab = true)
        state.selectTab(TabB)
        assertEquals(listOf<NavKey>(TabA, TabB), state.visibleTabs)

        assertTrue(state.goBack())
        assertEquals(TabA, state.currentTab)
        assertEquals(listOf<NavKey>(TabA), state.visibleTabs)

        assertFalse(state.goBack(), "start tab root should hand back to the system")
    }

    @Test
    fun iosBackFromTabRootIsNotHandled() {
        val state = state(backNavigatesToStartTab = false)
        state.selectTab(TabB)

        assertEquals(listOf<NavKey>(TabB), state.visibleTabs)
        assertFalse(state.goBack())
        assertEquals(TabB, state.currentTab)
    }

    @Test
    fun navigateInTabSwitchesAndPushes() {
        val state = state(backNavigatesToStartTab = true)
        state.navigateInTab(TabB, Page(3))

        assertEquals(TabB, state.currentTab)
        assertEquals(listOf<NavKey>(TabB, Page(3)), state.currentBackStack.toList())
        assertTrue(state.lastChangeWasTabSwitch)
    }

    @Test
    fun tabSwitchFlagTracksLastChange() {
        val state = state(backNavigatesToStartTab = true)
        state.selectTab(TabB)
        assertTrue(state.lastChangeWasTabSwitch)

        state.navigate(Page(1))
        assertFalse(state.lastChangeWasTabSwitch)
    }
}
