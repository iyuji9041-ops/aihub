package com.foss.aihub.ui.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.Toast
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.webkit.WebViewFeature.PROXY_OVERRIDE
import com.foss.aihub.MainActivity
import com.foss.aihub.R
import com.foss.aihub.models.AiService
import com.foss.aihub.models.AppSettings
import com.foss.aihub.models.LinkType
import com.foss.aihub.ui.webview.DownloadHandler.handleDownload
import com.foss.aihub.utils.USER_AGENT_DESKTOP
import com.foss.aihub.utils.USER_AGENT_FIREFOX_ANDROID
import com.foss.aihub.utils.USER_AGENT_MOBILE
import com.foss.aihub.utils.cleanTrackingParams
import com.foss.aihub.utils.extractChromiumVersion
import com.foss.aihub.utils.extractLinkTitle
import com.foss.aihub.utils.getCleanUserAgent
import java.util.concurrent.Executors
import kotlin.math.roundToInt

object WebViewProxyHelper {
    private val executor = Executors.newSingleThreadExecutor()

    fun setProxy(
        host: String, port: Int, proxyType: String,
        onSuccess: () -> Unit = {}, onError: (String) -> Unit = {},
    ) {
        if (!WebViewFeature.isFeatureSupported(PROXY_OVERRIDE)) {
            onError("PROXY_OVERRIDE not supported – fallback not reliable for WebView")
            setProxyViaSystemProperties(
                host, port, proxyType == "socks"
            )
            return
        }

        try {
            val builder = ProxyConfig.Builder()

            val proxyRule = when (proxyType.lowercase()) {
                "http" -> "http://$host:$port"
                "socks", "socks5" -> "socks://$host:$port"
                else -> throw IllegalArgumentException("Unsupported proxy type: $proxyType")
            }

            builder.addProxyRule(proxyRule)

            val proxyConfig = builder.build()
            ProxyController.getInstance().setProxyOverride(proxyConfig, executor) {
                onSuccess()
            }
        } catch (e: Exception) {
            onError("Failed to set proxy: ${e.message}")
        }
    }

    fun clearProxy(onCleared: () -> Unit = {}) {
        if (WebViewFeature.isFeatureSupported(PROXY_OVERRIDE)) {
            ProxyController.getInstance().clearProxyOverride(executor, onCleared)
        }
    }

    private fun setProxyViaSystemProperties(host: String, port: Int, isSocks: Boolean) {
        if (isSocks) {
            System.setProperty("socksProxyHost", host)
            System.setProperty("socksProxyPort", port.toString())
        } else {
            System.setProperty("http.proxyHost", host)
            System.setProperty("http.proxyPort", port.toString())
            System.setProperty("https.proxyHost", host)
            System.setProperty("https.proxyPort", port.toString())
        }
    }
}

