package com.example.birthdayreminder.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.birthdayreminder.ui.CalendarScreen
import com.example.birthdayreminder.ui.HomeScreen
import com.example.birthdayreminder.ui.SearchScreen
import com.example.birthdayreminder.ui.SettingsScreen
import com.example.birthdayreminder.viewmodel.BirthdayViewModel

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Calendar : Screen("calendar")
    object Search : Screen("search")
    object Settings : Screen("settings")
}

@Composable
fun NavigationGraph(
    navController: NavHostController, 
    viewModel: BirthdayViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController, 
        startDestination = Screen.Home.route,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(200)) },
        exitTransition = { fadeOut(animationSpec = tween(200)) },
        popEnterTransition = { fadeIn(animationSpec = tween(200)) },
        popExitTransition = { fadeOut(animationSpec = tween(200)) }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(viewModel = viewModel)
        }
        composable(Screen.Calendar.route) {
            CalendarScreen(viewModel = viewModel)
        }
        composable(Screen.Search.route) {
            SearchScreen(viewModel = viewModel)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(viewModel = viewModel)
        }
    }
}
