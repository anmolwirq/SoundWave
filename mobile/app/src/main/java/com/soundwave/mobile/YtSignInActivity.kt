package com.soundwave.mobile

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

/**
 * Standard, unmodified Android WebView sign-in Activity for YouTube Music.
 * - Uses default system WebView settings and User-Agent (no spoofing, no JS injection, no bypass).
 * - Only exists while open and is destroyed cleanly on exit (0 MB WebView overhead during playback).
 * - Captures music.youtube.com cookies naturally if Google allows sign-in and sets SAPISID.
 */
class YtSignInActivity : ComponentActivity() {
    companion object {
        const val EXTRA_COOKIE = "yt_cookie"
        private const val START_URL =
            "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&prompt=select_account&continue=https%3A%2F%2Fmusic.youtube.com%2F"
        private const val YT_MUSIC_ORIGIN = "https://music.youtube.com"
    }

    private var webView: WebView? = null
    private var completed = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B0C10"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        val banner = TextView(this).apply {
            text = "Sign in to YouTube Music · Tap Back to cancel"
            setTextColor(Color.parseColor("#E5E7EB"))
            textSize = 13f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#161822"))
            setPadding(24, 32, 24, 20)
        }
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val wv = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
            isFocusable = true
            isFocusableInTouchMode = true
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = false
            settings.displayZoomControls = false

            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(this, true)

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    checkForSessionCookie(url)
                }
            }
        }
        webView = wv

        root.addView(banner)
        root.addView(wv)
        setContentView(root)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (wv.canGoBack()) {
                    wv.goBack()
                } else {
                    setResult(Activity.RESULT_CANCELED)
                    finish()
                }
            }
        })

        wv.requestFocus()
        wv.loadUrl(START_URL)
    }

    private fun checkForSessionCookie(url: String?) {
        if (completed) return
        val onMusic = url.orEmpty().startsWith("https://music.youtube.com")
        if (!onMusic) return
        val cookie = CookieManager.getInstance().getCookie(YT_MUSIC_ORIGIN).orEmpty()
        val hasSession = cookie.contains("SAPISID=") ||
            cookie.contains("__Secure-3PAPISID=") ||
            cookie.contains("__Secure-1PAPISID=")
        if (hasSession) {
            completed = true
            CookieManager.getInstance().flush()
            setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_COOKIE, cookie))
            finish()
        }
    }

    override fun onDestroy() {
        webView?.let { wv ->
            wv.stopLoading()
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.destroy()
        }
        webView = null
        super.onDestroy()
    }
}
