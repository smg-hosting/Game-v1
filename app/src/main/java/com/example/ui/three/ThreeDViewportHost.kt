package com.example.ui.three

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.example.ui.GameViewModel

class SimJsBridge(
  private val onTelemetry: (String) -> Unit,
  private val onWorldEvent: (String) -> Unit,
) {
  @JavascriptInterface
  fun onTelemetry(json: String) {
    onTelemetry.invoke(json)
  }

  @JavascriptInterface
  fun onWorldEvent(json: String) {
    onWorldEvent.invoke(json)
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ThreeDViewportHost(
  viewModel: GameViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  val assetLoader = remember(context) {
    WebViewAssetLoader.Builder()
      .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
      .build()
  }

  LaunchedEffect(webViewRef) {
    val wv = webViewRef ?: return@LaunchedEffect
    viewModel.simCommands.collect { script ->
      wv.evaluateJavascript(script, null)
    }
  }

  Box(modifier = modifier.fillMaxSize().background(Color(0xFF070B18))) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { ctx ->
        WebView(ctx).apply {
          layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
          setBackgroundColor(android.graphics.Color.parseColor("#070B18"))
          settings.javaScriptEnabled = true
          settings.domStorageEnabled = true
          settings.allowFileAccess = false
          settings.allowContentAccess = false
          settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
          settings.mediaPlaybackRequiresUserGesture = false

          addJavascriptInterface(
            SimJsBridge(
              onTelemetry = { viewModel.onTelemetryJson(it) },
              onWorldEvent = { viewModel.onWorldEventJson(it) },
            ),
            "AndroidBridge",
          )

          webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
              view: WebView,
              request: WebResourceRequest,
            ): WebResourceResponse? {
              return assetLoader.shouldInterceptRequest(request.url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              super.onPageFinished(view, url)
              viewModel.syncThreeDConfig()
            }
          }

          loadUrl("https://appassets.androidplatform.net/assets/sim/index.html")
          webViewRef = this
        }
      },
      onRelease = { wv ->
        wv.destroy()
      },
    )
  }
}
