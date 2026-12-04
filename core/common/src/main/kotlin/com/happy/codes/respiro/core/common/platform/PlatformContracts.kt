package com.happy.codes.respiro.core.common.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

/** Starts the store's purchase flow for Pro; it needs the Activity on screen. */
interface PurchaseLauncher {
    fun launchPurchase(activity: Activity)
}

/** Ad consent (GDPR / US states). No ad is requested until [canRequestAds]. */
interface AdsConsent {
    val canRequestAds: StateFlow<Boolean>
    val privacyOptionsRequired: StateFlow<Boolean>

    fun gatherConsent(activity: Activity)
    fun showPrivacyOptions(activity: Activity)
}
