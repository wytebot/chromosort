package app.waterrush.gamev1.ui

import android.graphics.Paint
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import app.waterrush.gamev1.engine.Game
import kotlin.math.ceil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Mystery = Color(0xFF2B3559)

/** Tube rectangles for any tube count, centred, in one to three rows. */
private fun layout(count: Int, w: Float, h: Float, capacity: Int): List<Rect> {
    val aspect = if (capacity > 4) 4.8f else 3.2f
    if (count == 0 || w <= 0f || h <= 0f) return emptyList()
    val rows = if (count <= 5) 1 else if (count <= 12) 2 else 3
    val perRow = ceil(count / rows.toFloat()).toInt()
    val tw = minOf(w / (perRow * 1.3f), h / (rows * (aspect + 0.9f) + 1.2f))
    val th = tw * aspect
    val gap = tw * 0.9f
    val headroom = tw * 1.2f
    val top = headroom + (h - headroom - rows * th - (rows - 1) * gap) / 2
    return List(count) { i ->
        val row = i / perRow
        val inRow = minOf(perRow, count - row * perRow)
        val left = (w - inRow * tw * 1.3f) / 2 + (i % perRow) * tw * 1.3f + tw * 0.15f
        Rect(Offset(left, top + row * (th + gap)), Size(tw, th))
    }
}

/** Larger touch target than the glass itself. */
private fun hit(rects: List<Rect>, p: Offset) =
    rects.indexOfFirst { it.inflate(it.width * 0.15f).contains(p) }.takeIf { it >= 0 }

