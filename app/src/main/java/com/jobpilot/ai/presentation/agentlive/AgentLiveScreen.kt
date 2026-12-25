package com.jobpilot.ai.presentation.agentlive

import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.ai.R
import com.jobpilot.ai.domain.model.AgentLog
import com.jobpilot.ai.service.AgentWebViewManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentLiveScreen(viewModel: AgentLiveViewModel = viewModel()) {
    val status by viewModel.status.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val currentJob by viewModel.currentJob.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val currentUrl by viewModel.currentUrl.collectAsState()
    var showLogs by remember { mutableStateOf(false) }
    val webViewManager = remember { viewModel.getWebViewManager() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            // Top App Bar
            TopAppBar(
                title = { Text("Agent Live", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    TextButton(onClick = { showLogs = !showLogs }) {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showLogs) "Browser" else "Logs",
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                }
            )

            // Status Card
            StatusCard(
                status = status,
                progress = progress,
                currentJob = currentJob,
                isRunning = isRunning
            )

            // WebView / Logs
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .weight(1f)
            ) {
                if (showLogs) {
                    LogFeed(logs = logs)
                } else {
                    AgentWebView(
                        webViewManager = webViewManager,
                        currentUrl = currentUrl,
                        isLoading = isRunning
                    )
                }
            }

            // Controls
            ControlBar(
                isRunning = isRunning,
                onPause = { viewModel.pauseAgent() },
                onResume = { viewModel.resumeAgent() },
                onStop = { viewModel.stopAgent() },
                onTakeControl = { /* Enable touch */ }
            )
        }
    }
}

@Composable
fun StatusCard(
    status: String,
    progress: Int,
    currentJob: String,
    isRunning: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp
                    )
                }
            }
            
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = currentJob,
                fontSize = 14.sp,
                maxLines = 2
            )
            
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                progress = progress / 100f,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f)
            )
        }
    }
}

@Composable
fun AgentWebView(
    webViewManager: AgentWebViewManager,
    currentUrl: String,
    isLoading: Boolean
) {
    DisposableEffect(webViewManager) {
        onDispose {
            (webViewManager.webView.parent as? android.view.ViewGroup)?.removeView(webViewManager.webView)
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { _ ->
            val webView = webViewManager.webView
            (webView.parent as? android.view.ViewGroup)?.removeView(webView)
            // Configure WebView for display
            webView.webViewClient = WebViewClient()
            if (currentUrl.isNotBlank()) {
                webView.loadUrl(currentUrl)
            }
            webView
        },
        update = { webView ->
            if (currentUrl.isNotBlank() && webView.url != currentUrl) {
                webView.loadUrl(currentUrl)
            }
        }
    )
}

@Composable
fun WebViewPlaceholder(url: String, isLoading: Boolean) {
    Card(
        modifier = Modifier.fillMaxSize(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = Color(0xFF0F172A),
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "Browser",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Agent Browser View",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (url.isNotBlank()) url else "Waiting for agent to start...",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                if (isLoading) {
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun LogFeed(logs: List<AgentLog>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        reverseLayout = true
    ) {
        items(logs.reversed()) { log ->
            LogEntry(log = log)
        }
    }
}

@Composable
fun LogEntry(log: AgentLog) {
    val statusColor = when (log.status.uppercase()) {
        "SUCCESS" -> Color.Green
        "WARNING" -> Color(0xFFF59E0B)
        "ERROR" -> Color.Red
        else -> Color.Blue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = Color(0xFF1E293B),
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = log.action,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Text(
                    text = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(log.timestamp)),
                    fontSize = 10.sp,
                    color = Color.Gray
                )
            }
            
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
            
            MonospaceText(
                text = log.details,
                fontSize = 12.sp,
                color = Color(0xFFE2E8F0)
            )
            
            if (log.jobId.isNotBlank()) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Job: ${log.jobId}",
                    fontSize = 10.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun MonospaceText(text: String, fontSize: androidx.compose.ui.unit.TextUnit = 12.sp, color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.White, fontWeight: androidx.compose.ui.text.font.FontWeight = androidx.compose.ui.text.font.FontWeight.Normal) {
    androidx.compose.material3.Text(
        text = text,
        fontSize = fontSize,
        color = color,
        fontWeight = fontWeight,
        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
    )
}

@Composable
fun ControlBar(
    isRunning: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onTakeControl: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isRunning) {
                Button(
                    onClick = onPause,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Pause", modifier = Modifier.size(18.dp))
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
                    Text("Pause", maxLines = 1, fontSize = 13.sp)
                }
            } else {
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Resume", modifier = Modifier.size(18.dp))
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
                    Text("Resume", maxLines = 1, fontSize = 13.sp)
                }
            }

            Button(
                onClick = onTakeControl,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.Default.TouchApp, contentDescription = "Take Control", modifier = Modifier.size(18.dp))
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
                Text("Control", maxLines = 1, fontSize = 13.sp)
            }

            Button(
                onClick = onStop,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Icon(Icons.Default.Stop, contentDescription = "Stop", modifier = Modifier.size(18.dp))
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
                Text("Stop", maxLines = 1, fontSize = 13.sp)
            }
        }
    }
}