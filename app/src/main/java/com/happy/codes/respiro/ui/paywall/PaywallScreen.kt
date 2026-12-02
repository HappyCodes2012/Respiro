package com.happy.codes.respiro.ui.paywall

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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.ui.components.GhostButton
import com.happy.codes.respiro.ui.components.Hairline
import com.happy.codes.respiro.ui.components.PillButton
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.RingLogo
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroDimens
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.theme.popIn
import com.happy.codes.respiro.ui.theme.riseIn
import kotlinx.coroutines.launch

private val FREE_COL = 56.dp
private val PRO_COL = 64.dp

private val BENEFITS = listOf(
    R.string.paywall_benefit_no_ads,
    R.string.paywall_benefit_plates,
    R.string.paywall_benefit_presets,
    R.string.paywall_benefit_support,
)

@Composable
fun PaywallScreen(modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val isPro by container.billing.isPro.collectAsStateWithLifecycle()
    val price by container.billing.price.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { container.billing.refresh() }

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
                Column(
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
                Comparison(Modifier.riseIn(delayMs = 160))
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
                        onClick = { activity?.let(container.billing::launchPurchase) },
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
                        text = stringResource(R.string.settings_restore),
                        onClick = { scope.launch { container.billing.refresh(userInitiated = true) } },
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
        Text(stringResource(R.string.pro_badge), style = RespiroType.Numeral.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.08.em), color = RespiroColors.Chalk)
    }
}

@Composable
private fun Comparison(modifier: Modifier = Modifier) {
    val included = stringResource(R.string.paywall_included)
    val notIncluded = stringResource(R.string.paywall_not_included)
    val description = stringResource(R.string.paywall_compare_cd)
    RespiroCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
                    Text(
                        stringResource(R.string.paywall_pro).caps(),
                        style = RespiroType.Overline.copy(fontWeight = FontWeight.Bold),
                        color = RespiroColors.Ground,
                    )
                }
            }
        }
        BENEFITS.forEachIndexed { i, benefit ->
            Hairline()
            val label = stringResource(benefit)
            Row(
                modifier = Modifier
                    .height(56.dp)
                    .semantics(mergeDescendants = true) { },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = RespiroType.Body, color = RespiroColors.Chalk, modifier = Modifier.weight(1f))
                Box(Modifier.width(FREE_COL), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_dash), notIncluded, tint = RespiroColors.Dim, modifier = Modifier.size(22.dp))
                }
                Box(Modifier.width(PRO_COL), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .popIn(delayMs = 320 + 70 * i)
                            .size(26.dp)
                            .background(RespiroColors.Accent, CircleShape)
                            .semantics { contentDescription = included },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = RespiroColors.Ground, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