@Composable
fun TubeBoard(vm: GameViewModel, game: Game, symbols: Boolean, lowGraphics: Boolean, modifier: Modifier, onSorted: () -> Unit) {
    val board = game.board
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val rects = remember(board.tubes.size, w, h, board.capacity) { layout(board.tubes.size, w, h, board.capacity) }
        // Built once per layout instead of for every tube on every frame.
        val glasses = remember(rects) { rects.map { glassPath(it, board.capacity) } }
        val current by rememberUpdatedState(rects)

        // Sparkle runs on its own clock, so it never blocks the next pour.
        var shining by remember(vm) { mutableStateOf<Int?>(null) }
        var shineId by remember(vm) { mutableIntStateOf(0) }
        val shine = remember(shineId) { Animatable(0f) }
        LaunchedEffect(shineId) {
            if (shineId > 0) shine.animateTo(1f, tween(1100, easing = LinearEasing))
        }
        val pour = vm.pour
        val anim = remember(pour) { Animatable(0f) }
        LaunchedEffect(pour) {
            if (pour != null) {
                anim.animateTo(1f, tween(if (lowGraphics) 550 else 1100, easing = LinearEasing))
                val to = pour.move.to
                if (vm.game?.board?.let { to < it.tubes.size && it.isComplete(to) } == true) {
                    shining = to
                    shineId++
                    vm.sound.play(Sfx.SPARKLE)
                    onSorted()
                }
                vm.pourFinished()
            }
        }
        // Giggle as the clapping winds down. The last tube leaves room for the fanfare.
        LaunchedEffect(shineId) {
            if (shineId > 0 && vm.game?.won != true) { delay(800); vm.sound.play(Sfx.CHEER) }
        }
        var dragFrom by remember { mutableStateOf<Int?>(null) }
        var drag by remember { mutableStateOf(Offset.Zero) }
        var finger by remember { mutableStateOf(Offset.Zero) }
        // Each tube eases up and down on its own.
        val lifts = List(board.tubes.size) { i ->
            key(i) { animateFloatAsState(if (vm.selected == i) 1f else 0f, spring(dampingRatio = 0.5f), label = "lift") }
        }
        // Where a dragged tube was let go, so it moves on from there.
        var released by remember { mutableStateOf<Offset?>(null) }
        var returning by remember { mutableStateOf<Int?>(null) }
        val back = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        val scope = rememberCoroutineScope()
        val text = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textAlign = Paint.Align.CENTER } }

        Canvas(
            Modifier.fillMaxSize()
                .graphicsLayer()
                .pointerInput(vm) { detectTapGestures { p ->
                    hit(current, p)?.let { if (vm.pour == null) released = null; vm.tap(it) }
                } }
                .pointerInput(vm) {
                    detectDragGestures(
                        onDragStart = { p ->
                            dragFrom = hit(current, p)?.takeIf {
                                vm.pour == null && vm.win == null && !vm.outOfTime &&
                                    vm.game?.board?.let { b -> b.tubes.getOrNull(it)?.isNotEmpty() == true && b.lockLeft(it) == 0 } == true
                            }
                            finger = p
                            drag = Offset.Zero
                        },
                        onDrag = { change, d -> change.consume(); drag += d; finger = change.position },
                        onDragEnd = {
                            val from = dragFrom
                            val to = hit(current, finger)
                            if (from != null) {
                                released = drag
                                if (to == null || to == from || !vm.tryPour(from, to)) {
                                    released = null
                                    returning = from
                                    val start = drag
                                    scope.launch { back.snapTo(start); back.animateTo(Offset.Zero, spring()); returning = null }
                                }
                            }
                            dragFrom = null
                        },
                        onDragCancel = { dragFrom = null },
                    )
                },
        ) {
            val t = if (pour != null) anim.value else 1f
            val flow = ((t - 0.25f) / 0.5f).coerceIn(0f, 1f)
            val travel = if (t < 0.25f) t / 0.25f else if (t > 0.75f) (1 - t) / 0.25f else 1f
            val over = dragFrom?.let { hit(rects, finger)?.takeIf { o -> o != it } }
            // Moving tubes are drawn last so they sit on top.
            val order = rects.indices.sortedBy { if (it == pour?.move?.from || it == dragFrom) 1 else 0 }
            for (i in order) {
                if (i >= board.tubes.size) continue
                val r = rects[i]
                var units: List<Int> = board.tubes[i]
                var hidden = game.hidden.getOrElse(i) { 0 }
                var amount = units.size.toFloat()
                if (pour != null) {
                    if (i == pour.move.from) {
                        units = pour.before.tubes[i]
                        hidden = pour.hidden.getOrElse(i) { 0 }
                        amount = units.size - pour.amount * flow
                    } else if (i == pour.move.to) {
                        amount = units.size - pour.amount * (1 - flow)
                    }
                }
                var offset = Offset.Zero
                var angle = 0f
                var pivot = r.topCenter
                if (pour != null && i == pour.move.from && pour.move.to < rects.size) {
                    val d = rects[pour.move.to]
                    val dir = if (d.center.x >= r.center.x) 1f else -1f
                    pivot = Offset(r.center.x + dir * r.width / 2, r.top)
                    offset = (Offset(d.center.x, d.top - r.width * 0.45f) - pivot) * travel
                    // Start where the tube already is: raised, or wherever it was dragged to.
                    if (t < 0.25f) offset += (released ?: Offset(0f, -r.width * 0.45f)) * (1f - travel)
                    angle = dir * 70f * travel
                } else if (i == dragFrom) offset = drag
                else if (i == returning) offset = back.value
                else offset = Offset(0f, -r.width * 0.45f * lifts[i].value)

                val outline = when {
                    i == over -> if (board.canPour(dragFrom!!, i)) Green else Color.Red
                    i == vm.selected || i == dragFrom -> Cyan
                    i == vm.hint?.from || i == vm.hint?.to -> Gold
                    else -> null
                }
                // Base glow stays put while the glass moves.
                drawOval(Cyan.copy(alpha = 0.22f), Offset(r.left - r.width * 0.1f, r.bottom - r.width * 0.12f), Size(r.width * 1.2f, r.width * 0.32f))
                translate(offset.x, offset.y) {
                    rotate(angle, pivot) {
                        tube(r, glasses[i], units, amount, hidden, board.capacity, outline, symbols, text)
                        val locked = board.lockLeft(i)
                        if (locked > 0) padlock(r, glasses[i], locked, text)
                    }
                }
            }
            if (pour != null && flow > 0f && flow < 1f && pour.move.to < rects.size) {
                val d = rects[pour.move.to]
                val c = Liquids[pour.before.tubes[pour.move.from].last() % Liquids.size]
                val level = d.bottom - liquidHeight(board.tubes[pour.move.to].size - pour.amount * (1 - flow), d, board.capacity)
                drawLine(c, Offset(d.center.x, d.top - d.width * 0.45f), Offset(d.center.x, level), d.width * 0.12f, StrokeCap.Round)
                if (!lowGraphics) for (k in -2..2) {
                    drawCircle(c, d.width * 0.04f, Offset(d.center.x + k * d.width * 0.11f, level - d.width * (0.08f + 0.04f * (k * k % 3))))
                }
            }
            val s = shining
            if (s != null && s < rects.size && s < board.tubes.size && board.isComplete(s) && shine.value < 1f) {
                sparkle(rects[s], shine.value, if (lowGraphics) 6 else 14)
            }
        }
        // Accessibility targets: TalkBack can focus and activate each tube.
        rects.forEachIndexed { i, r ->
            if (i < board.tubes.size) with(density) {
                Box(
                    Modifier.offset(r.left.toDp(), r.top.toDp()).size(r.width.toDp(), r.height.toDp()).semantics {
                        // Only what can be seen is read out: the top colour and a count of unknown layers.
                        val unknown = game.hidden.getOrElse(i) { 0 }
                        val locked = board.lockLeft(i)
                        contentDescription = "Tube ${i + 1}, ${board.tubes[i].size} of ${board.capacity} full" +
                            (board.tubes[i].lastOrNull()?.let { ", top colour ${it + 1}" } ?: "") +
                            (if (unknown > 0) ", $unknown hidden below" else "") +
                            (if (locked > 0) ", sealed until $locked more completed" else "")
                        onClick { vm.tap(i); true }
                    },
                )
            }
        }
    }
}

