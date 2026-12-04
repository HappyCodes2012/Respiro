package com.happy.codes.respiro.core.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.happy.codes.respiro.core.domain.BillingMessage
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.common.platform.PurchaseLauncher
import com.happy.codes.respiro.core.common.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One-time "Respiro Pro" unlock through Google Play Billing.
 *
 * Purchases are verified on-device only (no backend). [isPro] starts from the last cached
 * value so Pro users never see an ad flash while Play is connecting.
 */
@Singleton
class PlayBillingRepository @Inject constructor(
    @ApplicationContext context: Context,
    @ApplicationScope private val scope: CoroutineScope,
    private val settings: SettingsRepository,
) : EntitlementRepository, PurchaseLauncher, PurchasesUpdatedListener {

    private val owned = MutableStateFlow(false)
    private val debugOverride = MutableStateFlow(false)

    override val isPro: StateFlow<Boolean> = combine(owned, debugOverride) { a, b -> a || b }
        .stateIn(scope, SharingStarted.Eagerly, false)

    override val debugPro: StateFlow<Boolean> = debugOverride.asStateFlow()

    private val _price = MutableStateFlow<String?>(null)
    override val price: StateFlow<String?> = _price.asStateFlow()

    private val _message = MutableStateFlow<BillingMessage?>(null)
    override val message: StateFlow<BillingMessage?> = _message.asStateFlow()

    private var productDetails: ProductDetails? = null

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch { if (settings.current().proCached) owned.value = true }
    }

    fun connect() {
        if (client.isReady) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch { refresh() }
                }
            }

            override fun onBillingServiceDisconnected() = Unit // auto-reconnection is enabled
        })
    }

    /** Re-reads owned purchases (this is also "restore purchase") and the product price. */
    override suspend fun refresh(userInitiated: Boolean) {
        if (!client.isReady) {
            if (userInitiated) _message.value = BillingMessage.UNAVAILABLE
            connect()
            return
        }
        val purchases = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        )
        if (purchases.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            handlePurchases(purchases.purchasesList, authoritative = true)
            if (userInitiated && !owned.value) _message.value = BillingMessage.RESTORED_NONE
        } else if (userInitiated) {
            _message.value = BillingMessage.UNAVAILABLE
        }
        if (productDetails == null) loadProductDetails()
    }

    private suspend fun loadProductDetails() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRO_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()
        val result = client.queryProductDetails(params)
        productDetails = result.productDetailsList?.firstOrNull()
        _price.value = productDetails?.oneTimePurchaseOfferDetails?.formattedPrice
    }

    override fun launchPurchase(activity: Activity) {
        val details = productDetails
        if (details == null) {
            _message.value = BillingMessage.UNAVAILABLE
            scope.launch { refresh() }
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()),
            )
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) _message.value = BillingMessage.ERROR
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK ->
                scope.launch { handlePurchases(purchases.orEmpty(), authoritative = false) }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { refresh() }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> _message.value = BillingMessage.ERROR
        }
    }

    /**
     * @param authoritative true when [list] is the full set of owned purchases, so an absent
     * Pro purchase means it was refunded and Pro is revoked.
     */
    private suspend fun handlePurchases(list: List<Purchase>, authoritative: Boolean) {
        val pro = list.filter { PRO_PRODUCT_ID in it.products }
        val purchased = pro.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        if (pro.any { it.purchaseState == Purchase.PurchaseState.PENDING }) _message.value = BillingMessage.PENDING

        purchased.filterNot { it.isAcknowledged }.forEach {
            // Unacknowledged purchases are refunded by Play after 3 days.
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build())
        }

        val has = purchased.isNotEmpty()
        if (has || authoritative) {
            if (has && !owned.value && !authoritative) _message.value = BillingMessage.THANKS
            owned.value = has
            settings.setProCached(has)
        }
    }

    override fun consumeMessage() {
        _message.value = null
    }

    /** Debug builds only: lets you try Pro screens without a Play test purchase. */
    override fun setDebugPro(enabled: Boolean) {
        debugOverride.value = enabled
    }

    companion object {
        /** Create this one-time product in Play Console > Monetize > In-app products. */
        const val PRO_PRODUCT_ID = "pro_unlock"
    }
}
