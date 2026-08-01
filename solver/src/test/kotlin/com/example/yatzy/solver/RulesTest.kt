package com.example.yatzy.solver

import org.junit.Assert.assertEquals
import org.junit.Test

class RulesTest {

    private fun counts(vararg dice: Int) = IntArray(6).also { c -> dice.forEach { c[it - 1]++ } }

    private fun score(category: Category, vararg dice: Int) = scoreOf(category, counts(*dice))

    @Test
    fun upperSectionCountsMatchingFacesOnly() {
        assertEquals(9, score(Category.THREES, 3, 3, 3, 5, 6))
        assertEquals(0, score(Category.THREES, 1, 2, 4, 5, 6))
        assertEquals(30, score(Category.SIXES, 6, 6, 6, 6, 6))
    }

    @Test
    fun pairsTakeTheHighestDice() {
        assertEquals(12, score(Category.ONE_PAIR, 6, 6, 3, 3, 1))
        assertEquals(18, score(Category.TWO_PAIRS, 6, 6, 3, 3, 1))
        assertEquals(0, score(Category.TWO_PAIRS, 6, 6, 3, 4, 1))
        // Four of a kind offers two pairs of the same face.
        assertEquals(0, score(Category.TWO_PAIRS, 5, 5, 5, 5, 1))
    }

    @Test
    fun ofAKindNeedsEnoughDice() {
        assertEquals(15, score(Category.THREE_OF_A_KIND, 5, 5, 5, 2, 1))
        assertEquals(0, score(Category.THREE_OF_A_KIND, 5, 5, 2, 2, 1))
        assertEquals(20, score(Category.FOUR_OF_A_KIND, 5, 5, 5, 5, 1))
        assertEquals(20, score(Category.FOUR_OF_A_KIND, 5, 5, 5, 5, 5))
    }

    @Test
    fun straightsAreFixedValue() {
        assertEquals(15, score(Category.SMALL_STRAIGHT, 1, 2, 3, 4, 5))
        assertEquals(0, score(Category.SMALL_STRAIGHT, 2, 3, 4, 5, 6))
        assertEquals(20, score(Category.LARGE_STRAIGHT, 2, 3, 4, 5, 6))
        assertEquals(0, score(Category.LARGE_STRAIGHT, 1, 2, 3, 4, 5))
    }

    @Test
    fun fullHouseNeedsTwoDistinctFaces() {
        assertEquals(22, score(Category.FULL_HOUSE, 6, 6, 6, 2, 2))
        assertEquals(0, score(Category.FULL_HOUSE, 6, 6, 6, 2, 3))
        assertEquals(0, score(Category.FULL_HOUSE, 4, 4, 4, 4, 4))
    }

    @Test
    fun chanceAndYatzy() {
        assertEquals(21, score(Category.CHANCE, 1, 4, 5, 5, 6))
        assertEquals(50, score(Category.YATZY, 3, 3, 3, 3, 3))
        assertEquals(0, score(Category.YATZY, 3, 3, 3, 3, 4))
    }

    @Test
    fun diceTablesHaveTheExpectedShape() {
        assertEquals(252, DiceTables.rollCounts.size)
        assertEquals(462, DiceTables.keepCounts.size)
        assertEquals(1f, DiceTables.rollProbability.sum(), 1e-4f)
        // Every keep's reroll outcomes form a probability distribution.
        for (k in 0 until DiceTables.KEEP_COUNT) {
            var sum = 0f
            for (i in DiceTables.keepTransitionStart[k] until DiceTables.keepTransitionStart[k + 1]) {
                sum += DiceTables.keepTransitionProb[i]
            }
            assertEquals("keep $k", 1f, sum, 1e-4f)
        }
    }
}
