package com.waterrush.gamev1.ui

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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.waterrush.gamev1.R
import com.waterrush.gamev1.data.Progress
import com.waterrush.gamev1.engine.Levels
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
                while (!paused) { delay(1000); vm.tick() }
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
                    Label(level.category.title, 14, Gold)
                }
                val s = level.stars(game.moves, game.extraTube)
                Label("★".repeat(s) + "☆".repeat(3 - s), 26, Gold)
            }
            Label(vm.message ?: if (vm.thinking) "Thinking…" else banner ?: " ", 14, Gold)
            // Its own strip above the tubes, so the baby never covers them.
            Baby(cheer, Modifier.height(if (LocalConfiguration.current.screenHeightDp < 760) 60.dp else 92.dp))
            Spacer(Modifier.height(6.dp))
            TubeBoard(vm, game.board, p.symbols, p.lowGraphics, Modifier.fillMaxWidth().weight(1f)) { cheer++ }
            Row(Modifier.fillMaxWidth().height(72.dp), Arrangement.spacedBy(6.dp)) {
                val m = Modifier.weight(1f).fillMaxHeight()
                GlossButton(Electric, vm::undo, m, game.moves > 0) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_undo, null); Label("UNDO", 14) } }
                GlossButton(Green, vm::restart, m) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_restart, null); Label("RESTART", 14) } }
                if (!vm.race) GlossButton(Gold, { vm.requestHint() }, m, !vm.thinking) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_hint, null, Navy); Label(if (vm.hintKey !in p.hintsUsed) "FREE" else "$HINT_COST", 14, Navy) } }
                if (!vm.race) GlossButton(Purple, { vm.extraTube() }, m, !game.extraTube) { Column(horizontalAlignment = Alignment.CenterHorizontally) { GameIcon(R.drawable.ic_tube, null); Label("$TUBE_COST", 14) } }
            }
            Panel(Modifier.fillMaxWidth()) {
                Label("Moves ${game.moves}" + (level.moveLimit?.let { " / $it" } ?: ""))
                Label("Time ${clock(vm.seconds)}")
            }
        }

        val win = vm.win
        var celebrated by remember(win) { mutableStateOf(p.lowGraphics) }
        if (win != null && finaleReady && !celebrated) {
            Celebration(win.stars) { celebrated = true }
        } else if (win != null && finaleReady) {
            AlertDialog(
                onDismissRequest = { leave(exit) },
                // Back closes it; a stray tap outside does not.
                properties = DialogProperties(dismissOnClickOutside = false),
                title = { Text("Sorted!  " + "★".repeat(win.stars) + "☆".repeat(3 - win.stars)) },
                text = {
                    Column {
                        Text("${game.moves} moves in ${clock(vm.seconds)}\n+${if (vm.doubled) win.coins * 2 else win.coins} coins")
                        if (win.coins > 0 && !vm.doubled && ads.rewardedReady) {
                            TextButton({ ads.showRewarded(vm::doubleCoins) }) { Text("Watch video: double coins") }
                        }
                    }
                },
                confirmButton = {
                    if (level.number in 1 until Levels.COUNT) TextButton({ leave { vm.open(level.number + 1) } }) { Text("Next level") }
                    else TextButton({ leave(exit) }) { Text("Done") }
                },
                dismissButton = {
                    Row {
                        TextButton({ leave { vm.restart() } }) { Text("Replay") }
                        TextButton({ leave(exit) }) { Text("Exit") }
                    }
                },
            )
        } else if (vm.offer != null) {
            val reward = vm.offer
            AlertDialog(
                onDismissRequest = { vm.offer = null },
                title = { Text("Not enough coins") },
                text = {
                    Text(
                        if (!ads.rewardedReady) "No video is available right now. Try again shortly."
                        else if (reward == Reward.HINT) "Watch a video for a free hint?"
                        else "Watch a video for a free extra tube?",
                    )
                },
                confirmButton = {
                    TextButton({
                        vm.offer = null
                        ads.showRewarded { if (reward == Reward.HINT) vm.requestHint(true) else vm.extraTube(true) }
                    }, enabled = ads.rewardedReady) { Text("Watch") }
                },
                dismissButton = { TextButton({ vm.offer = null; ads.preload() }) { Text("No thanks") } },
            )
        } else if (paused && win == null) {
            AlertDialog(
                onDismissRequest = { paused = false },
                title = { Text(if (vm.race) "Leave the race?" else "Paused") },
                text = { Text(if (vm.race) "The clock keeps running." else "Your puzzle is saved.") },
                confirmButton = { TextButton({ paused = false }) { Text("Resume") } },
                dismissButton = { TextButton({ vm.pause(); exit() }) { Text("Exit") } },
            )
        }
    }
}
