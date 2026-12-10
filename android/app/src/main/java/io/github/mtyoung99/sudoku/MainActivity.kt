package io.github.mtyoung99.sudoku

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader

/**
 * Runs Sudoku: the web app copied into assets/www at build time.
 * Everything is offline; settings, the game in progress and results are kept on the phone.
 */
class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private lateinit var root: FrameLayout
    private val home = "https://appassets.androidplatform.net/assets/www/index.html"

    private fun isNight() =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        val night = isNight()
        val paper = if (night) Color.rgb(15, 19, 26) else Color.rgb(238, 241, 246)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Serve the game files from the app over https, so storage and audio behave like a normal site.
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this).apply {
            setBackgroundColor(paper)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            addJavascriptInterface(Bridge(), "SudokuApp")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    loader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (request.url.host == "appassets.androidplatform.net") return false
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, request.url)) } // other links open in the browser
                    return true
                }
            }
        }

        // Keep the game clear of the status bar, camera cut-out and navigation bar.
        root = FrameLayout(this).apply { setBackgroundColor(paper); addView(web) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setContentView(root)

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl(home)

        // Back closes an open screen (Style, results, new game, how to play); with none open it leaves the app.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("(window.__back&&window.__back())||false") { handled ->
                    if (handled != "true") finish()
                }
            }
        })
    }

    /** Called from the page as window.SudokuApp */
    inner class Bridge {
        // The page's background colour, so the strips behind the status and navigation bars match the chosen theme.
        @JavascriptInterface
        fun setBackground(r: Int, g: Int, b: Int) = runOnUiThread {
            root.setBackgroundColor(Color.rgb(r, g, b))
            web.setBackgroundColor(Color.rgb(r, g, b))
            val light = (0.299 * r + 0.587 * g + 0.114 * b) > 140
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    // Leaving the app saves the game in progress (the timer already stops while the app is hidden).
    override fun onPause() { web.evaluateJavascript("window.__pause&&window.__pause()", null); web.onPause(); super.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }
}
