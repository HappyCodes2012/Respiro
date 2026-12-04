package com.happy.codes.respiro.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.happy.codes.respiro.R
import com.happy.codes.respiro.core.ui.ProFeature
import kotlinx.serialization.Serializable
import com.happy.codes.respiro.core.designsystem.R as DesignR

/** The bottom-bar tabs, in bar order. */
enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    TIMER(R.string.tab_timer, DesignR.drawable.ic_timer),
    PLATES(R.string.tab_plates, DesignR.drawable.ic_plates),
    ONE_RM(R.string.tab_one_rm, DesignR.drawable.ic_one_rm),
    LOG(R.string.tab_log, DesignR.drawable.ic_log),
    ;

    val route: TabRoute
        get() = when (this) {
            TIMER -> TimerRoute
            PLATES -> PlatesRoute
            ONE_RM -> OneRmRoute
            LOG -> LogRoute
        }
}

/**
 * Everything the back stack can hold. Saved with kotlinx-serialization, so the stack survives
 * process death. Shape: exactly one [TabRoute] at the bottom, overlays stacked above it.
 */
@Serializable
sealed interface RespiroRoute : NavKey

@Serializable
sealed interface TabRoute : RespiroRoute {
    val tab: Tab
}

@Serializable
data object TimerRoute : TabRoute {
    override val tab: Tab get() = Tab.TIMER
}

@Serializable
data object PlatesRoute : TabRoute {
    override val tab: Tab get() = Tab.PLATES
}

@Serializable
data object OneRmRoute : TabRoute {
    override val tab: Tab get() = Tab.ONE_RM
}

@Serializable
data object LogRoute : TabRoute {
    override val tab: Tab get() = Tab.LOG
}

@Serializable
data object SettingsRoute : RespiroRoute

/** [feature] is the locked control that was tapped: the paywall opens on its row. */
@Serializable
data class PaywallRoute(val feature: ProFeature? = null) : RespiroRoute

@Serializable
data object BarsRoute : RespiroRoute

@Serializable
data object WarmupSchemeRoute : RespiroRoute

@Serializable
data object LiftsRoute : RespiroRoute
