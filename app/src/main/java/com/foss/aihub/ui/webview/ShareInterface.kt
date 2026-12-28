package com.foss.aihub.ui.webview

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface

class ShareInterface(
    private val context: Context,
    private val serviceHost: String? = null
) {
    @Volatile
    var currentTopLevelHost: String? = null

    private fun isAuthorized(): Boolean {
        val top = currentTopLevelHost?.lowercase() ?: return false
        val sHost = serviceHost?.lowercase() ?: return false
        return top == sHost || top.endsWith(".$sHost")
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun share(title: String, text: String, url: String) {
        if (!isAuthorized()) {
            Log.w("ShareInterface", "Blocked unauthorized call from top host: $currentTopLevelHost, expected: $serviceHost")
            return
        }
        mainHandler.post {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TITLE, title.take(200))
                putExtra(Intent.EXTRA_TEXT, buildShareText(title, text, url))
            }

            try {
                context.startActivity(Intent.createChooser(shareIntent, "Share via"))
            } catch (e: Exception) {
                Log.w("ShareInterface", "Failed to launch share sheet: ${e.message}")
            }
        }
    }

    private fun buildShareText(title: String, text: String, url: String): String {
        val parts = mutableListOf<String>()
        if (title.isNotEmpty()) parts.add(title.take(200))
        if (text.isNotEmpty()) parts.add(text.take(MAX_SHARE_TEXT_LENGTH))
        if (url.startsWith("https://") || url.startsWith("http://")) parts.add(url.take(2048))
        return parts.joinToString("\n\n")
    }

    companion object {
        private const val MAX_SHARE_TEXT_LENGTH = 16_000
    }
}