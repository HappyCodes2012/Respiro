package com.happy.codes.respiro.core.domain.testing

import com.happy.codes.respiro.core.domain.BillingMessage
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeEntitlementRepository(pro: Boolean = false) : EntitlementRepository {
    override val isPro = MutableStateFlow(pro)
    override val debugPro = MutableStateFlow(false)
    override val price = MutableStateFlow<String?>(null)
    override val message = MutableStateFlow<BillingMessage?>(null)
    val refreshes = mutableListOf<Boolean>()

    override suspend fun refresh(userInitiated: Boolean) {
        refreshes += userInitiated
    }

    override fun consumeMessage() {
        message.value = null
    }

    override fun setDebugPro(enabled: Boolean) {
        debugPro.value = enabled
        isPro.value = enabled
    }
}
