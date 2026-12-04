package com.happy.codes.respiro.core.domain

/** Plates to put on and take off ONE side to go from one load to the next, heaviest first. */
data class PlateChange(val add: List<Long>, val remove: List<Long>) {
    val none: Boolean get() = add.isEmpty() && remove.isEmpty()
}

/** One set of a session plan, with what it takes to load it from the set before. */
data class PlannedSet(val weight: Long, val reps: Int, val perSide: List<Long>, val change: PlateChange, val remainder: Long)

data class SessionSet(val weight: Long, val reps: Int)

object LoadPlanner {

    /** Multiset difference between two per-side plate lists. */
    fun diff(from: List<Long>, to: List<Long>): PlateChange {
        val have = from.groupingBy { it }.eachCount().toMutableMap()
        val add = mutableListOf<Long>()
        for (p in to) {
            val n = have[p] ?: 0
            if (n > 0) have[p] = n - 1 else add += p
        }
        val remove = have.flatMap { (p, n) -> List(n) { p } }
        return PlateChange(add.sortedDescending(), remove.sortedDescending())
    }

    /** Plans every set in order, starting from an empty bar. */
    fun plan(sets: List<SessionSet>, bar: Long, inventory: List<PlateStock>): List<PlannedSet> {
        var previous = emptyList<Long>()
        return sets.map { set ->
            val loaded = PlateCalculator.calculate(set.weight, bar, inventory)
            val perSide = (loaded as? PlateResult.Loaded)?.perSide ?: emptyList()
            val remainder = (loaded as? PlateResult.Loaded)?.remainder ?: 0L
            PlannedSet(set.weight, set.reps, perSide, diff(previous, perSide), remainder).also { previous = perSide }
        }
    }
}
