package com.happy.codes.respiro.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.happy.codes.respiro.core.ui.ProFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RespiroNavigatorTest {

    private val backStack = mutableListOf<NavKey>(TimerRoute)
    private val nav = RespiroNavigator(backStack)

    @Test
    fun `switching tabs replaces the bottom entry instead of pushing`() {
        nav.selectTab(Tab.LOG)
        assertEquals(listOf<NavKey>(LogRoute), backStack)
        assertEquals(Tab.LOG, nav.tab)
    }

    @Test
    fun `overlays stack above the tab and pop back to it`() {
        nav.open(SettingsRoute)
        nav.open(PaywallRoute(ProFeature.PRESETS))
        assertEquals(PaywallRoute(ProFeature.PRESETS), nav.top)
        assertTrue(nav.hasOverlay)
        assertTrue(nav.back())
        assertTrue(nav.back())
        assertEquals(listOf<NavKey>(TimerRoute), backStack)
    }

    @Test
    fun `back on a tab is left to the system`() {
        assertFalse(nav.back())
        assertEquals(listOf<NavKey>(TimerRoute), backStack)
    }

    @Test
    fun `opening the screen already on top does not stack a copy`() {
        nav.open(BarsRoute)
        nav.open(BarsRoute)
        assertEquals(listOf<NavKey>(TimerRoute, BarsRoute), backStack)
    }

    @Test
    fun `selecting a tab closes open overlays`() {
        nav.open(SettingsRoute)
        nav.selectTab(Tab.PLATES)
        assertEquals(listOf<NavKey>(PlatesRoute), backStack)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `tabs cannot be opened as overlays`() {
        nav.open(PlatesRoute)
    }
}
