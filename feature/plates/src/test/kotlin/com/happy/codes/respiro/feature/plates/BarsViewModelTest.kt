package com.happy.codes.respiro.feature.plates

import app.cash.turbine.test
import com.happy.codes.respiro.core.domain.SavedBar
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BarsViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val vm by lazy { BarsViewModel(settings) }

    @Test
    fun `picking a bar makes it the bar in use`() = runTest {
        vm.use(SavedBar("Axle", 1_500))
        assertEquals(1_500L, settings.current().barWeight)
    }

    @Test
    fun `bar list edits show up in the state`() = runTest {
        val bars = listOf(SavedBar("Axle", 1_500), SavedBar("Deadlift bar", 2_000))
        vm.settings.test {
            vm.setBars(bars)
            assertEquals(bars, expectMostRecentItem()!!.savedBars)
        }
    }
}
