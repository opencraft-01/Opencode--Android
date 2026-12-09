package ai.deepseek.dsh.mobile.ui.host

import ai.deepseek.dsh.mobile.BuildConfig
import ai.deepseek.dsh.mobile.ui.theme.Dsh
import ai.deepseek.dsh.mobile.ui.theme.DshButton
import ai.deepseek.dsh.mobile.ui.theme.DshCard
import ai.deepseek.dsh.mobile.ui.theme.css
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Loads the real Harness Web UI from the Host inside a WebView, exactly like the original
 * Capacitor shell did. The chat UI, its send animations, login/pairing and the WebSocket
 * protocol all live in that page, so they behave identically to the original app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HostScreen(url: String, onChangeHost: () -> Unit) {
    val context = LocalContext.current
    var canGoBack by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingChooser by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val chooserLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        pendingChooser?.onReceiveValue(
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data),
        )
        pendingChooser = null
    }

    val webView = remember {
        WebView(context).apply webview@ {
            setBackgroundColor(0xFF0B0E14.toInt())
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                allowFileAccess = false
                allowContentAccess = false
            }
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(this@webview, true)
            }
            WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    if (scheme == "http" || scheme == "https") return false
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, request.url))
                    } catch (_: ActivityNotFoundException) {
                    }
                    return true
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    error = null
                }

                override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                    canGoBack = view.canGoBack()
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    err: WebResourceError,
                ) {
                    if (request.isForMainFrame) error = err.description?.toString() ?: "Connection failed"
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView,
                    callback: ValueCallback<Array<Uri>>,
                    params: FileChooserParams,
                ): Boolean {
                    pendingChooser?.onReceiveValue(null)
                    pendingChooser = callback
                    return try {
                        chooserLauncher.launch(params.createIntent())
                        true
                    } catch (_: ActivityNotFoundException) {
                        pendingChooser = null
                        false
                    }
                }
            }

            setDownloadListener { dlUrl, _, _, _, _ ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl)))
                } catch (_: ActivityNotFoundException) {
                }
            }
        }
    }

    // Back gesture walks WebView history before leaving the app (MainActivity.onBackPressed in the original).
    BackHandler(enabled = canGoBack) { webView.goBack() }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webView.onResume()
                Lifecycle.Event.ON_PAUSE -> webView.onPause()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }
    LaunchedEffect(url) { webView.loadUrl(url) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Dsh.Bg)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .imePadding(),
    ) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())

        if (error != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Dsh.Bg)
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                DshCard {
                    BasicText("Can't reach the Harness", style = css(18f, Dsh.Text, FontWeight.Bold))
                    BasicText(
                        "$url\nSame Wi-Fi? Host running?",
                        modifier = Modifier.padding(top = 6.dp),
                        style = css(14f, Dsh.Muted),
                    )
                    DshButton(
                        text = "Retry",
                        onClick = { error = null; webView.loadUrl(url) },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    DshButton(
                        text = "Change host",
                        onClick = onChangeHost,
                        ghost = true,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }
}
