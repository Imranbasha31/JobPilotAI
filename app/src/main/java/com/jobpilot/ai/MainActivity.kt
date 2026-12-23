package com.jobpilot.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.presentation.agentlive.AgentLiveScreen
import com.jobpilot.ai.presentation.chat.ChatScreen
import com.jobpilot.ai.presentation.jobs.JobsScreen
import com.jobpilot.ai.presentation.profile.ProfileScreen
import com.jobpilot.ai.presentation.tracker.TrackerScreen
import com.jobpilot.ai.R
import com.jobpilot.ai.ui.theme.JobPilotAITheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var chatViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var agentLiveViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var jobsViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var trackerViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var profileViewModelFactory: ViewModelProvider.Factory

    private val chatViewModel: com.jobpilot.ai.presentation.chat.ChatViewModel by lazy {
        ViewModelProvider(this, chatViewModelFactory)[com.jobpilot.ai.presentation.chat.ChatViewModel::class.java]
    }

    private val agentLiveViewModel: com.jobpilot.ai.presentation.agentlive.AgentLiveViewModel by lazy {
        ViewModelProvider(this, agentLiveViewModelFactory)[com.jobpilot.ai.presentation.agentlive.AgentLiveViewModel::class.java]
    }

    private val jobsViewModel: com.jobpilot.ai.presentation.jobs.JobsViewModel by lazy {
        ViewModelProvider(this, jobsViewModelFactory)[com.jobpilot.ai.presentation.jobs.JobsViewModel::class.java]
    }

    private val trackerViewModel: com.jobpilot.ai.presentation.tracker.TrackerViewModel by lazy {
        ViewModelProvider(this, trackerViewModelFactory)[com.jobpilot.ai.presentation.tracker.TrackerViewModel::class.java]
    }

    private val profileViewModel: com.jobpilot.ai.presentation.profile.ProfileViewModel by lazy {
        ViewModelProvider(this, profileViewModelFactory)[com.jobpilot.ai.presentation.profile.ProfileViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JobPilotAITheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val currentRoute by remember { mutableStateOf("chat") }

                    NavHost(navController, startDestination = "chat") {
                        composable("chat") {
                            ChatScreen(
                                onNavigateToAgentLive = { navController.navigate("agent_live") },
                                viewModel = chatViewModel
                            )
                        }
                        composable("agent_live") {
                            AgentLiveScreen(viewModel = agentLiveViewModel)
                        }
                        composable("jobs") {
                            JobsScreen(viewModel = jobsViewModel)
                        }
                        composable("tracker") {
                            TrackerScreen(viewModel = trackerViewModel)
                        }
                        composable("profile") {
                            ProfileScreen(viewModel = profileViewModel)
                        }
                    }

                    BottomNavigationBar(navController, currentRoute)
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: androidx.navigation.NavController, currentRoute: String) {
    val items = listOf(
        NavigationItem("chat", "Chat", Icons.Default.Chat),
        NavigationItem("agent_live", "Agent", Icons.Default.SmartToy),
        NavigationItem("jobs", "Jobs", Icons.Default.Work),
        NavigationItem("tracker", "Tracker", Icons.Default.BarChart),
        NavigationItem("profile", "Profile", Icons.Default.Person)
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { navController.navigate(item.route) { popUpTo("chat") { inclusive = false }; launchSingleTop = true; restoreState = true } },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.label,
                    fontSize = 10.sp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

data class NavigationItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
