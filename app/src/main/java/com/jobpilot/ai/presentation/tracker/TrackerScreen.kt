package com.jobpilot.ai.presentation.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jobpilot.ai.R
import com.jobpilot.ai.domain.model.Application
import com.jobpilot.ai.domain.model.ApplicationStats
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(viewModel: TrackerViewModel = viewModel()) {
    val stats by viewModel.stats.collectAsState()
    val applications by viewModel.filteredApplications.collectAsState()
    val selectedStatus by viewModel.selectedStatus.collectAsState()
    val selectedApplication by viewModel.selectedApplication.collectAsState()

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
                title = { Text("Tracker", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )

            // Stats Cards
            StatsRow(stats = stats)

            // Status Tabs
            StatusTabs(
                selectedStatus = selectedStatus,
                onStatusClick = { viewModel.setStatusFilter(it) },
                stats = stats
            )

            // Applications List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(applications) { app ->
                    ApplicationCard(
                        application = app,
                        onClick = { viewModel.selectApplication(app) },
                        onStatusChange = { newStatus ->
                            viewModel.updateApplicationStatus(app, newStatus)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StatsRow(stats: ApplicationStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            title = "Applied",
            count = stats.applied,
            color = Color(0xFF3B82F6),
            icon = Icons.Filled.Send
        )
        StatCard(
            title = "Interview",
            count = stats.interview,
            color = Color(0xFF8B5CF6),
            icon = Icons.Filled.Event
        )
        StatCard(
            title = "Rejected",
            count = stats.rejected,
            color = Color.Red,
            icon = Icons.Filled.Close
        )
        StatCard(
            title = "Pending",
            count = stats.pending,
            color = Color(0xFFF59E0B),
            icon = Icons.Filled.HourglassEmpty
        )
    }
}

@Composable
fun StatCard(title: String, count: Int, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(
        modifier = Modifier
            .weight(1f, fill = true)
            .height(100.dp),
        shape = RoundedCornerShape(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.15f),
            contentColor = color
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, modifier = Modifier.size(24.dp))
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            Text(text = count.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(text = title, fontSize = 12.sp, color = color.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun StatusTabs(
    selectedStatus: String,
    onStatusClick: (String) -> Unit,
    stats: ApplicationStats
) {
    val needAttentionCount = stats.applicationsNeedingAttention ?: 0
    val tabs = listOf(
        "ALL" to stats.total,
        "APPLIED" to stats.applied,
        "INTERVIEW" to stats.interview,
        "REJECTED" to stats.rejected,
        "PENDING" to stats.pending,
        "NEED_ATTENTION" to needAttentionCount
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (status, count) ->
            val isSelected = selectedStatus == status
            FilterChip(
                selected = isSelected,
                onClick = { onStatusClick(status) },
                modifier = Modifier.weight(1f, fill = false),
                label = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = status, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(text = count.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ApplicationCard(
    application: Application,
    onClick: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    val statusColor = application.statusColor

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = application.jobTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = application.company,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .background(
                            color = Color(statusColor),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = application.statusDisplay,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            
            // Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DetailItem(
                    icon = Icons.Filled.LocationOn,
                    text = application.location
                )
                DetailItem(
                    icon = Icons.Filled.CalendarToday,
                    text = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date(application.appliedDate))
                )
                if (application.matchScore > 0) {
                    DetailItem(
                        icon = Icons.Filled.Psychology,
                        text = "${application.matchScore}% match"
                    )
                }
                if (application.workdayJobId.isNotBlank()) {
                    DetailItem(
                        icon = Icons.Filled.Badge,
                        text = "Workday: ${application.workdayJobId}"
                    )
                }
            }
            
            // Status Actions (if not final status)
            if (application.status != "REJECTED" && application.status != "OFFER") {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("APPLIED", "INTERVIEW", "REJECTED").forEach { status ->
                        val isCurrent = application.status == status
                        FilterChip(
                            selected = isCurrent,
                            onClick = { onStatusChange(status) },
                            modifier = Modifier.weight(1f, fill = false),
                            label = { Text(status, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = statusColor,
                                selectedContentColor = Color.White
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = "", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(text = text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}