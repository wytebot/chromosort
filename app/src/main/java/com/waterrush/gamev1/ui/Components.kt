package com.waterrush.gamev1.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import com.waterrush.gamev1.R
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

val Cobalt = Color(0xFF073B91)
val Navy = Color(0xFF061B49)
val Electric = Color(0xFF087DFF)
val Cyan = Color(0xFF20DDF5)
val Turquoise = Color(0xFF18D9C5)
val Purple = Color(0xFF922FFF)
val Magenta = Color(0xFFF22EBB)
val Pink = Color(0xFFFF5C9C)
val Gold = Color(0xFFFFC928)
val Green = Color(0xFF1DB954)

val Liquids = listOf(
    Color(0xFFE51B2B), Color(0xFF0B6CFF), Color(0xFFFFD21E), Color(0xFF2EBD2E),
    Color(0xFF8E24E8), Color(0xFFFF7A00), Color(0xFFFF3D9A), Color(0xFF35D8F0),
    Color(0xFF12127A), Color(0xFF0E8C78), Color(0xFF8A4B25), Color(0xFFB9C2D0),
)

/** Lab backdrop with rising bubbles; still in low graphics mode. */
@Composable
fun Backdrop(animate: Boolean, content: @Composable BoxScope.() -> Unit) {
    val t: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "bubbles").animateFloat(
            0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "t",
        )
    } else remember { mutableFloatStateOf(0.3f) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy, Cobalt, Color(0xFF0A55B8), Navy)))) {
        // Own layer: bubbles redraw every frame without re-recording the rest of the screen.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            for (i in 0 until 22) {
                val y = size.height * (1f - (t.value * (1 + i % 3) + i * 0.137f) % 1f)
                val c = Offset(size.width * ((i * 0.271f) % 1f), y)
                val r = (3 + i % 5 * 2).dp.toPx()
                drawCircle(Cyan.copy(alpha = 0.10f), r, c)
                drawCircle(Color.White.copy(alpha = 0.30f), r, c, style = Stroke(1.dp.toPx()))
            }
        }
        Box(Modifier.fillMaxSize().graphicsLayer().safeDrawingPadding(), content = content)
    }
}

@Composable
fun GlossButton(
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.4f), label = "press")
    val shape = RoundedCornerShape(22.dp)
    val base = if (enabled) color else Color(0xFF4A5678)
    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(base, Color.White, 0.3f), base, lerp(base, Navy, 0.35f))))
            .border(2.dp, lerp(base, Color.White, 0.6f), shape)
            .clickable(source, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(10.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun GameIcon(res: Int, name: String?, tint: Color = Color.White, size: Int = 24) =
    Icon(painterResource(res), name, Modifier.size(size.dp), tint)

/** Coin balance with its icon; emoji coins don't show on some older phones. */
@Composable
fun Coins(amount: Int) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    GameIcon(R.drawable.ic_coin, "Coins", Gold)
    Label("$amount", 20, Gold)
}

@Composable
fun Label(
    text: String,
    size: Int = 16,
    color: Color = Color.White,
    modifier: Modifier = Modifier,
) = Text(
    text, modifier, color = color, fontSize = size.sp, lineHeight = (size * 1.2f).sp,
    fontWeight = if (size >= 16) FontWeight.Black else FontWeight.Medium, textAlign = TextAlign.Center,
)
