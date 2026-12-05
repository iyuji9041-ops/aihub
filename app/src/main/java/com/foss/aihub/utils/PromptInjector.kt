package com.foss.aihub.utils

import android.os.SystemClock
import android.webkit.WebView
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Injects a prompt into a WebView only once the page is really ready.
 *
 * WHY: the old code ran the injection JS right after creating the WebView, while the page was
 * still loading. The JS found no chat box, returned false, and nobody checked - yet the UI
 * said "Prompt sent". Here we poll until the page finished loading AND the chat box exists,
 * and we report the real result back to the caller.
 *
 * Must be called from the main thread (WebView requirement) - LaunchedEffect / scope.launch
 * on rememberCoroutineScope() both run on Main, so that is fine.
 *
 * @return true if the prompt was placed (and submitted when autoSubmit = true).
 */
suspend fun injectPromptWhenReady(
    webView: WebView,
    text: String,
    autoSubmit: Boolean,
    timeoutMs: Long = 25_000L
): Boolean {
    val deadline = SystemClock.elapsedRealtime() + timeoutMs
    while (SystemClock.elapsedRealtime() < deadline) {
        val url = webView.url
        val pageReady = webView.progress >= 100 && !url.isNullOrBlank() && url != "about:blank"
        if (pageReady) {
            val placed = suspendCancellableCoroutine<Boolean> { cont ->
                webView.evaluateJavascript(buildPromptInjectionJs(text, autoSubmit)) { raw ->
                    // evaluateJavascript hands back the JS return value as a JSON string
                    if (cont.isActive) cont.resume(raw == "true")
                }
            }
            if (placed) return true
        }
        // SPA chat UIs (ChatGPT, Gemini...) render the input a bit after onPageFinished
        delay(500L)
    }
    return false
}
