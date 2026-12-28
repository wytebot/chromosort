package app.waterrush.gamev1.engine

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

enum class Category(val title: String, val rule: String? = null) {
    CLASSIC("Master the Colors"),
    TIGHT("Tight Lab", "Only one spare tube."),
    MOVE_LIMIT("Move Limit", "Finish before your moves run out."),
    DEEP("Deep Tubes", "Taller tubes with more layers."),
    HIDDEN("Mystery Lab", "? layers show their colour once uncovered."),
    LOCKED("Sealed Tubes", "Complete tubes to break the padlocks."),
    STRICT("All-or-Nothing", "The whole top colour must fit to pour."),
    TIMED("Beat the Clock", "Sort everything before time runs out."),
    NO_UNDO("Steady Hands", "No undo on this level."),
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

    /** Seconds allowed on a timed level; less generous late in the game. */
    val timeLimit: Int? get() =
        if (category != Category.TIMED) null else if (number < Levels.LATE) par * 3 + 20 else par * 5 / 2 + 20

    fun newGame() = Game(board, moveLimit = moveLimit, mystery = category == Category.HIDDEN)

    fun stars(moves: Int, usedExtraTube: Boolean): Int {
        // Exploring hidden layers costs moves, so Mystery Lab allows more.
        val blind = if (category == Category.HIDDEN) par / 3 + 2 else 0
        val s = when {
            moves <= par + 2 + blind -> 3
            moves <= par + par / 3 + 3 + blind -> 2
            else -> 1
        }
        return if (usedExtraTube) minOf(s, 2) else s
    }
}

object Levels {
    const val COUNT = 3000
    const val MAX_COLORS = 12
    const val LATE = 600

    /** The order special levels take turns in. Deep Tubes is last, so it first appears at level 32. */
    private val specials = listOf(
        Category.HIDDEN, Category.NO_UNDO, Category.TIMED, Category.STRICT,
        Category.TIGHT, Category.LOCKED, Category.MOVE_LIMIT, Category.DEEP,
    )

    /** Every 4th level is special; every 3rd from level 200. */
    fun categoryOf(n: Int): Category {
        val every = if (n < 200) 4 else 3
        return if (n <= 3 || n % every != 0) Category.CLASSIC else specials[(n / every - 1) % specials.size]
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
        val capacity = capacityFor(n)
        // The first special levels use one colour less and are not hunted for difficulty.
        val gentle = cat != Category.CLASSIC && n < 20
        val colors = when {
            // One spare tube needs fewer colours as tubes get deeper, or too few mixes are solvable.
            cat == Category.TIGHT -> if (capacity >= 9) 4 else minOf(colorsFor(n), maxOf(5, 11 - capacity))
            // Refusing partial pours, or padlocks, dead-ends deep crowded boards, so these stay smaller.
            cat == Category.STRICT || cat == Category.LOCKED -> minOf(colorsFor(n) - 1, maxOf(5, 13 - capacity))
            gentle -> colorsFor(n) - 1
            else -> colorsFor(n)
        }
        // Later levels keep the hardest of several shuffles (longest solution).
        // Capped so that building a level stays quick on slow phones.
        val pool = if (gentle) 1 else minOf(6, (if (cat == Category.CLASSIC) 1 else 4) + n / 200)
        // One padlock needing one tube; two tubes from level 300; a second padlock from 600.
        // The tallest tubes are too tight for two tubes' worth of padlocks.
        val locks = when {
            cat != Category.LOCKED -> emptyList()
            n < 300 || capacity >= 9 -> listOf(1)
            n < LATE -> listOf(2)
            else -> listOf(1, 2)
        }
        return generate(n * 7919L, colors, if (cat == Category.TIGHT) 1 else 2, n, cat, pool, capacity, locks)
    }

    /** Shuffle, then keep only boards the solver can actually finish. */
    fun generate(
        seed: Long, colors: Int, empties: Int, number: Int, category: Category, candidates: Int = 1, capacity: Int = 4,
        lockNeeds: List<Int> = emptyList(),
    ): Level {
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
            // Padlocks go on random filled tubes.
            val locks = IntArray(tubes.size)
            if (lockNeeds.isNotEmpty()) {
                val free = tubes.indices.filter { tubes[it].isNotEmpty() }.toMutableList()
                for (need in lockNeeds) locks[free.removeAt(rng.nextInt(free.size))] = need
            }
            val board = Board(tubes, capacity, if (lockNeeds.isEmpty()) emptyList() else locks.toList(), category == Category.STRICT)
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
