package com.embassysubtle1g.mediaarchive

import android.content.pm.ActivityInfo
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.viewinterop.AndroidView

private const val WEBSITE_URL =
    "https://embassysubtle1g.github.io/media-archive/?app=android"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 解決上方黑邊：強制設定淺色狀態列與導覽列（深色圖示 + 透明底，由外層 Box 決定底色）
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        WebView.setWebContentsDebuggingEnabled(true)

        setContent {
            var webView by remember { mutableStateOf<WebView?>(null) }
            // 用 Compose State 即時追蹤 WebView 是否能返回上一頁
            var canGoBack by remember { mutableStateOf(false) }
            var lastBackPressTime by remember { mutableLongStateOf(0L) }

            var popupWebView by remember { mutableStateOf<WebView?>(null) }

            var customView by remember { mutableStateOf<View?>(null) }
            var customViewCallback by remember {
                mutableStateOf<WebChromeClient.CustomViewCallback?>(null)
            }

            fun closePopup(window: WebView? = null) {
                val target = window ?: popupWebView ?: return
                if (target === popupWebView) {
                    popupWebView = null
                    (target.parent as? ViewGroup)?.removeView(target)
                    target.destroy()
                }
            }

            // 攔截返回鍵：依序處理退出全螢幕 -> 關閉/返回登入彈窗 -> 網頁回上一頁 -> 連按兩次退出 App
            BackHandler(enabled = true) {
                when {
                    customView != null -> {
                        customViewCallback?.onCustomViewHidden()
                    }
                    popupWebView != null -> {
                        if (popupWebView?.canGoBack() == true) {
                            popupWebView?.goBack()
                        } else {
                            closePopup()
                        }
                    }
                    webView?.canGoBack() == true -> {
                        webView?.goBack()
                    }
                    else -> {
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastBackPressTime < 2000L) {
                            finish()
                        } else {
                            lastBackPressTime = currentTime
                            Toast.makeText(
                                this@MainActivity,
                                "再按一次返回鍵退出應用程式",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ComposeColor.White)
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars),
                    factory = { context ->
                        WebView(context).apply {
                            webView = this

                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                loadsImagesAutomatically = true
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                mediaPlaybackRequiresUserGesture = false
                                setSupportMultipleWindows(true)
                                javaScriptCanOpenWindowsAutomatically = true

                                // 移除 "; wv" 標記，避免 Google 登入跳出 403 disallowed_useragent
                                userAgentString = userAgentString.replace("; wv", "")
                            }

                            // 開啟 Cookie 與第三方 Cookie，讓 YouTube 與 Google 帳號登入狀態互通並保存
                            val currentWebView = this
                            CookieManager.getInstance().apply {
                                setAcceptCookie(true)
                                setAcceptThirdPartyCookies(currentWebView, true)
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onCreateWindow(
                                    view: WebView?,
                                    isDialog: Boolean,
                                    isUserGesture: Boolean,
                                    resultMsg: Message?
                                ): Boolean {
                                    val transport =
                                        resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                    val windowContext = view?.context ?: this@MainActivity

                                    // 若已有舊的彈窗，先清理再建立新的
                                    closePopup()

                                    val newWebView = WebView(windowContext).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )

                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            loadsImagesAutomatically = true
                                            useWideViewPort = true
                                            loadWithOverviewMode = true
                                            setSupportMultipleWindows(true)
                                            javaScriptCanOpenWindowsAutomatically = true

                                            // 移除 "; wv" 標記，避免 Google 登入跳出 403 disallowed_useragent
                                            userAgentString =
                                                userAgentString.replace("; wv", "")
                                        }

                                        val popupInstance = this
                                        CookieManager.getInstance().apply {
                                            setAcceptCookie(true)
                                            setAcceptThirdPartyCookies(popupInstance, true)
                                        }

                                        webChromeClient = object : WebChromeClient() {
                                            override fun onCloseWindow(window: WebView?) {
                                                closePopup(window ?: popupInstance)
                                            }
                                        }

                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                view: WebView,
                                                request: WebResourceRequest
                                            ): Boolean = handleUrlLoading(
                                                windowContext,
                                                view,
                                                request
                                            )
                                        }
                                    }

                                    popupWebView = newWebView
                                    transport.webView = newWebView
                                    resultMsg.sendToTarget()
                                    return true
                                }

                                override fun onCloseWindow(window: WebView?) {
                                    closePopup(window)
                                }

                                override fun onShowCustomView(
                                    view: View?,
                                    callback: CustomViewCallback?
                                ) {
                                    if (customView != null) {
                                        callback?.onCustomViewHidden()
                                        return
                                    }
                                    customView = view
                                    customViewCallback = callback

                                    // 1. 隱藏狀態列與導覽列（沉浸式全螢幕）
                                    WindowCompat.getInsetsController(window, window.decorView).apply {
                                        hide(WindowInsetsCompat.Type.systemBars())
                                        systemBarsBehavior =
                                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                                    }

                                    // 2. 解除方向鎖定，允許直向與橫向隨手機擺放自動旋轉
                                    this@MainActivity.requestedOrientation =
                                        ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                                }

                                override fun onHideCustomView() {
                                    customView = null
                                    customViewCallback?.onCustomViewHidden()
                                    customViewCallback = null

                                    // 1. 恢復顯示狀態列與導覽列
                                    WindowCompat.getInsetsController(window, window.decorView).show(
                                        WindowInsetsCompat.Type.systemBars()
                                    )

                                    // 2. 退出全螢幕後恢復為直向歌單模式
                                    this@MainActivity.requestedOrientation =
                                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    canGoBack = view?.canGoBack() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    canGoBack = view?.canGoBack() == true
                                }

                                override fun doUpdateVisitedHistory(
                                    view: WebView?,
                                    url: String?,
                                    isReload: Boolean
                                ) {
                                    canGoBack = view?.canGoBack() == true
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    request: WebResourceRequest
                                ): Boolean = handleUrlLoading(context, view, request)
                            }

                            loadUrl(WEBSITE_URL)
                        }
                    },
                    update = { view ->
                        if (webView !== view) {
                            webView = view
                        }
                    }
                )

                popupWebView?.let { popup ->
                    key(popup) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.systemBars)
                                .background(ComposeColor.White),
                            factory = {
                                (popup.parent as? ViewGroup)?.removeView(popup)
                                popup
                            }
                        )
                    }
                }

                customView?.let { view ->
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ComposeColor.Black),
                        factory = { context ->
                            FrameLayout(context).apply {
                                addView(
                                    view,
                                    FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    private fun handleUrlLoading(
        context: Context,
        view: WebView,
        request: WebResourceRequest
    ): Boolean {
        val uri = request.url
        val scheme = uri.scheme?.lowercase() ?: return false
        val host = uri.host?.lowercase() ?: ""

        if (scheme == "about") {
            return false
        }

        // 1. 阻擋 Google 登入完成後嘗試透過 intent:// 喚起外部 YouTube App 或瀏覽器
        if (scheme == "intent") {
            // 如果 intent 裡有夾帶 fallback 網址，抓出來留在 App 內載入
            val fallbackUrl = uri.getQueryParameter("browser_fallback_url")
            if (!fallbackUrl.isNullOrEmpty()) {
                view.loadUrl(fallbackUrl)
            }
            return true // 直接攔截，不跳出 App
        }

        // 2. 放行你的網站，以及所有 Google / YouTube 相關網域（包含各國網域如 .com.tw、g.co 等）
        val isAppWebsite =
            scheme == "https" && host == "embassysubtle1g.github.io"

        val isGoogleOrYouTube =
            scheme == "https" && (
                host == "g.co" ||
                    host == "youtu.be" ||
                    host.endsWith(".youtu.be") ||
                    host.contains("google.") ||        // 涵蓋 accounts.google.com、google.com.tw 等所有國別網域
                    host.contains("youtube.") ||       // 涵蓋 m.youtube.com、youtube-nocookie.com 等
                    host.endsWith(".gstatic.com") ||
                    host.endsWith(".googleapis.com") ||
                    host.endsWith(".googleusercontent.com")
                )

        if (isAppWebsite || isGoogleOrYouTube) {
            return false // 全部留在你的 App 內載入
        }

        // 3. 其他真正屬於第三方的外部網站才交給外部瀏覽器
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri)
            )
            true
        } catch (_: Exception) {
            true
        }
    }
}