package com.waterrush.gamev1.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.waterrush.gamev1.R
import com.waterrush.gamev1.data.Progress
import com.waterrush.gamev1.engine.Levels
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Mascot(res: Int, name: String, modifier: Modifier, animate: Boolean) {
    val bob: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "idle").animateFloat(
            -4f, 4f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "bob",
        )
    } else remember { mutableFloatStateOf(0f) }
    Image(painterResource(res), name, modifier.graphicsLayer { translationY = bob.value * density })
}

@Composable
fun Splash(animate: Boolean, done: () -> Unit) {
    val scale = remember { Animatable(0.3f) }
    var mascots by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
        mascots = true
        delay(600)
        done()
    }
    Backdrop(animate) {
        Column(Modifier.fillMaxSize().clickable(onClick = done), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.logo), "Chromosort",
                Modifier.fillMaxWidth(0.95f).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
                contentScale = ContentScale.FillWidth,
            )
            Row(Modifier.height(220.dp).graphicsLayer { alpha = if (mascots) 1f else 0f }) {
                Mascot(R.drawable.splashy, "Splashy", Modifier.weight(1f), animate)
                Mascot(R.drawable.bubbly, "Bubbly", Modifier.weight(1f), animate)
            }
        }
    }
}

@Composable
fun Lobby(p: Progress, today: Long, play: () -> Unit, daily: () -> Unit, deep: () -> Unit, reward: () -> Unit, settings: () -> Unit, help: () -> Unit, friends: () -> Unit) {
    Backdrop(!p.lowGraphics) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                GlossButton(Electric, settings) { Label("Settings", 14) }
                Coins(p.coins)
                GlossButton(Electric, help) { Label("Help", 14) }
            }
            Row(Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.CenterVertically) {
                Mascot(R.drawable.splashy, "Splashy", Modifier.weight(0.8f), !p.lowGraphics)
                Image(painterResource(R.drawable.logo), "Chromosort", Modifier.weight(1.6f))
                Mascot(R.drawable.bubbly, "Bubbly", Modifier.weight(0.8f), !p.lowGraphics)
            }
            Label("LET'S PLAY!", 36)
            GlossButton(Electric, play, Modifier.fillMaxWidth().heightIn(min = 130.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("SOLO ADVENTURE ▶", 26, Gold)
                    Label("Level ${p.unlocked} · ★ ${p.stars.values.sum()}", 14)
                }
            }
            GlossButton(Green, friends, Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Label("PLAY WITH FRIENDS", 22) }
            val done = p.dailyDone == today
            GlossButton(Purple, daily, Modifier.fillMaxWidth().heightIn(min = 100.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("DAILY CHALLENGE", 22)
                    Label(if (done) "Completed today. Replay for fun" else "Win 100 coins", 14)
                }
            }
            GlossButton(Magenta, deep, Modifier.fillMaxWidth().heightIn(min = 100.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("DEEP TUBES: 10 LAYERS", 20)
                    Label(if (p.deepDone == today) "Completed today. Replay for fun" else "Win 150 coins", 14)
                }
            }
            val claimed = p.lastLogin >= today
            GlossButton(Green, reward, Modifier.fillMaxWidth(), enabled = !claimed) {
                Label(if (claimed) "Daily reward claimed · ${p.streak} day streak" else "Claim daily reward")
            }
            Label("Every drop counts. Every second matters!", 16, Gold)
        }
    }
}

@Composable
fun LevelSelect(p: Progress, back: () -> Unit, open: (Int) -> Unit) {
    val pages = rememberPagerState(initialPage = (p.unlocked - 1) / 20) { Levels.COUNT / 20 }
    val scope = rememberCoroutineScope()
    Backdrop(!p.lowGraphics) {
        Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                GlossButton(Electric, back) { Label("Back", 14) }
                Label("Levels ${pages.currentPage * 20 + 1}–${pages.currentPage * 20 + 20}", 20)
                GlossButton(Electric, { scope.launch { pages.animateScrollToPage((p.unlocked - 1) / 20) } }) { Label("Latest", 14) }
            }
            HorizontalPager(pages, Modifier.weight(1f)) { page ->
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 5) Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                        for (col in 0 until 4) {
                            val n = page * 20 + row * 4 + col + 1
                            val open_ = n <= p.unlocked
                            val s = p.stars[n] ?: 0
                            GlossButton(if (s > 0) Turquoise else Electric, { open(n) }, Modifier.weight(1f).fillMaxHeight(), open_) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (open_) Label("$n", 20) else GameIcon(R.drawable.ic_lock, "Locked")
                                    if (open_) Label("★".repeat(s) + "☆".repeat(3 - s), 14, Gold)
                                }
                            }
                        }
                    }
                }
            }
            Label("Swipe for more levels", 14)
        }
    }
}

@Composable
fun Settings(p: Progress, edit: ((Progress) -> Progress) -> Unit, back: () -> Unit) {
    @Composable
    fun toggle(name: String, value: Boolean, set: (Progress, Boolean) -> Progress) =
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(name)
            Switch(value, { v -> edit { set(it, v) } })
        }
    Backdrop(!p.lowGraphics) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
            GlossButton(Electric, back) { Label("Back", 14) }
            Label("Settings", 28)
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(Navy).padding(16.dp), Arrangement.spacedBy(8.dp)) {
                Label("Music volume")
                var music by remember(p.music) { mutableFloatStateOf(p.music) }
                Slider(music, { music = it }, onValueChangeFinished = { edit { it.copy(music = music) } })
                Label("Sound effects volume")
                var volume by remember(p.volume) { mutableFloatStateOf(p.volume) }
                Slider(volume, { volume = it }, onValueChangeFinished = { edit { it.copy(volume = volume) } })
                toggle("Vibration", p.vibrate) { x, v -> x.copy(vibrate = v) }
                toggle("Low graphics", p.lowGraphics) { x, v -> x.copy(lowGraphics = v) }
                toggle("Colour symbols", p.symbols) { x, v -> x.copy(symbols = v) }
            }
            var legal by remember { mutableStateOf<String?>(null) }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                GlossButton(Purple, { legal = "privacy" }, Modifier.weight(1f)) { Label("Privacy Policy", 14) }
                GlossButton(Purple, { legal = "terms" }, Modifier.weight(1f)) { Label("Terms of Use", 14) }
            }
            legal?.let { page -> LegalDialog(page) { legal = null } }
            Label("Chromosort 0.1.0", 14)
        }
    }
}
