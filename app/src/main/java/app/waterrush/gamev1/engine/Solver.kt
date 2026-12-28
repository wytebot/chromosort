package app.waterrush.gamev1.engine

import java.util.PriorityQueue

/** Best-first search. Returns a short (not necessarily optimal) solution, or null. */
object Solver {
    private class Node(val board: Board, val parent: Node?, val move: Move?, val depth: Int, weight: Int) {
        val priority = depth + weight * heuristic(board)
    }

    /** Count of colour boundaries plus split colour bases; 0 when solved. */
    private fun heuristic(b: Board): Int {
        var h = 0
        val bases = HashMap<Int, Int>()
        for (t in b.tubes) {
            if (t.isEmpty()) continue
            for (i in 1 until t.size) if (t[i] != t[i - 1]) h++
            bases[t[0]] = (bases[t[0]] ?: 0) + 1
        }
        for (c in bases.values) h += c - 1
        return h
    }

    /** Order-independent board identity: each tube packs into one Long, 4 bits per unit. */
    private class Key(val tubes: LongArray) {
        override fun equals(other: Any?) = other is Key && tubes.contentEquals(other.tubes)
        override fun hashCode() = tubes.contentHashCode()
    }

    private fun key(b: Board): Key {
        val packed = LongArray(b.tubes.size) { i ->
            var v = 0L
            for (c in b.tubes[i]) v = (v shl 4) or (c + 1L)
            // Twelve units use 48 bits; the lock goes above them, so a sealed tube
            // is never mistaken for an open one with the same contents.
            v or (b.locks.getOrElse(i) { 0 }.toLong() shl 56)
        }
        packed.sort()
        return Key(packed)
    }

    fun solve(start: Board, maxNodes: Int = 60_000, weight: Int = 3): List<Move>? {
        val open = PriorityQueue<Node>(compareBy { it.priority })
        val seen = HashSet<Key>()
        open.add(Node(start, null, null, 0, weight))
        seen.add(key(start))
        var expanded = 0
        while (open.isNotEmpty() && expanded++ < maxNodes) {
            val node = open.poll()!!
            if (node.board.isSolved) {
                return generateSequence(node) { it.parent }.mapNotNull { it.move }.toList().asReversed()
            }
            val b = node.board
            for (m in b.legalMoves()) {
                val src = b.tubes[m.from]
                // Moving a whole single-colour tube into an empty one changes nothing.
                if (b.tubes[m.to].isEmpty() && b.topRun(m.from) == src.size) continue
                val next = b.pour(m.from, m.to)!!
                if (seen.add(key(next))) open.add(Node(next, node, m, node.depth + 1, weight))
            }
        }
        return null
    }

    /** Falls back to a greedier, longer search before giving up. */
    fun hint(board: Board): Move? =
        (solve(board) ?: solve(board, 120_000, 12))?.firstOrNull()
}
