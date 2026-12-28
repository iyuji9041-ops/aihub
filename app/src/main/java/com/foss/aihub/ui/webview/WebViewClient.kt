package com.foss.aihub.ui.webview

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Uri
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.foss.aihub.MainActivity
import com.foss.aihub.models.AiService
import com.foss.aihub.utils.readAssetsFile
import java.io.ByteArrayInputStream

class CustomWebViewClient(
    val context: MainActivity,
    private val onProgressUpdate: (Int) -> Unit,
    private val onLoadingStateChange: (Boolean) -> Unit,
    private val service: AiService,
    private val onError: (Int, String) -> Unit,
    private val blobInterface: BlobDownloadInterface? = null,
    private val shareInterface: ShareInterface? = null
) : WebViewClient() {
    private var hasErrorOccurred = false
    private val serviceHost: String? = try {
        Uri.parse(service.url).host?.lowercase()
    } catch (_: Exception) {
        null
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        val host = try { url?.let { Uri.parse(it).host?.lowercase() } } catch (_: Exception) { null }
        blobInterface?.currentTopLevelHost = host
        shareInterface?.currentTopLevelHost = host
        hasErrorOccurred = false
        onLoadingStateChange(true)
        onProgressUpdate(0)
        if (view != null && url != null) {
            applyUserAgentForUrl(view, url, context.settingsManager.settingsFlow.value.desktopView)
        }
        if (!isAuthOrChallengeUrl(url)) {
            injectMediaGuard(view)
        }
        Log.d("AI_HUB", "Page started: ${service.name} - $url")
    }

    private fun isAuthOrChallengeUrl(url: String?): Boolean {
        if (isGoogleAuthUrl(url)) return true
        if (url.isNullOrBlank()) return false
        val uri = try { Uri.parse(url) } catch (_: Exception) { return false }
        val host = uri.host?.lowercase() ?: return false
        return AUTH_CHALLENGE_DOMAINS.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        if (!hasErrorOccurred) {
            onProgressUpdate(100)
            onLoadingStateChange(false)

            if (view != null && !isAuthOrChallengeUrl(url)) {
                val isDesktop = context.settingsManager.settingsFlow.value.desktopView
                val viewportJs = if (isDesktop) DESKTOP_VIEWPORT_JS else MOBILE_VIEWPORT_JS
                view.evaluateJavascript(viewportJs, null)

                injectBlobInterceptor(view)
                injectShareInterceptor(view)
                injectCustomJs(view)
                injectCustomCss(view)
                injectMediaGuard(view)
            }

            CookieManager.getInstance().flush()

            Log.d("AI_HUB", "Page finished: ${service.name} - $url")
        }
    }

    override fun onReceivedError(
        view: WebView?, request: WebResourceRequest?, error: WebResourceError?
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
            if (request.url?.toString() == "about:blank") return
            hasErrorOccurred = true
            onProgressUpdate(0)
            onLoadingStateChange(false)
            val errorCode = error?.errorCode ?: return
            val errorDescription = error.description?.toString() ?: "Unknown error"
            onError(errorCode, errorDescription)
            Log.e("WEBVIEW", "❌ Error loading ${service.name}: $errorCode - $errorDescription")
        }
    }

    override fun onReceivedHttpError(
        view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?
    ) {
        super.onReceivedHttpError(view, request, errorResponse)
        // Ignoring server error
        if (errorResponse?.statusCode in 500..599) return
        if (request?.isForMainFrame == true) {
            val reqUrl = request.url?.toString()
            if (reqUrl == "about:blank") return
            val statusCode = errorResponse?.statusCode ?: return
            hasErrorOccurred = true
            onProgressUpdate(0)
            onLoadingStateChange(false)
            onError(statusCode, "HTTP Error $statusCode")
            Log.e("WEBVIEW", "❌ HTTP Error loading ${service.name}: $statusCode")
        }
    }

    override fun shouldInterceptRequest(
        view: WebView?, request: WebResourceRequest?
    ): WebResourceResponse? {
        val reqUri = request?.url ?: return null
        val url = reqUri.toString()
        if (!WebViewSecurity.allowConnectivityForService(url)) {
            return WebResourceResponse(
                "text/html",
                "UTF-8",
                403,
                "Forbidden",
                emptyMap(),
                ByteArrayInputStream(ByteArray(0))
            )
        }

        try {
            if (!request.isForMainFrame && serviceHost != null) {
                val path = reqUri.path
                val dotIndex = path?.lastIndexOf('.') ?: -1
                if (dotIndex >= 0 && path != null && dotIndex < path.length - 1) {
                    val ext = path.substring(dotIndex + 1).lowercase()
                    if (ext in AUDIO_EXTENSIONS) {
                        val settings = context.settingsManager.settingsFlow.value
                        if (!isHostAllowed(serviceHost, settings.audioAllowedHosts)) {
                            return WebResourceResponse(
                                "audio/mpeg",
                                "UTF-8",
                                204,
                                "No Content",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                    } else if (ext in VIDEO_EXTENSIONS) {
                        val settings = context.settingsManager.settingsFlow.value
                        if (!isHostAllowed(serviceHost, settings.videoAllowedHosts)) {
                            return WebResourceResponse(
                                "video/mp4",
                                "UTF-8",
                                204,
                                "No Content",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Any error lets the request pass
        }

        return null
    }

    override fun shouldOverrideUrlLoading(
        view: WebView?, request: WebResourceRequest?
    ): Boolean {
        val url = request?.url?.toString() ?: return false
        if (view != null) {
            applyUserAgentForUrl(view, url, context.settingsManager.settingsFlow.value.desktopView)
        }
        return !WebViewSecurity.allowConnectivityForService(url)
    }

    private fun isHostAllowed(host: String, allowedSet: Set<String>): Boolean {
        if (allowedSet.isEmpty()) return false
        return allowedSet.any { h ->
            val hl = h.trim().lowercase()
            hl.isNotEmpty() && (host == hl || host.endsWith(".$hl") || hl.endsWith(".$host"))
        }
    }

    private fun getCachedAssetScript(fileName: String): String {
        return assetScriptCache.getOrPut(fileName) {
            context.readAssetsFile(fileName).trimIndent()
        }
    }

    private fun injectBlobInterceptor(view: WebView) {
        val script = getCachedAssetScript("blobDownloadInterceptor.txt")
        if (script.isNotEmpty()) {
            view.evaluateJavascript(script, null)
        }
    }

    private fun injectShareInterceptor(view: WebView) {
        val script = getCachedAssetScript("webSharePolyfill.txt")
        if (script.isNotEmpty()) {
            view.evaluateJavascript(script, null)
        }
    }

    private fun injectCustomJs(view: WebView) {
        val script = context.settingsManager.settingsFlow.value.customJs.trimIndent()
        if (script.isNotEmpty()) {
            view.evaluateJavascript(script, null)
        }
    }

    private fun injectCustomCss(view: WebView) {
        val css = context.settingsManager.settingsFlow.value.customCss.trimIndent()
        if (css.isNotEmpty()) {
            val escapedCss = css.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n")
            val script = getCachedAssetScript("customCss.txt").replace("{{CSS}}", escapedCss)
            view.evaluateJavascript(script, null)
        }
    }

    private fun injectMediaGuard(view: WebView?) {
        if (view == null) return
        try {
            val settings = context.settingsManager.settingsFlow.value
            val isAudioAllowed = serviceHost != null && isHostAllowed(serviceHost, settings.audioAllowedHosts)
            val isAudioMuted = !isAudioAllowed

            val isVideoAllowed = serviceHost != null && isHostAllowed(serviceHost, settings.videoAllowedHosts)
            val isVideoBlocked = !isVideoAllowed

            val js = """
                (function(){
                    window.__aihubBlockVideo = $isVideoBlocked;
                    window.__aihubMuteAudio = $isAudioMuted;
                    if(window.__aihubMediaGuard) return;
                    window.__aihubMediaGuard = true;
                    var inVolChange = false;
                    function muteOn(){ return window.__aihubMuteAudio === true; }
                    function vidOff(){ return window.__aihubBlockVideo === true; }
                    function apply(m){
                        try {
                            if(!m) return;
                            if(muteOn()){
                                if(m.muted === true && m.volume === 0) return;
                                m.muted = true;
                                m.volume = 0;
                            }
                        } catch(e){}
                    }
                    document.addEventListener('play', function(e){
                        var t = e.target;
                        if(!t || !t.tagName) return;
                        if(t.tagName === 'VIDEO' && vidOff()){ t.pause(); return; }
                        apply(t);
                    }, true);
                    document.addEventListener('volumechange', function(e){
                        if(inVolChange) return;
                        inVolChange = true;
                        try { apply(e.target); } finally { inVolChange = false; }
                    }, true);
                    var op = HTMLMediaElement.prototype.play;
                    HTMLMediaElement.prototype.play = function(){
                        if(vidOff() && this instanceof HTMLVideoElement) return Promise.reject(new DOMException('Blocked','NotAllowedError'));
                        apply(this);
                        return op.apply(this, arguments);
                    };
                    try {
                        var AC = window.AudioContext || window.webkitAudioContext;
                        if(AC){
                            var orr = AC.prototype.resume;
                            AC.prototype.resume = function(){
                                if(muteOn()) return Promise.resolve();
                                return orr.apply(this, arguments);
                            };
                        }
                    } catch(e){}
                    try {
                        var sp = window.speechSynthesis && window.speechSynthesis.speak;
                        if(sp){
                            window.speechSynthesis.speak = function(u){
                                if(muteOn()) return;
                                return sp.call(window.speechSynthesis, u);
                            };
                        }
                    } catch(e){}
                })();
            """.trimIndent()
            view.evaluateJavascript(js, null)
        } catch (_: Exception) {}
    }

    companion object {
        private val AUTH_CHALLENGE_DOMAINS = arrayOf(
            "challenges.cloudflare.com",
            "auth0.com",
            "accounts.x.ai"
        )
        private val AUDIO_EXTENSIONS = hashSetOf(
            "mp3", "aac", "ogg", "oga", "wav", "m4a", "opus", "flac"
        )
        private val VIDEO_EXTENSIONS = hashSetOf(
            "mp4", "webm", "mov", "m3u8", "mpd", "m4s"
        )
        private val assetScriptCache = java.util.concurrent.ConcurrentHashMap<String, String>()

        private val DESKTOP_VIEWPORT_JS = """
            (function() {
                try {
                    let meta = document.querySelector('meta[name="viewport"]');
                    if (!meta) {
                        meta = document.createElement('meta');
                        meta.name = 'viewport';
                        document.head.appendChild(meta);
                    }
                    meta.content = 'width=1280, initial-scale=0.35, minimum-scale=0.25, maximum-scale=5.0, user-scalable=yes';
                    window.dispatchEvent(new Event('resize'));
                } catch(e) {}
            })();
        """.trimIndent()

        private val MOBILE_VIEWPORT_JS = """
            (function() {
                try {
                    let meta = document.querySelector('meta[name="viewport"]');
                    if (meta) {
                        meta.content = 'width=device-width, initial-scale=1.0';
                        window.dispatchEvent(new Event('resize'));
                    }
                } catch(e) {}
            })();
        """.trimIndent()
    }
}