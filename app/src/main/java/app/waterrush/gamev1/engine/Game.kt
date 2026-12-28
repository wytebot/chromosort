package app.waterrush.gamev1.engine

/** Immutable game session. History holds exact board snapshots. */
data class Game(
    val initial: Board,
    val board: Board = initial,
    val history: List<Board> = emptyList(),
    val extraTube: Boolean = false,
    val moveLimit: Int? = null,
    /** Mystery Lab: layers under the top colour stay unknown until they are uncovered. */
    val mystery: Boolean = false,
    /** Per tube, how many bottom units are still unknown. It only ever goes down during an attempt. */
    val hidden: List<Int> = if (mystery) buried(board) else emptyList(),
    /** Seconds bought on a timed level. */
    val bonusSeconds: Int = 0,
) {
    val moves get() = history.size
    val won get() = board.isSolved
    val outOfMoves get() = !won && moveLimit != null && moves >= moveLimit

    fun isHidden(tube: Int, unit: Int) = unit < hidden.getOrElse(tube) { 0 }

    fun pour(from: Int, to: Int): Game? {
        if (won || outOfMoves) return null
        val next = board.pour(from, to) ?: return null
        return copy(board = next, history = history + board, hidden = reveal(hidden, next))
    }

    /** What has been revealed stays revealed. */
    fun undo(): Game =
        if (history.isEmpty()) this else copy(board = history.last(), history = history.dropLast(1))

    fun restart() = Game(initial, moveLimit = moveLimit, mystery = mystery)

    /** One per attempt. Added to every snapshot so undo never takes it away. */
    fun addTube(): Game =
        if (extraTube) this
        else copy(
            board = board.withExtraTube(), history = history.map { it.withExtraTube() }, extraTube = true,
            hidden = if (mystery) hidden + 0 else hidden,
        )

    fun addTime(seconds: Int) = copy(bonusSeconds = bonusSeconds + seconds)

    /**
     * "v2;extraTube;from>to,from>to;hidden;bonus". The board is rebuilt by replaying the moves.
     * The last two fields are only written when they are needed.
     */
    fun encode(): String {
        val states = history + board
        val moves = states.zipWithNext { a, b ->
            val from = a.tubes.indices.first { b.tubes[it].size < a.tubes[it].size }
            val to = a.tubes.indices.first { b.tubes[it].size > a.tubes[it].size }
            "$from>$to"
        }
        val base = "v2;${if (extraTube) 1 else 0};${moves.joinToString(",")}"
        return if (!mystery && bonusSeconds == 0) base else "$base;${hidden.joinToString(",")};$bonusSeconds"
    }

    companion object {
        /** Everything below each tube's top colour. */
        private fun buried(b: Board) = b.tubes.indices.map { b.tubes[it].size - b.topRun(it) }

        private fun reveal(hidden: List<Int>, b: Board) =
            if (hidden.isEmpty()) hidden else buried(b).mapIndexed { i, n -> minOf(n, hidden.getOrElse(i) { 0 }) }

        /** Restores a saved session, or null if the data doesn't fit this level. */
        fun decode(s: String, initial: Board, moveLimit: Int?, mystery: Boolean = false): Game? = runCatching {
            val start = Game(initial, moveLimit = moveLimit, mystery = mystery)
            val p = s.split(";")
            if (p[0] == "v2") decodeMoves(p, start) else decodeSnapshots(p, start)
        }.getOrNull()

        private fun decodeMoves(p: List<String>, start: Game): Game {
            var game = if (p[1] == "1") start.addTube() else start
            for (m in p[2].split(",").filter { it.isNotEmpty() }) {
                // The move limit is not checked: a finished or stuck save must still load.
                val next = requireNotNull(game.board.pour(m.substringBefore(">").toInt(), m.substringAfter(">").toInt()))
                game = game.copy(board = next, history = game.history + game.board, hidden = reveal(game.hidden, next))
            }
            // Layers uncovered by moves that were later undone.
            val seen = p.getOrNull(3).orEmpty().split(",").filter { it.isNotEmpty() }.map(String::toInt)
            if (seen.isNotEmpty()) {
                require(seen.size == game.hidden.size)
                game = game.copy(hidden = game.hidden.zip(seen) { a, b -> minOf(a, b) })
            }
            return game.copy(bonusSeconds = p.getOrNull(4)?.toInt() ?: 0)
        }

        /** The first save format, which stored every board. */
        private fun decodeSnapshots(p: List<String>, start: Game): Game {
            fun board(text: String) = start.initial.copy(tubes = Board.decode(text, start.initial.capacity).tubes)
            val history = p.drop(2).map(::board)
            val current = board(p[1])
            val expected = start.initial.tubes.flatten().sorted()
            require((history + current).all { it.tubes.flatten().sorted() == expected })
            var hidden = start.hidden
            for (b in history + current) hidden = reveal(hidden, b)
            return start.copy(board = current, history = history, extraTube = p[0] == "1", hidden = hidden)
        }
    }
}
