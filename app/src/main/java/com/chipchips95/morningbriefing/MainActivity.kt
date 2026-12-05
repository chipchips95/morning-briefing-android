package com.chipchips95.morningbriefing

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var offline: View
    private lateinit var offlineText: TextView

    @Volatile private var panelOpen = false
    private var mainFrameFailed = false
    private var themeScript: ScriptHandler? = null

    private val prefs by lazy { getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val theme get() = prefs.getString(KEY_THEME, "light") ?: "light"

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.web)
        swipe = findViewById(R.id.swipe)
        offline = findViewById(R.id.offline)
        offlineText = findViewById(R.id.offline_text)

        hideStatusBar()
        applyNativeTheme(theme)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportMultipleWindows(false)
        }
        webView.addJavascriptInterface(Bridge(), "MB")
        webView.webViewClient = Client()
        registerThemeScript(theme)

        swipe.setColorSchemeColors(ContextCompat.getColor(this, R.color.ink))
        swipe.setProgressBackgroundColorSchemeColor(ContextCompat.getColor(this, R.color.slab))
        swipe.setOnRefreshListener { reload() }
        // 상세 패널이 열려 있거나 페이지가 위로 스크롤된 상태가 아니면 당겨서 새로고침.
        swipe.setOnChildScrollUpCallback { _, _ -> panelOpen || webView.scrollY > 0 }

        findViewById<Button>(R.id.retry).setOnClickListener { reload() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = handleBack()
        })

        maybeAskNotificationPermission()
        BriefingWorker.schedule(this)

        load(startUrl(intent))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val date = intent.getStringExtra(EXTRA_DATE)
        if (Site.isDate(date) && !mainFrameFailed && webView.url != null) {
            webView.evaluateJavascript("location.hash='d-$date';", null)
        } else if (Site.isDate(date)) {
            load(Site.dateUrl(date!!))
        }
    }

    override fun onResume() { super.onResume(); webView.onResume() }
    override fun onPause() { webView.onPause(); super.onPause() }

    // ---------- 로딩 / 오프라인 ----------

    private fun startUrl(intent: Intent?): String {
        val date = intent?.getStringExtra(EXTRA_DATE)
        return if (Site.isDate(date)) Site.dateUrl(date!!) else Site.BASE_URL
    }

    private fun load(url: String) {
        if (!isOnline()) { showOffline(); return }
        hideOffline()
        mainFrameFailed = false
        webView.loadUrl(url)
    }

    private fun reload() {
        if (!isOnline()) {
            swipe.isRefreshing = false
            showOffline()
            return
        }
        val current = webView.url
        if (current == null || mainFrameFailed || !Site.isInternal(Uri.parse(current))) {
            load(Site.BASE_URL)
        } else {
            hideOffline()
            webView.reload()
        }
    }

    private fun isOnline(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun showOffline() {
        swipe.isRefreshing = false
        offline.visibility = View.VISIBLE
    }

    private fun hideOffline() {
        offline.visibility = View.GONE
    }

    // ---------- 뒤로가기 ----------

    private fun handleBack() {
        if (offline.visibility == View.VISIBLE) { finish(); return }
        // 사이트는 패널을 열 때 #d-날짜 해시를 history에 남기지만, 닫을 때도 해시를 비우며 기록을 하나 더 쌓습니다.
        // 그래서 history로 뒤로 가면 닫았던 패널이 다시 열릴 수 있어, 패널을 직접 닫고 그다음엔 앱을 끝냅니다.
        webView.evaluateJavascript(WebScripts.CLOSE_PANEL) { result ->
            if (result != "true") finish()
        }
    }

    // ---------- 테마 ----------

    private fun registerThemeScript(t: String) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        themeScript?.remove()
        themeScript = WebViewCompat.addDocumentStartJavaScript(
            webView, WebScripts.themeBoot(t), setOf(Site.ORIGIN)
        )
    }

    private fun applyNativeTheme(t: String) {
        val dark = t == "dark"
        val bg = ContextCompat.getColor(this, if (dark) R.color.bg_dark else R.color.bg_light)
        val ink = if (dark) Color.parseColor("#EEF1F4") else ContextCompat.getColor(this, R.color.ink)
        window.decorView.setBackgroundColor(bg)
        webView.setBackgroundColor(bg)
        offline.setBackgroundColor(bg)
        offlineText.setTextColor(ink)
        @Suppress("DEPRECATION")
        window.navigationBarColor = bg
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !dark
    }

    private fun hideStatusBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.statusBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }

    // ---------- 알림 권한 ----------

    private fun maybeAskNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED) return
        if (prefs.getBoolean(KEY_ASKED_NOTIF, false)) return
        prefs.edit().putBoolean(KEY_ASKED_NOTIF, true).apply()
        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // ---------- 외부 링크 ----------

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (_: ActivityNotFoundException) {
        }
    }

    private inner class Client : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (Site.isInternal(request.url)) return false
            openExternal(request.url)
            return true
        }

        override fun onPageFinished(view: WebView, url: String) {
            swipe.isRefreshing = false
            if (mainFrameFailed) return
            panelOpen = false
            view.evaluateJavascript(WebScripts.themeBoot(theme), null)
            view.evaluateJavascript(WebScripts.UI, null)
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) {
                mainFrameFailed = true
                showOffline()
            }
        }
    }

    /** 웹 → 앱. 사이트 하위 경로만 로드되므로 이 페이지들만 호출합니다. */
    private inner class Bridge {
        @JavascriptInterface
        fun setTheme(t: String) {
            val value = if (t == "dark") "dark" else "light"
            runOnUiThread {
                prefs.edit().putString(KEY_THEME, value).apply()
                applyNativeTheme(value)
                registerThemeScript(value)
            }
        }

        @JavascriptInterface
        fun setPanelOpen(open: Boolean) {
            panelOpen = open
        }
    }

    companion object {
        const val EXTRA_DATE = "date"
        private const val PREFS = "briefer"
        private const val KEY_THEME = "theme"
        private const val KEY_ASKED_NOTIF = "asked_notif"
    }
}