fun createWebViewForService(
    context: Context,
    service: AiService,
    activity: MainActivity,
    settings: AppSettings,
    onProgressUpdate: (Int) -> Unit,
    onLoadingStateChange: (Boolean) -> Unit,
    onLinkLongPress: (String, String, LinkType) -> Unit,
    onError: (Int, String) -> Unit,
    onJsAlertRequest: (String?, JsResult?) -> Unit,
    onJsPromptRequest: (String?, JsResult?) -> Unit,
    onJsConfirmRequest: (String?, JsResult?) -> Unit,
    onJsBeforeUnloadRequest: (String?, JsResult?) -> Unit,
): WebView {
    val linkHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            val bundle = msg.data
            val url = bundle.getString("url") ?: return
            val title = bundle.getString("title") ?: ""

            val cleanUrl = cleanTrackingParams(url)
            val displayTitle = title.ifBlank { extractLinkTitle(context, cleanUrl) }


            onLinkLongPress(cleanUrl, displayTitle, LinkType.HYPERLINK)
        }
    }

    val serviceHost = try { Uri.parse(service.url).host?.lowercase() } catch (_: Exception) { null }
    val blobInterface = BlobDownloadInterface(context, serviceHost)
    val shareInterface = ShareInterface(context, serviceHost)

    return WebView(context).apply {
        addJavascriptInterface(blobInterface, "AndroidBlobHandler")
        addJavascriptInterface(shareInterface, "AndroidWebShare")
        addJavascriptInterface(blobInterface, "BlobDownloader")

        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            handleDownload(this@apply, url, userAgent, contentDisposition, mimeType)
        }

        layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        )

        webViewClient = CustomWebViewClient(
            context = activity,
            onProgressUpdate = onProgressUpdate,
            onLoadingStateChange = onLoadingStateChange,
            service = service,
            onError = onError,
            blobInterface = blobInterface,
            shareInterface = shareInterface
        )

        webChromeClient = CustomWebChromeClient(
            context = activity,
            onProgressUpdate = onProgressUpdate,
            onJsAlertRequest = onJsAlertRequest,
            onJsPromptRequest = onJsPromptRequest,
            onJsConfirmRequest = onJsConfirmRequest,
            onJsBeforeUnloadRequest = onJsBeforeUnloadRequest,
            mainWebView = this,
        )

        setOnLongClickListener { view ->
            val webView = view as WebView
            val result = webView.hitTestResult

            when (result.type) {
                WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                    val url = result.extra?.let { cleanTrackingParams(it) }
                        ?: return@setOnLongClickListener false

                    val title = extractLinkTitle(context, url)
                    onLinkLongPress(url, title, LinkType.HYPERLINK)
                    true
                }

                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                    val message = linkHandler.obtainMessage()
                    webView.requestFocusNodeHref(message)
                    true
                }

                WebView.HitTestResult.IMAGE_TYPE -> {
                    val url = result.extra ?: return@setOnLongClickListener false
                    onLinkLongPress(url, context.getString(R.string.label_image), LinkType.IMAGE)
                    true
                }

                WebView.HitTestResult.EMAIL_TYPE -> {
                    val email = result.extra ?: return@setOnLongClickListener false
                    onLinkLongPress(
                        "mailto:$email", context.getString(R.string.label_email), LinkType.EMAIL
                    )
                    true
                }

                WebView.HitTestResult.PHONE_TYPE -> {
                    val phone = result.extra ?: return@setOnLongClickListener false
                    onLinkLongPress(
                        "tel:$phone", context.getString(R.string.label_phone), LinkType.PHONE
                    )
                    true
                }

                else -> false
            }
        }

        setBackgroundColor(Color.TRANSPARENT)
        setLayerType(View.LAYER_TYPE_NONE, null)
        isFocusable = true
        isFocusableInTouchMode = true
        post { requestFocus(View.FOCUS_DOWN) }

        registerGoogleAuthDocumentStartScript(this)
        updateWebViewSettings(this, settings, reload = false, serviceUrl = service.url)
        Log.d("AI_HUB", "Loading URL for ${service.name}: ${service.url}")

        if (settings.isProxy && settings.proxyHost.isNotBlank() && settings.proxyPort.isNotBlank()) {
            val port = settings.proxyPort.toIntOrNull() ?: 9050
            WebViewProxyHelper.setProxy(
                host = settings.proxyHost,
                port = port,
                proxyType = settings.proxyType,
                onSuccess = {
                    Log.d(
                        "AI_HUB", "Proxy set: ${settings.proxyHost}:$port (${settings.proxyType})"
                    )
                    post {
                        loadUrl(service.url)
                    }
                },
                onError = { msg ->
                    post {
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        loadUrl(service.url)
                    }
                },
            )
        } else {
            WebViewProxyHelper.clearProxy {
                Log.d("AI_HUB", "Proxy cleared")
                post {
                    loadUrl(service.url)
                }
            }
        }
    }
}

