package com.waterrush.gamev1.engine

/** SplitMix64: the same seed gives the same puzzle on every device and Kotlin version. */
class Rng(private var state: Long) {
    fun nextInt(bound: Int): Int {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        z = z xor (z ushr 31)
        return ((z ushr 1) % bound).toInt()
    }
}

enum class Category(val title: String) {
    CLASSIC("Master the Colors"),
    TIGHT("Tight Lab: one spare tube"),
    MOVE_LIMIT("Move Limit"),
    DEEP("Deep Tubes"),
}

data class Level(
    val number: Int,
    val board: Board,
    /** Length of the verified solution. */
    val par: Int,
    val category: Category,
) {
    val moveLimit: Int? get() =
        // Spare moves shrink from about 20% of par to 5% by level 3000.
        if (category == Category.MOVE_LIMIT) par + maxOf(2, par * maxOf(5, 20 - number / 200) / 100) else null

    fun stars(moves: Int, usedExtraTube: Boolean): Int {
        val s = when {
            moves <= par + 2 -> 3
            moves <= par + par / 3 + 3 -> 2
            else -> 1
        }
        return if (usedExtraTube) minOf(s, 2) else s
    }
}

object Levels {
    const val COUNT = 3000
    const val MAX_COLORS = 12

    /** Special levels come round more often the further you get. */
    fun categoryOf(n: Int): Category {
        val d = n % 10
        return when {
            n > 10 && n % 20 == 13 -> Category.DEEP
            n <= 20 -> Category.CLASSIC
            d == 5 || (d == 8 && n > 300) || (d == 2 && n > 600) -> Category.TIGHT
            d == 0 || (d == 7 && n > 400) -> Category.MOVE_LIMIT
            else -> Category.CLASSIC
        }
    }

    fun colorsFor(n: Int) = when {
        n <= 3 -> 5
        n <= 10 -> 6
        n <= 25 -> 7
        n <= 60 -> 8
        n <= 150 -> 9
        n <= 300 -> 10
        n <= 500 -> 11
        else -> MAX_COLORS
    }

    /** Layers per tube, rising from 4 to 10 across the 3,000 levels. */
    fun capacityFor(n: Int) = when {
        n <= 300 -> 4
        n <= 600 -> 5
        n <= 1000 -> 6
        n <= 1500 -> 7
        n <= 2100 -> 8
        n <= 2600 -> 9
        else -> 10
    }

    /** Deep Tubes levels are two layers ahead of their neighbours, from 6 up to 12. */
    fun deepCapacity(n: Int) = (capacityFor(n) + 2).coerceIn(6, 12)

    /** The lobby's 10-layer challenge: the longest of six verified mixes. */
    fun deepChallenge(seed: Long) = generate(seed, 7, 2, -1, Category.DEEP, candidates = 6, capacity = 10)

    fun level(n: Int): Level {
        require(n in 1..COUNT)
        val cat = categoryOf(n)
        if (cat == Category.DEEP) return generate(n * 7919L, minOf(9, 5 + n / 300), 2, n, cat, 4, deepCapacity(n))
        val tight = cat == Category.TIGHT
        val capacity = capacityFor(n)
        // One spare tube needs fewer colours as tubes get deeper, or too few mixes are solvable.
        val colors = when {
            !tight -> colorsFor(n)
            capacity >= 9 -> 4
            else -> minOf(colorsFor(n), maxOf(5, 11 - capacity))
        }
        // Later levels keep the hardest of several shuffles (longest solution).
        // Capped so that building a level stays quick on slow phones.
        val pool = minOf(6, (if (cat == Category.CLASSIC) 1 else 4) + n / 200)
        return generate(n * 7919L, colors, if (tight) 1 else 2, n, cat, pool, capacity)
    }

    /** Shuffle, then keep only boards the solver can actually finish. */
    fun generate(seed: Long, colors: Int, empties: Int, number: Int, category: Category, candidates: Int = 1, capacity: Int = 4): Level {
        val rng = Rng(seed)
        var best: Level? = null
        var found = 0
        repeat(2000) { attempt ->
            // Don't keep hunting for a full pool once there is a puzzle to use.
            if (attempt >= 300) best?.let { return it }
            val units = IntArray(colors * capacity) { it / capacity }
            for (i in units.lastIndex downTo 1) {
                val j = rng.nextInt(i + 1)
                units[i] = units[j].also { units[j] = units[i] }
            }
            // Empty tubes land in random positions too.
            val tubes = (units.toList().chunked(capacity) + List(empties) { emptyList<Int>() }).toMutableList()
            for (i in tubes.lastIndex downTo 1) {
                val j = rng.nextInt(i + 1)
                tubes[i] = tubes[j].also { tubes[j] = tubes[i] }
            }
            val board = Board(tubes, capacity)
            if (board.tubes.indices.none { board.isComplete(it) }) {
                val solution = Solver.solve(board, 20_000)
                if (solution != null) {
                    if (solution.size > (best?.par ?: -1)) best = Level(number, board, solution.size, category)
                    if (++found == candidates) return best!!
                }
            }
        }
        return best ?: error("no solvable puzzle for seed $seed")
    }
}
