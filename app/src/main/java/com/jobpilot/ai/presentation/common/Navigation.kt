package com.jobpilot.ai.presentation.common

import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navHost
import androidx.navigation.compose.rememberNavController
import com.jobpilot.ai.presentation.agentlive.AgentLiveScreen
import com.jobpilot.ai.presentation.chat.ChatScreen
import com.jobpilot.ai.presentation.jobs.JobsScreen
import com.jobpilot.ai.presentation.profile.ProfileScreen
import com.jobpilot.ai.presentation.tracker.TrackerScreen

@HiltViewModel
class NavGraphViewModel @Inject constructor() : ViewModel()

enum class AppScreen(val route: String, val label: String, val icon: Int) {
    CHAT("chat", "Chat", R.drawable.ic_chat),
    AGENT_LIVE("agent_live", "Agent Live", R.drawable.ic_agent),
    JOBS("jobs", "Jobs", R.drawable.ic_jobs),
    TRACKER("tracker", "Tracker", R.drawable.ic_tracker),
    PROFILE("profile", "Profile", R.drawable.ic_profile)
}

@Composable
fun AppNavHost(navController: NavHostController) {
    NavHost(navController, startDestination = AppScreen.CHAT.route) {
        composable(AppScreen.CHAT.route) {
            ChatScreen(onNavigateToAgentLive = { 
                navController.navigate(AppScreen.AGENT_LIVE.route) 
            })
        }
        composable(AppScreen.AGENT_LIVE.route) {
            AgentLiveScreen()
        }
        composable(AppScreen.JOBS.route) {
            JobsScreen()
        }
        composable(AppScreen.TRACKER.route) {
            TrackerScreen()
        }
        composable(AppScreen.PROFILE.route) {
            ProfileScreen()
        }
    }
}