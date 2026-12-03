package com.happy.codes.respiro.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.ui.paywall.ProFeature
import com.happy.codes.respiro.domain.UserSettings
import com.happy.codes.respiro.domain.AttemptPlanner
import com.happy.codes.respiro.domain.Federation
import com.happy.codes.respiro.domain.Lift
import com.happy.codes.respiro.domain.LogStats
import com.happy.codes.respiro.domain.PlateCalculator
import com.happy.codes.respiro.domain.PlateResult
import com.happy.codes.respiro.domain.Sex
import com.happy.codes.respiro.domain.StrengthScores
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.components.NumberInput
import com.happy.codes.respiro.ui.components.PillButton
import com.happy.codes.respiro.ui.components.ProBadge
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.SectionLabel
import com.happy.codes.respiro.ui.components.SegmentedToggle
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.unitLabel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Best e1RM per lift in kilograms, whatever unit the sets were logged in: scores and meets are kg. */
@Composable
private fun maxesKg(): Map<Lift, Double> {
    val container = LocalAppContainer.current
    val all by container.log.all.collectAsStateWithLifecycle(initialValue = emptyList())
    return remember(all) { LogStats.bestByLift(all, WeightUnit.KG) }
}

/** Estimated total and DOTS / IPF GL / Wilks (Pro). Bodyweight and sex are asked for here, once. */
@Composable
fun ScoresCard(settings: UserSettings) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val locale = currentLocale()
    val maxes = maxesKg()
    val unit = settings.unit
    var bwText by rememberSaveable(unit) {
        mutableStateOf(settings.bodyweightKg?.let { Format.centi(Weights.convert(it, WeightUnit.KG, unit), locale) } ?: "")
    }

    RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(stringResource(R.string.scores_title))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val bwLabel = stringResource(R.string.scores_body)
            Row(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(RespiroColors.Chip, RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(bwLabel.caps(), style = RespiroType.Overline, color = RespiroColors.Muted, modifier = Modifier.weight(1f))
                NumberInput(
                    value = bwText,
                    onValueChange = { text ->
                        bwText = text.take(6)
                        Weights.parse(bwText)?.takeIf { it > 0 }?.let { centi ->
                            scope.launch { container.settings.setBodyweightKg(Weights.convert(centi, unit, WeightUnit.KG)) }
                        }
                    },
                    style = RespiroType.NumeralSmall.copy(fontSize = 24.sp),
                    keyboardType = KeyboardType.Decimal,
                    placeholder = "0",
                    modifier = Modifier
                        .width(64.dp)
                        .semantics { contentDescription = bwLabel },
                )
                Text(" " + unitLabel(unit), style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
            }
            SegmentedToggle(
                options = listOf(Sex.MALE to stringResource(R.string.scores_male), Sex.FEMALE to stringResource(R.string.scores_female)),
                selected = settings.sex ?: Sex.MALE,
                onSelect = { scope.launch { container.settings.setSex(it) } },
            )
        }

        val squat = maxes[Lift.SQUAT]
        val bench = maxes[Lift.BENCH]
        val dead = maxes[Lift.DEADLIFT]
        if (squat == null || bench == null || dead == null) {
            Text(stringResource(R.string.scores_need_lifts), style = RespiroType.Caption, color = RespiroColors.Muted)
            return@RespiroCard
        }
        val totalKg = squat + bench + dead
        Row(verticalAlignment = Alignment.Bottom) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(formatE1rm(totalKg, locale), style = RespiroType.Total.copy(fontSize = 52.sp, lineHeight = 52.sp), color = RespiroColors.Accent)
                Text(unitLabel(WeightUnit.KG), style = RespiroType.Unit, modifier = Modifier.padding(bottom = 6.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(listOf(squat, bench, dead).joinToString(" + ") { formatE1rm(it, locale) }, style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
                Text(stringResource(R.string.scores_estimated_total), style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
            }
        }
        val bw = settings.bodyweightKg?.let(Weights::toUnits)
        val scores = bw?.let { StrengthScores.of(totalKg, it, settings.sex ?: Sex.MALE) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScoreTile("DOTS", scores?.dots, Modifier.weight(1f))
            ScoreTile("IPF GL", scores?.ipfGl, Modifier.weight(1f))
            ScoreTile("Wilks", scores?.wilks, Modifier.weight(1f))
        }
        if (scores == null) Text(stringResource(R.string.scores_need_body), style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
    }
}

@Composable
private fun ScoreTile(label: String, value: Double?, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    Column(
        modifier
            .height(64.dp)
            .background(RespiroColors.Inset, RoundedCornerShape(18.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Text(value?.let { Format.number(it, locale, maxFractionDigits = 1, minFractionDigits = 1) } ?: "—", style = RespiroType.Numeral, color = RespiroColors.Chalk)
        Text(label.uppercase(locale), style = RespiroType.Label.copy(fontSize = 11.sp), color = RespiroColors.Muted)
    }
}

/** What Free sees in place of the scores and the meet planner: a dimmed preview and a way in. */
@Composable
fun LockedProCards(onOpenPaywall: (ProFeature?) -> Unit) {
    val locale = currentLocale()
    val maxes = maxesKg()
    val total = listOf(Lift.SQUAT, Lift.BENCH, Lift.DEADLIFT).mapNotNull { maxes[it] }.takeIf { it.size == 3 }?.sum()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RespiroCard(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .clickable(role = Role.Button, onClick = { onOpenPaywall(ProFeature.SCORES) }),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.scores_locked_title), modifier = Modifier.weight(1f))
                ProBadge(subtle = true)
            }
            Row(Modifier.alpha(0.5f), verticalAlignment = Alignment.Bottom) {
                Text(
                    total?.let { formatE1rm(it, locale) } ?: "—",
                    style = RespiroType.Total.copy(fontSize = 44.sp, lineHeight = 44.sp),
                    color = RespiroColors.Accent,
                    modifier = Modifier.weight(1f),
                )
                Text("DOTS · GL · Wilks", style = RespiroType.NumeralSmall.copy(fontSize = 20.sp), color = RespiroColors.Muted)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(RespiroColors.Card)
                .clickable(role = Role.Button, onClick = { onOpenPaywall(ProFeature.MEET) })
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.meet_title), style = RespiroType.Body)
                Text(stringResource(R.string.meet_locked_note), style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
            }
            ProBadge(subtle = true)
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(20.dp))
        }
    }
}

