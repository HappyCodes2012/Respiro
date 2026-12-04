package com.happy.codes.respiro.ui

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.happy.codes.respiro.BuildConfig
import com.happy.codes.respiro.R
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.ui.ProFeature
import com.happy.codes.respiro.core.ads.GatedBanner
import com.happy.codes.respiro.core.domain.BillingMessage
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.designsystem.component.NavItem
import com.happy.codes.respiro.core.designsystem.component.RespiroNavBar
import com.happy.codes.respiro.core.designsystem.component.RespiroTopBar
import com.happy.codes.respiro.feature.log.LogDraft
import com.happy.codes.respiro.feature.log.LogEntrySheet
import com.happy.codes.respiro.feature.log.LiftsManagerScreen
import com.happy.codes.respiro.feature.log.LogScreen
import com.happy.codes.respiro.feature.log.PrFlash
import com.happy.codes.respiro.core.ui.e1rmText
import com.happy.codes.respiro.feature.onerm.OneRmScreen
import com.happy.codes.respiro.feature.paywall.PaywallScreen
import com.happy.codes.respiro.feature.plates.BarsManagerScreen
import com.happy.codes.respiro.feature.plates.PlatesScreen
import com.happy.codes.respiro.feature.plates.WarmupSchemeScreen
import com.happy.codes.respiro.feature.settings.SettingsScreen
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.feature.timer.TimerScreen
import com.happy.codes.respiro.ui.navigation.BarsRoute
import com.happy.codes.respiro.ui.navigation.LiftsRoute
import com.happy.codes.respiro.ui.navigation.LogRoute
import com.happy.codes.respiro.ui.navigation.OneRmRoute
import com.happy.codes.respiro.ui.navigation.PaywallRoute
import com.happy.codes.respiro.ui.navigation.PlatesRoute
import com.happy.codes.respiro.ui.navigation.RespiroNavigator
import com.happy.codes.respiro.ui.navigation.SettingsRoute
import com.happy.codes.respiro.ui.navigation.Tab
import com.happy.codes.respiro.ui.navigation.TabRoute
import com.happy.codes.respiro.ui.navigation.TimerRoute
import com.happy.codes.respiro.ui.navigation.WarmupSchemeRoute
import com.happy.codes.respiro.ui.navigation.forwardTransition
import com.happy.codes.respiro.ui.navigation.popTransition
import com.happy.codes.respiro.ui.navigation.tabMetadata
import kotlinx.coroutines.launch

@StringRes
private fun BillingMessage.text(): Int = when (this) {
    BillingMessage.PENDING -> R.string.billing_pending
    BillingMessage.ERROR -> R.string.billing_error
    BillingMessage.UNAVAILABLE -> R.string.billing_unavailable
    BillingMessage.RESTORED_NONE -> R.string.billing_restored_none
    BillingMessage.THANKS -> R.string.billing_thanks
}

