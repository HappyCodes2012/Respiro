package com.happy.codes.respiro.core.domain

/** A plate size the user owns, in centi-units, and how many pairs of it. */
data class PlateStock(val weight: Long, val pairs: Int)

sealed interface PlateResult {
    /**
     * @param perSide plates for ONE side, heaviest first.
     * @param total bar + both sides actually loaded.
     * @param remainder target minus [total]; 0 when the target is exactly loadable.
     */
    data class Loaded(val perSide: List<Long>, val total: Long, val remainder: Long) : PlateResult {
        val exact: Boolean get() = remainder == 0L
    }

    data class BelowBar(val bar: Long) : PlateResult
}

object PlateCalculator {

    private const val INF = Int.MAX_VALUE

    /**
     * Finds the heaviest load not exceeding [target] using the plates in [inventory],
     * preferring the fewest plates (and heavier plates on ties). Uses a bounded
     * knapsack instead of greedy so limited inventories (e.g. one 15 and two 10s for
     * a 20-per-side load) still find exact combinations.
     */
    fun calculate(target: Long, bar: Long, inventory: List<PlateStock>): PlateResult {
        if (target < bar) return PlateResult.BelowBar(bar)

        val stock = inventory
            .filter { it.weight > 0 && it.pairs > 0 }
            .groupBy { it.weight }
            .map { (w, list) -> PlateStock(w, list.sumOf { it.pairs }) }
            .sortedBy { it.weight } // ascending: reconstruction walks from heaviest down

        val perSideTarget = (target - bar) / 2
        if (stock.isEmpty() || perSideTarget == 0L) {
            return PlateResult.Loaded(emptyList(), bar, target - bar)
        }

        val unit = stock.map { it.weight }.reduce(::gcd)
        val capacity = stock.sumOf { it.weight * it.pairs }
        val limit = (minOf(perSideTarget, capacity) / unit).toInt()
        val sizes = stock.map { (it.weight / unit).toInt() }

        // dp[i][s] = fewest plates summing to s using the first i plate sizes.
        val dp = Array(stock.size + 1) { IntArray(limit + 1) { INF } }
        dp[0][0] = 0
        for (i in stock.indices) {
            val size = sizes[i]
            val prev = dp[i]
            val cur = dp[i + 1]
            for (s in 0..limit) {
                var best = INF
                var k = 0
                while (k <= stock[i].pairs && k * size <= s) {
                    val p = prev[s - k * size]
                    if (p != INF && p + k < best) best = p + k
                    k++
                }
                cur[s] = best
            }
        }

        var sum = limit
        while (dp[stock.size][sum] == INF) sum--

        val perSide = mutableListOf<Long>()
        var s = sum
        for (i in stock.indices.reversed()) {
            val size = sizes[i]
            val need = dp[i + 1][s]
            // Take as many of the heavier plate as still allows an optimal solution.
            var k = minOf(stock[i].pairs, s / size)
            while (k >= 0) {
                val p = dp[i][s - k * size]
                if (p != INF && p + k == need) break
                k--
            }
            repeat(k) { perSide += stock[i].weight }
            s -= k * size
        }

        val loadedPerSide = sum.toLong() * unit
        val total = bar + 2 * loadedPerSide
        return PlateResult.Loaded(perSide, total, target - total)
    }

    private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
}