/** Meet attempt planner (Pro): three attempts per lift from the best e1RM, with the meet's plates. */
@Composable
fun MeetPage(lift: Lift, settings: UserSettings) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val locale = currentLocale()
    val maxes = maxesKg()
    val federation = settings.federation
    val inc = Weights.fromUnits(federation.incrementKg)

    fun attemptsFor(l: Lift): List<Long>? =
        settings.meetAttempts[l] ?: maxes[l]?.let { AttemptPlanner.plan(it, federation)?.all?.map(Weights::fromUnits) }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FederationChip(federation) { scope.launch { container.settings.setFederation(it) } }
            Text(stringResource(R.string.meet_equipment), style = RespiroType.CaptionSmall, color = RespiroColors.Muted, modifier = Modifier.weight(1f))
        }
        val attempts = attemptsFor(lift)
        val max = maxes[lift]
        if (attempts == null || max == null) {
            RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(stringResource(R.string.meet_need_max, liftLabel(lift).lowercase(locale)), style = RespiroType.Caption, color = RespiroColors.Muted)
            }
        } else {
            val names = listOf(R.string.meet_opener, R.string.meet_second, R.string.meet_third)
            attempts.forEachIndexed { i, centi ->
                AttemptCard(
                    number = i + 1,
                    name = stringResource(names[i]),
                    weight = centi,
                    percent = (Weights.toUnits(centi) / max * 100).roundToInt(),
                    step = inc,
                    onChange = { next ->
                        val updated = attempts.toMutableList().also { it[i] = next.coerceAtLeast(inc) }
                        scope.launch { container.settings.setMeetAttempts(lift, updated) }
                    },
                )
            }
        }

        // Projected total: third attempts of every lift that has a plan.
        val thirds = Lift.entries.mapNotNull { l -> attemptsFor(l)?.last() }
        if (thirds.isNotEmpty()) {
            val totalKg = Weights.toUnits(thirds.sum())
            RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel(stringResource(R.string.meet_projected, thirds.size))
                Row(verticalAlignment = Alignment.Bottom) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(Format.number(totalKg, locale, maxFractionDigits = 1), style = RespiroType.Total.copy(fontSize = 48.sp, lineHeight = 48.sp), color = RespiroColors.Accent)
                        Text(unitLabel(WeightUnit.KG), style = RespiroType.Unit, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(thirds.joinToString(" + ") { Format.centi(it, locale) }, style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
                        val bw = settings.bodyweightKg?.let(Weights::toUnits)
                        val dots = bw?.takeIf { thirds.size == 3 }?.let { StrengthScores.dots(totalKg, it, settings.sex ?: Sex.MALE) }
                        if (dots != null) {
                            Text(
                                "DOTS " + Format.number(dots, locale, maxFractionDigits = 1, minFractionDigits = 1),
                                style = RespiroType.CaptionSmall.copy(fontWeight = FontWeight.Bold),
                                color = RespiroColors.Chalk,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FederationChip(federation: Federation, onPick: (Federation) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val locale = currentLocale()
    Box {
        PillButton(
            onClick = { open = true },
            containerColor = RespiroColors.Chip,
            contentColor = RespiroColors.Chalk,
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 10.dp),
            modifier = Modifier.height(48.dp),
        ) {
            Text(
                stringResource(R.string.meet_federation, federation.name, Format.number(federation.incrementKg, locale)),
                style = RespiroType.Body.copy(fontSize = 15.sp),
                maxLines = 1,
            )
            Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = RespiroColors.Raised) {
            Federation.entries.forEach { f ->
                DropdownMenuItem(text = { Text(f.name, style = RespiroType.Body) }, onClick = { open = false; onPick(f) })
            }
        }
    }
}

@Composable
private fun AttemptCard(number: Int, name: String, weight: Long, percent: Int, step: Long, onChange: (Long) -> Unit) {
    val locale = currentLocale()
    val plates = remember(weight) {
        (PlateCalculator.calculate(weight, AttemptPlanner.MEET_BAR, AttemptPlanner.MEET_PLATES) as? PlateResult.Loaded)?.perSide.orEmpty()
    }
    val cd = stringResource(R.string.meet_attempt_cd, number)
    val stepText = Format.centi(step, locale) + " " + unitLabel(WeightUnit.KG)
    RespiroCard(
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = cd },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(28.dp).border(2.dp, RespiroColors.Accent, CircleShape), contentAlignment = Alignment.Center) {
                Text("$number", style = RespiroType.NumeralSmall.copy(fontSize = 15.sp, lineHeight = 15.sp), color = RespiroColors.Accent)
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = RespiroType.Body.copy(fontWeight = FontWeight.Bold))
                Text(stringResource(R.string.percent_value, percent), style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
            }
            StepButton(R.drawable.ic_minus, stringResource(R.string.plates_decrease_cd, stepText)) { onChange(weight - step) }
            Row(Modifier.width(96.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                Text(Format.centi(weight, locale), style = RespiroType.Numeral.copy(fontSize = 30.sp))
                Text(" " + unitLabel(WeightUnit.KG), style = RespiroType.CaptionSmall, color = RespiroColors.Muted, modifier = Modifier.padding(bottom = 3.dp))
            }
            StepButton(R.drawable.ic_plus, stringResource(R.string.plates_increase_cd, stepText)) { onChange(weight + step) }
        }
        Text(
            stringResource(R.string.meet_plates, plates.joinToString(" + ") { Format.centi(it, locale) }.ifEmpty { "—" }),
            style = RespiroType.CaptionSmall,
            color = RespiroColors.Muted,
            modifier = Modifier.padding(start = 38.dp),
        )
    }
}

@Composable
private fun StepButton(icon: Int, description: String, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        containerColor = RespiroColors.Raised,
        contentColor = RespiroColors.Chalk,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .size(44.dp)
            .semantics { contentDescription = description },
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
    }
}
