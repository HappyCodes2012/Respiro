package com.happy.codes.respiro.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import com.happy.codes.respiro.BuildConfig
import com.happy.codes.respiro.R
import com.happy.codes.respiro.core.designsystem.R as DesignR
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
import kotlinx.coroutines.launch

enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    TIMER(R.string.tab_timer, DesignR.drawable.ic_timer),
    PLATES(R.string.tab_plates, DesignR.drawable.ic_plates),
    ONE_RM(R.string.tab_one_rm, DesignR.drawable.ic_one_rm),
    LOG(R.string.tab_log, DesignR.drawable.ic_log),
}

enum class Overlay { SETTINGS, PAYWALL, BARS, WARMUP_SCHEME, LIFTS }

/** What the content area shows; [depth] is how many overlays are stacked over the tabs. */
private data class Destination(val tab: Tab, val top: Overlay?, val depth: Int)

/**
 * Tabs drift sideways towards the tab you picked; overlays rise from below and sink back
 * on the way out. Short travel and a soft spring keep it calm rather than flashy.
 */
private fun transitionFor(from: Destination, to: Destination): ContentTransform = when {
    to.depth > from.depth ->
        (slideInVertically(RespiroMotion.slide) { it / 8 } + fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM)))
            .togetherWith(fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)) + scaleOut(RespiroMotion.eased(RespiroMotion.MEDIUM), targetScale = 0.97f))
    to.depth < from.depth ->
        (fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM)))
            .togetherWith(slideOutVertically(RespiroMotion.slide) { it / 8 } + fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
            .apply { targetContentZIndex = -1f }
    else -> {
        val dir = if (to.tab.ordinal >= from.tab.ordinal) 1 else -1
        (slideInHorizontally(RespiroMotion.slide) { dir * it / 10 } + fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM, delay = 40)))
            .togetherWith(slideOutHorizontally(RespiroMotion.slide) { -dir * it / 10 } + fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
    }
}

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
    var tab by rememberSaveable { mutableStateOf(Tab.TIMER) }
    var overlays by rememberSaveable { mutableStateOf(listOf<Overlay>()) }
    val top = overlays.lastOrNull()
    val goBack = { overlays = overlays.dropLast(1) }
    BackHandler(enabled = top != null, onBack = goBack)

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
    val takeover = top == null && tab == Tab.TIMER && ui.timer is TimerState.Finished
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

    val openSettings = { overlays = listOf(Overlay.SETTINGS) }
    val open = { o: Overlay -> overlays = overlays + o }
    // The feature a locked control was tapped for: the paywall opens on its row.
    var paywallFeature by rememberSaveable { mutableStateOf<ProFeature?>(null) }
    val openPaywall = { f: ProFeature? ->
        paywallFeature = f
        open(Overlay.PAYWALL)
    }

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
    // The collector outlives recompositions, so it reads the latest tab, overlay and unit.
    val currentTab by rememberUpdatedState(tab)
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
                    if (currentTab != Tab.LOG || currentTop != null) {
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
                    null -> null
                    Overlay.SETTINGS -> stringResource(R.string.settings_title)
                    Overlay.PAYWALL -> stringResource(UiR.string.settings_pro)
                    Overlay.BARS -> stringResource(UiR.string.bars_title)
                    Overlay.WARMUP_SCHEME -> stringResource(R.string.scheme_title)
                    Overlay.LIFTS -> stringResource(R.string.lifts_title)
                },
                onBack = if (top != null) goBack else null,
                onSettings = if (top == null) openSettings else null,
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
                    .then(if (top != null) Modifier.navigationBarsPadding() else Modifier),
            ) {
                // Banners never cover content: they sit above the nav bar, below every screen's controls.
                if (top != Overlay.PAYWALL && ui.showBanner) GatedBanner(BuildConfig.BANNER_AD_UNIT_ID)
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
        // Each tab keeps its scroll and inputs while you visit the others.
        val saveable = rememberSaveableStateHolder()
        AnimatedContent(
            targetState = Destination(tab, top, overlays.size),
            transitionSpec = { transitionFor(initialState, targetState) },
            label = "destination",
        ) { dest ->
            when (dest.top) {
                null -> saveable.SaveableStateProvider(dest.tab) {
                    when (dest.tab) {
                        Tab.TIMER -> TimerScreen(
                            onLogAfterRest = { last ->
                                if (last == null) {
                                    openLog(logLift)
                                } else {
                                    viewModel.repeat(last)
                                }
                            },
                            modifier = modifier,
                        )
                        Tab.PLATES -> PlatesScreen(
                            loadRequest = platesLoad,
                            onLoadHandled = { platesLoad = null },
                            onOpenPaywall = openPaywall,
                            onOpenBars = { open(Overlay.BARS) },
                            onOpenScheme = { open(Overlay.WARMUP_SCHEME) },
                            onLogSet = openLog,
                            onOpenOneRm = { tab = Tab.ONE_RM },
                            modifier = modifier,
                        )
                        Tab.ONE_RM -> OneRmScreen(
                            onLogSet = { weight, reps -> logDraft = LogDraft(logLift, weight, settings.unit, reps) },
                            modifier = modifier,
                        )
                        Tab.LOG -> LogScreen(
                            lift = logLift,
                            onLift = { logLift = it },
                            pr = prFlash,
                            onPrShown = { prFlash = null },
                            onLogSet = openLog,
                            onEdit = { logDraft = LogDraft.edit(it) },
                            onDelete = deleteSet,
                            onLoadInPlates = { entry ->
                                platesLoad = entry.weightIn(settings.unit)
                                tab = Tab.PLATES
                            },
                            onOpenOneRm = { tab = Tab.ONE_RM },
                            onOpenPaywall = openPaywall,
                            modifier = modifier,
                        )
                    }
                }
                Overlay.SETTINGS -> SettingsScreen(
                    onOpenPaywall = openPaywall,
                    onOpenBars = { open(Overlay.BARS) },
                    onOpenScheme = { open(Overlay.WARMUP_SCHEME) },
                    onOpenLifts = { open(Overlay.LIFTS) },
                    versionName = BuildConfig.VERSION_NAME,
                    showDebugTools = BuildConfig.DEBUG,
                    modifier = modifier,
                )
                Overlay.PAYWALL -> PaywallScreen(paywallFeature, modifier)
                Overlay.BARS -> BarsManagerScreen(modifier)
                Overlay.WARMUP_SCHEME -> WarmupSchemeScreen(onSaved = goBack, modifier = modifier)
                Overlay.LIFTS -> LiftsManagerScreen(modifier)
            }
        }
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
