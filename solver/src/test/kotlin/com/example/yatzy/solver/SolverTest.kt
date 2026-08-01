package com.example.yatzy.solver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import kotlin.random.Random

class SolverTest {

    companion object {
        private lateinit var table: EvTable

        @BeforeClass
        @JvmStatic
        fun precompute() {
            table = Precompute.run()
        }
    }

    @Test
    fun expectedScoreMatchesThePublishedOptimum() {
        // The optimal expected score for Scandinavian Yatzy is ~248.44.
        assertEquals(248.44f, table.expectedGameScore, 0.02f)
    }

    @Test
    fun theBonusIsWorthExactlyFiftyOnAFullScorecard() {
        assertEquals(50f, table.ev(Category.ALL_USED_MASK, 63), 1e-4f)
        assertEquals(0f, table.ev(Category.ALL_USED_MASK, 62), 1e-4f)
    }

    @Test
    fun aLoneYatzyCategoryIsWorthItsKnownValue() {
        // Only Yatzy left and the bonus already lost: three throws chasing five of a kind.
        val onlyYatzy = Category.ALL_USED_MASK and Category.YATZY.bit.inv()
        val ev = table.ev(onlyYatzy, 0)
        // 50 * P(yatzy in three throws with optimal holding) = 50 * 0.04603
        assertEquals(2.30f, ev, 0.05f)
    }

    @Test
    fun keepingFourOfAKindBeatsBreakingItUp() {
        val advisor = YatzyAdvisor(table)
        val advice = advisor.advise(GameState(), intArrayOf(6, 6, 6, 6, 2), rerollsRemaining = 2)
        assertEquals(listOf(6, 6, 6, 6), advice.bestKeep!!.keptDice)
    }

    @Test
    fun aFinalYatzyIsWrittenIntoTheYatzyBox() {
        val advisor = YatzyAdvisor(table)
        val advice = advisor.advise(GameState(), intArrayOf(4, 4, 4, 4, 4), rerollsRemaining = 0)
        assertEquals(Category.YATZY, advice.bestScore!!.category)
        assertEquals(50, advice.bestScore!!.score)
    }

    /**
     * End-to-end check: playing the advice the app gives should score, on average, what
     * the table says the game is worth. This exercises the table, the turn search and the
     * advisor together — a sign error anywhere shows up here.
     */
    @Test
    fun selfPlayAveragesTheExpectedScore() {
        val advisor = YatzyAdvisor(table)
        val random = Random(20260720)
        val games = 1000

        var total = 0L
        repeat(games) {
            var state = GameState()
            while (!state.isComplete) {
                var dice = IntArray(5) { random.nextInt(1, 7) }
                for (rerollsRemaining in 2 downTo 1) {
                    val keep = advisor.advise(state, dice, rerollsRemaining).bestKeep!!.keptDice
                    dice = (keep + List(5 - keep.size) { random.nextInt(1, 7) }).toIntArray()
                }
                val choice = advisor.advise(state, dice, rerollsRemaining = 0).bestScore!!
                state = state.withScore(choice.category, choice.score)
            }
            total += state.finalScore
        }

        val mean = total.toDouble() / games
        // Standard error over 1000 games is ~1.3 points; 5 is a comfortable margin.
        assertTrue("Self-play averaged $mean, expected ~${table.expectedGameScore}",
            Math.abs(mean - table.expectedGameScore) < 5.0)
    }
}
