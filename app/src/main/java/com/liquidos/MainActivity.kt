package com.liquidos

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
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
    override fun onPause() { web.onPause(); super.onPause() }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); js("go('home')") }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { js("go('home')") }

    // App icon as PNG, filling the whole square so the page can round it like an iPhone icon
    private val icons = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()
    private fun icon(pkg: String) = ByteArrayInputStream(icons.getOrPut(pkg) { draw(pkg) })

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

    private val audio get() = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var torch = false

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

        @JavascriptInterface fun battery(): Int =
            (getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

        @JavascriptInterface fun getVolume(): Int =
            audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

        @JavascriptInterface fun volume(percent: Int) {
            runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, percent * audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) / 100, 0) }
        }

        @JavascriptInterface fun playing(): Boolean = audio.isMusicActive

        @JavascriptInterface fun media(what: String) {
            val key = when (what) { "next" -> KeyEvent.KEYCODE_MEDIA_NEXT; "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE }
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
        }

        @JavascriptInterface fun act(what: String) {
            if (what == "torch") {
                runCatching {
                    val cameras = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                    val id = cameras.cameraIdList.first { cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                    torch = !torch
                    cameras.setTorchMode(id, torch)
                }
                return
            }
            // Android does not let normal apps flip these switches, so we open the right panel
            open(when (what) {
                "airplane" -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                "cast" -> Intent(Settings.ACTION_CAST_SETTINGS)
                "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                "data" -> Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
                "bt" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
                "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
                "dnd" -> Intent("android.settings.ZEN_MODE_SETTINGS")
                "home" -> Intent(Settings.ACTION_HOME_SETTINGS)
                "clock" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
                "calc" -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
                "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                else -> Intent(Settings.ACTION_SETTINGS)
            })
        }
    }
}
