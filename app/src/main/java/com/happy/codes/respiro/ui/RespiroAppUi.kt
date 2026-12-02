package com.happy.codes.respiro.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.ads.GatedBanner
import com.happy.codes.respiro.billing.BillingMessage
import com.happy.codes.respiro.ui.onerm.OneRmScreen
import com.happy.codes.respiro.ui.paywall.PaywallScreen
import com.happy.codes.respiro.ui.plates.PlatesScreen
import com.happy.codes.respiro.ui.settings.SettingsScreen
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

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when (top) {
                                null -> tab.label
                                Overlay.SETTINGS -> R.string.settings_title
                                Overlay.PAYWALL -> R.string.settings_pro
                            },
                        ),
                    )
                },
                navigationIcon = {
                    if (top != null) {
                        IconButton(onClick = goBack) {
                            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    if (top == null) {
                        IconButton(onClick = { overlays = listOf(Overlay.SETTINGS) }) {
                            Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.action_settings))
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(if (top != null) Modifier.navigationBarsPadding() else Modifier) {
                // Banners never cover content: they sit above the nav bar, below every screen's controls.
                if (top != Overlay.PAYWALL) GatedBanner()
                if (top == null) {
                    NavigationBar {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = t == tab,
                                onClick = { tab = t },
                                icon = { Icon(painterResource(t.icon), contentDescription = null) },
                                label = { Text(stringResource(t.label)) },
                            )
                        }
                    }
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
                Tab.PLATES -> PlatesScreen(modifier)
                Tab.ONE_RM -> OneRmScreen(modifier)
            }
            Overlay.SETTINGS -> SettingsScreen(onOpenPaywall = { overlays = overlays + Overlay.PAYWALL }, modifier = modifier)
            Overlay.PAYWALL -> PaywallScreen(modifier)
        }
    }
}
