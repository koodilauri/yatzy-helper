package com.example.yatzy.solver

/**
 * Scandinavian Yatzy: 15 categories, upper-section bonus of 50 at 63 points.
 * Category ordinals double as bit positions in the "used categories" mask, so the
 * declaration order here is part of the on-disk table format — do not reorder.
 */
enum class Category(val displayName: String) {
    ONES("Ones"),
    TWOS("Twos"),
    THREES("Threes"),
    FOURS("Fours"),
    FIVES("Fives"),
    SIXES("Sixes"),
    ONE_PAIR("One Pair"),
    TWO_PAIRS("Two Pairs"),
    THREE_OF_A_KIND("Three of a Kind"),
    FOUR_OF_A_KIND("Four of a Kind"),
    SMALL_STRAIGHT("Small Straight"),
    LARGE_STRAIGHT("Large Straight"),
    FULL_HOUSE("Full House"),
    CHANCE("Chance"),
    YATZY("Yatzy");

    val bit: Int get() = 1 shl ordinal
    val isUpper: Boolean get() = ordinal < 6

    companion object {
        val ALL: List<Category> = entries
        const val COUNT = 15
        const val ALL_USED_MASK = (1 shl COUNT) - 1
    }
}

const val UPPER_BONUS_THRESHOLD = 63
const val UPPER_BONUS = 50

/**
 * Scores [counts] (index 0 = face 1, …, index 5 = face 6) in [category].
 * Returns 0 when the dice do not satisfy the category, which is also the score
 * a player takes when crossing the category out.
 */
fun scoreOf(category: Category, counts: IntArray): Int = when (category) {
    Category.ONES, Category.TWOS, Category.THREES,
    Category.FOURS, Category.FIVES, Category.SIXES ->
        counts[category.ordinal] * (category.ordinal + 1)

    Category.ONE_PAIR -> highestOfAKind(counts, 2)
    Category.TWO_PAIRS -> twoPairs(counts)
    Category.THREE_OF_A_KIND -> highestOfAKind(counts, 3)
    Category.FOUR_OF_A_KIND -> highestOfAKind(counts, 4)
    Category.SMALL_STRAIGHT -> if ((0..4).all { counts[it] == 1 }) 15 else 0
    Category.LARGE_STRAIGHT -> if ((1..5).all { counts[it] == 1 }) 20 else 0
    Category.FULL_HOUSE -> fullHouse(counts)
    Category.CHANCE -> pipSum(counts)
    Category.YATZY -> if (counts.any { it == 5 }) 50 else 0
}

/** Sum of the [n] dice forming the highest n-of-a-kind, or 0 if there is none. */
private fun highestOfAKind(counts: IntArray, n: Int): Int {
    for (face in 5 downTo 0) if (counts[face] >= n) return n * (face + 1)
    return 0
}

private fun twoPairs(counts: IntArray): Int {
    var found = 0
    var total = 0
    for (face in 5 downTo 0) {
        if (counts[face] >= 2) {
            total += 2 * (face + 1)
            if (++found == 2) return total
        }
    }
    return 0
}

/** A full house needs a triple and a *distinct* pair, so five of a kind does not count. */
private fun fullHouse(counts: IntArray): Int {
    val triple = counts.indexOfFirst { it == 3 }
    val pair = counts.indexOfFirst { it == 2 }
    return if (triple >= 0 && pair >= 0) pipSum(counts) else 0
}

private fun pipSum(counts: IntArray): Int {
    var sum = 0
    for (face in 0..5) sum += counts[face] * (face + 1)
    return sum
}
