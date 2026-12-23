package com.jobpilot.ai.service

import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.jobpilot.ai.databinding.ActivityAgentLiveBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class AgentLiveActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAgentLiveBinding
    private var webView: WebView? = null
    private var isAgentRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAgentLiveBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWebView()
        setupControls()
        setupObservers()
    }

    private fun setupWebView() {
        webView = binding.agentWebView.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    binding.progressBar.visibility = View.GONE
                }
            }
            
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    binding.progressBar.progress = newProgress
                    if (newProgress == 100) {
                        binding.progressBar.visibility = View.GONE
                    } else {
                        binding.progressBar.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    private fun setupControls() {
        binding.btnPause.setOnClickListener {
            if (isAgentRunning) {
                pauseAgent()
            } else {
                resumeAgent()
            }
        }

        binding.btnStop.setOnClickListener {
            stopAgent()
        }

        binding.btnTakeControl.setOnClickListener {
            // Enable user interaction with WebView
            binding.agentWebView.requestFocus()
            binding.agentWebView.setOnTouchListener { _, _ -> false }
        }
    }

    private fun setupObservers() {
        // Observe ViewModel state for agent status
    }

    private fun pauseAgent() {
        isAgentRunning = false
        binding.btnPause.text = "Resume"
        binding.agentStatusText.text = "Paused"
        // Call service to pause
    }

    private fun resumeAgent() {
        isAgentRunning = true
        binding.btnPause.text = "Pause"
        binding.agentStatusText.text = "Running..."
    }

    private fun stopAgent() {
        isAgentRunning = false
        binding.btnPause.text = "Start"
        binding.agentStatusText.text = "Stopped"
        binding.progressBarProgress.progress = 0
        // Call service to stop
    }

    fun updateStatus(status: String, progress: Int, currentJob: String) {
        runOnUiThread {
            binding.agentStatusText.text = status
            binding.agentCurrentJobText.text = currentJob
            binding.progressBarProgress.progress = progress
        }
    }

    fun addLogEntry(action: String, details: String, status: String) {
        runOnUiThread {
            val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val logEntry = "[$timestamp] [$status] $action: $details\n"
            binding.logTextView.append(logEntry)
            binding.logScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }

    fun loadUrl(url: String) {
        webView?.loadUrl(url)
    }

    override fun onDestroy() {
        webView?.destroy()
        super.onDestroy()
    }
}