package io.github.henridus.chantier

// A page of the same server shown inside the app. Links to any other host open in the browser.

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

data class PageWeb(val titre: String, val url: String)

fun memeServeur(url: String, base: String): Boolean {
    val u = Uri.parse(url); val b = Uri.parse(base)
    return u.scheme == b.scheme && u.host == b.host && u.port == b.port
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EcranWeb(page: PageWeb, retour: () -> Unit) = key(page.url) {
    var web by remember { mutableStateOf<WebView?>(null) }
    var charge by remember { mutableStateOf(true) }
    var panne by remember { mutableStateOf(false) }
    BackHandler { val w = web; if (w != null && w.canGoBack() && !panne) w.goBack() else retour() }
    Column(Modifier.fillMaxSize()) {
        if (charge) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Charte.p.bleu)
        if (panne) Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CarteVerre {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(page.titre + " ne répond pas", style = MaterialTheme.typography.titleMedium)
                    Text("Vérifie que le serveur est allumé, puis réessaie.", style = MaterialTheme.typography.bodyMedium)
                    BoutonPlein("Réessayer") { panne = false; charge = true; web?.loadUrl(page.url) }
                }
            }
        }
        AndroidView(
            modifier = if (panne) Modifier.size(0.dp) else Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                            if (!r.isForMainFrame || memeServeur(r.url.toString(), page.url)) return false
                            if (r.url.scheme in setOf("http", "https", "mailto", "tel")) runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, r.url)) }
                            return true
                        }
                        override fun onPageStarted(v: WebView, url: String?, icone: Bitmap?) { charge = true }
                        override fun onPageFinished(v: WebView, url: String?) { charge = false }
                        override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) { if (r.isForMainFrame) { panne = true; charge = false } }
                    }
                    loadUrl(page.url)
                    web = this
                }
            },
            onRelease = { it.destroy() },
        )
    }
}
