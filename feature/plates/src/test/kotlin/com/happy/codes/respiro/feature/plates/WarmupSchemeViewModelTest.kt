package com.happy.codes.respiro.feature.plates

import com.happy.codes.respiro.core.domain.WarmupScheme
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WarmupSchemeViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val vm by lazy { WarmupSchemeViewModel(settings) }

    @Test
    fun `navigates back only once the scheme is stored`() = runTest {
        val scheme = WarmupScheme("Mine", WarmupScheme.STANDARD.steps.take(2))
        var storedWhenNavigating: WarmupScheme? = null
        var navigated = false
        vm.save(scheme) {
            navigated = true
            storedWhenNavigating = settings.settings.value.customWarmup
        }
        assertTrue(navigated)
        assertEquals(scheme, storedWhenNavigating)
    }
}
