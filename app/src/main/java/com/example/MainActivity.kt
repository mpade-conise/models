package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.engine.permission.KoniPermissionOrchestrator
import com.example.engine.voice.KoniVoiceService
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LabsScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AssistantViewModel

object NavigationDestinations {
    const val HOME = "home"
    const val MEMORY = "memory"
    const val SETTINGS = "settings"
    const val LABS = "labs"
}

class MainActivity : ComponentActivity() {
    private val viewModel: AssistantViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val context = androidx.compose.ui.platform.LocalContext.current
                val settings by viewModel.settings.collectAsState()

                // Accompanist Permissions Centralized Orchestrator
                KoniPermissionOrchestrator(
                    onAudioPermissionGranted = {
                        if (settings.isBackgroundVoiceServiceEnabled) {
                            KoniVoiceService.start(context)
                        }
                    }
                )

                KoniAppNavigation(viewModel)
            }
        }
    }
}

@Composable
fun KoniAppNavigation(viewModel: AssistantViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = NavigationDestinations.HOME,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(NavigationDestinations.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onNavigateMemory = { navController.navigate(NavigationDestinations.MEMORY) },
                onNavigateLabs = { navController.navigate(NavigationDestinations.LABS) },
                onNavigateSettings = { navController.navigate(NavigationDestinations.SETTINGS) }
            )
        }

        composable(NavigationDestinations.MEMORY) {
            MemoryScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavigationDestinations.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavigationDestinations.LABS) {
            LabsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

