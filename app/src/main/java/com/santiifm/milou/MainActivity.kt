package com.santiifm.milou

import android.os.Bundle
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalContext
import com.santiifm.milou.ui.components.MilouTopBar
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.ui.screens.contact.ContactScreen
import com.santiifm.milou.ui.screens.download.DownloadScreen
import com.santiifm.milou.ui.screens.home.HomeScreen
import com.santiifm.milou.ui.screens.home.HomeViewModel
import com.santiifm.milou.ui.screens.home.StoreHomeScreen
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
                val homeViewModel: HomeViewModel = hiltViewModel()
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
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            "MILOU",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "GAME STORE  •  NTSC-U COLLECTION",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StoreTopNavigation(navController, currentRoute)
                                MilouTopBar()
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = NavRoutes.Home.route,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(NavRoutes.Home.route) { StoreHomeScreen(navController, homeViewModel) }
                                composable(NavRoutes.Catalog.route) {
                                    HomeScreen(navController, showMinervaCatalog = true, viewModel = homeViewModel)
                                }
                                composable(NavRoutes.Library.route) {
                                    HomeScreen(navController, showMinervaCatalog = false, viewModel = homeViewModel)
                                }
                                composable(NavRoutes.Downloads.route) { DownloadScreen(navController) }
                                composable(NavRoutes.Settings.route) { SettingsScreen(navController) }
                                composable(NavRoutes.Sources.route) { SourcesScreen() }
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
private fun StoreTopNavigation(navController: NavController, currentRoute: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else {
                    val currentIndex = NavRoutes.storeTabs.indexOfFirst { it.route == currentRoute }
                        .coerceAtLeast(0)
                    val nextIndex = when (event.nativeKeyEvent.keyCode) {
                        AndroidKeyEvent.KEYCODE_BUTTON_L1 ->
                            (currentIndex - 1 + NavRoutes.storeTabs.size) % NavRoutes.storeTabs.size
                        AndroidKeyEvent.KEYCODE_BUTTON_R1 ->
                            (currentIndex + 1) % NavRoutes.storeTabs.size
                        else -> -1
                    }
                    if (nextIndex >= 0) {
                        val nextRoute = NavRoutes.storeTabs[nextIndex]
                        navController.navigate(nextRoute.route) {
                            popUpTo(NavRoutes.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                        true
                    } else false
                }
            }
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        NavRoutes.storeTabs.forEach { route ->
            val selected = currentRoute == route.route
            Surface(
                modifier = Modifier.padding(horizontal = 3.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainer
            ) {
                TextButton(
                    onClick = {
                        navController.navigate(route.route) {
                            popUpTo(NavRoutes.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                ) {
                    Text(
                        route.label.uppercase(),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
