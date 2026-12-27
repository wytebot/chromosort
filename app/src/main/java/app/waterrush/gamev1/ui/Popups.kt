package app.waterrush.gamev1.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** The game's popup: blue card, gold border, glossy buttons. */
@Composable
fun GameDialog(
    title: String,
    dismiss: () -> Unit,
    primary: String,
    onPrimary: () -> Unit,
    primaryEnabled: Boolean = true,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Dialog(dismiss) {
        Column(
            Modifier.fillMaxWidth().clip(shape)
                .background(Brush.verticalGradient(listOf(Cobalt, Navy)))
                .border(3.dp, Gold, shape)
                .padding(20.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Label(title, 26, Gold)
            content()
            Row(Modifier.fillMaxWidth().height(56.dp), Arrangement.spacedBy(8.dp)) {
                val m = Modifier.weight(1f).fillMaxHeight()
                if (secondary != null) GlossButton(Electric, onSecondary, m) { Label(secondary.uppercase(), 16) }
                GlossButton(Green, onPrimary, m, primaryEnabled) { Label(primary.uppercase(), 16) }
            }
        }
    }
}

/** Rounded text box used by the multiplayer forms. */
@Composable
fun GameField(value: String, label: String, number: Boolean = false, change: (String) -> Unit) = OutlinedTextField(
    value, change, Modifier.fillMaxWidth(),
    label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(18.dp),
    keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
    colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
        focusedContainerColor = Navy, unfocusedContainerColor = Navy.copy(alpha = 0.85f),
        focusedBorderColor = Gold, unfocusedBorderColor = Cyan,
        focusedLabelColor = Gold, unfocusedLabelColor = Cyan, cursorColor = Gold,
    ),
)

@Composable
fun GameChip(text: String, selected: Boolean, click: () -> Unit) = GlossButton(if (selected) Green else Electric, click) {
    Label(if (selected) "✓ $text" else text, 16)
}
