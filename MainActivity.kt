package com.lifeos.nino

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var pageLoaded = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                pageLoaded = true
                if (intent?.getBooleanExtra("NINO_WAKE", false) == true) deliverWake()
            }
        }
        web.webChromeClient = WebChromeClient()
        web.addJavascriptInterface(NinoBridge(this), "NinoNative")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
        requestNeededPermissions()
    }
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.getBooleanExtra("NINO_WAKE", false) == true && pageLoaded) deliverWake()
    }
    private fun deliverWake() {
        web.post { web.evaluateJavascript("window.onNinoWake && window.onNinoWake();", null) }
        intent?.removeExtra("NINO_WAKE")
    }
    private fun requestNeededPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 41)
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 41 && results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED)
            Toast.makeText(this, "تم منح صلاحية الميكروفون", Toast.LENGTH_SHORT).show()
    }
    override fun onDestroy() { web.removeJavascriptInterface("NinoNative"); web.destroy(); super.onDestroy() }
}
