package app.waterrush.gamev1.ui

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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.waterrush.gamev1.R
import app.waterrush.gamev1.data.Progress
import app.waterrush.gamev1.engine.Levels
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Mascot(res: Int, name: String, modifier: Modifier, animate: Boolean, mirror: Boolean = false) {
    val bob = idle(animate, -1f, 1f, 1400)
    val sway = idle(animate, -1f, 1f, 2300)
    val side = if (mirror) -1f else 1f
    Image(
        painterResource(res), name,
        modifier.graphicsLayer {
            translationY = bob.value * side * 6f * density
            rotationZ = sway.value * side * 5f
            transformOrigin = TransformOrigin(0.5f, 1f)
        },
    )
}

/** A value that drifts back and forth for ever; rests halfway when animation is off. */
@Composable
private fun idle(animate: Boolean, from: Float, to: Float, millis: Int): State<Float> =
    if (animate) {
        rememberInfiniteTransition(label = "idle").animateFloat(
            from, to, infiniteRepeatable(tween(millis, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "idle",
        )
    } else remember { mutableFloatStateOf((from + to) / 2f) }

/** The logo floats and breathes, with stars twinkling around it. */
@Composable
private fun LiveLogo(animate: Boolean, modifier: Modifier) {
    val float = idle(animate, -1f, 1f, 1800)
    val breathe = idle(animate, 0.97f, 1.02f, 2600)
    val twinkle = idle(animate, 0f, 1f, 900)
    Box(modifier, contentAlignment = Alignment.Center) {
        Image(
            painterResource(R.drawable.logo), "Chromosort",
            Modifier.fillMaxWidth().graphicsLayer {
                translationY = float.value * 5f * density
                scaleX = breathe.value; scaleY = breathe.value
            },
            contentScale = ContentScale.FillWidth,
        )
        if (animate) Canvas(Modifier.matchParentSize()) {
            val spots = listOf(0.02f to 0.12f, 0.93f to 0.05f, 0.08f to 0.92f, 0.97f to 0.80f, 0.50f to 0.00f)
            spots.forEachIndexed { i, (x, y) ->
                val glow = if (i % 2 == 0) twinkle.value else 1f - twinkle.value
                val c = Offset(size.width * x, size.height * y)
                val r = (3f + 6f * glow).dp.toPx()
                val color = Color.White.copy(alpha = 0.25f + 0.75f * glow)
                drawLine(color, c - Offset(r, 0f), c + Offset(r, 0f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(color, c - Offset(0f, r), c + Offset(0f, r), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

/** Slides and fades its content in, later for each [order]. */
@Composable
private fun Entrance(order: Int, animate: Boolean, content: @Composable () -> Unit) {
    val shown = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) {
            delay(order * 90L)
            shown.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
        } else shown.snapTo(1f)
    }
    Box(Modifier.graphicsLayer { alpha = shown.value.coerceIn(0f, 1f); translationY = (1f - shown.value) * 60f * density }) {
        content()
    }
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
            val live = !p.lowGraphics
            val pulse = idle(live, 1f, 1.025f, 800)
            val title = idle(live, 0.94f, 1.08f, 700)
            LiveLogo(live, Modifier.fillMaxWidth(0.92f))
            Row(Modifier.fillMaxWidth().height(110.dp), verticalAlignment = Alignment.CenterVertically) {
                Mascot(R.drawable.splashy, "Splashy", Modifier.weight(0.7f).fillMaxHeight(), live)
                Box(Modifier.weight(1.6f).graphicsLayer { scaleX = title.value; scaleY = title.value }, contentAlignment = Alignment.Center) {
                    Label("LET'S PLAY!", 30)
                }
                Mascot(R.drawable.bubbly, "Bubbly", Modifier.weight(0.7f).fillMaxHeight(), live, mirror = true)
            }
            Entrance(0, live) { GlossButton(Electric, play, Modifier.fillMaxWidth().heightIn(min = 130.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("SOLO ADVENTURE ▶", 26, Gold)
                    Label("Level ${p.unlocked} · ★ ${p.stars.values.sum()}", 14)
                }
            } }
            Entrance(1, live) { GlossButton(Green, friends, Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Label("PLAY WITH FRIENDS", 22) } }
            val done = p.dailyDone == today
            Entrance(2, live) { GlossButton(Purple, daily, Modifier.fillMaxWidth().heightIn(min = 100.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("DAILY CHALLENGE", 22)
                    Label(if (done) "Completed today. Replay for fun" else "Win 100 coins", 14)
                }
            } }
            Entrance(3, live) { GlossButton(Magenta, deep, Modifier.fillMaxWidth().heightIn(min = 100.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("DEEP TUBES: 10 LAYERS", 20)
                    Label(if (p.deepDone == today) "Completed today. Replay for fun" else "Win 150 coins", 14)
                }
            } }
            val claimed = p.lastLogin >= today
            Entrance(4, live) { GlossButton(Green, reward, Modifier.fillMaxWidth(), enabled = !claimed) {
                Label(if (claimed) "Daily reward claimed · ${p.streak} day streak" else "Claim daily reward")
            } }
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
                            LevelCard(n, p.stars[n] ?: 0, n <= p.unlocked, n == p.unlocked, Modifier.weight(1f).fillMaxHeight()) { open(n) }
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
                toggle("Show baby", p.showBaby) { x, v -> x.copy(showBaby = v) }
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
