package app.waterrush.gamev1.engine

/** A tube is a list of colour ids, bottom first. */
typealias Tube = List<Int>

data class Move(val from: Int, val to: Int)

data class Board(
    val tubes: List<Tube>,
    val capacity: Int = 4,
    /** Per tube: completed tubes needed to open its padlock. Missing or 0 means no lock. */
    val locks: List<Int> = emptyList(),
    /** All-or-Nothing: the whole top colour must fit, or the pour is refused. */
    val strict: Boolean = false,
) {
    init {
        require(capacity > 0) { "capacity must be positive" }
        require(tubes.all { it.size <= capacity }) { "tube over capacity" }
    }

    fun topRun(i: Int): Int {
        val t = tubes[i]
        if (t.isEmpty()) return 0
        var n = 1
        while (n < t.size && t[t.size - 1 - n] == t.last()) n++
        return n
    }

    /** Completed tubes still needed before tube [i] opens; 0 when it can be used. */
    fun lockLeft(i: Int): Int {
        val need = locks.getOrElse(i) { 0 }
        return if (need == 0) 0 else (need - tubes.indices.count { it != i && isComplete(it) }).coerceAtLeast(0)
    }

    /** Number of units a pour would transfer; 0 means the move is illegal. */
    fun pourAmount(from: Int, to: Int): Int {
        if (from == to || from !in tubes.indices || to !in tubes.indices) return 0
        if (lockLeft(from) > 0 || lockLeft(to) > 0) return 0
        val s = tubes[from]
        val d = tubes[to]
        if (s.isEmpty() || d.size >= capacity) return 0
        if (d.isNotEmpty() && d.last() != s.last()) return 0
        val run = topRun(from)
        val space = capacity - d.size
        return if (strict && run > space) 0 else minOf(run, space)
    }

    fun canPour(from: Int, to: Int) = pourAmount(from, to) > 0

    /** New board after the pour, or null if illegal. */
    fun pour(from: Int, to: Int): Board? {
        val n = pourAmount(from, to)
        if (n == 0) return null
        val next = tubes.toMutableList()
        next[from] = tubes[from].dropLast(n)
        next[to] = tubes[to] + List(n) { tubes[from].last() }
        return copy(tubes = next)
    }

    fun isComplete(i: Int) = tubes[i].size == capacity && topRun(i) == capacity

    /** Solved when every non-empty tube is full and single coloured. */
    val isSolved: Boolean get() = tubes.indices.all { tubes[it].isEmpty() || isComplete(it) }

    fun legalMoves(): List<Move> = tubes.indices.flatMap { a ->
        tubes.indices.filter { canPour(a, it) }.map { Move(a, it) }
    }

    fun withExtraTube() = copy(tubes = tubes + listOf(emptyList()))

    fun encode(): String = tubes.joinToString("|") { it.joinToString(",") }

    companion object {
        fun decode(s: String, capacity: Int = 4) = Board(
            s.split("|").map { t -> if (t.isEmpty()) emptyList() else t.split(",").map(String::toInt) },
            capacity,
        )
    }
}
