package app.waterrush.gamev1.engine

/** Immutable game session. History holds exact board snapshots. */
data class Game(
    val initial: Board,
    val board: Board = initial,
    val history: List<Board> = emptyList(),
    val extraTube: Boolean = false,
    val moveLimit: Int? = null,
) {
    val moves get() = history.size
    val won get() = board.isSolved
    val outOfMoves get() = !won && moveLimit != null && moves >= moveLimit

    fun pour(from: Int, to: Int): Game? {
        if (won || outOfMoves) return null
        val next = board.pour(from, to) ?: return null
        return copy(board = next, history = history + board)
    }

    fun undo(): Game =
        if (history.isEmpty()) this else copy(board = history.last(), history = history.dropLast(1))

    fun restart() = Game(initial, moveLimit = moveLimit)

    /** One per attempt. Added to every snapshot so undo never takes it away. */
    fun addTube(): Game =
        if (extraTube) this
        else copy(board = board.withExtraTube(), history = history.map { it.withExtraTube() }, extraTube = true)

    /** "v2;extraTube;from>to,from>to". The board is rebuilt by replaying the moves. */
    fun encode(): String {
        val states = history + board
        val moves = states.zipWithNext { a, b ->
            val from = a.tubes.indices.first { b.tubes[it].size < a.tubes[it].size }
            val to = a.tubes.indices.first { b.tubes[it].size > a.tubes[it].size }
            "$from>$to"
        }
        return "v2;${if (extraTube) 1 else 0};${moves.joinToString(",")}"
    }

    companion object {
        /** Restores a saved session, or null if the data doesn't fit this level. */
        fun decode(s: String, initial: Board, moveLimit: Int?): Game? = runCatching {
            val p = s.split(";")
            if (p[0] == "v2") decodeMoves(p, initial, moveLimit) else decodeSnapshots(p, initial, moveLimit)
        }.getOrNull()

        private fun decodeMoves(p: List<String>, initial: Board, moveLimit: Int?): Game {
            val extra = p[1] == "1"
            var board = if (extra) initial.withExtraTube() else initial
            val history = ArrayList<Board>()
            for (m in p[2].split(",").filter { it.isNotEmpty() }) {
                history.add(board)
                board = requireNotNull(board.pour(m.substringBefore(">").toInt(), m.substringAfter(">").toInt()))
            }
            return Game(initial, board, history, extra, moveLimit)
        }

        /** The first save format, which stored every board. */
        private fun decodeSnapshots(p: List<String>, initial: Board, moveLimit: Int?): Game {
            val game = Game(
                initial, Board.decode(p[1], initial.capacity),
                p.drop(2).map { Board.decode(it, initial.capacity) }, p[0] == "1", moveLimit,
            )
            val expected = initial.tubes.flatten().sorted()
            require((game.history + game.board).all { it.tubes.flatten().sorted() == expected })
            return game
        }
    }
}
