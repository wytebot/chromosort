package app.waterrush.gamev1.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.waterrush.gamev1.R
import app.waterrush.gamev1.engine.Category
import app.waterrush.gamev1.engine.Levels

/** One tile on the level map: colored by level type, gold ring on the level to play next. */
@Composable
fun LevelCard(number: Int, stars: Int, unlocked: Boolean, current: Boolean, modifier: Modifier, open: () -> Unit) {
    val (color, tag) = when (Levels.categoryOf(number)) {
        Category.CLASSIC -> Electric to null
        Category.TIGHT -> Magenta to "TIGHT"
        Category.MOVE_LIMIT -> Color(0xFFFF7A00) to "LIMIT"
        Category.DEEP -> Purple to "DEEP"
        Category.HIDDEN -> Color(0xFF455A64) to "MYSTERY"
        Category.LOCKED -> Color(0xFF8D5A3B) to "LOCKED"
        Category.STRICT -> Color(0xFFD32F2F) to "STRICT"
        Category.TIMED -> Color(0xFF00897B) to "TIMED"
        Category.NO_UNDO -> Color(0xFF3949AB) to "NO UNDO"
    }
    val ring = if (current) Modifier.border(3.dp, Gold, RoundedCornerShape(24.dp)).padding(3.dp) else Modifier
    Box(modifier.then(ring)) {
        GlossButton(color, open, Modifier.fillMaxSize(), unlocked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (unlocked) Label("$number", 24) else {
                    GameIcon(R.drawable.ic_lock, "Locked", Color.White.copy(alpha = 0.6f), 20)
                    Label("$number", 14, Color.White.copy(alpha = 0.6f))
                }
                if (unlocked) Row {
                    for (i in 0..2) Label("★", 16, if (i < stars) Gold else Navy.copy(alpha = 0.5f))
                }
                if (tag != null) Label(
                    tag, 10, Color.White,
                    Modifier.clip(RoundedCornerShape(6.dp)).background(Navy.copy(alpha = 0.55f)).padding(horizontal = 5.dp),
                )
            }
        }
    }
}
