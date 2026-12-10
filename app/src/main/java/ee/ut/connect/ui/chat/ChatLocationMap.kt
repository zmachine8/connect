package ee.ut.connect.ui.chat

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled") // OpenStreetMap's embedded map requires JavaScript.
@Composable
internal fun ChatLocationMap(latitude: Double, longitude: Double) {
    val context = LocalContext.current
    var showMap by remember(latitude, longitude) { mutableStateOf(false) }
    Column {
        if (showMap) {
            val bbox = listOf(
                (longitude - 0.008).coerceAtLeast(-180.0),
                (latitude - 0.006).coerceAtLeast(-90.0),
                (longitude + 0.008).coerceAtMost(180.0),
                (latitude + 0.006).coerceAtMost(90.0),
            ).joinToString(",")
            val url = Uri.parse("https://www.openstreetmap.org/export/embed.html").buildUpon()
                .appendQueryParameter("bbox", bbox)
                .appendQueryParameter("layer", "mapnik")
                .appendQueryParameter("marker", "$latitude,$longitude")
                .build().toString()
            AndroidView(
                modifier = Modifier.width(240.dp).height(155.dp),
                factory = {
                    WebView(it).apply {
                        settings.javaScriptEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                        }
                        loadUrl(url)
                    }
                },
                onReset = null,
                onRelease = { it.destroy() },
            )
        } else {
            TextButton(onClick = { showMap = true }) { Text("Show OpenStreetMap preview") }
        }
        TextButton(onClick = {
            val geo = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, geo))
            } catch (_: android.content.ActivityNotFoundException) {
                showMap = true
            }
        }) { Text("Open in maps") }
    }
}
