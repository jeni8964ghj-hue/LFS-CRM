package com.oneservepoint.crm

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.*
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private var webView: WebView? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val filePickerRequest = 4107
    private val permissionRequest = 4108
    private val homeUrl = "https://oneservepoint.com/"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { openCrm(savedInstanceState) } catch (e: Exception) { showFatalError(e) }
    }

    private fun openCrm(savedInstanceState: Bundle?) {
        val wv = WebView(this)
        webView = wv
        wv.setBackgroundColor(Color.WHITE)
        wv.layoutParams = ViewGroup.LayoutParams(-1, -1)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val scheme = uri.scheme ?: return true
                val host = uri.host ?: ""
                if (scheme == "https" && (host == "oneservepoint.com" || host.endsWith(".oneservepoint.com"))) return false
                if (scheme == "http" && (host == "oneservepoint.com" || host.endsWith(".oneservepoint.com"))) {
                    view.loadUrl(uri.buildUpon().scheme("https").build().toString())
                    return true
                }
                if (scheme == "mailto" || scheme == "tel") {
                    try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) {}
                }
                return true
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) showLoadError(error.description?.toString() ?: "Network error")
            }
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                try { (view.parent as? ViewGroup)?.removeView(view) } catch (_: Exception) {}
                try { view.destroy() } catch (_: Exception) {}
                webView = null
                try { openCrm(null) } catch (e: Exception) { showFatalError(e) }
                return true
            }
        }
        wv.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                requestStoragePermissionThenPicker()
                return true
            }
        }
        setContentView(wv)
        if (savedInstanceState != null && wv.restoreState(savedInstanceState) != null) return
        wv.loadUrl(homeUrl)
    }

    private fun requestStoragePermissionThenPicker() {
        val permissions = when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= 33 -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
            Build.VERSION.SDK_INT >= 23 -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            else -> emptyArray()
        }
        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            openDocumentPicker()
        } else if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(missing.toTypedArray(), permissionRequest)
        } else {
            openDocumentPicker()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequest) {
            // The Android system document picker grants access only to files selected by the user.
            // It works for PDFs and other documents even if broad media permission is denied.
            if (grantResults.any { it == PackageManager.PERMISSION_GRANTED }) {
                Toast.makeText(this, "Permission response received", Toast.LENGTH_SHORT).show()
            }
            openDocumentPicker()
        }
    }

    private fun openDocumentPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, filePickerRequest)
        } catch (_: ActivityNotFoundException) {
            try {
                val fallback = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "*/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
                startActivityForResult(fallback, filePickerRequest)
            } catch (_: Exception) {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = null
                Toast.makeText(this, "No document picker available", Toast.LENGTH_LONG).show()
            }
        } catch (_: Exception) {
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
            Toast.makeText(this, "Unable to open document picker", Toast.LENGTH_LONG).show()
        }
    }

    private fun showLoadError(message: String) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 36, 36, 36)
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(TextView(this).apply {
            text = "Unable to load CRM"
            textSize = 22f
            setTextColor(Color.rgb(16, 42, 67))
            gravity = Gravity.CENTER
        })
        layout.addView(TextView(this).apply {
            text = "Check your internet connection and try again.\n$message"
            textSize = 15f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 20)
        })
        layout.addView(Button(this).apply {
            text = "Retry"
            setOnClickListener { webView?.loadUrl(homeUrl) }
        })
        setContentView(layout)
    }

    private fun showFatalError(error: Exception) {
        setContentView(TextView(this).apply {
            text = "App could not start. Please reinstall the latest APK.\n${error.javaClass.simpleName}: ${error.message ?: "Unknown error"}"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        })
    }

    @Deprecated("Deprecated Android callback retained for WebView file chooser compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == filePickerRequest) {
            val results = if (resultCode == RESULT_OK && data != null) {
                val clip = data.clipData
                if (clip != null) Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
                else data.data?.let { arrayOf(it) }
            } else null
            filePathCallback?.onReceiveValue(results)
            filePathCallback = null
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated Android callback")
    override fun onBackPressed() {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        webView?.let {
            try { (it.parent as? ViewGroup)?.removeView(it) } catch (_: Exception) {}
            try { it.stopLoading(); it.destroy() } catch (_: Exception) {}
        }
        webView = null
        super.onDestroy()
    }
}
