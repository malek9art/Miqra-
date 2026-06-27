package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.features.MiqraViewModel
import com.example.features.MiqraViewModelFactory
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            // Retrieve application instance
            val app = application as MiqraApplication
            
            // Construct ViewModel using stable manual constructor dependency injection
            val viewModel: MiqraViewModel = viewModel(
                factory = MiqraViewModelFactory(
                    application = app,
                    raffleRepository = app.raffleRepository,
                    participantRepository = app.participantRepository,
                    auditLogRepository = app.auditLogRepository,
                    settingsManager = app.settingsManager
                )
            )

            // Collect core states
            val isInitialized by viewModel.isInitialized.collectAsStateWithLifecycle()
            val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
            val primaryColorHex by viewModel.primaryColor.collectAsStateWithLifecycle()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val isOrganizerLoggedIn by viewModel.isOrganizerLoggedIn.collectAsStateWithLifecycle()

            // Observe Lifecycle transitions to enforce secure auto-lock rules
            val lifecycleOwner = LocalLifecycleOwner.current
            val scope = rememberCoroutineScope()
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            // Check if app has been inactive past timeout threshold
                            scope.launch {
                                viewModel.checkAutoLock()
                            }
                        }
                        Lifecycle.Event.ON_PAUSE -> {
                            // Register activity timestamp before backgrounding
                            viewModel.updateLastActive()
                        }
                        else -> {}
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            // Centralized Application Theme (Supports customized store colors and light/dark toggles)
            val isDarkTheme = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyApplicationTheme(
                    darkTheme = isDarkTheme,
                    customPrimaryHex = primaryColorHex
                ) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        BoxWithLock(
                            isLocked = isAppLocked,
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            val navController = rememberNavController()

                            // Auto-redirect to login screen if organizer logs out
                            LaunchedEffect(isOrganizerLoggedIn, isInitialized) {
                                if (isInitialized && !isOrganizerLoggedIn) {
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }

                            // Determine initial starting route
                            val startRoute = if (!isInitialized) {
                                "onboarding"
                            } else if (!isOrganizerLoggedIn) {
                                "login"
                            } else {
                                "home"
                            }

                            NavHost(
                                navController = navController,
                                startDestination = startRoute,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable("onboarding") {
                                    OnboardingScreen(viewModel = viewModel) {
                                        val dest = if (!isOrganizerLoggedIn) "login" else "home"
                                        navController.navigate(dest) {
                                            popUpTo("onboarding") { inclusive = true }
                                        }
                                    }
                                }
                                composable("login") {
                                    OrganizerLoginScreen(viewModel = viewModel) {
                                        navController.navigate("home") {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    }
                                }
                                composable("home") {
                                    HomeScreen(
                                        viewModel = viewModel,
                                        onNavigateToCreate = { navController.navigate("create_raffle") },
                                        onNavigateToDetails = { raffleId -> navController.navigate("raffle_details/$raffleId") },
                                        onNavigateToSettings = { navController.navigate("settings") },
                                        onNavigateToAbout = { navController.navigate("about") }
                                    )
                                }
                                composable("create_raffle") {
                                    CreateRaffleScreen(viewModel = viewModel) {
                                        navController.popBackStack()
                                    }
                                }
                                composable(
                                    route = "raffle_details/{raffleId}",
                                    arguments = listOf(navArgument("raffleId") { type = NavType.LongType })
                                ) { backStackEntry ->
                                    val raffleId = backStackEntry.arguments?.getLong("raffleId") ?: 0L
                                    RaffleDetailsScreen(
                                        viewModel = viewModel,
                                        raffleId = raffleId,
                                        onNavigateToDraw = { id -> navController.navigate("draw/$id") },
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable(
                                    route = "draw/{raffleId}",
                                    arguments = listOf(navArgument("raffleId") { type = NavType.LongType })
                                ) { backStackEntry ->
                                    val raffleId = backStackEntry.arguments?.getLong("raffleId") ?: 0L
                                    DrawScreen(
                                        viewModel = viewModel,
                                        raffleId = raffleId,
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable("settings") {
                                    SettingsScreen(viewModel = viewModel) {
                                        navController.popBackStack()
                                    }
                                }
                                composable("about") {
                                    AboutScreen(viewModel = viewModel) {
                                        navController.popBackStack()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Overlay container that securely intercepts UI interactions if the app is PIN locked.
 */
@Composable
fun BoxWithLock(
    isLocked: Boolean,
    viewModel: MiqraViewModel,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (isLocked) {
        SecurityLockOverlay(viewModel = viewModel) {
            // Unlock success callback
        }
    } else {
        content()
    }
}
