package com.waterrush.gamev1.ui

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waterrush.gamev1.data.*
import com.waterrush.gamev1.engine.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class Pour(val move: Move, val before: Board, val amount: Int)
data class Win(val stars: Int, val coins: Int)

const val HINT_COST = 30
const val TUBE_COST = 100

/** What a rewarded video can buy when coins run out. */
enum class Reward { HINT, TUBE }

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    val progress = store.progress.stateIn(viewModelScope, SharingStarted.Eagerly, Progress())
    val sound = Sound(app)

    var level by mutableStateOf<Level?>(null); private set
    var game by mutableStateOf<Game?>(null); private set
    var selected by mutableStateOf<Int?>(null); private set
    var pour by mutableStateOf<Pour?>(null); private set
    var hint by mutableStateOf<Move?>(null); private set
    var seconds by mutableIntStateOf(0); private set
    var win by mutableStateOf<Win?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var thinking by mutableStateOf(false); private set
    var offer by mutableStateOf<Reward?>(null)
    var doubled by mutableStateOf(false); private set
    private var day = 0L
    private var job: Job? = null

    var race by mutableStateOf(false); private set
    val today get() = LocalDate.now().toEpochDay()

    /** number 0 is the daily challenge, -1 the 10-layer challenge. */
    fun open(number: Int, race: Boolean = false) {
        this.race = race
        job?.cancel()
        level = null; game = null; selected = null; pour = null; hint = null
        win = null; message = null; seconds = 0; thinking = false; offer = null; doubled = false
        day = if (number <= 0) today else 0
        job = viewModelScope.launch {
            val l = withContext(Dispatchers.Default) {
                if (number == 0) Levels.generate(day * 1_000_003, 9, 2, 0, Category.CLASSIC, candidates = 4)
                else if (number == -1) Levels.deepChallenge(day * 999_983)
                else Levels.level(number)
            }
            val saved = progress.value.saved?.takeIf { !race && it.level == number && it.day == day }
            val restored = saved?.let { Game.decode(it.state, l.board, l.moveLimit) }?.takeUnless { it.won }
            level = l
            game = restored ?: Game(l.board, moveLimit = l.moveLimit)
            if (restored != null) seconds = saved.seconds
        }
    }

    fun tick() { if (game != null && win == null) seconds++ }

    fun tap(i: Int) {
        val g = game ?: return
        if (pour != null || win != null) return
        val from = selected
        when {
            from == null -> if (g.board.tubes[i].isNotEmpty()) { selected = i; sound.play(Sfx.SELECT) }
            from == i -> selected = null
            else -> tryPour(from, i)
        }
    }

    fun tryPour(from: Int, to: Int): Boolean {
        val g = game ?: return false
        if (pour != null || win != null) return false
        val next = g.pour(from, to)
        selected = null
        if (next == null) {
            message = if (g.outOfMoves) "Out of moves: undo or restart" else "That pour isn't allowed"
            sound.play(Sfx.INVALID)
            return false
        }
        hint = null; message = null
        pour = Pour(Move(from, to), g.board, g.board.pourAmount(from, to))
        game = next
        sound.play(Sfx.POUR)
        save()
        return true
    }

    fun pourFinished() {
        pour = null
        val g = game ?: return
        if (g.won) finish(g)
        else if (g.outOfMoves) message = "Out of moves: undo or restart"
        else if (g.board.legalMoves().isEmpty()) message = "No moves left: undo or restart"
    }

    private fun finish(g: Game) {
        val l = level ?: return
        val stars = l.stars(g.moves, g.extraTube)
        val old = progress.value.stars[l.number] ?: 0
        val coins = when {
            l.number == 0 -> if (progress.value.dailyDone == day) 0 else 100
            l.number == -1 -> if (progress.value.deepDone == day) 0 else 150
            old == 0 -> 20 + 10 * stars
            else -> 10 * maxOf(0, stars - old)
        }
        if (race) { win = Win(stars, 0); return }
        win = Win(stars, coins)
        edit {
            it.copy(
                coins = it.coins + coins,
                stars = if (l.number <= 0) it.stars else it.stars + (l.number to maxOf(stars, old)),
                dailyDone = if (l.number == 0) day else it.dailyDone,
                deepDone = if (l.number == -1) day else it.deepDone,
                saved = null,
                hintsUsed = it.hintsUsed - "${l.number}:$day",
            )
        }
    }

    fun undo() {
        if (pour != null || win != null) return
        game = game?.undo(); selected = null; hint = null; message = null; save()
    }

    fun restart() {
        if (win != null) { open(level?.number ?: return); return }
        if (game == null) return
        job?.cancel()
        thinking = false
        game = game?.restart()
        selected = null; hint = null; message = null; pour = null; if (!race) seconds = 0; save()
    }

    fun requestHint(free: Boolean = false) {
        val g = game ?: return
        if (thinking || pour != null || win != null) return
        if (!free && !hintIsFree && progress.value.coins < HINT_COST) { offer = Reward.HINT; return }
        thinking = true
        job = viewModelScope.launch {
            val m = withContext(Dispatchers.Default) { Solver.hint(g.board) }
            thinking = false
            if (game != g) return@launch
            if (m == null) message = "Couldn't find a solution: try undo or restart"
            else {
                hint = m
                val key = hintKey
                edit {
                    if (free) it.copy(hintsUsed = it.hintsUsed + key)
                    else if (key in it.hintsUsed) it.copy(coins = maxOf(0, it.coins - HINT_COST))
                    else it.copy(hintsUsed = it.hintsUsed + key)
                }
            }
        }
    }

    val hintKey get() = "${level?.number}:$day"
    val hintIsFree get() = hintKey !in progress.value.hintsUsed

    fun extraTube(free: Boolean = false) {
        val g = game ?: return
        if (pour != null || win != null) return
        if (g.extraTube) { message = "Only one extra tube per attempt"; return }
        if (!free && progress.value.coins < TUBE_COST) { offer = Reward.TUBE; return }
        game = g.addTube(); hint = null; message = null; save()
        if (!free) edit { it.copy(coins = it.coins - TUBE_COST) }
    }

    fun doubleCoins() {
        val w = win ?: return
        if (doubled) return
        doubled = true
        edit { it.copy(coins = it.coins + w.coins) }
    }

    private fun save() {
        if (race) return
        val l = level ?: return
        val g = game ?: return
        val s = SavedGame(l.number, day, g.encode(), seconds)
        edit { it.copy(saved = s) }
    }

    fun pause() { if (win == null) save() }

    fun claimDailyReward() = edit {
        if (it.lastLogin >= today) it else {
            val streak = if (it.lastLogin == today - 1) it.streak + 1 else 1
            it.copy(coins = it.coins + 40 + 10 * minOf(streak, 7), streak = streak, lastLogin = today)
        }
    }

    fun edit(change: (Progress) -> Progress) { viewModelScope.launch { store.update(change) } }

    override fun onCleared() = sound.release()
}
