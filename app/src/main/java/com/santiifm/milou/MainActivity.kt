package com.santiifm.milou

import android.os.Bundle
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.santiifm.milou.ui.components.*
import com.santiifm.milou.ui.screens.home.GameDetails
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalContext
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
    private var changeTab: ((Int) -> Unit)? = null

    override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
        val direction = when (event.keyCode) {
            AndroidKeyEvent.KEYCODE_BUTTON_L1 -> -1
            AndroidKeyEvent.KEYCODE_BUTTON_R1 -> 1
            else -> return super.dispatchKeyEvent(event)
        }
        val change = changeTab ?: return super.dispatchKeyEvent(event)
        if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0) change(direction)
        return true
    }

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

                    DisposableEffect(navController) {
                        changeTab = { offset ->
                            val tabs = NavRoutes.storeTabs
                            val index = tabs.indexOfFirst { it.route == navController.currentDestination?.route }
                            navController.openStore(tabs[(index.coerceAtLeast(0) + offset + tabs.size) % tabs.size])
                        }
                        onDispose { changeTab = null }
                    }
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Column(Modifier.safeDrawingPadding().imePadding()) {
                            InfoStrip(navController, homeViewModel)
                            MilouTopBar()
                            if (currentRoute != NavRoutes.Home.route) {
                                StoreHeader(navController, currentRoute, homeViewModel)
                            }
                            GameDetails(navController, homeViewModel)
                            NavHost(
                                navController = navController,
                                startDestination = NavRoutes.Home.route,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(NavRoutes.Home.route) { StoreHomeScreen(navController, homeViewModel) }
                                composable(NavRoutes.Catalog.route) { HomeScreen(navController, true, homeViewModel) }
                                composable(NavRoutes.Library.route) { HomeScreen(navController, false, homeViewModel) }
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
