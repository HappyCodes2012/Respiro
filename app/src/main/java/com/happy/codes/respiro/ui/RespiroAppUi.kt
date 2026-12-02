package com.happy.codes.respiro.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.ads.GatedBanner
import com.happy.codes.respiro.billing.BillingMessage
import com.happy.codes.respiro.domain.TimerState
import com.happy.codes.respiro.ui.components.NavItem
import com.happy.codes.respiro.ui.components.RespiroNavBar
import com.happy.codes.respiro.ui.components.RespiroTopBar
import com.happy.codes.respiro.ui.onerm.OneRmScreen
import com.happy.codes.respiro.ui.paywall.PaywallScreen
import com.happy.codes.respiro.ui.plates.PlatesScreen
import com.happy.codes.respiro.ui.settings.SettingsScreen
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.timer.TimerScreen

enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    TIMER(R.string.tab_timer, R.drawable.ic_timer),
    PLATES(R.string.tab_plates, R.drawable.ic_plates),
    ONE_RM(R.string.tab_one_rm, R.drawable.ic_one_rm),
}

enum class Overlay { SETTINGS, PAYWALL }

@StringRes
private fun BillingMessage.text(): Int = when (this) {
    BillingMessage.PENDING -> R.string.billing_pending
    BillingMessage.ERROR -> R.string.billing_error
    BillingMessage.UNAVAILABLE -> R.string.billing_unavailable
    BillingMessage.RESTORED_NONE -> R.string.billing_restored_none
    BillingMessage.THANKS -> R.string.billing_thanks
}

@Composable
fun RespiroAppUi() {
    val container = LocalAppContainer.current
    var tab by rememberSaveable { mutableStateOf(Tab.TIMER) }
    var overlays by rememberSaveable { mutableStateOf(listOf<Overlay>()) }
    val top = overlays.lastOrNull()
    val goBack = { overlays = overlays.dropLast(1) }
    BackHandler(enabled = top != null, onBack = goBack)

    val snackbar = remember { SnackbarHostState() }
    val message by container.billing.message.collectAsStateWithLifecycle()
    val messageText = message?.let { stringResource(it.text()) }
    LaunchedEffect(message, messageText) {
        if (messageText != null) {
            container.billing.consumeMessage()
            snackbar.showSnackbar(messageText)
        }
    }

    // "Rest over" takes over the app bar and content with the accent colour.
    val timerState by container.timerController.state.collectAsStateWithLifecycle()
    val takeover = top == null && tab == Tab.TIMER && timerState is TimerState.Finished
    val ground by animateColorAsState(if (takeover) RespiroColors.Accent else RespiroColors.Ground, label = "ground")
    val onGround = if (takeover) RespiroColors.Ground else RespiroColors.Chalk
    DarkStatusBarIcons(enabled = takeover)

    val openSettings = { overlays = listOf(Overlay.SETTINGS) }

    Scaffold(
        containerColor = ground,
        contentColor = onGround,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            RespiroTopBar(
                title = when (top) {
                    null -> null
                    Overlay.SETTINGS -> stringResource(R.string.settings_title)
                    Overlay.PAYWALL -> stringResource(R.string.settings_pro)
                },
                onBack = if (top != null) goBack else null,
                onSettings = if (top == null) openSettings else null,
                contentColor = onGround,
                logoColor = if (takeover) RespiroColors.Ground else RespiroColors.Accent,
                modifier = Modifier.background(ground),
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(RespiroColors.Nav)
                    .then(if (top != null) Modifier.navigationBarsPadding() else Modifier),
            ) {
                // Banners never cover content: they sit above the nav bar, below every screen's controls.
                if (top != Overlay.PAYWALL) GatedBanner()
                if (top == null) {
                    val items = Tab.entries.map { NavItem(stringResource(it.label), it.icon) }
                    RespiroNavBar(items, selected = tab.ordinal, onSelect = { tab = Tab.entries[it] })
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val modifier = Modifier
            .padding(padding)
            .fillMaxSize()
        when (top) {
            null -> when (tab) {
                Tab.TIMER -> TimerScreen(modifier)
                Tab.PLATES -> PlatesScreen(onOpenSettings = openSettings, modifier = modifier)
                Tab.ONE_RM -> OneRmScreen(modifier)
            }
            Overlay.SETTINGS -> SettingsScreen(onOpenPaywall = { overlays = overlays + Overlay.PAYWALL }, modifier = modifier)
            Overlay.PAYWALL -> PaywallScreen(modifier)
        }
    }
}

/** Dark status-bar icons only while the lime takeover sits under them. */
@Composable
private fun DarkStatusBarIcons(enabled: Boolean) {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, enabled) {
        // Posted so it lands after the window is attached; set any earlier and the system
        // re-applies the edge-to-edge default (light icons) on first draw.
        val apply = Runnable { WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = enabled }
        view.post(apply)
        onDispose { view.removeCallbacks(apply) }
    }
}