private val GOOGLE_AUTH_HOSTS = setOf(
    "accounts.youtube.com",
    "consent.google.com",
    "consent.youtube.com",
    "gds.google.com",
    "id.google.com",
    "myaccount.google.com",
    "ogs.google.com",
    "signin.google.com"
)

private val GOOGLE_AUTH_ORIGIN_RULES = setOf(
    "https://accounts.google.com",
    "https://accounts.youtube.com",
    "https://consent.google.com",
    "https://consent.youtube.com",
    "https://gds.google.com",
    "https://id.google.com",
    "https://myaccount.google.com",
    "https://ogs.google.com",
    "https://signin.google.com"
)

private val GOOGLE_AUTH_DOCUMENT_START_JS = """
    (function() {
        try {
            if (!navigator.userAgent || navigator.userAgent.indexOf('Firefox') === -1) return;
            if ('userAgentData' in navigator) {
                Object.defineProperty(Navigator.prototype, 'userAgentData', {
                    get: function() { return undefined; },
                    configurable: true
                });
            }
            Object.defineProperty(Navigator.prototype, 'vendor', {
                get: function() { return ''; },
                configurable: true
            });
            Object.defineProperty(Navigator.prototype, 'webdriver', {
                get: function() { return false; },
                configurable: true
            });
            if (window.chrome) {
                Object.defineProperty(window, 'chrome', {
                    get: function() { return undefined; },
                    configurable: true
                });
            }
        } catch (e) {}
    })();
""".trimIndent()

/**
 * Returns true when [url] belongs to Google's sign-in, consent, or session-sync endpoints.
 */
fun isGoogleAuthUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val uri = try { Uri.parse(url) } catch (_: Exception) { return false }
    val host = uri.host?.lowercase() ?: return false
    if (host.startsWith("accounts.google.") || host in GOOGLE_AUTH_HOSTS) {
        return true
    }
    val path = uri.path?.lowercase() ?: ""
    return (host == "google.com" || host == "www.google.com") && path.startsWith("/accounts")
}

/**
 * Registers a document-start script on Google auth origins so JS navigator properties stay
 * consistent when the WebView switches to the Firefox User-Agent for Google login.
 */
fun registerGoogleAuthDocumentStartScript(webView: WebView) {
    if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
    try {
        WebViewCompat.addDocumentStartJavaScript(
            webView,
            GOOGLE_AUTH_DOCUMENT_START_JS,
            GOOGLE_AUTH_ORIGIN_RULES
        )
    } catch (e: Exception) {
        Log.w("AI_HUB", "Failed to register Google auth document-start script: ${e.message}")
    }
}

private fun buildChromeUserAgentMetadata(context: Context, isDesktop: Boolean): UserAgentMetadata {
    val (majorVersion, fullVersion) = extractChromiumVersion(context)
    val brands = listOf(
        UserAgentMetadata.BrandVersion.Builder()
            .setBrand("Google Chrome")
            .setMajorVersion(majorVersion)
            .setFullVersion(fullVersion)
            .build(),
        UserAgentMetadata.BrandVersion.Builder()
            .setBrand("Chromium")
            .setMajorVersion(majorVersion)
            .setFullVersion(fullVersion)
            .build(),
        UserAgentMetadata.BrandVersion.Builder()
            .setBrand("Not_A Brand")
            .setMajorVersion("24")
            .setFullVersion("24.0.0.0")
            .build()
    )
    val androidVersion = Build.VERSION.RELEASE?.takeIf { it.isNotBlank() }?.let { rel ->
        when (rel.count { it == '.' }) {
            0 -> "$rel.0.0"
            1 -> "$rel.0"
            else -> rel
        }
    } ?: "14.0.0"

    return UserAgentMetadata.Builder()
        .setBrandVersionList(brands)
        .setPlatform(if (isDesktop) "Windows" else "Android")
        .setPlatformVersion(if (isDesktop) "10.0.0" else androidVersion)
        .setArchitecture(if (isDesktop) "x86" else "arm")
        .setBitness(64)
        .setMobile(!isDesktop)
        .setWow64(false)
        .build()
}

