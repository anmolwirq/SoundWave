package com.soundwave.mobile.playback

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Official, unmodified YouTube IFrame Player API audio bridge.
 * - Hosted inside PlaybackService (using applicationContext) so playback continues seamlessly
 *   in the background when the user presses Home or switches TV apps.
 * - Uses Android's default WebView User-Agent (no spoofing, no BotGuard bypass, no cipher decryption).
 * - Loaded lazily on first YT Music track playback and destroyed cleanly on Service destroy.
 * - Drives exact real-time playback state, duration, and 400ms progress ticks for MediaSession,
 *   scrubber, and LRCLIB synced lyrics.
 */
class YouTubeEmbedAudioPlayer(
    private val context: Context,
    private val listener: Listener,
) {
    interface Listener {
        fun onPlayingChanged(isPlaying: Boolean)
        fun onBufferingChanged(isBuffering: Boolean)
        fun onProgress(positionMs: Long, durationMs: Long)
        fun onEnded()
        fun onError(code: Int)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var hostView: ViewGroup? = null
    private var apiReady = false
    private var pendingVideoId: String? = null
    @Volatile
    var isPlaying: Boolean = false
        private set
    @Volatile
    var currentPositionMs: Long = 0L
        private set
    @Volatile
    var durationMs: Long = 0L
        private set

    fun attachHost(container: ViewGroup?) {
        hostView = container
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun ensureWebView(): WebView {
        webView?.let { return it }
        val wv = WebView(context.applicationContext).apply {
            alpha = 0f
            isFocusable = false
            isFocusableInTouchMode = false
            visibility = View.VISIBLE
            layoutParams = ViewGroup.LayoutParams(1, 1)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean = true // Never let background embed WebView launch external intents
            }
            addJavascriptInterface(JsBridge(), "PulseYT")
        }
        hostView?.addView(wv)
        // Ensure WebView timers stay active even when no Activity is visible
        wv.onResume()
        wv.resumeTimers()
        webView = wv
        val html = """
            <!doctype html>
            <html><head><meta name="viewport" content="width=device-width,initial-scale=1">
            <style>html,body,#p{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}</style>
            </head><body><div id="p"></div>
            <script src="https://www.youtube.com/iframe_api"></script>
            <script>
              var player = null;
              var timer = null;
              function startTimer() {
                if (timer) return;
                timer = setInterval(function() {
                  if (player && player.getCurrentTime && player.getDuration) {
                    var t = Math.round((player.getCurrentTime() || 0) * 1000);
                    var d = Math.round((player.getDuration() || 0) * 1000);
                    PulseYT.onProgress(t, d);
                  }
                }, 400);
              }
              function stopTimer() {
                if (timer) { clearInterval(timer); timer = null; }
              }
              function onYouTubeIframeAPIReady() {
                player = new YT.Player('p', {
                  height: '1',
                  width: '1',
                  playerVars: {
                    autoplay: 1,
                    controls: 0,
                    playsinline: 1,
                    rel: 0,
                    origin: 'https://pulsecord.tv'
                  },
                  events: {
                    onReady: function() { PulseYT.onReady(); },
                    onStateChange: function(e) {
                      PulseYT.onState(e.data);
                      if (e.data === 1) startTimer();
                      else stopTimer();
                    },
                    onError: function(e) { PulseYT.onError(e.data || -1); }
                  }
                });
              }
              function ytLoad(vid) {
                if (player && player.loadVideoById) {
                  player.loadVideoById({ videoId: vid, startSeconds: 0 });
                }
              }
              function ytPlay() { if (player && player.playVideo) player.playVideo(); }
              function ytPause() { if (player && player.pauseVideo) player.pauseVideo(); }
              function ytSeek(sec) { if (player && player.seekTo) player.seekTo(sec, true); }
              function ytStop() { stopTimer(); if (player && player.stopVideo) player.stopVideo(); }
            </script></body></html>
        """.trimIndent()
        wv.loadDataWithBaseURL("https://pulsecord.tv", html, "text/html", "utf-8", null)
        return wv
    }

    fun loadAndPlay(videoId: String) {
        if (videoId.isBlank()) return
        mainHandler.post {
            pendingVideoId = videoId
            currentPositionMs = 0L
            durationMs = 0L
            val wv = ensureWebView()
            wv.onResume()
            wv.resumeTimers()
            if (apiReady) {
                wv.evaluateJavascript("ytLoad('${escapeJs(videoId)}')", null)
            }
        }
    }

    fun play() {
        mainHandler.post {
            webView?.let { wv ->
                wv.onResume()
                wv.resumeTimers()
                wv.evaluateJavascript("ytPlay()", null)
            }
        }
    }

    fun pause() {
        mainHandler.post {
            webView?.evaluateJavascript("ytPause()", null)
        }
    }

    fun seekTo(ms: Long) {
        val sec = (ms.coerceAtLeast(0L)) / 1000.0
        currentPositionMs = ms.coerceAtLeast(0L)
        mainHandler.post {
            webView?.evaluateJavascript("ytSeek($sec)", null)
        }
    }

    fun stop() {
        pendingVideoId = null
        isPlaying = false
        currentPositionMs = 0L
        mainHandler.post {
            webView?.evaluateJavascript("ytStop()", null)
        }
    }

    fun destroy() {
        mainHandler.post {
            webView?.let { wv ->
                wv.stopLoading()
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.destroy()
            }
            webView = null
            apiReady = false
            isPlaying = false
        }
    }

    private fun escapeJs(s: String): String = s.replace("\\", "").replace("'", "")

    private inner class JsBridge {
        @JavascriptInterface
        fun onReady() {
            mainHandler.post {
                apiReady = true
                pendingVideoId?.let { vid ->
                    webView?.evaluateJavascript("ytLoad('${escapeJs(vid)}')", null)
                }
            }
        }

        @JavascriptInterface
        fun onState(state: Int) {
            mainHandler.post {
                when (state) {
                    1 -> { // PLAYING
                        isPlaying = true
                        listener.onBufferingChanged(false)
                        listener.onPlayingChanged(true)
                    }
                    2 -> { // PAUSED
                        isPlaying = false
                        listener.onBufferingChanged(false)
                        listener.onPlayingChanged(false)
                    }
                    3 -> { // BUFFERING
                        listener.onBufferingChanged(true)
                    }
                    0 -> { // ENDED
                        isPlaying = false
                        listener.onPlayingChanged(false)
                        listener.onEnded()
                    }
                    else -> {
                        listener.onBufferingChanged(false)
                    }
                }
            }
        }

        @JavascriptInterface
        fun onProgress(posMs: Long, durMs: Long) {
            currentPositionMs = posMs
            if (durMs > 0L) durationMs = durMs
            mainHandler.post {
                listener.onProgress(posMs, durMs)
            }
        }

        @JavascriptInterface
        fun onError(code: Int) {
            mainHandler.post {
                isPlaying = false
                listener.onBufferingChanged(false)
                listener.onPlayingChanged(false)
                listener.onError(code)
            }
        }
    }
}
