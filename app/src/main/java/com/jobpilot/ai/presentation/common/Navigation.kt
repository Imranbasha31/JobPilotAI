package com.jobpilot.ai.presentation.common

import androidx.lifecycle.ViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.rememberNavigator
import com.jobpilot.ai.presentation.agentlive.AgentLiveScreen
import com.jobpilot.ai.presentation.chat.ChatScreen
import com.jobpilot.ai.presentation.jobs.JobsScreen
import com.jobpilot.ai.presentation.profile.ProfileScreen
import com.jobpilot.ai.presentation.tracker.TrackerScreen
import javax.inject.Inject

class NavGraphViewModel @Inject constructor() : ViewModel()

enum class AppScreen(val route: String, val label: String, val icon: Int) {
    CHAT("chat", "Chat", 0),
    AGENT_LIVE("agent_live", "Agent Live", 0),
    JOBS("jobs", "Jobs", 0),
    TRACKER("tracker", "Tracker", 0),
    PROFILE("profile", "Profile", 0)
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    chatViewModel: com.jobpilot.ai.presentation.chat.ChatViewModel,
    agentLiveViewModel: com.jobpilot.ai.presentation.agentlive.AgentLiveViewModel,
    jobsViewModel: com.jobpilot.ai.presentation.jobs.JobsViewModel,
    trackerViewModel: com.jobpilot.ai.presentation.tracker.TrackerViewModel,
    profileViewModel: com.jobpilot.ai.presentation.profile.ProfileViewModel
) {
    androidx.navigation.compose.NavHost(navController, startDestination = AppScreen.CHAT.route) {
        composable(AppScreen.CHAT.route) {
            ChatScreen(viewModel = chatViewModel)
        }
        composable(AppScreen.AGENT_LIVE.route) {
            AgentLiveScreen(viewModel = agentLiveViewModel)
        }
        composable(AppScreen.JOBS.route) {
            JobsScreen(viewModel = jobsViewModel)
        }
        composable(AppScreen.TRACKER.route) {
            TrackerScreen(viewModel = trackerViewModel)
        }
        composable(AppScreen.PROFILE.route) {
            ProfileScreen(viewModel = profileViewModel)
        }
    }
}