/**
 * Applies a consistent User-Agent and Sec-CH-UA metadata pair for [url].
 * Google auth URLs use a Firefox Android UA with cleared Chromium brand hints to avoid
 * Sec-CH-UA vs User-Agent contradictions.
 */
fun applyUserAgentForUrl(webView: WebView, url: String?, isDesktop: Boolean) {
    val settings = webView.settings
    if (isGoogleAuthUrl(url)) {
        if (settings.userAgentString != USER_AGENT_FIREFOX_ANDROID) {
            settings.userAgentString = USER_AGENT_FIREFOX_ANDROID
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) {
            try {
                val clearedMetadata = UserAgentMetadata.Builder()
                    .setBrandVersionList(emptyList())
                    .build()
                WebSettingsCompat.setUserAgentMetadata(settings, clearedMetadata)
            } catch (_: Exception) {}
        }
    } else {
        val cleanUa = getCleanUserAgent(webView.context, isDesktop)
        if (settings.userAgentString != cleanUa) {
            settings.userAgentString = cleanUa
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) {
            try {
                WebSettingsCompat.setUserAgentMetadata(
                    settings,
                    buildChromeUserAgentMetadata(webView.context, isDesktop)
                )
            } catch (_: Exception) {}
        }
    }
}

/**
 * Ensures [webView] loads a Google auth [url] with the Google-auth User-Agent even when
 * Android WebView skipped `shouldOverrideUrlLoading` (for example on initial `onCreateWindow` loads).
 * Returns true if a retry navigation was triggered.
 */
fun retryWithGoogleAuthUserAgentIfNeeded(
    webView: WebView,
    url: String,
    isDesktop: Boolean,
    retriedUrls: MutableSet<String>
): Boolean {
    if (isGoogleAuthUrl(url) &&
        webView.settings.userAgentString != USER_AGENT_FIREFOX_ANDROID &&
        retriedUrls.add(url)
    ) {
        applyUserAgentForUrl(webView, url, isDesktop)
        webView.stopLoading()
        webView.loadUrl(url)
        return true
    }
    return false
}

@SuppressLint("SetJavaScriptEnabled")
fun updateWebViewSettings(
    webView: WebView, settings: AppSettings, reload: Boolean, serviceUrl: String? = null
) {
    webView.settings.apply {
        val percent = settings.fontSizePercentage
        val baseSize = 16
        val baseFixedSize = 15
        val scale = percent / 100f
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, settings.thirdPartyCookies)

        val enableZoom = settings.enableZoom || settings.desktopView
        setSupportZoom(enableZoom)
        builtInZoomControls = enableZoom
        displayZoomControls = false
        textZoom = percent
        defaultFontSize = (baseSize * scale).roundToInt()
        defaultFixedFontSize = (baseFixedSize * scale).roundToInt()
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true

        val effectiveUrl = webView.url ?: serviceUrl
        val currentHost = try {
            effectiveUrl?.let { Uri.parse(it).host?.lowercase() }
        } catch (_: Exception) { null }
        val isAllowedHost = currentHost != null && settings.videoAllowedHosts.any { h ->
            val hl = h.trim().lowercase()
            currentHost == hl || currentHost.endsWith(".$hl", false)
        }
        mediaPlaybackRequiresUserGesture = !isAllowedHost

        javaScriptCanOpenWindowsAutomatically = true
        setSupportMultipleWindows(true)
        loadWithOverviewMode = true
        useWideViewPort = true
        allowFileAccess = false
        allowContentAccess = true
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        cacheMode = WebSettings.LOAD_DEFAULT

        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            try {
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(this, emptySet())
            } catch (_: Exception) {}
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isAlgorithmicDarkeningAllowed = false
        }
    }

    applyUserAgentForUrl(webView, webView.url ?: serviceUrl, settings.desktopView)
    webView.setLayerType(View.LAYER_TYPE_NONE, null)

    if (reload) webView.reload()
}