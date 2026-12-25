package com.jobpilot.ai.presentation.agentlive

import android.view.ViewGroup
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.ai.domain.model.AgentLog
import com.jobpilot.ai.domain.model.AgentPhase
import com.jobpilot.ai.domain.model.AgentSessionState
import com.jobpilot.ai.domain.model.InterventionRequest
import com.jobpilot.ai.domain.model.SixHourReport
import com.jobpilot.ai.service.AgentWebViewManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentLiveScreen(viewModel: AgentLiveViewModel = viewModel()) {
    val state by viewModel.sessionState.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val context = LocalContext.current

    var showLogs by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    val webViewManager = remember { viewModel.getWebViewManager() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Column {
                        Text("Agent Live", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        if (state.currentWebsite.isNotBlank()) {
                            Text(
                                text = state.currentWebsite,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    if (state.latestReport != null) {
                        TextButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Default.Assessment, contentDescription = "6h Report", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Report", fontSize = 13.sp, maxLines = 1)
                        }
                    }
                    TextButton(onClick = { showLogs = !showLogs }) {
                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showLogs) "Browser" else "Logs", fontSize = 13.sp, maxLines = 1)
                    }
                }
            )

            // Status, Task, AI Summary & Counters Card
            SessionStatusCard(state = state)

            // User Intervention Banner (Login / CAPTCHA / OTP)
            state.intervention?.let { req ->
                InterventionBanner(
                    request = req,
                    isManualMode = state.phase == AgentPhase.MANUAL_CONTROL,
                    onTakeControl = { viewModel.takeManualControl() },
                    onReturnControl = { viewModel.returnControlToAgent() },
                    onSkip = { viewModel.skipIntervention() }
                )
            }

            // Error Banner with Retry
            if (state.phase == AgentPhase.ERROR && !state.errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = state.errorMessage!!,
                    onRetry = { viewModel.retrySession() }
                )
            }

            // Main Viewport: Logs, Idle Card, Loading Card, or Live Browser
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                when {
                    showLogs -> LogFeed(logs = logs)
                    state.phase == AgentPhase.IDLE -> IdleSessionCard(
                        onStart = { viewModel.startSession(context) },
                        latestReport = state.latestReport,
                        onViewReport = { showReportDialog = true }
                    )
                    state.phase == AgentPhase.LOADING -> LoadingSessionCard(
                        task = state.currentTask,
                        action = state.currentAction
                    )
                    else -> AgentWebView(
                        webViewManager = webViewManager,
                        currentUrl = state.currentUrl,
                        interactive = state.phase == AgentPhase.MANUAL_CONTROL || state.phase == AgentPhase.WAITING_FOR_USER
                    )
                }
            }

            // Controls Bar
            ControlBar(
                state = state,
                onStart = { viewModel.startSession(context) },
                onPause = { viewModel.pauseAgent() },
                onResume = { viewModel.resumeAgent() },
                onTakeControl = { viewModel.takeManualControl() },
                onReturnControl = { viewModel.returnControlToAgent() },
                onStop = { viewModel.stopAgent(context) }
            )
        }
    }

    if (showReportDialog && state.latestReport != null) {
        SixHourReportDialog(
            report = state.latestReport!!,
            onDismiss = { showReportDialog = false }
        )
    }
}

