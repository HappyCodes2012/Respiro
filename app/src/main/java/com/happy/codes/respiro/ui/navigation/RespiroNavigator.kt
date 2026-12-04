package com.happy.codes.respiro.ui.navigation

import androidx.navigation3.runtime.NavKey

/**
 * The app's navigation rules on top of the Navigation 3 back stack: one tab at the bottom,
 * overlays (Settings, Pro, managers) stacked above it. Switching tabs replaces the bottom
 * entry instead of pushing, so Back on a tab leaves the app, as on any tab bar.
 */
class RespiroNavigator(private val backStack: MutableList<NavKey>) {

    val top: RespiroRoute get() = backStack.last() as RespiroRoute

    val tab: Tab get() = (backStack.first() as TabRoute).tab

    /** True while an overlay covers the tabs. */
    val hasOverlay: Boolean get() = backStack.size > 1

    fun selectTab(tab: Tab) {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (backStack.first() != tab.route) backStack[0] = tab.route
    }

    fun open(route: RespiroRoute) {
        require(route !is TabRoute) { "Tabs are selected, not opened: $route" }
        if (backStack.last() != route) backStack.add(route)
    }

    /** Pops the top overlay; returns false on a tab, where Back belongs to the system. */
    fun back(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }
}
