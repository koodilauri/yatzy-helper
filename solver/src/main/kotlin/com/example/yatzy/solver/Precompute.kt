package com.example.yatzy.solver

import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Builds the full [EvTable] by dynamic programming.
 *
 * A turn always fills exactly one category, so states are solved in order of decreasing
 * categories-used: everything a state can lead to already has a final value. Within one
 * such level the states are independent, which is where the parallelism comes from.
 */
object Precompute {

    /**
     * @param onProgress called with completion in 0..100 as levels finish.
     */
    fun run(
        threads: Int = Runtime.getRuntime().availableProcessors(),
        onProgress: ((Int) -> Unit)? = null,
    ): EvTable {
        val ev = FloatArray(EvTable.SIZE)
        val reachable = reachableUpperScores()

        // Game over: nothing left to score, but the upper bonus is still owed.
        val finalBase = Category.ALL_USED_MASK shl 6
        for (upper in 0..63) {
            ev[finalBase or upper] = if (upper >= UPPER_BONUS_THRESHOLD) UPPER_BONUS.toFloat() else 0f
        }

        val masksByLevel = Array(Category.COUNT + 1) { ArrayList<Int>() }
        for (mask in 0..Category.ALL_USED_MASK) masksByLevel[Integer.bitCount(mask)].add(mask)

        val pool = Executors.newFixedThreadPool(threads)
        try {
            for (level in Category.COUNT - 1 downTo 0) {
                val masks = masksByLevel[level].toIntArray()
                val cursor = AtomicInteger(0)
                val futures = (0 until threads).map {
                    pool.submit {
                        val ws = TurnWorkspace()
                        while (true) {
                            val i = cursor.getAndIncrement()
                            if (i >= masks.size) break
                            val mask = masks[i]
                            val upperReachable = reachable[mask and 0x3F]
                            for (upper in 0..63) {
                                if (!upperReachable[upper]) continue
                                ev[(mask shl 6) or upper] = TurnSearch.solve(ev, mask, upper, ws)
                            }
                        }
                    }
                }
                futures.forEach { it.get() }
                onProgress?.invoke((Category.COUNT - level) * 100 / Category.COUNT)
            }
        } finally {
            pool.shutdown()
        }
        return EvTable(ev)
    }

    /**
     * Which upper-section totals are actually reachable once a given set of upper
     * categories has been filled. Skipping the rest cuts the work by roughly two thirds:
     * with no upper category used, for instance, the score can only be 0.
     *
     * Indexed by the low 6 bits of the used-categories mask.
     */
    private fun reachableUpperScores(): Array<BooleanArray> = Array(64) { upperMask ->
        var reachable = BooleanArray(64).also { it[0] = true }
        for (face in 0..5) {
            if (upperMask and (1 shl face) == 0) continue
            val next = BooleanArray(64)
            for (upper in 0..63) {
                if (!reachable[upper]) continue
                for (dice in 0..5) {
                    next[(upper + dice * (face + 1)).coerceAtMost(63)] = true
                }
            }
            reachable = next
        }
        reachable
    }
}
