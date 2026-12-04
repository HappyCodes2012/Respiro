package com.happy.codes.respiro.core.testing

import android.app.Activity
import com.happy.codes.respiro.core.common.platform.AdsConsent
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAdsConsent(canRequest: Boolean = true) : AdsConsent {
    override val canRequestAds = MutableStateFlow(canRequest)
    override val privacyOptionsRequired = MutableStateFlow(false)
    override fun gatherConsent(activity: Activity) = Unit
    override fun showPrivacyOptions(activity: Activity) = Unit
}
