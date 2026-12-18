package com.redmibandpro.apple

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/**
 * Full-screen Xiaomi account sign-in page. Reads the userId and passToken cookies after login and
 * returns them to Band Pro. The password is typed on Xiaomi's own page and never reaches the app.
 */
class XiaomiLoginActivity : Activity() {
    companion object {
        const val EXTRA_USER_ID = "userId"
        const val EXTRA_PASS_TOKEN = "passToken"
        const val EXTRA_C_USER_ID = "cUserId"
        private const val LOGIN_URL =
            "https://account.xiaomi.com/pass/serviceLogin?sid=miothealth&callback=https%3A%2F%2Fsts-hlth.io.mi.com%2Fhealthapp%2Fsts&_locale=en_US"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    }

    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private lateinit var status: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var completed = false

    private val pollCookies = object : Runnable {
        override fun run() {
            if (completed) return
            checkCookies()
            if (!completed) handler.postDelayed(this, 500)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val bgSurface = Color.parseColor(if (dark) "#1C1C1E" else "#F2F2F7")
        val textPrimary = Color.parseColor(if (dark) "#F5F5F7" else "#1C1C1E")
        val pillBg = Color.parseColor(if (dark) "#2C2C2E" else "#E5E5EA")
        val accentBlue = Color.parseColor(if (dark) "#0A84FF" else "#007AFF")

        window.statusBarColor = bgSurface
        window.navigationBarColor = if (dark) Color.parseColor("#000000") else Color.WHITE

        fun pillBackground(fillColor: Int) = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(20).toFloat()
            setColor(fillColor)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(if (dark) Color.parseColor("#000000") else Color.WHITE)
            fitsSystemWindows = true
        }
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            }
            insets
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(bgSurface)
            setPadding(dp(16), dp(10), dp(12), dp(10))
        }
        val title = TextView(this).apply {
            text = "Sign in to Xiaomi"
            textSize = 18f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val reload = Button(this).apply {
            text = "Reload"
            textSize = 13f
            isAllCaps = false
            setTextColor(accentBlue)
            background = pillBackground(pillBg)
            minimumHeight = 0
            minimumWidth = 0
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
            }
            setOnClickListener {
                status.visibility = View.GONE
                progress.visibility = View.VISIBLE
                webView.reload()
            }
        }
        val close = Button(this).apply {
            text = "Close"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = pillBackground(accentBlue)
            minimumHeight = 0
            minimumWidth = 0
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener { finish() }
        }
        bar.addView(title)
        bar.addView(reload)
        bar.addView(close)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            visibility = View.VISIBLE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3))
            indeterminateTintList = android.content.res.ColorStateList.valueOf(accentBlue)
        }
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#B3261E"))
            setPadding(dp(14), dp(6), dp(14), dp(6))
            visibility = View.GONE
        }

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            @Suppress("DEPRECATION")
            settings.databaseEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.setSupportMultipleWindows(false)
            settings.javaScriptCanOpenWindowsAutomatically = true
            @Suppress("DEPRECATION")
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.userAgentString = USER_AGENT
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    this@XiaomiLoginActivity.progress.visibility = View.VISIBLE
                    checkCookies()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    this@XiaomiLoginActivity.progress.visibility = View.GONE
                    checkCookies()
                }

                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        this@XiaomiLoginActivity.progress.visibility = View.GONE
                        status.text = "Could not load Xiaomi page: ${error?.description ?: "network error"}. Tap Reload."
                        status.visibility = View.VISIBLE
                    }
                }

                override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?) {
                    super.onReceivedHttpError(view, request, errorResponse)
                    if (request?.isForMainFrame == true) {
                        val code = errorResponse?.statusCode ?: 0
                        if (code >= 400) {
                            this@XiaomiLoginActivity.progress.visibility = View.GONE
                            status.text = "Xiaomi page answered HTTP $code. Tap Reload."
                            status.visibility = View.VISIBLE
                        }
                    }
                }

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            }
        }

        root.addView(bar)
        root.addView(progress)
        root.addView(status)
        root.addView(webView)
        setContentView(root)

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            // Clear old login cookies first so a stale passToken is never picked up before the new sign-in.
            val cookies = CookieManager.getInstance()
            cookies.removeAllCookies {
                cookies.flush()
                webView.loadUrl(LOGIN_URL)
            }
            cookies.flush()
        }
        handler.postDelayed(pollCookies, 500)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        runCatching { webView.destroy() }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun cookieMap(cookies: String): Map<String, String> =
        cookies.split(';').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
        }.toMap()

    private fun checkCookies() {
        if (completed) return
        runCatching { CookieManager.getInstance().flush() }
        val cookies = CookieManager.getInstance().getCookie("https://account.xiaomi.com").orEmpty()
        val map = cookieMap(cookies)
        val userId = map["userId"]
        val passToken = map["passToken"]
        if (!userId.isNullOrBlank() && !passToken.isNullOrBlank()) {
            completed = true
            handler.removeCallbacksAndMessages(null)
            setResult(
                RESULT_OK,
                Intent()
                    .putExtra(EXTRA_USER_ID, userId)
                    .putExtra(EXTRA_PASS_TOKEN, passToken)
                    .putExtra(EXTRA_C_USER_ID, map["cUserId"].orEmpty()),
            )
            finish()
        }
    }
}
