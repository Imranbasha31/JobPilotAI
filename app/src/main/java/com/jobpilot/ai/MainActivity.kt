package com.jobpilot.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jobpilot.ai.domain.model.Profile
import com.jobpilot.ai.presentation.agentlive.AgentLiveScreen
import com.jobpilot.ai.presentation.apiconfig.AiConnectionsScreen
import com.jobpilot.ai.presentation.apiconfig.AiConnectionsViewModel
import com.jobpilot.ai.presentation.chat.ChatScreen
import com.jobpilot.ai.presentation.jobs.JobsScreen
import com.jobpilot.ai.presentation.profile.ProfileScreen
import com.jobpilot.ai.presentation.tracker.TrackerScreen
import com.jobpilot.ai.R
import com.jobpilot.ai.ui.theme.JobPilotAITheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    @Named("chat")
    lateinit var chatViewModelFactory: ViewModelProvider.Factory

    @Inject
    @Named("agent_live")
    lateinit var agentLiveViewModelFactory: ViewModelProvider.Factory

    @Inject
    @Named("jobs")
    lateinit var jobsViewModelFactory: ViewModelProvider.Factory

    @Inject
    @Named("tracker")
    lateinit var trackerViewModelFactory: ViewModelProvider.Factory

    @Inject
    @Named("profile")
    lateinit var profileViewModelFactory: ViewModelProvider.Factory

    @Inject
    @Named("ai_connections")
    lateinit var aiConnectionsViewModelFactory: ViewModelProvider.Factory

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

    private val aiConnectionsViewModel: AiConnectionsViewModel by lazy {
        ViewModelProvider(this, aiConnectionsViewModelFactory)[AiConnectionsViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JobPilotAITheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: "chat"

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (currentRoute != "ai_connections") {
                            BottomNavigationBar(navController, currentRoute)
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "chat",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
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
                            ProfileScreen(
                                viewModel = profileViewModel,
                                onOpenAiConnections = { navController.navigate("ai_connections") }
                            )
                        }
                        composable("ai_connections") {
                            AiConnectionsScreen(
                                viewModel = aiConnectionsViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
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
        NavigationItem("tracker", "Tracker", Icons.Default.Assignment),
        NavigationItem("profile", "Profile", Icons.Default.Person)
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (currentRoute != item.route) {
                        navController.navigate(item.route) {
                            popUpTo("chat") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            )
        }
    }
}

data class NavigationItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)