@Composable
private fun SessionStatusCard(state: AgentSessionState) {
    val phaseColor = when (state.phase) {
        AgentPhase.RUNNING -> Color(0xFF10B981)
        AgentPhase.LOADING -> Color(0xFF3B82F6)
        AgentPhase.WAITING_FOR_USER, AgentPhase.MANUAL_CONTROL -> Color(0xFFF59E0B)
        AgentPhase.ERROR -> Color(0xFFEF4444)
        AgentPhase.COMPLETED -> Color(0xFF4F46E5)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(phaseColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = state.phase.name.replace('_', ' '),
                            color = phaseColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.currentTask.ifBlank { "Ready for 6-hour auto-apply" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = "${state.progressPercent}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (state.currentAction.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.currentAction,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (state.aiSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.aiSummary,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatPill("Applied", state.appliedCount, Color(0xFF10B981), Modifier.weight(1f))
                StatPill("Pending", state.pendingCount, Color(0xFF3B82F6), Modifier.weight(1f))
                StatPill("Skipped", state.skippedCount, Color(0xFFF59E0B), Modifier.weight(1f))
                StatPill("Failed", state.failedCount, Color(0xFFEF4444), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatPill(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = count.toString(), color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(text = label, color = color.copy(alpha = 0.85f), fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun InterventionBanner(
    request: InterventionRequest,
    isManualMode: Boolean,
    onTakeControl: () -> Unit,
    onReturnControl: () -> Unit,
    onSkip: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(request.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF92400E))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(request.message, fontSize = 12.sp, color = Color(0xFF78350F))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isManualMode) {
                    Button(
                        onClick = onTakeControl,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Take Control", fontSize = 12.sp, maxLines = 1)
                    }
                }
                Button(
                    onClick = onReturnControl,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text("Resume AI", fontSize = 12.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSkip,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Skip Job", fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(message, color = Color(0xFF991B1B), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onRetry) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Retry", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun IdleSessionCard(
    onStart: () -> Unit,
    latestReport: SixHourReport?,
    onViewReport: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.SmartToy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Autonomous Job Agent Ready", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Searches portals, skips duplicates, tailors cover letters, fills forms, and pauses automatically if CAPTCHA, OTP, or login is needed.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Auto-Apply (Target 25 / 6h)", fontWeight = FontWeight.SemiBold)
            }
            if (latestReport != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onViewReport) {
                    Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Last 6-Hour Report")
                }
            }
        }
    }
}

@Composable
private fun LoadingSessionCard(task: String, action: String) {
    Card(
        modifier = Modifier.fillMaxSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text(task.ifBlank { "Starting agent…" }, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            if (action.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(action, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AgentWebView(
    webViewManager: AgentWebViewManager,
    currentUrl: String,
    interactive: Boolean
) {
    DisposableEffect(webViewManager) {
        onDispose {
            (webViewManager.webView.parent as? ViewGroup)?.removeView(webViewManager.webView)
        }
    }

    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Live URL bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = currentUrl.ifBlank { "about:blank" },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AndroidView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                factory = { _ ->
                    val webView = webViewManager.webView
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView
                },
                update = { webView ->
                    webView.isEnabled = true
                    webView.isFocusableInTouchMode = interactive
                }
            )
        }
    }
}

@Composable
fun LogFeed(logs: List<AgentLog>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(logs) { log ->
            LogEntry(log = log)
        }
    }
}

@Composable
fun LogEntry(log: AgentLog) {
    val statusColor = when (log.status.uppercase()) {
        "SUCCESS" -> Color(0xFF22C55E)
        "WARNING" -> Color(0xFFF59E0B)
        "ERROR" -> Color(0xFFEF4444)
        else -> Color(0xFF60A5FA)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B), contentColor = Color.White),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = log.action, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = statusColor)
                Text(
                    text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp)),
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = log.details, fontSize = 12.sp, color = Color(0xFFE2E8F0), fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun ControlBar(
    state: AgentSessionState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onTakeControl: () -> Unit,
    onReturnControl: () -> Unit,
    onStop: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (state.phase) {
                AgentPhase.IDLE, AgentPhase.COMPLETED, AgentPhase.ERROR -> {
                    Button(
                        onClick = onStart,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Start", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Start", maxLines = 1, fontSize = 13.sp)
                    }
                }
                AgentPhase.RUNNING, AgentPhase.LOADING -> {
                    Button(
                        onClick = onPause,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pause", maxLines = 1, fontSize = 13.sp)
                    }
                }
                else -> {
                    Button(
                        onClick = onResume,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Resume", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resume", maxLines = 1, fontSize = 13.sp)
                    }
                }
            }

            if (state.phase == AgentPhase.MANUAL_CONTROL) {
                Button(
                    onClick = onReturnControl,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = "Return Control", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI Mode", maxLines = 1, fontSize = 13.sp)
                }
            } else {
                OutlinedButton(
                    onClick = onTakeControl,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.TouchApp, contentDescription = "Take Control", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Control", maxLines = 1, fontSize = 13.sp)
                }
            }

            Button(
                onClick = onStop,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Icon(Icons.Default.Stop, contentDescription = "Stop", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Stop", maxLines = 1, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun SixHourReportDialog(
    report: SixHourReport,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("6-Hour Progress Report", fontWeight = FontWeight.Bold) },
        text = { Text(report.summaryText, fontSize = 13.sp) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
