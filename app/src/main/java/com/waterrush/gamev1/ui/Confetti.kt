package com.waterrush.gamev1.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.waterrush.gamev1.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Fireworks, confetti, popping stars and jumping mascots. Calls [done] after it, or on tap. */
@Composable
fun Celebration(stars: Int, done: () -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(3000, easing = LinearEasing))
        done()
    }
    Box(Modifier.fillMaxSize().background(Navy.copy(alpha = 0.55f)).clickable(onClick = done)) {
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            // Three staggered fireworks.
            for (b in 0 until 3) {
                val p = ((t.value - b * 0.22f) / 0.45f).coerceIn(0f, 1f)
                if (p <= 0f || p >= 1f) continue
                val centre = Offset(size.width * (0.22f + 0.28f * b), size.height * (if (b == 1) 0.14f else 0.24f))
                val reach = size.width * 0.3f * (1f - (1f - p) * (1f - p))
                drawCircle(Cyan.copy(alpha = 1f - p), reach * 0.7f, centre, style = Stroke(3.dp.toPx()))
                for (i in 0 until 18) {
                    val a = i * 6.2832f / 18
                    drawCircle(
                        Liquids[(i + b) % 8].copy(alpha = 1f - p), 5.dp.toPx() * (1f - p / 2),
                        centre + Offset(cos(a) * reach, sin(a) * reach + p * p * size.width * 0.1f),
                    )
                }
            }
            // Falling, spinning confetti.
            val piece = Size(size.width * 0.018f, size.width * 0.032f)
            for (i in 0 until 90) {
                val x = size.width * ((i * 0.618f) % 1f) + sin(t.value * 12 + i) * 8.dp.toPx()
                val y = size.height * (t.value * (1.2f + (i % 5) * 0.2f) - (i % 9) * 0.05f)
                rotate(t.value * 720 + i * 37, Offset(x, y)) {
                    drawRect(Liquids[i % Liquids.size], Offset(x, y), piece)
                }
            }
        }
        Column(Modifier.align(Alignment.Center).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("SORTED!", 48, Gold, Modifier.graphicsLayer {
                val s = (t.value * 6).coerceAtMost(1f) + sin(t.value * 25) * 0.04f
                scaleX = s; scaleY = s
            })
            Row {
                for (i in 0 until 3) Label(if (i < stars) "★" else "☆", 56, Gold, Modifier.graphicsLayer {
                    val p = ((t.value - 0.2f - i * 0.15f) / 0.12f).coerceIn(0f, 1f)
                    val s = p + sin(p * 3.1416f) * 0.6f
                    scaleX = s; scaleY = s
                })
            }
            Label("Yay!", 40, Color.White)
            Baby(1, Modifier.height(190.dp))
            Row(Modifier.height(130.dp).padding(horizontal = 16.dp)) {
                listOf(R.drawable.splashy to "Splashy", R.drawable.bubbly to "Bubbly").forEachIndexed { i, (res, name) ->
                    Mascot(res, name, Modifier.weight(1f).graphicsLayer {
                        translationY = -abs(sin(t.value * 14 + i * 1.5f)) * 36.dp.toPx()
                    }, false)
                }
            }
        }
    }
}
