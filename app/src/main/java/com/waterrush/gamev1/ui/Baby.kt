package com.waterrush.gamev1.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.waterrush.gamev1.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * The photo moves as a whole (hops, squashes and rocks) each time [cheer] goes up.
 * The picture itself is never redrawn.
 */
@Composable
fun Baby(cheer: Int, modifier: Modifier = Modifier) {
    val t = remember(cheer) { Animatable(if (cheer == 0) 1f else 0f) }
    LaunchedEffect(cheer) { t.animateTo(1f, tween(1800, easing = LinearEasing)) }
    Image(
        painterResource(R.drawable.baby), "Happy clapping baby",
        modifier.graphicsLayer {
            val fade = 1f - t.value
            val hop = abs(sin(t.value * 6 * PI.toFloat())) * fade
            translationY = -hop * 10.dp.toPx()
            rotationZ = sin(t.value * 8 * PI.toFloat()) * 5f * fade
            scaleX = 1f + hop * 0.06f
            scaleY = 1f + hop * 0.10f
            transformOrigin = TransformOrigin(0.5f, 1f)
        },
    )
}
