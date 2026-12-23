package com.jobpilot.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.BottomNavigation
import androidx.compose.material3.BottomNavigationItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jobpilot.ai.domain.model.P Profile
import com.jobpilot.ai.presentation.agentlive.AgentLiveScreen
import com.jobpilot.ai.presentation.chat.ChatScreen
import com.jobpilot.ai.presentation.jobs.JobsScreen
import com.jobpilot.ai.presentation.profile.ProfileScreen
import com.jobpilot.ai.presentation.tracker.TrackerScreen
import com.jobpilot.ai.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val chatViewModel: com.jobpilot.ai.presentation.chat.ChatViewModel by viewModels()
    private val agentLiveViewModel: com.jobpilot.ai.presentation.agentlive.AgentLiveViewModel by viewModels()
    private val jobsViewModel: com.jobpilot.ai.presentation.jobs.JobsViewModel by viewModels()
    private val trackerViewModel: com.jobpilot.ai.presentation.tracker.TrackerViewModel by viewModels()
    private val profileViewModel: com.jobpilot.ai.presentation.profile.ProfileViewModel by viewModels()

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
        NavigationItem("chat", "Chat", androidx.compose.material3.icons.filed.Chat),
        NavigationItem("agent_live", "Agent", androidx.compose.material3.icons.filed.SmartToy),
        NavigationItem("jobs", "Jobs", androidx.compose.material3.icons.filed.Work),
        NavigationItem("tracker", "Tracker", androidx.compose.material3.icons.filed.TrackChanges),
        NavigationItem("profile", "Profile", androidx.compose.material3.icons.filed.Person)
    )

    androidx.compose.material3.BottomNavigation(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            BottomNavigationItem(
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label, fontSize = 12.sp) },
                selected = selected,
                onClick = { 
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

data class NavigationItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)