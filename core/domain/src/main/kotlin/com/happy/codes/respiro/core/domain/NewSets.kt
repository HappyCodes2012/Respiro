package com.happy.codes.respiro.core.domain

/** What the quick-entry sheet hands over: [sets] identical sets of [weight] × [reps]. */
data class NewSets(
    val lift: Lift,
    val weight: Long,
    val unit: WeightUnit,
    val reps: Int,
    val sets: Int,
    val rpeHalves: Int?,
    val note: String?,
    /** Pro custom variation of [lift]; null for the competition lift. */
    val variation: String? = null,
)
