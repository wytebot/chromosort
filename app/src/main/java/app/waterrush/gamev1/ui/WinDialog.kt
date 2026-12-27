package app.waterrush.gamev1.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun WinDialog(
    stars: Int,
    moves: Int,
    time: String,
    coins: Int,
    double: (() -> Unit)?,
    next: (() -> Unit)?,
    replay: () -> Unit,
    exit: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    // Back closes it; a stray tap outside does not.
    Dialog(exit, DialogProperties(dismissOnClickOutside = false)) {
        Column(
            Modifier.fillMaxWidth().clip(shape)
                .background(Brush.verticalGradient(listOf(Cobalt, Navy)))
                .border(3.dp, Gold, shape)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
        ) {
            Label("SORTED!", 34, Gold)
            // The middle star sits higher and is bigger.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                for (i in 0..2) {
                    Label(
                        "★", if (i == 1) 64 else 48, if (i < stars) Gold else Color.White.copy(alpha = 0.2f),
                        Modifier.padding(top = if (i == 1) 0.dp else 16.dp),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Stat("MOVES", "$moves", Modifier.weight(1f))
                Stat("TIME", time, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GameIcon(app.waterrush.gamev1.R.drawable.ic_coin, "Coins", Gold, 32)
                Label("+$coins", 30, Gold)
            }
            val wide = Modifier.fillMaxWidth().height(56.dp)
            if (double != null) GlossButton(Purple, double, wide) { Label("WATCH VIDEO: DOUBLE COINS", 14) }
            if (next != null) GlossButton(Green, next, wide) { Label("NEXT LEVEL", 20) }
            Row(Modifier.fillMaxWidth().height(52.dp), Arrangement.spacedBy(8.dp)) {
                val half = Modifier.weight(1f).fillMaxHeight()
                GlossButton(Electric, replay, half) { Label("REPLAY", 16) }
                GlossButton(if (next == null) Green else Electric, exit, half) { Label(if (next == null) "DONE" else "EXIT", 16) }
            }
        }
    }
}

@Composable
private fun Stat(name: String, value: String, modifier: Modifier) = Column(
    modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.1f)).padding(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Label(name, 12, Cyan)
    Label(value, 22)
}
