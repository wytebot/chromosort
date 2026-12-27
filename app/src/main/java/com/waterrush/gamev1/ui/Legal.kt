package com.waterrush.gamev1.ui

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun LegalDialog(page: String, close: () -> Unit) = AlertDialog(
    onDismissRequest = close,
    confirmButton = { TextButton(close) { Text("Close") } },
    text = {
        AndroidView(
            factory = { WebView(it).apply { webViewClient = WebViewClient(); loadUrl("file:///android_asset/$page.html") } },
            modifier = Modifier.fillMaxWidth().height(420.dp),
            onRelease = { it.destroy() },
        )
    },
)
