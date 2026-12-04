package com.happy.codes.respiro.core.domain.repository

import com.happy.codes.respiro.core.domain.BillingMessage
import kotlinx.coroutines.flow.StateFlow

/** Whether the user owns Respiro Pro, and the store's answers about it. */
interface EntitlementRepository {
    /** Starts from the last cached value so Pro users never see an ad flash while the store connects. */
    val isPro: StateFlow<Boolean>

    /** Debug builds only: Pro forced on for testing. */
    val debugPro: StateFlow<Boolean>

    /** Localized price of the unlock; null until the store answers. */
    val price: StateFlow<String?>

    /** The latest purchase/restore outcome, until [consumeMessage]. */
    val message: StateFlow<BillingMessage?>

    /** Re-reads purchases; [userInitiated] restores also report "nothing to restore". */
    suspend fun refresh(userInitiated: Boolean = false)

    fun consumeMessage()

    fun setDebugPro(enabled: Boolean)
}
