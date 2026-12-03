package com.happy.codes.respiro.ui.paywall

import androidx.annotation.StringRes
import com.happy.codes.respiro.core.ui.R

/** The comparison's groups, in order. */
enum class ProGroup(@StringRes val label: Int) {
    GENERAL(R.string.paywall_group_general),
    TIMER_PLATES(R.string.paywall_group_timer_plates),
    LOG(R.string.paywall_group_log),
}

/**
 * One row of the Free vs Pro comparison, and what a locked control names when it opens the
 * paywall so that row is highlighted. [partNote] marks a row that is partly free and says which
 * part ("Built-in scheme is free").
 */
enum class ProFeature(val group: ProGroup, @StringRes val label: Int, @StringRes val partNote: Int? = null) {
    NO_ADS(ProGroup.GENERAL, R.string.paywall_benefit_no_ads),
    SUPPORT(ProGroup.GENERAL, R.string.paywall_benefit_support),
    PRESETS(ProGroup.TIMER_PLATES, R.string.paywall_benefit_presets),
    PLATES(ProGroup.TIMER_PLATES, R.string.paywall_benefit_plates),
    SESSION_BARS(ProGroup.TIMER_PLATES, R.string.paywall_benefit_session_bars),
    COMP_COLORS(ProGroup.TIMER_PLATES, R.string.paywall_benefit_comp_colors),
    WARMUP(ProGroup.TIMER_PLATES, R.string.paywall_benefit_warmup, R.string.paywall_part_warmup),
    SCORES(ProGroup.LOG, R.string.paywall_benefit_scores),
    MEET(ProGroup.LOG, R.string.paywall_benefit_meet),
    RPE(ProGroup.LOG, R.string.paywall_benefit_rpe),
    LIFTS_CSV(ProGroup.LOG, R.string.paywall_benefit_lifts_csv, R.string.paywall_part_lifts),
}
