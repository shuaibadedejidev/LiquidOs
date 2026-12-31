package com.liquidos

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.webkit.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var picking: ValueCallback<Array<Uri>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.textZoom = 100
        web.addJavascriptInterface(Bridge(), "Android")
        // The page and the icons are served from inside the app. Nothing uses the internet.
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val url = request.url
                if (url.host != "app.local") return null
                return runCatching {
                    if (url.path!!.startsWith("/icon/")) WebResourceResponse("image/png", null, icon(url.lastPathSegment!!))
                    else WebResourceResponse("text/html", "utf-8", assets.open("index.html"))
                }.getOrNull()
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                picking = cb
                startActivityForResult(p.createIntent(), 1)
                return true
            }
        }
        setContentView(web)
        web.loadUrl("https://app.local/index.html")
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        picking?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
        picking = null
    }

    private fun js(code: String) = web.evaluateJavascript(code, null)
    override fun onResume() { super.onResume(); web.onResume(); js("window.refresh && refresh()") }
    // Stop the page using the processor while another app is open
    override fun onPause() { web.onPause(); super.onPause() }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); js("window.go && go()") }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { js("window.go && go()") }

    // Each icon is drawn once and then kept in memory
    private val icons = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()
    private fun icon(pkg: String) = ByteArrayInputStream(icons.getOrPut(pkg) { draw(pkg) })

    // App icon as PNG. Uneven icons stay on a transparent background, with no white box.
    private fun draw(pkg: String): ByteArray {
        val d = packageManager.getApplicationIcon(pkg)
        val bmp = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (d is AdaptiveIconDrawable) {
            listOfNotNull(d.background, d.foreground).forEach { it.setBounds(-36, -36, 180, 180); it.draw(canvas) }
        } else {
            d.setBounds(12, 12, 132, 132); d.draw(canvas)
        }
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun launcherIntent() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    private fun open(i: Intent) { runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    // Functions the web page can call
    inner class Bridge {
        @JavascriptInterface fun apps(): String {
            val list = packageManager.queryIntentActivities(launcherIntent(), 0)
                .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
                .filter { it.first != packageName }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
            return JSONArray(list.map { JSONObject().put("p", it.first).put("n", it.second) }).toString()
        }

        @JavascriptInterface fun dock(): String {
            val wanted = listOf(Intent(Intent.ACTION_DIAL), Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            return JSONArray(wanted.mapNotNull { packageManager.resolveActivity(it, 0)?.activityInfo?.packageName }.distinct()).toString()
        }

        @JavascriptInterface fun launch(pkg: String) { packageManager.getLaunchIntentForPackage(pkg)?.let { open(it) } }

        // Opens the screen where you choose your home app
        @JavascriptInterface fun act(what: String) {
            if (what == "home") open(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }
}
