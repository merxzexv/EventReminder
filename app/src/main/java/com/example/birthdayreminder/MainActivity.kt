package com.example.birthdayreminder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.birthdayreminder.data.BirthdayRepository
import com.example.birthdayreminder.data.DataStoreManager
import com.example.birthdayreminder.navigation.NavigationGraph
import com.example.birthdayreminder.navigation.Screen
import com.example.birthdayreminder.notifications.AlarmReceiver
import com.example.birthdayreminder.ui.OnboardingScreen
import com.example.birthdayreminder.ui.theme.BirthdayReminderTheme
import com.example.birthdayreminder.viewmodel.BirthdayViewModel
import com.example.birthdayreminder.viewmodel.BirthdayViewModelFactory

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            AlarmReceiver.scheduleDailyAlarm(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val repository = BirthdayRepository(applicationContext, DataStoreManager(applicationContext))

        checkAndRequestNotificationPermission()

        setContent {
            val birthdayViewModel: BirthdayViewModel = viewModel(
                factory = BirthdayViewModelFactory(applicationContext, repository),
            )

            val darkMode by birthdayViewModel.darkMode.collectAsStateWithLifecycle()
            val dynamicColors by birthdayViewModel.dynamicColors.collectAsStateWithLifecycle()
            val accentColor by birthdayViewModel.accentColor.collectAsStateWithLifecycle()
            val onboardingCompleted by birthdayViewModel.onboardingCompleted.collectAsStateWithLifecycle()

            val isDarkTheme = when (darkMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            BirthdayReminderTheme(
                darkTheme = isDarkTheme,
                dynamicColor = dynamicColors,
                accentColorHex = accentColor
            ) {
                when (onboardingCompleted) {
                    false -> OnboardingScreen(viewModel = birthdayViewModel)
                    true -> BirthdayAppContent(birthdayViewModel)
                    null -> {}
                }
            }
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                AlarmReceiver.scheduleDailyAlarm(this)
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            AlarmReceiver.scheduleDailyAlarm(this)
        }
    }
}

@Composable
fun BirthdayAppContent(birthdayViewModel: BirthdayViewModel) {
    val navController = rememberNavController()
    val items = remember {
        listOf(
            NavigationItem(R.string.nav_home, Screen.Home.route, Icons.Default.Home),
            NavigationItem(R.string.nav_calendar, Screen.Calendar.route, Icons.Default.CalendarMonth),
            NavigationItem(R.string.nav_search, Screen.Search.route, Icons.Default.People),
            NavigationItem(R.string.nav_settings, Screen.Settings.route, Icons.Default.Settings),
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            BirthdayNavigationBar(navController, items)
        }
    ) { innerPadding: PaddingValues ->
        NavigationGraph(
            navController = navController,
            viewModel = birthdayViewModel,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

@Composable
fun BirthdayNavigationBar(
    navController: NavHostController,
    items: List<NavigationItem>
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        items.forEach { item ->
            val label = stringResource(item.labelResId)
            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true

            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(label) },
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}

data class NavigationItem(
    @get:StringRes val labelResId: Int,
    val route: String,
    val icon: ImageVector
)