/**
 * Height of the liquid above the tube's lowest point. The rounded base holds less than a straight
 * section, so the bottom unit gets extra height and every colour looks the same size.
 */
private fun liquidHeight(units: Float, tube: Rect, capacity: Int): Float {
    val corner = baseRadius(tube, capacity)
    return units * tube.height * 0.88f / capacity +
        units.coerceIn(0f, 1f) * (2f - Math.PI.toFloat() / 2f) * corner * corner / tube.width
}

/** Deep tubes get a flatter base so one layer can still fill it. */
private fun baseRadius(tube: Rect, capacity: Int) = minOf(tube.width / 2, tube.height * 0.88f / capacity)

private fun DrawScope.tube(r: Rect, glass: Path, units: List<Int>, amount: Float, hidden: Int, capacity: Int, outline: Color?, symbols: Boolean, text: Paint) {
    val unit = r.height * 0.88f / capacity
    drawPath(glass, Color.White.copy(alpha = 0.08f))
    clipPath(glass) {
        units.forEachIndexed { k, colour ->
            val fill = (amount - k).coerceIn(0f, 1f)
            if (fill <= 0f) return@forEachIndexed
            val unknown = k < hidden
            val c = if (unknown) Mystery else Liquids[colour % Liquids.size]
            val top = r.bottom - liquidHeight(k + fill, r, capacity)
            val bottom = r.bottom - liquidHeight(k.toFloat(), r, capacity)
            drawRect(c, Offset(r.left, top), Size(r.width, bottom - top + 1f))
            // Surface highlight sits inside the top layer so it doesn't make that colour taller.
            if (amount <= k + 1) drawOval(lerp(c, Color.White, 0.28f), Offset(r.left, top), Size(r.width, r.width * 0.12f))
            // A thin line keeps frosted layers countable.
            if (unknown) drawLine(Color.White.copy(alpha = 0.25f), Offset(r.left, top), Offset(r.right, top), 1.dp.toPx())
            if ((unknown || symbols) && fill > 0.6f) {
                text.textSize = unit * 0.5f
                val mark = if (unknown) "?" else "ABCDEFGHIJKL"[colour % 12].toString()
                drawContext.canvas.nativeCanvas.drawText(mark, r.center.x, top + unit * 0.68f, text)
            }
        }
    }
    if (outline != null) drawPath(glass, outline.copy(alpha = 0.35f), style = Stroke(r.width * 0.2f))
    drawPath(glass, outline ?: Color.White.copy(alpha = 0.7f), style = Stroke(2.dp.toPx()))
    drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(r.left - r.width * 0.08f, r.top - r.width * 0.07f), Size(r.width * 1.16f, r.width * 0.14f), CornerRadius(r.width), style = Stroke(2.dp.toPx()))
    drawRoundRect(Color.White.copy(alpha = 0.30f), Offset(r.left + r.width * 0.14f, r.top + r.width * 0.2f), Size(r.width * 0.11f, r.height * 0.72f), CornerRadius(r.width))
}

