package app.waterrush.gamev1.engine

import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    private fun board(vararg t: List<Int>) = Board(t.toList())

    @Test fun validPourMovesContiguousTopRun() {
        val b = board(listOf(0, 1, 1), emptyList()).pour(0, 1)!!
        assertEquals(listOf(listOf(0), listOf(1, 1)), b.tubes)
    }

    @Test fun matchingColoursStack() =
        assertEquals(listOf(1, 1, 1), board(listOf(0, 1), listOf(1, 1)).pour(0, 1)!!.tubes[1])

    @Test fun pourIsLimitedByCapacity() {
        val b = board(listOf(1, 1, 1), listOf(0, 0, 1)).pour(0, 1)!!
        assertEquals(listOf(listOf(1, 1), listOf(0, 0, 1, 1)), b.tubes)
    }

    @Test fun illegalPoursAreRejected() {
        val b = board(listOf(0), listOf(1), listOf(0, 0, 0, 0), emptyList())
        assertNull(b.pour(0, 1))   // colour mismatch
        assertNull(b.pour(0, 2))   // full
        assertNull(b.pour(3, 0))   // empty source
        assertNull(b.pour(0, 0))   // same tube
        assertNull(b.pour(0, 9))   // no such tube
    }

    @Test(expected = IllegalArgumentException::class)
    fun overfullTubeCannotExist() { board(listOf(0, 0, 0, 0, 0)) }

    @Test fun completionDetection() {
        assertTrue(board(listOf(0, 0, 0, 0), emptyList()).isSolved)
        assertFalse(board(listOf(0, 0), listOf(0, 0)).isSolved)
        assertFalse(board(listOf(0, 0, 0, 1), emptyList()).isSolved)
    }

    @Test fun undoRestoresExactState() {
        val g = Game(board(listOf(0, 1), emptyList(), emptyList()))
        val after = g.pour(0, 1)!!.pour(0, 2)!!
        assertEquals(g, after.undo().undo())
        assertEquals(g, g.undo())
    }

    @Test fun restartRestoresOriginalAndRemovesExtraTube() {
        val g = Game(board(listOf(0, 1), emptyList()))
        assertEquals(g, g.pour(0, 1)!!.addTube().restart())
    }

    @Test fun extraTubeIsOncePerAttemptAndSurvivesUndo() {
        val g = Game(board(listOf(0, 1), emptyList())).pour(0, 1)!!.addTube()
        assertEquals(3, g.addTube().board.tubes.size)
        assertEquals(3, g.undo().board.tubes.size)
    }

    @Test fun moveLimitBlocksFurtherPours() {
        val g = Game(board(listOf(0, 1), emptyList(), emptyList()), moveLimit = 1).pour(0, 1)!!
        assertTrue(g.outOfMoves)
        assertNull(g.pour(0, 2))
    }

    @Test fun saveRoundTripAndCorruptSaveRejected() {
        val start = Levels.level(12).board
        val m = start.legalMoves().first()
        val g = Game(start).pour(m.from, m.to)!!.addTube()
        assertEquals(g, Game.decode(g.encode(), start, null))
        assertNull(Game.decode("garbage", start, null))
        assertNull(Game.decode("0;0,0|1", start, null))
    }

    @Test fun hintIsLegalAndNullWhenStuck() {
        val b = Levels.level(30).board
        val h = Solver.hint(b)!!
        assertTrue(b.canPour(h.from, h.to))
        assertNull(Solver.hint(board(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0))))
    }

    @Test fun emptyTubesHaveNoFixedPosition() {
        val spots = (11..30).flatMap { n ->
            Levels.level(n).board.tubes.withIndex().filter { it.value.isEmpty() }.map { it.index }
        }.toSet()
        assertTrue("$spots", spots.size >= 5)
    }

    @Test fun difficultyRisesWithLevel() {
        fun averagePar(r: IntRange) = r.filter { Levels.categoryOf(it) == Category.CLASSIC }
            .map { Levels.level(it).par }.average()
        val bands = listOf(averagePar(1..20), averagePar(101..140), averagePar(501..540), averagePar(2961..3000))
        println("average par by band: $bands")
        assertEquals(bands.sorted(), bands)
        fun special(r: IntRange) = r.count { Levels.categoryOf(it) != Category.CLASSIC }
        assertTrue(special(901..1000) > special(101..200))
    }

    @Test fun deepTubesHoldTenLayersAndSaveCorrectly() {
        for (seed in 1L..60L) {
            val l = Levels.deepChallenge(seed)
            assertEquals(10, l.board.capacity)
            assertTrue(l.board.tubes.all { it.isEmpty() || it.size == 10 })
        }
        val start = Levels.deepChallenge(1).board
        val m = start.legalMoves().first()
        val g = Game(start).pour(m.from, m.to)!!
        assertEquals(g, Game.decode(g.encode(), start, null))
    }

    @Test fun specialChallengesAreHarderThanTheirNeighbours() {
        val moveLimit = Levels.level((500..600).first { Levels.categoryOf(it) == Category.MOVE_LIMIT })
        assertTrue(moveLimit.moveLimit!! >= moveLimit.par)
        assertTrue(Levels.deepChallenge(1).par > 45)
    }

    @Test fun compactSaveStoresMovesAndRebuildsUndoHistory() {
        val level = Levels.level(40)
        var g = Game(level.board)
        val solution = Solver.solve(level.board)!!
        for (m in solution.take(5)) g = g.pour(m.from, m.to)!!
        g = g.addTube()
        for (m in solution.drop(5).take(5)) g = g.pour(m.from, m.to)!!
        val text = g.encode()
        assertTrue(text, text.startsWith("v2;1;") && text.length < 80)
        assertEquals(g, Game.decode(text, level.board, null))
        assertNull(Game.decode("v2;0;0>0", level.board, null))
    }

    @Test fun oldSnapshotSavesStillLoad() {
        val start = board(listOf(0, 1), emptyList())
        val after = Game(start).pour(0, 1)!!
        assertEquals(after, Game.decode("0;0|1;0,1|", start, null))
    }

    @Test fun hintsWorkOnTheBiggestBoards() {
        for (b in listOf(Levels.level(3000).board, Levels.level(2993).board, Levels.deepChallenge(7).board)) {
            val h = Solver.hint(b)!!
            assertTrue(b.canPour(h.from, h.to))
        }
    }

    @Test fun generationIsDeterministic() = assertEquals(Levels.level(500), Levels.level(500))

    @Test fun firstThreeLevelsAreClassicThenEveryFourthAndLaterEveryThirdIsSpecial() {
        for (n in 1..3) assertEquals(Category.CLASSIC, Levels.categoryOf(n))
        assertNotEquals(Category.CLASSIC, Levels.categoryOf(4))
        for (n in 4..199) assertEquals("level $n", n % 4 == 0, Levels.categoryOf(n) != Category.CLASSIC)
        for (n in 200..Levels.COUNT) assertEquals("level $n", n % 3 == 0, Levels.categoryOf(n) != Category.CLASSIC)
        assertTrue((1..19).none { Levels.categoryOf(it) == Category.DEEP })
        assertEquals(Category.values().toSet(), (1..100).map(Levels::categoryOf).toSet())
    }

    private fun mystery() = Game(board(listOf(2, 1, 0), emptyList(), emptyList()), mystery = true)

    @Test fun mysteryLayersStayRevealedThroughUndoAndReloadButNotRestart() {
        val start = mystery()
        assertEquals(listOf(2, 0, 0), start.hidden)
        assertTrue(start.isHidden(0, 1))
        assertFalse(start.isHidden(0, 2))
        val poured = start.pour(0, 1)!!
        assertEquals(listOf(1, 0, 0), poured.hidden)
        val undone = poured.undo()
        assertEquals(start.board, undone.board)
        assertEquals(listOf(1, 0, 0), undone.hidden)
        for (g in listOf(start, poured, undone, poured.pour(0, 2)!!, poured.addTube()))
            assertEquals(g, Game.decode(g.encode(), start.initial, null, mystery = true))
        assertEquals(start, undone.restart())
    }

    @Test fun sameColourBlockOnTopIsFullyVisible() =
        assertEquals(listOf(1, 0), Game(board(listOf(1, 0, 0), emptyList()), mystery = true).hidden)

    @Test fun sealedTubesOpenOnceEnoughTubesAreComplete() {
        val b = Board(listOf(listOf(0, 0, 0), listOf(0), listOf(1, 1), emptyList()), locks = listOf(0, 0, 1, 0))
        assertEquals(1, b.lockLeft(2))
        assertNull(b.pour(2, 3))                       // out of a sealed tube
        assertTrue(b.legalMoves().none { it.from == 2 || it.to == 2 })
        val opened = b.pour(1, 0)!!
        assertEquals(0, opened.lockLeft(2))
        assertNotNull(opened.pour(2, 3))
    }

    @Test fun nothingPoursIntoASealedTube() =
        assertNull(Board(listOf(listOf(0), listOf(0)), locks = listOf(0, 1)).pour(0, 1))

    @Test fun sealedLevelsAreSolvedWithoutTouchingASealedTube() {
        val levels = (4..800).filter { Levels.categoryOf(it) == Category.LOCKED }.map(Levels::level)
        assertTrue(levels.any { l -> l.board.locks.count { it > 0 } == 2 })
        for (l in levels) {
            assertTrue(l.board.locks.any { it > 0 })
            var b = l.board
            for (m in Solver.solve(b, 20_000)!!) {
                assertEquals(0, b.lockLeft(m.from))
                assertEquals(0, b.lockLeft(m.to))
                b = b.pour(m.from, m.to)!!
            }
            assertTrue("level ${l.number}", b.isSolved)
        }
    }

    @Test fun strictRefusesSplittingAColourButAllowsWholeOnes() {
        val tubes = listOf(listOf(1, 0, 0), listOf(2, 2, 0), emptyList())
        assertNotNull(Board(tubes).pour(0, 1))
        val strict = Board(tubes, strict = true)
        assertNull(strict.pour(0, 1))                  // two units, one space
        assertNotNull(strict.pour(0, 2))
        assertNotNull(strict.pour(1, 0))               // one unit, one space
    }

    @Test fun categoryRulesReachTheBoardAndSavesKeepThem() {
        fun first(c: Category) = Levels.level((1..100).first { Levels.categoryOf(it) == c })
        assertTrue(first(Category.STRICT).board.strict)
        assertNotNull(first(Category.TIMED).timeLimit)
        assertNull(first(Category.NO_UNDO).timeLimit)
        for (c in listOf(Category.HIDDEN, Category.LOCKED, Category.STRICT, Category.TIMED)) {
            val level = first(c)
            var g = level.newGame().addTime(30)
            for (m in Solver.solve(level.board, 20_000)!!.take(4)) g = g.pour(m.from, m.to)!!
            assertEquals(g, Game.decode(g.encode(), level.board, level.moveLimit, c == Category.HIDDEN))
        }
    }

    @Test fun mysteryLevelsForgiveExploringMoves() {
        val plain = Level(1, board(emptyList()), 30, Category.CLASSIC)
        val blind = plain.copy(category = Category.HIDDEN)
        assertEquals(2, plain.stars(36, false))
        assertEquals(3, blind.stars(36, false))
    }

    @Test fun everyOneOfThe3000LevelsIsSolvableByReplay() {
        var slowest = 0L
        for (n in 1..Levels.COUNT) {
            val started = System.nanoTime()
            val level = Levels.level(n)
            slowest = maxOf(slowest, (System.nanoTime() - started) / 1_000_000)
            var game = level.newGame()
            for (m in Solver.solve(level.board, 20_000)!!) game = game.pour(m.from, m.to)!!
            assertTrue("level $n", game.won)
            assertEquals(level.par, game.moves)
        }
        println("slowest level to build: $slowest ms")
        assertTrue("slowest level took $slowest ms", slowest < 15_000)
    }
}
