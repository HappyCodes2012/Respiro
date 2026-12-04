package com.happy.codes.respiro.feature.paywall

import androidx.compose.runtime.remember
import androidx.compose.ui.layout.layout
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.ProFeature
import com.happy.codes.respiro.core.ui.ProGroup
import com.happy.codes.respiro.core.ui.R as UiR
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.core.designsystem.component.GhostButton
import com.happy.codes.respiro.core.designsystem.component.Hairline
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.RingLogo
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroDimens
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.designsystem.theme.popIn
import com.happy.codes.respiro.core.designsystem.theme.riseIn

private val FREE_COL = 56.dp
private val PRO_COL = 64.dp

@Composable
fun PaywallScreen(feature: ProFeature? = null, modifier: Modifier = Modifier, viewModel: PaywallViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isPro = state.isPro
    val price = state.price
    val activity = LocalActivity.current

    BoxWithConstraints(modifier) {
        val pagePadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(pagePadding),
            // Offer on top, purchase actions pinned to the bottom.
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                // Opened from a locked control: say what it was, and that logged sets stay free.
                if (feature != null && !isPro) FeatureBanner(feature, Modifier.riseIn())
                if (feature == null || isPro) Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ProMark(Modifier.popIn(from = 0.7f))
                    Text(
                        stringResource(R.string.paywall_subtitle).caps(),
                        style = RespiroType.Headline,
                        color = RespiroColors.Chalk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .riseIn(delayMs = 80)
                            .semantics { heading() },
                    )
                }
                Comparison(highlight = feature?.takeIf { !isPro }, modifier = Modifier.riseIn(delayMs = 160))
                Legend()
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
                    .riseIn(delayMs = 260),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isPro) {
                    RespiroCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = RespiroColors.Accent,
                        contentPadding = PaddingValues(20.dp),
                    ) {
                        Text(
                            stringResource(R.string.paywall_active),
                            style = RespiroType.Body,
                            color = RespiroColors.Ground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    PillButton(
                        onClick = { activity?.let(viewModel::buy) },
                        containerColor = RespiroColors.Accent,
                        contentColor = RespiroColors.Ground,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(RespiroDimens.PrimaryButton),
                    ) {
                        Text(
                            (price?.let { stringResource(R.string.paywall_buy, it) } ?: stringResource(R.string.paywall_buy_no_price)).caps(),
                            style = RespiroType.ButtonSmall.copy(fontSize = 26.sp),
                            maxLines = 1,
                        )
                    }
                    Text(stringResource(R.string.paywall_one_time), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
                    GhostButton(
                        text = stringResource(UiR.string.settings_restore),
                        onClick = viewModel::restore,
                        style = RespiroType.TextButton.copy(letterSpacing = 0.08.em),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProMark(modifier: Modifier = Modifier) {
    Box(modifier.size(96.dp), contentAlignment = Alignment.Center) {
        RingLogo(size = 96.dp, strokeRatio = 10f / 96f)
        Text(stringResource(DesignR.string.pro_badge), style = RespiroType.Numeral.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.08.em), color = RespiroColors.Chalk)
    }
}

/** "<Feature> is part of Respiro Pro. Your logged sets stay free either way." */
@Composable
private fun FeatureBanner(feature: ProFeature, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(RespiroColors.Card, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).background(RespiroColors.OnAccentMuted, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(DesignR.drawable.ic_lock), contentDescription = null, tint = RespiroColors.Accent, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(stringResource(R.string.paywall_feature_banner, stringResource(feature.label)), style = RespiroType.Body.copy(fontSize = 16.sp))
            Text(stringResource(R.string.paywall_feature_free_note), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
        }
    }
}

/** Grouped Free vs Pro table. The [highlight] row is outlined, tagged and scrolled into view. */
@Composable
private fun Comparison(highlight: ProFeature?, modifier: Modifier = Modifier) {
    val included = stringResource(R.string.paywall_included)
    val notIncluded = stringResource(R.string.paywall_not_included)
    val partly = stringResource(R.string.paywall_partly)
    val description = stringResource(R.string.paywall_compare_cd)
    RespiroCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
    ) {
        Row(Modifier.height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f))
            Box(Modifier.width(FREE_COL), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.paywall_free).caps(), style = RespiroType.Overline, color = RespiroColors.Muted)
            }
            Box(Modifier.width(PRO_COL), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .height(26.dp)
                        .background(RespiroColors.Accent, RoundedCornerShape(13.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.paywall_pro).caps(), style = RespiroType.Overline.copy(fontWeight = FontWeight.Bold), color = RespiroColors.Ground)
                }
            }
        }
        var i = 0
        ProGroup.entries.forEach { group ->
            Box(Modifier.height(36.dp), contentAlignment = Alignment.BottomStart) {
                Text(
                    stringResource(group.label).caps(),
                    style = RespiroType.Label,
                    color = RespiroColors.AccentDim,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .semantics { heading() },
                )
            }
            ProFeature.entries.filter { it.group == group }.forEachIndexed { index, f ->
                val on = f == highlight
                if (index > 0 && !on && ProFeature.entries.getOrNull(f.ordinal - 1) != highlight) Hairline()
                val requester = remember { BringIntoViewRequester() }
                // The tapped row's outline pulses once after it scrolls into view.
                val pulse = remember { Animatable(0f) }
                LaunchedEffect(on) {
                    if (on) {
                        delay(300)
                        requester.bringIntoView()
                        pulse.animateTo(1f, tween(200))
                        pulse.animateTo(0.6f, tween(400))
                    }
                }
                val shape = RoundedCornerShape(18.dp)
                Row(
                    modifier = Modifier
                        .heightIn(min = if (f.partNote != null || on) 68.dp else 56.dp)
                        .bringIntoViewRequester(requester)
                        .then(
                            if (on) {
                                Modifier
                                    .padding(vertical = 2.dp)
                                    .fillMaxWidth()
                                    // The outline reaches 10 dp past the table on each side, so the
                                    // marks inside stay in line with every other row's.
                                    .layout { measurable, constraints ->
                                        val extra = 20.dp.roundToPx()
                                        val placeable = measurable.measure(
                                            constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
                                        )
                                        layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
                                    }
                                    .background(RespiroColors.Chip, shape)
                                    .border(2.dp, RespiroColors.Accent.copy(alpha = 0.4f + 0.6f * pulse.value), shape)
                                    .padding(horizontal = 10.dp)
                            } else {
                                Modifier
                            },
                        )
                        .semantics(mergeDescendants = true) { },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(f.label), style = RespiroType.Body, color = RespiroColors.Chalk)
                        f.partNote?.let { Text(stringResource(it), style = RespiroType.CaptionSmall, color = RespiroColors.Muted) }
                        if (on) {
                            Box(
                                Modifier
                                    .padding(top = 2.dp)
                                    .height(20.dp)
                                    .background(RespiroColors.OnAccentMuted, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(R.string.paywall_you_tapped).caps(), style = RespiroType.Badge.copy(fontSize = 12.sp), color = RespiroColors.Accent)
                            }
                        }
                    }
                    Box(Modifier.width(FREE_COL), contentAlignment = Alignment.Center) {
                        if (f.partNote != null) {
                            PartlyMark(Modifier.semantics { contentDescription = partly })
                        } else {
                            Icon(painterResource(DesignR.drawable.ic_dash), notIncluded, tint = RespiroColors.Dim, modifier = Modifier.size(22.dp))
                        }
                    }
                    Box(Modifier.width(PRO_COL), contentAlignment = Alignment.Center) {
                        IncludedMark(Modifier.popIn(delayMs = 320 + 50 * i).semantics { contentDescription = included })
                    }
                }
                i++
            }
        }
    }
}

