package com.example.yatzy.solver

/**
 * A solo Yatzy game in progress.
 *
 * [bankedScore] excludes the upper bonus — the bonus is part of what the solver still
 * expects to earn, so adding it here would double-count it until the game ends.
 */
data class GameState(
    val usedMask: Int = 0,
    val upperScore: Int = 0,
    val bankedScore: Int = 0,
) {
    val isComplete: Boolean get() = usedMask == Category.ALL_USED_MASK
    val turnsPlayed: Int get() = Integer.bitCount(usedMask)

    fun isUsed(category: Category): Boolean = usedMask and category.bit != 0

    /** Whether the upper bonus is already secured. */
    val hasBonus: Boolean get() = upperScore >= UPPER_BONUS_THRESHOLD

    fun withScore(category: Category, score: Int): GameState = GameState(
        usedMask = usedMask or category.bit,
        upperScore = if (category.isUpper) upperScore + score else upperScore,
        bankedScore = bankedScore + score,
    )

    /** Final score including the bonus. Only meaningful once [isComplete]. */
    val finalScore: Int get() = bankedScore + if (hasBonus) UPPER_BONUS else 0
}

/** One way to hold dice back before rerolling. */
data class KeepOption(
    val keptDice: List<Int>,
    val expectedFinalScore: Float,
) {
    val rerollCount: Int get() = DiceTables.DICE - keptDice.size
}

/** One way to write the current dice onto the scorecard. */
data class ScoreOption(
    val category: Category,
    val score: Int,
    val expectedFinalScore: Float,
) {
    /** Scoring zero here means sacrificing the category. */
    val isSacrifice: Boolean get() = score == 0
}

/**
 * What to do with the dice on the table.
 *
 * [keepOptions] is empty on the third throw, where the only choice left is [scoreOptions].
 * Both lists are ranked best-first.
 */
data class TurnAdvice(
    val rerollsRemaining: Int,
    val keepOptions: List<KeepOption>,
    val scoreOptions: List<ScoreOption>,
    val expectedFinalScore: Float,
) {
    val bestKeep: KeepOption? get() = keepOptions.firstOrNull()
    val bestScore: ScoreOption? get() = scoreOptions.firstOrNull()
}

/**
 * Turns the precomputed table into concrete advice. Each call re-solves the current
 * turn from the table, which takes well under a millisecond.
 *
 * Not thread-safe: it reuses one workspace across calls.
 */
class YatzyAdvisor(private val table: EvTable) {

    private val ws = TurnWorkspace()

    /** Expected final score from [state] onwards, before any dice are thrown. */
    fun expectedFinalScore(state: GameState): Float =
        state.bankedScore + table.ev(state.usedMask, state.upperScore)

    /**
     * @param dice the five face values on the table
     * @param rerollsRemaining 2 after the first throw, 1 after the second, 0 after the third
     */
    fun advise(state: GameState, dice: IntArray, rerollsRemaining: Int): TurnAdvice {
        require(!state.isComplete) { "The scorecard is full" }
        require(rerollsRemaining in 0..2) { "rerollsRemaining must be 0..2, was $rerollsRemaining" }

        val roll = DiceTables.rollIndexOfDice(dice)
        TurnSearch.solve(table.values, state.usedMask, state.upperScore.coerceAtMost(63), ws)

        val banked = state.bankedScore
        val keepOptions = when (rerollsRemaining) {
            2 -> keepOptions(roll, ws.keepValueTwoRerolls, banked)
            1 -> keepOptions(roll, ws.keepValueOneReroll, banked)
            else -> emptyList()
        }

        val scoreOptions = Category.ALL
            .filter { !state.isUsed(it) }
            .map { category ->
                val score = DiceTables.scoreByCategory[category.ordinal][roll]
                val next = state.withScore(category, score)
                ScoreOption(category, score, expectedFinalScore(next))
            }
            .sortedWith(compareByDescending<ScoreOption> { it.expectedFinalScore }.thenByDescending { it.score })

        val rollValue = when (rerollsRemaining) {
            2 -> ws.rollValueTwoRerolls[roll]
            1 -> ws.rollValueOneReroll[roll]
            else -> ws.finalRollValue[roll]
        }

        return TurnAdvice(
            rerollsRemaining = rerollsRemaining,
            keepOptions = keepOptions,
            scoreOptions = scoreOptions,
            expectedFinalScore = banked + rollValue,
        )
    }

    private fun keepOptions(roll: Int, keepValues: FloatArray, banked: Int): List<KeepOption> {
        val start = DiceTables.rollSubsetStart[roll]
        val end = DiceTables.rollSubsetStart[roll + 1]
        return (start until end)
            .map { i ->
                val keep = DiceTables.rollSubsetKeep[i]
                KeepOption(facesOf(DiceTables.keepCounts[keep]), banked + keepValues[keep])
            }
            .sortedWith(compareByDescending<KeepOption> { it.expectedFinalScore }.thenBy { it.keptDice.size })
    }

    private fun facesOf(counts: IntArray): List<Int> = buildList {
        for (face in 0 until DiceTables.FACES) repeat(counts[face]) { add(face + 1) }
    }
}
