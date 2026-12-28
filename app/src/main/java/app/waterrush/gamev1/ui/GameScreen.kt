package app.waterrush.gamev1.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.waterrush.gamev1.R
import app.waterrush.gamev1.data.Progress
import app.waterrush.gamev1.engine.Levels
import kotlinx.coroutines.delay

private fun clock(s: Int) = "%02d:%02d".format(s / 60, s % 60)

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier.clip(RoundedCornerShape(18.dp)).background(Navy.copy(alpha = 0.85f)).padding(10.dp),
    Arrangement.SpaceBetween, Alignment.CenterVertically, content,
)

@Composable
fun GameScreen(vm: GameViewModel, p: Progress, ads: Ads, exit: () -> Unit, banner: String? = null) {
    LaunchedEffect(vm.level) { ads.preload() }
    fun leave(next: () -> Unit) = ads.afterLevel(next)
    var paused by remember(vm.level) { mutableStateOf(false) }
    val owner = LocalLifecycleOwner.current
    // Timer only runs while the game is visible and not paused.
    LaunchedEffect(owner, paused, vm.level) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                // An offer on screen never eats into a countdown.
                while (!paused) { delay(1000); if (vm.offer == null || vm.timeLeft == null) vm.tick() }
            } finally {
                vm.pause()
            }
        }
    }
    // Back leaves a finished puzzle; it never pauses behind the win screen.
    BackHandler { if (vm.win != null) leave(exit) else paused = !paused }

    val view = LocalView.current
    fun buzz(type: Int) { if (p.vibrate) view.performHapticFeedback(type) }
    LaunchedEffect(vm.selected) { if (vm.selected != null) buzz(HapticFeedbackConstants.CLOCK_TICK) }
    LaunchedEffect(vm.pour) { if (vm.pour != null) buzz(HapticFeedbackConstants.VIRTUAL_KEY) }
    LaunchedEffect(vm.message) { if (vm.message != null) buzz(HapticFeedbackConstants.LONG_PRESS) }
    LaunchedEffect(vm.win) { if (vm.win != null) buzz(HapticFeedbackConstants.LONG_PRESS) }

    var cheer by remember(vm.level) { mutableIntStateOf(0) }
    // Let the last tube sparkle first, then fanfare, then the voice.
    var finaleReady by remember(vm.win) { mutableStateOf(false) }
    LaunchedEffect(vm.win) {
        if (vm.win != null) {
            delay(450)
            finaleReady = true
            vm.sound.play(Sfx.WIN)
            delay(900)
            vm.sound.play(Sfx.YAY)
        }
    }

    val level = vm.level
    val game = vm.game
    Backdrop(!p.lowGraphics) {
        if (level == null || game == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Cyan)
            return@Backdrop
        }
        Column(Modifier.fillMaxSize().padding(10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Image(painterResource(R.drawable.logo), "Chromosort", Modifier.height(52.dp))
                Coins(p.coins)
                GlossButton(Electric, { paused = true }) { GameIcon(R.drawable.ic_pause, "Pause") }
            }
            Panel(Modifier.fillMaxWidth()) {
                Column {
                    Label(if (level.number == 0) "DAILY" else if (level.number == -1) "DEEP 10" else "LEVEL %03d".format(level.number), 22)
                    val info = if (level.category.rule == null) Modifier else Modifier.clickable(onClickLabel = "Explain the rule") { vm.explain() }
                    Label(level.category.title + if (level.category.rule == null) "" else "  ⓘ", 14, Gold, info)
                }
                val s = level.stars(game.moves, game.extraTube)
                Label("★".repeat(s) + "☆".repeat(3 - s), 26, Gold)
            }
            // A special level explains itself until the first pour.
            val rule = level.category.rule?.takeIf { game.moves == 0 && !vm.race }
            Label(vm.message ?: if (vm.thinking) "Thinking…" else banner ?: rule ?: " ", 14, Gold)
            // Its own strip above the tubes, so the baby never covers them.
            if (p.showBaby) {
                Baby(cheer, Modifier.height(if (LocalConfiguration.current.screenHeightDp < 760) 60.dp else 92.dp))
                Spacer(Modifier.height(6.dp))
            }
            TubeBoard(vm, game, p.symbols, p.lowGraphics, Modifier.fillMaxWidth().weight(1f)) {
                cheer++
                // Claps start with the baby's hops. A winning pour claps in the celebration instead.
                if (p.showBaby && (vm.game?.won != true || p.lowGraphics)) vm.sound.play(Sfx.CLAP)
            }
            Row(Modifier.fillMaxWidth().height(72.dp), Arrangement.spacedBy(6.dp)) {
                val m = Modifier.weight(1f).fillMaxHeight()
                GlossButton(Electric, { vm.undo() }, m, vm.canUndo && game.moves > 0) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_undo, null); Label(if (!vm.canUndo) "OFF" else if (vm.race) "UNDO" else "1 AD", 14) } }
                GlossButton(Green, vm::restart, m) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_restart, null); Label("RESTART", 12) } }
                if (!vm.race) GlossButton(Gold, { vm.requestHint() }, m, !vm.thinking) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_hint, null, Navy); Label("1 AD", 14, Navy) } }
                if (!vm.race) GlossButton(Purple, { vm.extraTube() }, m, !game.extraTube) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_tube, null); Label(if (TUBE_ADS - vm.tubeAds == 1) "1 AD" else "${TUBE_ADS - vm.tubeAds} ADS", 14) } }
            }
            Panel(Modifier.fillMaxWidth()) {
                Label("Moves ${game.moves}" + (level.moveLimit?.let { " / $it" } ?: ""))
                val left = vm.timeLeft
                if (left == null) Label("Time ${clock(vm.seconds)}")
                // Under ten seconds the countdown flashes between red and gold.
                else Label("Left ${clock(left)}", color = if (left >= 10) Color.White else if (left % 2 == 0) Color.Red else Gold)
            }
        }

        val win = vm.win
        var celebrated by remember(win) { mutableStateOf(p.lowGraphics) }
        if (win != null && finaleReady && !celebrated) {
            LaunchedEffect(Unit) { vm.sound.play(Sfx.CLAP) }
            Celebration(win.stars) { celebrated = true }
        } else if (win != null && finaleReady) {
            WinDialog(
                stars = win.stars,
                moves = game.moves,
                time = clock(vm.seconds),
                coins = if (vm.doubled) win.coins * 2 else win.coins,
                double = if (win.coins > 0 && !vm.doubled && ads.rewardedReady) ({ ads.showRewarded(vm::doubleCoins) }) else null,
                next = if (level.number in 1 until Levels.COUNT) ({ leave { vm.open(level.number + 1) } }) else null,
                replay = { leave { vm.restart() } },
                exit = { leave(exit) },
            )
        } else if (vm.outOfTime && !paused) {
            val price = Reward.TIME.price
            GameDialog(
                title = "Out of Time",
                dismiss = { paused = true },
                primary = "Watch +${BONUS_SECONDS}s",
                primaryEnabled = ads.rewardedReady,
                onPrimary = { ads.showRewarded(vm::addTime) },
                secondary = "Restart",
                onSecondary = { ads.preload(); vm.restart() },
            ) {
                Label(if (ads.rewardedReady) "Watch a video or use coins for $BONUS_SECONDS more seconds." else "No video is available right now.")
                GlossButton(Gold, { vm.buy(Reward.TIME) }, Modifier.fillMaxWidth(), enabled = p.coins >= price) {
                    Label("+${BONUS_SECONDS}s FOR $price COINS", 16, Navy)
                }
                Label("You have ${p.coins} coins", 14, Gold)
            }
        } else if (vm.offer != null) {
            val reward = vm.offer ?: return@Backdrop
            GameDialog(
                title = when (reward) { Reward.UNDO -> "Undo"; Reward.HINT -> "Hint"; else -> "Extra bottle" },
                dismiss = { vm.offer = null },
                primary = "Watch",
                primaryEnabled = ads.rewardedReady,
                onPrimary = {
                    vm.offer = null
                    ads.showRewarded {
                        when (reward) {
                            Reward.UNDO -> vm.undo(true)
                            Reward.HINT -> vm.requestHint(true)
                            else -> vm.extraTube(true)
                        }
                    }
                },
                secondary = "No thanks",
                onSecondary = { vm.offer = null; ads.preload() },
            ) {
                Label(
                    if (!ads.rewardedReady) "No video is available right now. Try again shortly."
                    else if (reward == Reward.UNDO) "Watch 1 video to undo your last move?"
                    else if (reward == Reward.HINT) "Watch 1 video for a hint?"
                    else "Watch video ${vm.tubeAds + 1} of $TUBE_ADS for an extra bottle?",
                )
                if (reward.price > 0) {
                    GlossButton(Gold, { vm.offer = null; vm.buy(reward) }, Modifier.fillMaxWidth(), enabled = p.coins >= reward.price) {
                        Label("USE ${reward.price} COINS", 16, Navy)
                    }
                    Label("You have ${p.coins} coins", 14, Gold)
                }
            }
        } else if (paused && win == null) {
            GameDialog(
                title = if (vm.race) "Leave the race?" else "Paused",
                dismiss = { paused = false },
                primary = "Resume",
                onPrimary = { paused = false },
                secondary = "Exit",
                onSecondary = { vm.pause(); exit() },
            ) { Label(if (vm.race) "The clock keeps running." else "Your puzzle is saved.") }
        }
    }
}
