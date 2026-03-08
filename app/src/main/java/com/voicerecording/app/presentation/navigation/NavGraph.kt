package com.voicerecording.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.voicerecording.app.presentation.dashboard.DashboardScreen
import com.voicerecording.app.presentation.meeting.PostMeetingScreen
import com.voicerecording.app.presentation.permission.PermissionScreen

sealed class Screen(val route: String) {
    object Permission : Screen("permission")
    object Dashboard : Screen("dashboard")
    object PostMeeting : Screen("post_meeting/{meetingId}") {
        fun createRoute(meetingId: String) = "post_meeting/$meetingId"
    }
    object NewRecording : Screen("post_meeting/new")
}

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Permission.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Permission.route) {
            PermissionScreen(
                onPermissionsGranted = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Permission.route) { inclusive = true }
                    }
                }
            )
        }
        
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onMeetingClick = { meetingId ->
                    navController.navigate(Screen.PostMeeting.createRoute(meetingId))
                },
                onNewRecordingClick = {
                    navController.navigate(Screen.NewRecording.route)
                }
            )
        }
        
        composable(
            route = Screen.PostMeeting.route,
            arguments = listOf(
                navArgument("meetingId") { type = NavType.StringType }
            )
        ) {
            PostMeetingScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.NewRecording.route) {
            PostMeetingScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
