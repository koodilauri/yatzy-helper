package com.example.yatzy.solver

/**
 * Combinatorial tables shared by the precompute and the per-turn search.
 *
 * A hand of dice is a multiset of faces, stored as `counts[6]` and identified by a
 * dense index. There are 252 five-dice *rolls* and 462 *keeps* (multisets of size
 * 0..5, i.e. every subset of dice a player can hold back).
 *
 * All of this is built once, in well under a millisecond.
 */
object DiceTables {

    const val FACES = 6
    const val DICE = 5
    const val ROLL_COUNT = 252
    const val KEEP_COUNT = 462

    /** counts[6] for each roll index. */
    val rollCounts: Array<IntArray>

    /** counts[6] for each keep index. */
    val keepCounts: Array<IntArray>

    /** Probability of each roll when throwing 5 fresh dice. */
    val rollProbability = FloatArray(ROLL_COUNT)

    /** Score of every category for every roll, laid out per category for cache-friendly scans. */
    val scoreByCategory = Array(Category.COUNT) { IntArray(ROLL_COUNT) }

    /** Index of the keep that holds all five dice of a roll (the "reroll nothing" option). */
    val rollAsKeep = IntArray(ROLL_COUNT)

    // Keep -> reachable rolls after rerolling the remaining dice, as CSR arrays.
    val keepTransitionStart = IntArray(KEEP_COUNT + 1)
    val keepTransitionRoll: IntArray
    val keepTransitionProb: FloatArray

    // Roll -> every keep that is a sub-multiset of it, as CSR arrays.
    val rollSubsetStart = IntArray(ROLL_COUNT + 1)
    val rollSubsetKeep: IntArray

    private const val CODE_SPACE = 46656 // 6^6
    private val rollIndexByCode = IntArray(CODE_SPACE) { -1 }
    private val keepIndexByCode = IntArray(CODE_SPACE) { -1 }

    private fun code(counts: IntArray): Int {
        var c = 0
        var mul = 1
        for (f in 0 until FACES) {
            c += counts[f] * mul
            mul *= 6
        }
        return c
    }

    fun rollIndexOf(counts: IntArray): Int = rollIndexByCode[code(counts)]
    fun keepIndexOf(counts: IntArray): Int = keepIndexByCode[code(counts)]

    /** Converts five face values (1..6) into a roll index. */
    fun rollIndexOfDice(dice: IntArray): Int {
        require(dice.size == DICE) { "Yatzy is played with 5 dice, got ${dice.size}" }
        val counts = IntArray(FACES)
        for (d in dice) {
            require(d in 1..6) { "Not a die face: $d" }
            counts[d - 1]++
        }
        return rollIndexOf(counts)
    }

    init {
        val rolls = ArrayList<IntArray>(ROLL_COUNT)
        val keeps = ArrayList<IntArray>(KEEP_COUNT)
        enumerateMultisets(maxSize = DICE) { counts, size ->
            val snapshot = counts.copyOf()
            keepIndexByCode[code(snapshot)] = keeps.size
            keeps.add(snapshot)
            if (size == DICE) {
                rollIndexByCode[code(snapshot)] = rolls.size
                rolls.add(snapshot)
            }
        }
        rollCounts = rolls.toTypedArray()
        keepCounts = keeps.toTypedArray()
        check(rollCounts.size == ROLL_COUNT && keepCounts.size == KEEP_COUNT)

        val total = Math.pow(6.0, DICE.toDouble()).toFloat()
        for (r in 0 until ROLL_COUNT) {
            rollProbability[r] = arrangements(rollCounts[r], DICE).toFloat() / total
            rollAsKeep[r] = keepIndexOf(rollCounts[r])
            for (c in 0 until Category.COUNT) {
                scoreByCategory[c][r] = scoreOf(Category.ALL[c], rollCounts[r])
            }
        }

        val transRoll = ArrayList<Int>(8192)
        val transProb = ArrayList<Float>(8192)
        for (k in 0 until KEEP_COUNT) {
            keepTransitionStart[k] = transRoll.size
            val kept = keepCounts[k]
            val toRoll = DICE - kept.sum()
            val denominator = Math.pow(6.0, toRoll.toDouble()).toFloat()
            enumerateMultisets(maxSize = toRoll, exactSize = toRoll) { added, _ ->
                val result = IntArray(FACES) { kept[it] + added[it] }
                transRoll.add(rollIndexOf(result))
                transProb.add(arrangements(added, toRoll).toFloat() / denominator)
            }
        }
        keepTransitionStart[KEEP_COUNT] = transRoll.size
        keepTransitionRoll = transRoll.toIntArray()
        keepTransitionProb = FloatArray(transProb.size) { transProb[it] }

        val subsets = ArrayList<Int>(8192)
        val pick = IntArray(FACES)
        for (r in 0 until ROLL_COUNT) {
            rollSubsetStart[r] = subsets.size
            val counts = rollCounts[r]
            fun recurse(face: Int) {
                if (face == FACES) {
                    subsets.add(keepIndexOf(pick))
                    return
                }
                for (n in 0..counts[face]) {
                    pick[face] = n
                    recurse(face + 1)
                }
                pick[face] = 0
            }
            recurse(0)
        }
        rollSubsetStart[ROLL_COUNT] = subsets.size
        rollSubsetKeep = subsets.toIntArray()
    }

    /** Visits every multiset of faces with size in `0..maxSize` (or exactly [exactSize]). */
    private fun enumerateMultisets(
        maxSize: Int,
        exactSize: Int = -1,
        visit: (counts: IntArray, size: Int) -> Unit,
    ) {
        val counts = IntArray(FACES)
        fun recurse(face: Int, remaining: Int) {
            if (face == FACES) {
                val size = maxSize - remaining
                if (exactSize < 0 || size == exactSize) visit(counts, size)
                return
            }
            for (n in 0..remaining) {
                counts[face] = n
                recurse(face + 1, remaining - n)
            }
            counts[face] = 0
        }
        recurse(0, maxSize)
    }

    /** Number of ordered ways [n] dice land as the multiset [counts] (a multinomial coefficient). */
    private fun arrangements(counts: IntArray, n: Int): Long {
        var result = factorial(n)
        for (f in 0 until FACES) result /= factorial(counts[f])
        return result
    }

    private fun factorial(n: Int): Long {
        var result = 1L
        for (i in 2..n) result *= i
        return result
    }
}
