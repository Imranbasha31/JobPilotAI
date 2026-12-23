package com.jobpilot.ai.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.util.Base64
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.jobpilot.ai.data.local.LearnedSelectorDao
import com.jobpilot.ai.data.local.entity.LearnedSelectorEntity
import com.jobpilot.ai.util.AntiDetectionUtil
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Self-Healing AgentWebViewManager with Anti-Detection
 * 
 * Features:
 * - Layer 1: Learned CSS selectors from DB (auto-healed)
 * - Layer 2: Visible text / ARIA / partial text matching
 * - Layer 3: Vision fallback (NIM Vision) + auto-learn new selectors
 * - Anti-detection: User-Agent rotation, human-like delays, scroll, typo simulation
 * - Battery-aware: Low-memory mode, pause screenshots when screen off
 * - Clean HTML extraction for AI (max 6000 chars, stripped scripts/styles)
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
class AgentWebViewManager(
    private val context: Context,
    private val webView: WebView,
    private val learnedDao: LearnedSelectorDao,
    private val onVisionNeeded: suspend (Bitmap) -> Pair<Int, Int>?,
    private val onLog: (String) -> Unit,
    private val onError: (String) -> Unit
) {

    private val isScreenOn = AtomicBoolean(true)
    private val isLowMemoryMode = MutableStateFlow(false)
    private val currentSite = MutableStateFlow("generic")
    private val currentUserAgent = MutableStateFlow(AntiDetectionUtil.getRandomUserAgent())
    private var powerManager: PowerManager? = null
    private var wakeLock: PowerManager.WakeLock? = null
    
    // Performance tracking
    private val actionCount = AtomicInteger(0)
    private val screenshotCount = AtomicInteger(0)
    
    // Action queue for sequential execution
    private val actionQueue = Channel<ActionTask>(Channel.UNLIMITED)
    private val actionJob = SupervisorJob()
    private val actionScope = CoroutineScope(actionJob + Dispatchers.IO)

    init {
        powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager?
        setupWebView()
        startActionProcessor()
        registerScreenStateListener()
    }

    // ========================================================================
    // WEBVIEW SETUP
    // ========================================================================
    
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val settings = webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            allowFileAccess = true
            allowContentAccess = true
            setSupportZoom(true)
            builtInZoomControls = false
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
            userAgentString = currentUserAgent.value
            
            // Anti-detection: Disable automation flags
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Note: Can't fully disable WebDriver detection on Android WebView
            }
        }
        
        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                if (consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    onLog("WebView Console Error: ${consoleMessage.message()}")
                }
                return super.onConsoleMessage(consoleMessage)
            }
            
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress == 100) {
                    onLog("Page load complete")
                    // Apply anti-detection scripts after load
                    injectAntiDetectionScripts()
                }
            }
        }
        
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectAntiDetectionScripts()
            }
        }
        
        // Add JavaScript interface for callbacks
        webView.addJavascriptInterface(WebAppInterface(), "AndroidBridge")
        
        // Load initial blank page
        webView.loadUrl("about:blank")
    }

    // ========================================================================
    // ANTI-DETECTION SCRIPTS INJECTION
    // ========================================================================
    
    private fun injectAntiDetectionScripts() {
        // Override navigator.webdriver
        val antiDetectionJs = """
            (function() {
                // Hide webdriver
                Object.defineProperty(navigator, 'webdriver', {
                    get: () => undefined
                });
                
                // Mock permissions
                const originalQuery = window.navigator.permissions?.query;
                window.navigator.permissions?.query = function(parameters) {
                    return parameters.name === 'notifications' ?
                        Promise.resolve({ state: Notification.permission }) :
                        originalQuery?.call(this, parameters);
                };
                
                // Mock chrome object
                window.chrome = {
                    runtime: {},
                    loadTimes: function() {},
                    csi: function() {},
                    app: {}
                };
                
                // Mock plugins
                Object.defineProperty(navigator, 'plugins', {
                    get: () => [
                        { name: 'Chrome PDF Plugin', filename: 'internal-pdf-viewer' },
                        { name: 'Chrome PDF Viewer', filename: 'mhjfbmdgcfjbbpaeojofohoefgiehjai' },
                        { name: 'Native Client', filename: 'internal-nacl-plugin' }
                    ]
                });
                
                // Mock languages
                Object.defineProperty(navigator, 'languages', {
                    get: () => ['en-US', 'en', 'hi-IN', 'hi']
                });
                
                // Mock hardware concurrency
                Object.defineProperty(navigator, 'hardwareConcurrency', {
                    get: () => 8
                });
                
                // Mock device memory
                Object.defineProperty(navigator, 'deviceMemory', {
                    get: () => 8
                });
            })();
        """.trimIndent()
        
        webView.evaluateJavascript(antiDetectionJs, null)
    }

    // ========================================================================
    // PUBLIC API - MAIN ENTRY POINT
    // ========================================================================
    
    /**
     * Execute an action with self-healing and anti-detection
     */
    suspend fun executeAction(actionJson: JSONObject): Boolean {
        return withContext(Dispatchers.IO) {
            val action = actionJson.optString("action")
            val targetText = actionJson.optString("selector") // Text-based, not CSS
            val value = actionJson.optString("value")
            val site = actionJson.optString("site", currentSite.value)
            
            currentSite.update { site }
            
            // Human-like delay before action
            humanDelay()
            
            // Random pre-scroll (mouse-like)
            if (action in listOf("click", "fill")) {
                randomScroll()
            }
            
            // Execute action
            val result = when (action) {
                "click" -> smartClick(targetText, site)
                "fill" -> smartFill(targetText, value, site)
                "select" -> smartSelect(targetText, value, site)
                "scroll" -> scrollPage()
                "submit" -> smartClick("Submit", site)
                "wait" -> waitForElement(targetText, site)
                "navigate" -> navigateTo(actionJson.optString("url"))
                "getCleanHtml" -> { getCleanPageForAI(); true }
                else -> false
            }
            
            actionCount.incrementAndGet()
            
            // Switch to low-memory mode after many actions
            if (actionCount.get() > 50 && !isLowMemoryMode.value) {
                enableLowMemoryMode(true)
            }
            
            result
        }
    }

    // ========================================================================
    // LAYER 1 + 2: SMART CLICK (Self-Healing)
    // ========================================================================
    
    suspend fun smartClick(targetText: String, site: String): Boolean {
        // 1. Try Learned Selector from DB (Auto-Healed before)
        val learned = learnedDao.getSelector(site, targetText)
        if (learned != null && learned.confidence > 0.5f) {
            if (tryClickByCss(learned.selector)) {
                learnedDao.incrementUseCount(site, targetText, System.currentTimeMillis())
                onLog("✅ Clicked '$targetText' via LEARNED selector: ${learned.selector} (conf: ${learned.confidence})")
                return true
            } else {
                // Selector broken, reduce confidence
                learnedDao.updateConfidence(site, targetText, learned.confidence * 0.8f)
                onLog("⚠️ Learned selector failed for '$targetText', reducing confidence")
            }
        }

        // 2. Try by Visible Text - Works even if ID changes
        if (tryClickByText(targetText)) {
            onLog("✅ Clicked '$targetText' via TEXT search")
            // Try to learn selector for next time
            learnSelectorFromClick(targetText, site)
            return true
        }

        // 3. Try by Aria-Label / Role / data-test attributes
        if (tryClickByAria(targetText)) {
            onLog("✅ Clicked '$targetText' via ARIA")
            return true
        }

        // 4. Try by Partial Text (e.g. "Apply" matches "Apply Now")
        if (tryClickByPartialText(targetText)) {
            onLog("✅ Clicked '$targetText' via PARTIAL text")
            return true
        }

        // 5. LAYER 3: Vision Fallback - Screenshot -> NIM Vision -> Tap by XY
        onLog("⚠️ Text search failed for '$targetText', trying VISION...")
        val coords = getVisionCoordinates(targetText)
        if (coords != null) {
            val (x, y) = coords
            tapByCoordinates(x, y)
            // LEARN: Save what Vision found
            learnNewSelector(site, targetText, x, y)
            onLog("✅ Clicked '$targetText' via VISION at ($x,$y) + LEARNED")
            return true
        }

        onLog("❌ Failed to click '$targetText' - all layers failed")
        return false
    }

    // ========================================================================
    // SMART FILL with Typo Simulation
    // ========================================================================
    
    suspend fun smartFill(labelText: String, value: String, site: String): Boolean {
        // Check if we should simulate typo (10% chance)
        val shouldSimulateTypo = Math.random() < 0.1
        
        // JS: Find input by label, placeholder, aria-label, name
        val js = """
            (function() {
                const labelText = "$labelText";
                const inputValue = "$value";
                
                // 1. Find by label text
                const allLabels = Array.from(document.querySelectorAll('label'));
                for (const lab of allLabels) {
                    if (lab.innerText && lab.innerText.toLowerCase().includes(labelText.toLowerCase())) {
                        const id = lab.getAttribute('for');
                        const input = id ? document.getElementById(id) : lab.querySelector('input, select, textarea');
                        if (input) { 
                            input.focus(); 
                            input.value = inputValue; 
                            input.dispatchEvent(new Event('input', {bubbles:true})); 
                            input.dispatchEvent(new Event('change', {bubbles:true})); 
                            return true; 
                        }
                    }
                }
                
                // 2. Find by placeholder / aria-label / name / id
                const inputs = Array.from(document.querySelectorAll('input, textarea, select'));
                for (const inp of inputs) {
                    const ph = (inp.placeholder || '') + ' ' + 
                              (inp.getAttribute('aria-label') || '') + ' ' + 
                              (inp.name || '') + ' ' + 
                              (inp.id || '');
                    if (ph.toLowerCase().includes(labelText.toLowerCase())) {
                        inp.focus(); 
                        inp.value = inputValue; 
                        inp.dispatchEvent(new Event('input', {bubbles:true})); 
                        inp.dispatchEvent(new Event('change', {bubbles:true})); 
                        return true;
                    }
                }
                return false;
            })();
        """.trimIndent()

        val result = evalJs(js)
        if (result == "true") {
            // Simulate typo: type, delete 1 char, retype
            if (shouldSimulateTypo) {
                simulateTypo(value)
            }
            onLog("✅ Filled '$labelText' = '$value'${if (shouldSimulateTypo) " (with typo simulation)" else ""}")
            return true
        }

        // Vision fallback for fill
        onLog("⚠️ Fill failed for '$labelText', trying vision...")
        val coords = getVisionCoordinates("Input field for $labelText")
        if (coords != null) {
            tapByCoordinates(coords.first, coords.second)
            delay(500)
            // Type via JS after focus
            evalJs("document.activeElement.value = '$value'; document.activeElement.dispatchEvent(new Event('input',{bubbles:true}));")
            onLog("✅ Filled '$labelText' via VISION fallback")
            return true
        }
        return false
    }

    // ========================================================================
    // SMART SELECT (Dropdowns)
    // ========================================================================
    
    suspend fun smartSelect(label: String, value: String, site: String): Boolean {
        val js = """
            (function() {
                const targetLabel = "$label";
                const targetValue = "$value";
                
                // Find select by associated label
                const labels = Array.from(document.querySelectorAll('label'));
                for (const lab of labels) {
                    if (lab.innerText && lab.innerText.toLowerCase().includes(targetLabel.toLowerCase())) {
                        const id = lab.getAttribute('for');
                        const select = id ? document.getElementById(id) : lab.querySelector('select');
                        if (select && select.tagName === 'SELECT') {
                            const opts = Array.from(select.options);
                            for (const o of opts) {
                                if (o.text.toLowerCase().includes(targetValue.toLowerCase())) {
                                    select.value = o.value;
                                    select.dispatchEvent(new Event('change',{bubbles:true}));
                                    return true;
                                }
                            }
                        }
                    }
                }
                
                // Fallback: search all selects
                const selects = Array.from(document.querySelectorAll('select'));
                for (const s of selects) {
                    const opts = Array.from(s.options);
                    for (const o of opts) {
                        if (o.text.toLowerCase().includes(targetValue.toLowerCase())) {
                            s.value = o.value;
                            s.dispatchEvent(new Event('change',{bubbles:true}));
                            return true;
                        }
                    }
                }
                return false;
            })();
        """.trimIndent()
        return evalJs(js) == "true"
    }

    // ========================================================================
    // WAIT FOR ELEMENT
    // ========================================================================
    
    suspend fun waitForElement(targetText: String, site: String, timeoutMs: Long = 10000): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            val found = tryClickByText(targetText) || tryClickByPartialText(targetText)
            if (found) return true
            delay(500)
        }
        return false
    }

    // ========================================================================
    // NAVIGATE
    // ========================================================================
    
    suspend fun navigateTo(url: String): Boolean {
        return suspendCancellableCoroutine { cont ->
            webView.post {
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        cont.resume(true)
                    }
                    
                    override fun onReceivedError(view: WebView?, request: android.webkit.WebResourceRequest?, error: android.webkit.WebResourceError?) {
                        super.onReceivedError(view, request, error)
                        cont.resume(false)
                    }
                }
                webView.loadUrl(url)
            }
        }
    }

    // ========================================================================
    // HELPER METHODS - CLICK STRATEGIES
    // ========================================================================
    
    private suspend fun tryClickByText(text: String): Boolean {
        val js = """
            (function() {
                const target = "${text.lowercase()}";
                const els = Array.from(document.querySelectorAll('button, a, div[role="button"], input[type="submit"], input[type="button"]'));
                for (const el of els) {
                    const txt = (el.innerText || el.textContent || el.value || '').trim().toLowerCase();
                    if (txt === target) {
                        el.scrollIntoView({block: 'center'});
                        el.click();
                        return true;
                    }
                }
                return false;
            })();
        """.trimIndent()
        return evalJs(js) == "true"
    }

    private suspend fun tryClickByPartialText(text: String): Boolean {
        val js = """
            (function() {
                const target = "${text.lowercase()}";
                const els = Array.from(document.querySelectorAll('button, a, div[role="button"]'));
                for (const el of els) {
                    const txt = (el.innerText || el.textContent || '').toLowerCase();
                    if (txt.includes(target)) {
                        // Skip negative buttons
                        if (txt.includes("don't") || txt.includes("dont") || 
                            txt.includes("not ") || txt.includes("cancel") ||
                            txt.includes("skip") || txt.includes("later")) continue;
                        el.scrollIntoView({block: 'center'});
                        el.click();
                        return true;
                    }
                }
                return false;
            })();
        """.trimIndent()
        return evalJs(js) == "true"
    }

    private suspend fun tryClickByAria(text: String): Boolean {
        val js = """
            (function() {
                const target = "$text";
                // Try aria-label
                let el = document.querySelector('[aria-label*="' + target + '"]');
                if (el) { el.click(); return true; }
                
                // Try data-testid
                el = document.querySelector('[data-testid*="' + target + '"]');
                if (el) { el.click(); return true; }
                
                // Try data-test
                el = document.querySelector('[data-test*="' + target + '"]');
                if (el) { el.click(); return true; }
                
                // Try role with name
                el = document.querySelector('[role="button"][aria-label*="' + target + '"]');
                if (el) { el.click(); return true; }
                
                return false;
            })();
        """.trimIndent()
        return evalJs(js) == "true"
    }

    private suspend fun tryClickByCss(css: String): Boolean {
        val js = "(function(){ const el = document.querySelector('$css'); if(el){ el.scrollIntoView({block: 'center'}); el.click(); return true; } return false; })();"
        return evalJs(js) == "true"
    }

    // ========================================================================
    // LEARNING & VISION
    // ========================================================================
    
    private suspend fun learnSelectorFromClick(targetText: String, site: String) {
        val js = """
            (function() {
                const target = "${targetText.lowercase()}";
                const els = Array.from(document.querySelectorAll('button, a, div[role="button"], input[type="submit"]'));
                for (const el of els) {
                    const txt = (el.innerText || el.textContent || '').trim().toLowerCase();
                    if (txt === target || txt.includes(target)) {
                        if (el.id) return "#" + el.id;
                        if (el.className && typeof el.className === 'string') {
                            const classes = el.className.split(' ').filter(c => c.length > 2);
                            if (classes.length > 0) return "." + classes[0];
                        }
                        return el.tagName.toLowerCase() + "[data-learned='" + target + "']";
                    }
                }
                return "";
            })();
        """.trimIndent()
        
        val selector = evalJs(js).replace("\"", "")
        if (selector.isNotEmpty() && selector != "null" && selector != "") {
            val entity = LearnedSelectorEntity(
                site = site,
                elementName = targetText,
                selector = selector,
                confidence = 0.7f,
                useCount = 1,
                lastSuccessAt = System.currentTimeMillis()
            )
            learnedDao.insert(entity)
            onLog("🧠 Learned new selector for '$targetText': $selector")
        }
    }

    private suspend fun learnNewSelector(site: String, targetText: String, x: Int, y: Int) {
        val js = """
            (function() {
                const el = document.elementFromPoint($x, $y);
                if (!el) return "";
                if (el.id) return "#" + el.id;
                if (el.className && typeof el.className === 'string') {
                    const classes = el.className.split(' ').filter(c => c.length > 2);
                    if (classes.length > 0) return "." + classes[0];
                }
                // Build unique selector
                let path = el.tagName.toLowerCase();
                let current = el;
                while (current.parentElement && path.length < 100) {
                    if (current.id) { path = "#" + current.id + " " + path; break; }
                    if (current.className && typeof current.className === 'string') {
                        const classes = current.className.split(' ').filter(c => c.length > 2);
                        if (classes.length > 0) { path = "." + classes[0] + " " + path; }
                    }
                    current = current.parentElement;
                }
                return path;
            })();
        """.trimIndent()
        
        val newSelector = evalJs(js).replace("\"", "")
        if (newSelector.isNotEmpty() && newSelector != "null") {
            val entity = LearnedSelectorEntity(
                site = site,
                elementName = targetText,
                selector = newSelector,
                confidence = 0.6f, // Lower confidence for vision-learned
                useCount = 1,
                lastSuccessAt = System.currentTimeMillis()
            )
            learnedDao.insert(entity)
        }
    }

    private suspend fun getVisionCoordinates(targetText: String): Pair<Int, Int>? {
        val bitmap = takeScreenshot() ?: return null
        return onVisionNeeded(bitmap)
    }

    private suspend fun takeScreenshot(): Bitmap? = suspendCancellableCoroutine { cont ->
        if (!isScreenOn.get()) {
            onLog("📵 Screen off, skipping screenshot (low-memory mode)")
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        
        if (isLowMemoryMode.value) {
            onLog("📵 Low memory mode, skipping screenshot")
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        
        webView.post {
            try {
                if (webView.width <= 0 || webView.height <= 0) {
                    cont.resume(null)
                    return@post
                }
                
                val bmp = Bitmap.createBitmap(webView.width, webView.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                webView.draw(canvas)
                screenshotCount.incrementAndGet()
                cont.resume(bmp)
            } catch (e: Exception) {
                onLog("Screenshot error: ${e.message}")
                cont.resume(null)
            }
        }
    }

    private fun tapByCoordinates(x: Int, y: Int) {
        webView.evaluateJavascript(
            "document.elementFromPoint($x, $y)?.click();", null
        )
    }

    // ========================================================================
    // ANTI-DETECTION BEHAVIORS
    // ========================================================================
    
    private suspend fun humanDelay() {
        // Human-like: 3-7 sec random, with occasional longer pauses
        val baseDelay = AntiDetectionUtil.getRandomDelay()
        delay(baseDelay)
    }

    private suspend fun randomScroll() {
        val amount = AntiDetectionUtil.getRandomScrollAmount()
        val direction = if (Math.random() > 0.5) 1 else -1
        evalJs("window.scrollBy(0, ${amount * direction});")
        delay(AntiDetectionUtil.getRandomDelay(500, 1500))
    }

    private suspend fun simulateTypo(originalValue: String) {
        if (originalValue.length < 3) return
        
        val js = """
            (function() {
                const active = document.activeElement;
                if (!active || !active.value) return;
                const val = active.value;
                const pos = Math.floor(Math.random() * (val.length - 1)) + 1;
                const withTypo = val.slice(0, pos) + val.slice(pos + 1);
                active.value = withTypo;
                active.dispatchEvent(new Event('input', {bubbles:true}));
                
                setTimeout(() => {
                    active.value = val;
                    active.dispatchEvent(new Event('input', {bubbles:true}));
                }, ${AntiDetectionUtil.getRandomDelay(100, 500)});
            })();
        """.trimIndent()
        evalJs(js)
    }

    // ========================================================================
    // CLEAN HTML FOR AI (Max 6000 chars, stripped)
    // ========================================================================
    
    suspend fun getCleanPageForAI(): String {
        val js = """
            (function() {
                // Clone document to avoid modifying original
                const clone = document.cloneNode(true);
                
                // Remove scripts, styles, svg, noscript, iframe
                const toRemove = clone.querySelectorAll('script, style, svg, noscript, iframe, link, meta');
                toRemove.forEach(el => el.remove());
                
                // Get only relevant elements
                const forms = Array.from(clone.querySelectorAll('form'));
                const buttons = Array.from(clone.querySelectorAll('button, input[type="button"], input[type="submit"], a[role="button"]'))
                    .map(b => b.innerText?.trim()).filter(t => t && t.length < 80).slice(0, 20);
                const inputs = Array.from(clone.querySelectorAll('input, select, textarea'))
                    .map(i => {
                        const lab = i.id ? clone.querySelector('label[for="' + i.id + '"]') : null;
                        return {
                            type: i.type,
                            name: i.name,
                            placeholder: i.placeholder,
                            label: lab?.innerText?.trim() || i.getAttribute('aria-label') || '',
                            required: i.required,
                            options: i.tagName === 'SELECT' ? 
                                Array.from(i.options).map(o => o.text.trim()).slice(0, 10) : null
                        };
                    }).filter(i => i.label || i.placeholder || i.name).slice(0, 30);
                const headings = Array.from(clone.querySelectorAll('h1, h2, h3'))
                    .map(h => h.innerText?.trim()).filter(t => t).slice(0, 10);
                
                const result = {
                    title: document.title,
                    url: location.href,
                    forms: forms.length,
                    buttons,
                    inputs,
                    headings
                };
                
                let json = JSON.stringify(result);
                if (json.length > 6000) {
                    json = json.substring(0, 6000) + '"...truncated"}';
                }
                return json;
            })();
        """.trimIndent()
        return evalJs(js)
    }

    // ========================================================================
    // LOW MEMORY MODE
    // ========================================================================
    
    fun enableLowMemoryMode(enabled: Boolean) {
        isLowMemoryMode.update { enabled }
        if (enabled) {
            webView.settings.javaScriptEnabled = false
            webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            onLog("🔋 Low memory mode ENABLED - JS disabled, cache off")
        } else {
            webView.settings.javaScriptEnabled = true
            onLog("⚡ Low memory mode DISABLED")
        }
    }

    fun setScreenOn(isOn: Boolean) {
        isScreenOn.set(isOn)
        if (!isOn && isLowMemoryMode.value) {
            // Already in low memory mode
        } else if (!isOn) {
            enableLowMemoryMode(true)
        } else if (isOn && isLowMemoryMode.value && actionCount.get() < 50) {
            enableLowMemoryMode(false)
        }
    }

    // ========================================================================
    // SCREEN STATE LISTENER
    // ========================================================================
    
    private fun registerScreenStateListener() {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: android.content.Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> setScreenOn(false)
                    Intent.ACTION_SCREEN_ON -> setScreenOn(true)
                    Intent.ACTION_USER_PRESENT -> setScreenOn(true)
                }
            }
        }
        
        val filter = android.content.IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        
        try {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } catch (e: Exception) {
            onLog("Screen listener registration failed: ${e.message}")
        }
    }

    // ========================================================================
    // ACTION QUEUE PROCESSOR
    // ========================================================================
    
    private data class ActionTask(
        val actionJson: JSONObject,
        val cont: CancellableContinuation<Boolean>
    )
    
    private fun startActionProcessor() {
        actionScope.launch {
            for (task in actionQueue) {
                try {
                    val result = executeAction(task.actionJson)
                    task.cont.resume(result)
                } catch (e: Exception) {
                    task.cont.resumeWithException(e)
                }
            }
        }
    }
    
    fun enqueueAction(actionJson: JSONObject): Boolean = actionQueue.trySend(ActionTask(actionJson, suspendCancellableCoroutine { cont -> }))

    // ========================================================================
    // JS EVALUATION HELPER
    // ========================================================================
    
    private suspend fun evalJs(js: String): String = suspendCancellableCoroutine { cont ->
        webView.post {
            webView.evaluateJavascript(js) { result ->
                cont.resume(result ?: "false")
            }
        }
    }

    // ========================================================================
    // WAKE LOCK MANAGEMENT
    // ========================================================================
    
    fun acquireWakeLock() {
        if (wakeLock == null || !wakeLock!!.isHeld) {
            wakeLock = powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "JobPilotAI::AgentWebViewManager"
            )
            wakeLock?.acquire()
        }
    }
    
    fun releaseWakeLock() {
        wakeLock?.release()
        wakeLock = null
    }
    
    // ========================================================================
    // CLEANUP
    // ========================================================================
    
    fun destroy() {
        actionJob.cancel()
        releaseWakeLock()
        webView.removeJavascriptInterface("AndroidBridge")
        webView.destroy()
    }

    // ========================================================================
    // JAVASCRIPT INTERFACE
    // ========================================================================
    
    inner class WebAppInterface {
        @JavascriptInterface
        fun onElementFound(elementName: String, selector: String) {
            // Called from JS when element is found
        }
        
        @JavascriptInterface
        fun onError(error: String) {
            onError("JS Error: $error")
        }
    }
}

// ============================================================================
// COMPANION OBJECT - Anti-Detection Utilities
// ============================================================================

object AntiDetectionUtil {
    
    private val userAgents = listOf(
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.6099.144 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.6099.144 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.6045.163 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 14; SM-G998B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.6167.143 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 13; Xiaomi 13 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.6045.163 Mobile Safari/537.36"
    )
    
    fun getRandomUserAgent(): String = userAgents.random()
    
    fun getRandomDelay(min: Long = 3000, max: Long = 7000): Long {
        return (min + Math.random() * (max - min)).toLong()
    }
    
    fun getRandomScrollAmount(): Int = (200 + Math.random() * 600).toInt()
    
    // Generate Workday-compliant password
    fun generateWorkdayPassword(baseName: String = "Imran"): String {
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val specialChars = "@#$%&*"
        val special = specialChars.random()
        return "$baseName$special$year${(10..99).random()}Job!"
    }
}