package com.jobpilot.ai.presentation.common

import androidx.lifecycle.ViewModel
import androidx.hilt.lifecycle.ViewModel as HiltViewModel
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

@HiltViewModel
class NavGraphViewModel @Inject constructor() : ViewModel()

enum class AppScreen(val route: String, val label: String, val icon: Int) {
    CHAT("chat", "Chat", 0),
    AGENT_LIVE("agent_live", "Agent Live", 0),
    JOBS("jobs", "Jobs", 0),
    TRACKER("tracker", "Tracker", 0),
    PROFILE("profile", "Profile", 0)
}

@Composable
fun AppNavHost(navController: NavHostController) {
    androidx.navigation.compose.NavHost(navController, startDestination = AppScreen.CHAT.route) {
        composable(AppScreen.CHAT.route) {
            ChatScreen(viewModel = androidx.lifecycle.viewmodel.compose.viewModel())
        }
        composable(AppScreen.AGENT_LIVE.route) {
            AgentLiveScreen(viewModel = androidx.lifecycle.viewmodel.compose.viewModel())
        }
        composable(AppScreen.JOBS.route) {
            JobsScreen(viewModel = androidx.lifecycle.viewmodel.compose.viewModel())
        }
        composable(AppScreen.TRACKER.route) {
            TrackerScreen(viewModel = androidx.lifecycle.viewmodel.compose.viewModel())
        }
        composable(AppScreen.PROFILE.route) {
            ProfileScreen(viewModel = androidx.lifecycle.viewmodel.compose.viewModel())
        }
    }
}