@Composable
fun RespiroAppUi(viewModel: AppViewModel = hiltViewModel()) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(TimerRoute)
    val navigator = remember(backStack) { RespiroNavigator(backStack) }
    val top = navigator.top
    val onTabs = !navigator.hasOverlay
    val goBack: () -> Unit = { navigator.back() }

    val snackbar = remember { SnackbarHostState() }
    val message = ui.billingMessage
    val messageText = message?.let { stringResource(it.text()) }
    LaunchedEffect(message, messageText) {
        if (messageText != null) {
            viewModel.consumeBillingMessage()
            snackbar.showSnackbar(messageText)
        }
    }

    // "Rest over" takes over the app bar and content with the accent colour.
    val takeover = onTabs && navigator.tab == Tab.TIMER && ui.timer is TimerState.Finished
    val ground by animateColorAsState(
        if (takeover) RespiroColors.Accent else RespiroColors.Ground,
        RespiroMotion.eased(RespiroMotion.LONG),
        label = "ground",
    )
    // Text and logo fade alongside the ground; snapping them would flash lime-on-lime mid-fade.
    val onGround by animateColorAsState(
        if (takeover) RespiroColors.Ground else RespiroColors.Chalk,
        RespiroMotion.eased(RespiroMotion.LONG),
        label = "onGround",
    )
    val logo by animateColorAsState(
        if (takeover) RespiroColors.Ground else RespiroColors.Accent,
        RespiroMotion.eased(RespiroMotion.LONG),
        label = "logo",
    )
    DarkStatusBarIcons(enabled = takeover)

    val openPaywall = { feature: ProFeature? -> navigator.open(PaywallRoute(feature)) }

    // Log: the quick-entry sheet lives here so any tab can open it.
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val settings = ui.settings
    val isPro = ui.isPro
    var logLift by rememberSaveable { mutableStateOf(Lift.SQUAT) }
    var logDraft by remember { mutableStateOf<LogDraft?>(null) }
    var prFlash by remember { mutableStateOf<PrFlash?>(null) }
    var platesLoad by rememberSaveable { mutableStateOf<Long?>(null) }
    val openLog = { lift: Lift -> logDraft = LogDraft(lift, unit = settings.unit) }
    val logStep = (settings.platesFor(isPro).filter { it.pairs > 0 }.minOfOrNull { it.weight } ?: Weights.fromUnits(1.25)) * 2
    val deleteSet = { entry: LogEntry -> viewModel.delete(entry) }

    // One-shot results from the view model: snackbars, Undo and the PR moment.
    // The collector outlives recompositions, so it reads the latest screen and unit.
    val currentTop by rememberUpdatedState(top)
    val currentUnit by rememberUpdatedState(settings.unit)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AppEvent.Deleted -> scope.launch {
                    val undo = snackbar.showSnackbar(resources.getString(R.string.log_deleted), resources.getString(UiR.string.tray_undo), withDismissAction = false)
                    if (undo == SnackbarResult.ActionPerformed) viewModel.undoDelete(event.entry)
                }
                is AppEvent.Repeated -> {
                    logLift = event.lift
                    scope.launch { snackbar.showSnackbar(resources.getQuantityString(R.plurals.log_saved, 1, 1)) }
                }
                is AppEvent.Logged -> {
                    val logged = event.result
                    val unit = currentUnit
                    logLift = event.lift
                    // Only the first of several identical sets beats the old best.
                    if (logged.isPr) prFlash = PrFlash(event.lift, logged.ids.take(1).toSet(), logged.previousBest, main = logged.entry.isMain)
                    if (currentTop != LogRoute) {
                        val text = if (logged.isPr) {
                            resources.getString(R.string.log_saved_pr, e1rmText(resources, logged.entry.e1rm(unit) ?: 0.0, unit))
                        } else {
                            resources.getQuantityString(R.plurals.log_saved, event.sets, event.sets)
                        }
                        scope.launch { snackbar.showSnackbar(text) }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = ground,
        contentColor = onGround,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            RespiroTopBar(
                title = when (top) {
                    is TabRoute -> null
                    SettingsRoute -> stringResource(R.string.settings_title)
                    is PaywallRoute -> stringResource(UiR.string.settings_pro)
                    BarsRoute -> stringResource(UiR.string.bars_title)
                    WarmupSchemeRoute -> stringResource(R.string.scheme_title)
                    LiftsRoute -> stringResource(R.string.lifts_title)
                },
                onBack = if (onTabs) null else goBack,
                onSettings = if (onTabs) { { navigator.open(SettingsRoute) } } else null,
                contentColor = onGround,
                logoColor = logo,
                modifier = Modifier.background(ground),
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(RespiroColors.Nav)
                    .animateContentSize(RespiroMotion.size)
                    .then(if (onTabs) Modifier else Modifier.navigationBarsPadding()),
            ) {
                // Banners never cover content: they sit above the nav bar, below every screen's controls.
                if (top !is PaywallRoute && ui.showBanner) GatedBanner(BuildConfig.BANNER_AD_UNIT_ID)
                if (onTabs) {
                    val items = Tab.entries.map { NavItem(stringResource(it.label), it.icon) }
                    RespiroNavBar(items, selected = navigator.tab.ordinal, onSelect = { navigator.selectTab(Tab.entries[it]) })
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val screen = Modifier.fillMaxSize()
        // Each tab keeps its scroll and inputs while you visit the others: tab entries leave the
        // back stack when you switch, so their state lives in this holder rather than the entry's.
        val tabStates = rememberSaveableStateHolder()
        val tabContent: @Composable (Tab, @Composable () -> Unit) -> Unit = { tab, content ->
            tabStates.SaveableStateProvider(tab, content)
        }
        NavDisplay(
            backStack = backStack,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            onBack = goBack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                // Each screen's ViewModel lives as long as its entry: closing Settings clears it.
                rememberViewModelStoreNavEntryDecorator(),
            ),
            transitionSpec = { forwardTransition() },
            popTransitionSpec = { popTransition() },
            predictivePopTransitionSpec = { popTransition() },
            entryProvider = entryProvider {
                entry<TimerRoute>(metadata = tabMetadata(Tab.TIMER)) {
                    tabContent(Tab.TIMER) {
                        TimerScreen(
                            onLogAfterRest = { last -> if (last == null) openLog(logLift) else viewModel.repeat(last) },
                            modifier = screen,
                        )
                    }
                }
                entry<PlatesRoute>(metadata = tabMetadata(Tab.PLATES)) {
                    tabContent(Tab.PLATES) {
                        PlatesScreen(
                            loadRequest = platesLoad,
                            onLoadHandled = { platesLoad = null },
                            onOpenPaywall = openPaywall,
                            onOpenBars = { navigator.open(BarsRoute) },
                            onOpenScheme = { navigator.open(WarmupSchemeRoute) },
                            onLogSet = openLog,
                            onOpenOneRm = { navigator.selectTab(Tab.ONE_RM) },
                            modifier = screen,
                        )
                    }
                }
                entry<OneRmRoute>(metadata = tabMetadata(Tab.ONE_RM)) {
                    tabContent(Tab.ONE_RM) {
                        OneRmScreen(
                            onLogSet = { weight, reps -> logDraft = LogDraft(logLift, weight, settings.unit, reps) },
                            modifier = screen,
                        )
                    }
                }
                entry<LogRoute>(metadata = tabMetadata(Tab.LOG)) {
                    tabContent(Tab.LOG) {
                        LogScreen(
                            lift = logLift,
                            onLift = { logLift = it },
                            pr = prFlash,
                            onPrShown = { prFlash = null },
                            onLogSet = openLog,
                            onEdit = { logDraft = LogDraft.edit(it) },
                            onDelete = deleteSet,
                            onLoadInPlates = { entry ->
                                platesLoad = entry.weightIn(settings.unit)
                                navigator.selectTab(Tab.PLATES)
                            },
                            onOpenOneRm = { navigator.selectTab(Tab.ONE_RM) },
                            onOpenPaywall = openPaywall,
                            modifier = screen,
                        )
                    }
                }
                entry<SettingsRoute> {
                    SettingsScreen(
                        onOpenPaywall = openPaywall,
                        onOpenBars = { navigator.open(BarsRoute) },
                        onOpenScheme = { navigator.open(WarmupSchemeRoute) },
                        onOpenLifts = { navigator.open(LiftsRoute) },
                        versionName = BuildConfig.VERSION_NAME,
                        showDebugTools = BuildConfig.DEBUG,
                        modifier = screen,
                    )
                }
                entry<PaywallRoute> { route -> PaywallScreen(route.feature, screen) }
                entry<BarsRoute> { BarsManagerScreen(screen) }
                entry<WarmupSchemeRoute> { WarmupSchemeScreen(onSaved = goBack, modifier = screen) }
                entry<LiftsRoute> { LiftsManagerScreen(screen) }
            },
        )
    }

    logDraft?.let { draft ->
        LogEntrySheet(
            draft = draft,
            step = logStep,
            isPro = isPro,
            variations = { lift -> settings.variationsFor(isPro, lift) },
            lastSet = viewModel::lastSet,
            onSave = { new ->
                logDraft = null
                viewModel.log(new)
            },
            onUpdate = { entry ->
                logDraft = null
                viewModel.update(entry)
            },
            onDismiss = { logDraft = null },
        )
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
