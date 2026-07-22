package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.screens.AIChatScreen
import com.example.ui.screens.BudgetDashboardScreen
import com.example.ui.screens.CameraMotionScreen
import com.example.ui.screens.KnowledgeScreen
import com.example.ui.theme.ButceAITheme

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Bütçe", Icons.Default.AccountBalanceWallet)
    object Chat : Screen("chat", "Yapay Zeka", Icons.Default.AutoAwesome)
    object Camera : Screen("camera", "Kamera & Algılama", Icons.Default.Sensors)
    object Knowledge : Screen("knowledge", "Bilgi & Soru", Icons.Default.Info)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ButceAITheme {
                val navController = rememberNavController()
                val screens = listOf(
                    Screen.Dashboard,
                    Screen.Chat,
                    Screen.Camera,
                    Screen.Knowledge
                )

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Dashboard.route

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            screens.forEach { screen ->
                                NavigationBarItem(
                                    selected = currentRoute == screen.route,
                                    onClick = {
                                        if (currentRoute != screen.route) {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = { Text(screen.title) },
                                    modifier = Modifier.testTag("nav_item_${screen.route}")
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Dashboard.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Dashboard.route) {
                            BudgetDashboardScreen(viewModel = viewModel)
                        }
                        composable(Screen.Chat.route) {
                            AIChatScreen(viewModel = viewModel)
                        }
                        composable(Screen.Camera.route) {
                            CameraMotionScreen(viewModel = viewModel)
                        }
                        composable(Screen.Knowledge.route) {
                            KnowledgeScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
