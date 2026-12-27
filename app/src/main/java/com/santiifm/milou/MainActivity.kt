package com.santiifm.milou

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalContext
import com.santiifm.milou.R
import com.santiifm.milou.ui.components.MilouTopBar
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.ui.screens.contact.ContactScreen
import com.santiifm.milou.ui.screens.download.DownloadScreen
import com.santiifm.milou.ui.screens.home.HomeScreen
import com.santiifm.milou.ui.screens.settings.SettingsScreen
import com.santiifm.milou.ui.screens.sources.SourcesScreen
import com.santiifm.milou.ui.screens.sources.SourcesViewModel
import com.santiifm.milou.ui.screens.setup.MinervaSetupScreen
import com.santiifm.milou.ui.screens.setup.MinervaSetupViewModel
import com.santiifm.milou.ui.theme.MilouTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            MilouTheme {
                val context = LocalContext.current
                val sourcesViewModel: SourcesViewModel = hiltViewModel()
                val setupViewModel: MinervaSetupViewModel = hiltViewModel()
                val setupProgress by setupViewModel.progress.collectAsState()
                val rescanErrorMessage by sourcesViewModel.rescanErrorMessage.collectAsState()

                LaunchedEffect(Unit) {
                    sourcesViewModel.loadDefaultSources(context)
                }

                if (rescanErrorMessage != null) {
                    AlertDialog(
                        onDismissRequest = { sourcesViewModel.clearRescanError() },
                        title = { Text("Scraping Error") },
                        text = { Text(rescanErrorMessage ?: "") },
                        confirmButton = {
                            TextButton(onClick = { sourcesViewModel.clearRescanError() }) {
                                Text("OK")
                            }
                        }
                    )
                }

                if (!setupProgress.ready) {
                    MinervaSetupScreen(setupViewModel)
                } else {
                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route ?: NavRoutes.Home.route

                    Scaffold(
                        topBar = {
                            Column {
                                Surface(color = MaterialTheme.colorScheme.surface) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                                        Text(
                                            "MILOU",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            "GAME STORE  •  NTSC-U COLLECTION",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                MilouTopBar()
                            }
                        },
                        bottomBar = { StoreBottomNavigation(navController, currentRoute) }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = NavRoutes.Home.route,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(NavRoutes.Home.route) { HomeScreen(navController) }
                                composable(NavRoutes.Downloads.route) { DownloadScreen(navController) }
                                composable(NavRoutes.Sources.route) { SourcesScreen() }
                                composable(NavRoutes.Settings.route) { SettingsScreen(navController) }
                                composable(NavRoutes.Contact.route) { ContactScreen(navController) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun StoreBottomNavigation(navController: NavController, currentRoute: String) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        NavRoutes.allRoutes.forEach { route ->
            val label = when (route) {
                NavRoutes.Home -> "Catalog"
                NavRoutes.Downloads -> "Downloads"
                NavRoutes.Sources -> "Sources"
                NavRoutes.Settings -> "Settings"
                NavRoutes.Contact -> "About"
                else -> route.label
            }
            NavigationBarItem(
                selected = currentRoute == route.route,
                onClick = {
                    navController.navigate(route.route) {
                        popUpTo(NavRoutes.Home.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    val iconId = when (route) {
                        NavRoutes.Home -> R.drawable.ic_gamepad
                        NavRoutes.Downloads -> R.drawable.ic_folder
                        NavRoutes.Sources -> R.drawable.ic_filter
                        NavRoutes.Settings -> R.drawable.ic_more_vert
                        NavRoutes.Contact -> R.drawable.ic_github
                        else -> R.drawable.ic_gamepad
                    }
                    Icon(
                        painter = painterResource(iconId),
                        contentDescription = label,
                        tint = if (currentRoute == route.route) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}
