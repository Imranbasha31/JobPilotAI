package com.jobpilot.ai.service

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageButton
import androidx.core.content.ContextCompat
import com.jobpilot.ai.R

class WebViewPipService : Service() {

    private var windowManager: WindowManager? = null
    private var pipView: View? = null
    private var webView: WebView? = null
    private var isPipMode = false

    override fun onCreate() {
        super.onCreate()
        initializePipView()
    }

    private fun initializePipView() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        val layoutInflater = LayoutInflater.from(this)
        pipView = layoutInflater.inflate(R.layout.pip_agent_view, null)
        
        webView = pipView?.findViewById(R.id.pip_webview)
        webView?.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            webViewClient = android.webkit.WebViewClient()
            webChromeClient = android.webkit.WebChromeClient()
        }

        val closeButton = pipView?.findViewById<ImageButton>(R.id.pip_close_button)
        closeButton?.setOnClickListener { stopSelf() }

        val expandButton = pipView?.findViewById<ImageButton>(R.id.pip_expand_button)
        expandButton?.setOnClickListener { 
            // Expand to full screen - would launch AgentLiveActivity
            stopSelf()
            val intent = Intent(this, AgentLiveActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isPipMode && pipView != null) {
            showPipWindow()
        }
        
        intent?.let {
            it.getStringExtra("url")?.let { url ->
                webView?.loadUrl(url)
            }
        }
        
        return START_STICKY
    }

    private fun showPipWindow() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 200
            width = 400
            height = 600
        }

        pipView?.let { view ->
            windowManager?.addView(view, params)
            isPipMode = true
        }
    }

    fun updateWebView(url: String) {
        webView?.loadUrl(url)
    }

    override fun onDestroy() {
        if (isPipMode && pipView != null) {
            windowManager?.removeView(pipView)
            isPipMode = false
        }
        webView?.destroy()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}