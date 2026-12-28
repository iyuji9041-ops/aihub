package com.foss.aihub.ui.webview

import android.content.Context
import android.util.Log
import androidx.core.net.toUri
import com.foss.aihub.utils.SettingsManager

object WebViewSecurity {
    @Volatile
    private var settings: SettingsManager? = null

    @Volatile
    private var domains: HashSet<String> = HashSet()

    private val ALLOWED_PREFIXES = arrayOf(
        "blob:",
        "about:blank",
        "about:srcdoc",
        "data:",
        "file:",
        "content:"
    )

    private val AUTH_AND_CHALLENGE_HOSTS = hashSetOf(
        "challenges.cloudflare.com",
        "cloudflare.com",
        "accounts.google.com",
        "accounts.google.co.in",
        "oauth2.googleapis.com",
        "google.com",
        "google.co.in",
        "gstatic.com",
        "googleapis.com",
        "auth0.com",
        "openai.com",
        "chatgpt.com",
        "claude.ai",
        "anthropic.com",
        "x.ai",
        "grok.com",
        "perplexity.ai",
        "deepseek.com",
        "hcaptcha.com",
        "arkoselabs.com",
        "recaptcha.net",
        "microsoft.com",
        "live.com",
        "msftauth.net",
        "apple.com",
        "github.com",
        "githubassets.com",
        // Social Media & CDNs
        "instagram.com",
        "cdninstagram.com",
        "facebook.com",
        "fbcdn.net",
        "fbsbx.com",
        "x.com",
        "twitter.com",
        "twimg.com",
        "reddit.com",
        "redd.it",
        "redditstatic.com",
        "redditmedia.com",
        "tiktok.com",
        "tiktokcdn.com",
        "threads.net",
        "threads.com",
        "snapchat.com",
        "sc-cdn.net",
        "linkedin.com",
        "licdn.com",
        "pinterest.com",
        "pinimg.com",
        "telegram.org",
        "t.me",
        "whatsapp.com",
        "whatsapp.net",
        "discord.com",
        "discordapp.com",
        "discord.gg",
        "youtube.com",
        "ytimg.com",
        "googlevideo.com",
        "youtu.be",
        "bsky.app",
        "bsky.social",
        "mastodon.social",
        "tumblr.com",
        "quora.com",
        "quoracdn.net",
        "twitch.tv",
        "ttvnw.net",
        "jtvnw.net",
        "medium.com"
    )

    fun init(context: Context, domains: HashSet<String>) {
        if (settings == null) {
            settings = SettingsManager(context.applicationContext)
        }
        this.domains = domains
    }

    private fun isInAllowedHostSet(lowerHost: String): Boolean {
        var current = lowerHost
        while (true) {
            if (AUTH_AND_CHALLENGE_HOSTS.contains(current)) return true
            val dot = current.indexOf('.')
            if (dot < 0 || dot >= current.length - 1) return false
            current = current.substring(dot + 1)
        }
    }

    fun allowConnectivityForService(url: String): Boolean {
        val currentSettings = settings ?: return true
        if (!currentSettings.settingsFlow.value.blockAdsAndTrackers) return true
        if (url.isBlank()) return false

        if (ALLOWED_PREFIXES.any(url::startsWith)) {
            return true
        }

        val uri = try { url.toUri() } catch (_: Exception) { return false }
        val scheme = uri.scheme?.lowercase() ?: ""
        val host = uri.host ?: ""

        if (host.isEmpty()) return false

        if (scheme != "https") return false

        val lowerHost = host.lowercase()
        if (isInAllowedHostSet(lowerHost)) {
            return true
        }

        if (domains.contains(lowerHost)) {
            return false
        }

        return true
    }
}
