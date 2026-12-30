package io.github.yada912.yeahear.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.YeaHearApp
import io.github.yada912.yeahear.core.youtube.YtMusicAuth
import io.github.yada912.yeahear.core.youtube.YtMusicBrowse

/**
 * On-demand WebView sign-in activity for linking a personal YouTube Music account.
 * Closes immediately after capturing the session cookie & visitorData; zero WebView runs in background.
 */
@UnstableApi
class YtMusicLoginActivity : ComponentActivity() {
    private var webViewRef: WebView? = null
    private var linked = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val system = (application as YeaHearApp).system
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)

        setContent {
            val cfg by system.config.collectAsStateWithLifecycle()
            var status by remember { mutableStateOf("Sign in to YouTube Music, then tap Link") }
            YeaHearTheme(cfg) {
                val hud = LocalHud.current
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(hud.background)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(hud.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconRailButton("close", false, "Close sign-in") { finish() }
                        Column(Modifier.weight(1f)) {
                            Text("Link YouTube Music", style = hud.title)
                            Text(status, style = hud.caption)
                        }
                        Pill("Link", active = true, accentFill = true, onClick = {
                            attemptCapture(system) { ok, msg ->
                                status = msg
                                if (ok) finish()
                            }
                        })
                    }

                    AndroidView(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.userAgentString = YtMusicBrowse.WEB_REMIX_USER_AGENT
                                cookieManager.setAcceptThirdPartyCookies(this, true)
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean = false

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        if (url != null && url.contains("music.youtube.com") && !linked) {
                                            val cookie = cookieManager.getCookie(YtMusicBrowse.MUSIC_ORIGIN).orEmpty()
                                            if (YtMusicAuth.isValidSession(cookie)) {
                                                status = "Session detected — tap Link to finish"
                                            }
                                        }
                                    }
                                }
                                loadUrl(YtMusicBrowse.MUSIC_ORIGIN)
                                webViewRef = this
                            }
                        },
                    )
                }
            }
        }
    }

    private fun attemptCapture(
        system: io.github.yada912.yeahear.engine.YeaHearSystem,
        onResult: (Boolean, String) -> Unit,
    ) {
        val cookieManager = CookieManager.getInstance()
        cookieManager.flush()
        val cookie = cookieManager.getCookie(YtMusicBrowse.MUSIC_ORIGIN).orEmpty()
        if (!YtMusicAuth.isValidSession(cookie)) {
            onResult(false, "Not signed in yet — finish Google login first")
            return
        }
        val wv = webViewRef
        if (wv == null) {
            linked = true
            system.saveAccountSession(cookie)
            onResult(true, "Account linked")
            return
        }
        wv.evaluateJavascript("(function(){try{return window.ytcfg&&ytcfg.get?ytcfg.get('VISITOR_DATA')||'':'';}catch(e){return '';}})()") { rawVisitor ->
            val visitor = rawVisitor?.trim()?.trim('"').orEmpty().let { if (it == "null") "" else it }
            linked = true
            system.saveAccountSession(cookie = cookie, visitorData = visitor)
            onResult(true, "Account linked")
        }
    }

    override fun onDestroy() {
        webViewRef?.destroy()
        webViewRef = null
        super.onDestroy()
    }
}