@Composable
private fun IncludedMark(modifier: Modifier = Modifier, size: Dp = 26.dp) {
    Box(modifier.size(size).background(RespiroColors.Accent, CircleShape), contentAlignment = Alignment.Center) {
        Icon(painterResource(DesignR.drawable.ic_check), contentDescription = null, tint = RespiroColors.Ground, modifier = Modifier.size(size * 0.77f))
    }
}

/** Half-filled circle: part of the feature is free. */
@Composable
private fun PartlyMark(modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val stroke = 2.2.dp.toPx()
        val r = this.size.minDimension / 2 - stroke
        drawCircle(RespiroColors.Chalk, r, style = Stroke(stroke))
        drawArc(RespiroColors.Chalk, 90f, 180f, useCenter = true, topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2))
    }
}

/** Not included · Partly free · In Pro. */
@Composable
private fun Legend() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        LegendItem(stringResource(R.string.paywall_not_included)) { Icon(painterResource(DesignR.drawable.ic_dash), null, tint = RespiroColors.Dim, modifier = Modifier.size(22.dp)) }
        LegendItem(stringResource(R.string.paywall_partly)) { PartlyMark() }
        LegendItem(stringResource(R.string.paywall_in_pro)) { IncludedMark(size = 18.dp) }
    }
}

@Composable
private fun LegendItem(text: String, mark: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        mark()
        Text(text, style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
    }
}
