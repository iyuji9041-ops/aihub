package com.foss.aihub.ui.webview

import android.annotation.SuppressLint
import android.app.Dialog
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.view.KeyEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.foss.aihub.MainActivity

open class CustomWebChromeClient(
    private val context: MainActivity,
    private val onProgressUpdate: (Int) -> Unit,
    private val onJsAlertRequest: (String?, JsResult?) -> Unit,
    private val onJsPromptRequest: (String?, JsResult?) -> Unit,
    private val onJsConfirmRequest: (String?, JsResult?) -> Unit,
    private val onJsBeforeUnloadRequest: (String?, JsResult?) -> Unit,
    private val mainWebView: WebView? = null
) : WebChromeClient() {
    private val activeWebViews = mutableListOf<WebView>()

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        onProgressUpdate(newProgress)
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        context.launchFileChooser(filePathCallback, fileChooserParams)
        return true
    }

    override fun onPermissionRequest(request: PermissionRequest) {
        val resources = request.resources
        Log.d("AI_HUB", "WebView requesting permission for: ${resources.joinToString()}")
        context.runOnUiThread {
            context.requestWebViewPermissions(request)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreateWindow(
        view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: android.os.Message?
    ): Boolean {
        Log.d(
            "AI_HUB", "onCreateWindow called - isDialog: $isDialog, isUserGesture: $isUserGesture"
        )

        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false

        val dialog = Dialog(context, android.R.style.Theme_DeviceDefault_NoActionBar)
        val popupWebView = WebView(context)

        popupWebView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        val currentSettings = context.settingsManager.settingsFlow.value
        val hintUrl = view?.hitTestResult?.extra
        updateWebViewSettings(popupWebView, currentSettings, reload = false, serviceUrl = hintUrl)
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(popupWebView, true)
        }

        var visitedGoogleAuth = isGoogleAuthUrl(hintUrl)
        var closedBySite = false
        var lastPopupUrl: String? = hintUrl

        val container = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val headerBar = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setBackgroundColor(android.graphics.Color.parseColor("#1A1A1F"))
            val pad = (12 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, pad / 2)
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val titleView = android.widget.TextView(context).apply {
            text = "Sign in"
            setTextColor(android.graphics.Color.WHITE)
            textSize = 14f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            layoutParams = android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val browserBtn = android.widget.TextView(context).apply {
            text = "Open in Browser"
            setTextColor(android.graphics.Color.parseColor("#90CAF9"))
            textSize = 13f
            val pad = (8 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, pad / 2)
            setOnClickListener {
                val targetUrl = popupWebView.url ?: lastPopupUrl
                if (!targetUrl.isNullOrBlank() && (targetUrl.startsWith("https://") || targetUrl.startsWith("http://"))) {
                    com.foss.aihub.utils.openInExternalBrowser(context, targetUrl)
                }
            }
        }
        val closeBtn = android.widget.TextView(context).apply {
            text = "✕"
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            val pad = (10 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad / 2, pad / 2)
            setOnClickListener { dialog.dismiss() }
        }
        headerBar.addView(titleView)
        headerBar.addView(browserBtn)
        headerBar.addView(closeBtn)
        popupWebView.layoutParams = android.widget.LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        )
        container.addView(headerBar)
        container.addView(popupWebView)

        popupWebView.webChromeClient = object : WebChromeClient() {
            override fun onCloseWindow(window: WebView?) {
                super.onCloseWindow(window)
                closedBySite = true
                CookieManager.getInstance().flush()
                try {
                    dialog.dismiss()
                } catch (e: Exception) {
                    Log.e("AI_HUB", "Error dismissing OAuth dialog: ${e.message}")
                }
                window?.destroy()
                activeWebViews.remove(window)
            }

            override fun onCreateWindow(
                view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: android.os.Message?
            ): Boolean {
                return this@CustomWebChromeClient.onCreateWindow(view, isDialog, isUserGesture, resultMsg)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                return this@CustomWebChromeClient.onShowFileChooser(webView, filePathCallback, fileChooserParams)
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                this@CustomWebChromeClient.onPermissionRequest(request)
            }

            override fun onJsAlert(
                view: WebView?, url: String?, message: String?, result: JsResult?
            ): Boolean {
                return this@CustomWebChromeClient.onJsAlert(view, url, message, result)
            }

            override fun onJsPrompt(
                view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?
            ): Boolean {
                return this@CustomWebChromeClient.onJsPrompt(view, url, message, defaultValue, result)
            }

            override fun onJsConfirm(
                view: WebView?, url: String?, message: String?, result: JsResult?
            ): Boolean {
                return this@CustomWebChromeClient.onJsConfirm(view, url, message, result)
            }

            override fun onJsBeforeUnload(
                view: WebView?, url: String?, message: String?, result: JsResult?
            ): Boolean {
                return this@CustomWebChromeClient.onJsBeforeUnload(view, url, message, result)
            }
        }

        popupWebView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?, request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                lastPopupUrl = url
                if (url.startsWith("https://") || url.startsWith("http://")) {
                    if (isGoogleAuthUrl(url)) {
                        visitedGoogleAuth = true
                    }
                    if (view != null) {
                        applyUserAgentForUrl(
                            view,
                            url,
                            context.settingsManager.settingsFlow.value.desktopView
                        )
                    }
                    return false
                }
                // Ignore unsupported schemes (e.g., intent:// Passkey prompts) inside auth popup
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                lastPopupUrl = url
                if (url != null && view != null) {
                    val isDesktop = context.settingsManager.settingsFlow.value.desktopView
                    if (isGoogleAuthUrl(url)) {
                        visitedGoogleAuth = true
                    }
                    applyUserAgentForUrl(view, url, isDesktop)
                    try {
                        titleView.text = Uri.parse(url).host ?: "Sign in"
                    } catch (_: Exception) {}
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
            }
        }

        activeWebViews.add(popupWebView)

        dialog.setContentView(container)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(false)
        dialog.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                if (popupWebView.canGoBack()) {
                    popupWebView.goBack()
                } else {
                    dialog.dismiss()
                }
                true
            } else {
                false
            }
        }
        dialog.setOnDismissListener {
            CookieManager.getInstance().flush()
            if (activeWebViews.contains(popupWebView)) {
                activeWebViews.remove(popupWebView)
                popupWebView.destroy()
            }
            if (!closedBySite && visitedGoogleAuth) {
                val mainHost = try { mainWebView?.url?.let { Uri.parse(it).host?.lowercase() } } catch (_: Exception) { null }
                val popupHost = try { lastPopupUrl?.let { Uri.parse(it).host?.lowercase() } } catch (_: Exception) { null }
                if (mainHost != null && popupHost != null && (popupHost == mainHost || !isGoogleAuthUrl(lastPopupUrl))) {
                    mainWebView?.reload()
                }
            }
        }

        dialog.show()

        transport.webView = popupWebView
        resultMsg.sendToTarget()
        return true
    }

    override fun onCloseWindow(window: WebView?) {
        super.onCloseWindow(window)
        window?.destroy()
        activeWebViews.remove(window)
    }

    override fun onJsAlert(
        view: WebView?, url: String?, message: String?, result: JsResult?
    ): Boolean {
        context.runOnUiThread {
            onJsAlertRequest(message, result)
        }
        return true
    }

    override fun onJsPrompt(
        view: WebView?,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult?
    ): Boolean {
        context.runOnUiThread {
            onJsPromptRequest(message, result)
        }
        return true
    }

    override fun onJsConfirm(
        view: WebView?, url: String?, message: String?, result: JsResult?
    ): Boolean {
        context.runOnUiThread {
            onJsConfirmRequest(message, result)
        }
        return true
    }

    override fun onJsBeforeUnload(
        view: WebView?, url: String?, message: String?, result: JsResult?
    ): Boolean {
        context.runOnUiThread {
            onJsBeforeUnloadRequest(message, result)
        }
        return true
    }
}