/** Dimmed glass, a sealed cap, a padlock and how many tubes must still be completed. */
private fun DrawScope.padlock(r: Rect, glass: Path, left: Int, text: Paint) {
    val w = r.width
    drawPath(glass, Navy.copy(alpha = 0.45f))
    drawRoundRect(Gold, Offset(r.left - w * 0.1f, r.top - w * 0.14f), Size(w * 1.2f, w * 0.28f), CornerRadius(w * 0.1f))
    val body = Offset(r.center.x - w * 0.34f, r.center.y - w * 0.12f)
    drawArc(Color.White, 180f, 180f, false, Offset(r.center.x - w * 0.2f, body.y - w * 0.28f), Size(w * 0.4f, w * 0.56f), style = Stroke(w * 0.1f))
    drawRoundRect(Gold, body, Size(w * 0.68f, w * 0.52f), CornerRadius(w * 0.1f))
    drawCircle(Navy, w * 0.08f, Offset(r.center.x, body.y + w * 0.26f))
    text.textSize = w * 0.42f
    drawContext.canvas.nativeCanvas.drawText("$left★", r.center.x, body.y + w * 1.02f, text)
}

private fun glassPath(r: Rect, capacity: Int): Path {
    val radius = CornerRadius(baseRadius(r, capacity))
    return Path().apply {
        addRoundRect(RoundRect(r.left, r.top, r.right, r.bottom, CornerRadius.Zero, CornerRadius.Zero, radius, radius))
    }
}

/** Glow round a finished tube plus twinkling four-point stars rising off it. */
private fun DrawScope.sparkle(r: Rect, t: Float, count: Int) {
    val fade = 1f - t
    drawRoundRect(
        Gold.copy(alpha = fade * 0.8f), Offset(r.left - r.width * 0.12f, r.top), Size(r.width * 1.24f, r.height + r.width * 0.12f),
        CornerRadius(r.width * 0.6f), style = Stroke(r.width * 0.12f),
    )
    for (i in 0 until count) {
        val x = r.center.x + ((i * 0.618f) % 1f - 0.5f) * r.width * (1.4f + t)
        val y = r.bottom - ((i * 0.379f) % 1f) * r.height - t * r.width
        val twinkle = kotlin.math.abs(kotlin.math.sin(t * 9f + i * 1.7f))
        val size = r.width * 0.28f * twinkle * fade
        val star = Path().apply {
            moveTo(x, y - size)
            quadraticTo(x, y, x + size, y)
            quadraticTo(x, y, x, y + size)
            quadraticTo(x, y, x - size, y)
            quadraticTo(x, y, x, y - size)
        }
        drawPath(star, if (i % 3 == 0) Gold else Color.White)
    }
}
