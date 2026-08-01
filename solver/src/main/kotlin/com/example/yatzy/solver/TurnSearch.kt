package com.example.yatzy.solver

/**
 * Scratch space for one turn's backward induction. Allocating it is cheap but not free,
 * so the precompute keeps one per worker thread and the app keeps one for the UI.
 */
class TurnWorkspace {
    /** Best value of committing a roll to some category, per roll. */
    val finalRollValue = FloatArray(DiceTables.ROLL_COUNT)

    /** Value of holding a keep when one reroll remains, per keep. */
    val keepValueOneReroll = FloatArray(DiceTables.KEEP_COUNT)

    /** Best value of a roll seen with one reroll remaining, per roll. */
    val rollValueOneReroll = FloatArray(DiceTables.ROLL_COUNT)

    /** Value of holding a keep when two rerolls remain, per keep. */
    val keepValueTwoRerolls = FloatArray(DiceTables.KEEP_COUNT)

    /** Best value of a roll seen with two rerolls remaining, per roll. */
    val rollValueTwoRerolls = FloatArray(DiceTables.ROLL_COUNT)

    /** The state these arrays describe, so callers can avoid redundant work. */
    var usedMask = -1
        internal set
    var upperScore = -1
        internal set
}

/**
 * Solves a single turn by backward induction over the three throws, given the expected
 * values of every state the turn can lead into.
 *
 * This is the only place the game's dynamics live: the precompute calls it 2M times to
 * build [EvTable], and the app calls it once per throw to advise the player.
 */
object TurnSearch {

    /**
     * Fills [ws] with the value of every roll and every keep in state
     * ([usedMask], [upperScore]) and returns the expected value of the whole turn —
     * i.e. the state's own entry in the table.
     *
     * [ev] must already hold correct values for all states with more categories used.
     */
    fun solve(ev: FloatArray, usedMask: Int, upperScore: Int, ws: TurnWorkspace): Float {
        scoreFinalRoll(ev, usedMask, upperScore, ws.finalRollValue)
        averageOverRerolls(ws.finalRollValue, ws.keepValueOneReroll)
        bestKeepPerRoll(ws.keepValueOneReroll, ws.rollValueOneReroll)
        averageOverRerolls(ws.rollValueOneReroll, ws.keepValueTwoRerolls)
        bestKeepPerRoll(ws.keepValueTwoRerolls, ws.rollValueTwoRerolls)

        ws.usedMask = usedMask
        ws.upperScore = upperScore

        var turnValue = 0f
        val probability = DiceTables.rollProbability
        for (r in 0 until DiceTables.ROLL_COUNT) {
            turnValue += probability[r] * ws.rollValueTwoRerolls[r]
        }
        return turnValue
    }

    /**
     * Third throw: the dice are final, so each roll is worth the best category it can be
     * written into, plus whatever the resulting state is worth.
     */
    private fun scoreFinalRoll(ev: FloatArray, usedMask: Int, upperScore: Int, out: FloatArray) {
        java.util.Arrays.fill(out, Float.NEGATIVE_INFINITY)
        for (c in 0 until Category.COUNT) {
            if (usedMask and (1 shl c) != 0) continue
            val scores = DiceTables.scoreByCategory[c]
            val nextStateBase = (usedMask or (1 shl c)) shl 6
            if (c < 6) {
                // An upper category also advances the bonus counter, so the successor
                // state depends on the roll — but only within this state's 64-entry block.
                for (r in 0 until DiceTables.ROLL_COUNT) {
                    val score = scores[r]
                    val nextUpper = (upperScore + score).coerceAtMost(UPPER_BONUS_THRESHOLD)
                    val value = score + ev[nextStateBase or nextUpper]
                    if (value > out[r]) out[r] = value
                }
            } else {
                val tail = ev[nextStateBase or upperScore]
                for (r in 0 until DiceTables.ROLL_COUNT) {
                    val value = scores[r] + tail
                    if (value > out[r]) out[r] = value
                }
            }
        }
    }

    /** Value of each keep = expected value of the roll it turns into after rerolling. */
    private fun averageOverRerolls(rollValues: FloatArray, out: FloatArray) {
        val start = DiceTables.keepTransitionStart
        val target = DiceTables.keepTransitionRoll
        val probability = DiceTables.keepTransitionProb
        for (k in 0 until DiceTables.KEEP_COUNT) {
            var sum = 0f
            for (i in start[k] until start[k + 1]) {
                sum += probability[i] * rollValues[target[i]]
            }
            out[k] = sum
        }
    }

    /** Value of each roll = the best keep the player can choose from it. */
    private fun bestKeepPerRoll(keepValues: FloatArray, out: FloatArray) {
        val start = DiceTables.rollSubsetStart
        val keeps = DiceTables.rollSubsetKeep
        for (r in 0 until DiceTables.ROLL_COUNT) {
            var best = Float.NEGATIVE_INFINITY
            for (i in start[r] until start[r + 1]) {
                val value = keepValues[keeps[i]]
                if (value > best) best = value
            }
            out[r] = best
        }
    }
}
