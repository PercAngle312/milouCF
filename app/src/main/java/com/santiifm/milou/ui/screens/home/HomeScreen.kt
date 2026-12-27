package com.santiifm.milou.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.santiifm.milou.R
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.ui.screens.home.components.RomList
import com.santiifm.milou.ui.screens.home.components.CoverArtImage
import com.santiifm.milou.ui.screens.home.components.MinervaRomList
import com.santiifm.milou.ui.screens.home.components.MinervaConsoleFilterButton
import com.santiifm.milou.ui.screens.home.components.SearchSection
import kotlinx.coroutines.launch
import com.santiifm.milou.data.service.MinervaArchiveService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val results by viewModel.results.collectAsState()
    val hasMoreResults by viewModel.hasMoreResults.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val selectedConsoles by viewModel.selectedConsoles.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val consoles by viewModel.consoles.collectAsState()
    val minervaResults by viewModel.minervaResults.collectAsState()
    val minervaLoading by viewModel.minervaLoading.collectAsState()
    val minervaError by viewModel.minervaError.collectAsState()
    val minervaDownloadPreparing by viewModel.minervaDownloadPreparing.collectAsState()
    val minervaHasMore by viewModel.minervaHasMore.collectAsState()
    val selectedMinervaRom by viewModel.selectedMinervaRom.collectAsState()
    val gameSynopsis by viewModel.gameSynopsis.collectAsState()
    val synopsisLoading by viewModel.synopsisLoading.collectAsState()
    val synopsisError by viewModel.synopsisError.collectAsState()
    var isMinervaMode by remember { mutableStateOf(true) }
    var initialConsoleChosen by remember { mutableStateOf(false) }
    var isGridView by remember { mutableStateOf(true) }

    LaunchedEffect(consoles) {
        if (!initialConsoleChosen && consoles.isNotEmpty()) {
            val initialConsole = consoles.firstOrNull {
                it.id == "nintendo_gamecube" &&
                    MinervaArchiveService.consoleFiltersFor(it.id).isNotEmpty()
            } ?: consoles.firstOrNull {
                MinervaArchiveService.consoleFiltersFor(it.id).isNotEmpty()
            }
            if (initialConsole != null) {
                initialConsoleChosen = true
                viewModel.toggleConsoleFilter(initialConsole.id)
            }
        }
    }

    LaunchedEffect(isMinervaMode, searchQuery, selectedConsoles, consoles) {
        if (isMinervaMode) viewModel.searchMinerva()
    }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarJob = remember { mutableStateOf<Job?>(null) }
    val context = LocalContext.current

    val getConsoleName = remember {
        { consoleId: String ->
            viewModel.getConsoleName(consoleId)
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.padding(bottom = 70.dp)
            )
        },
        contentWindowInsets = WindowInsets(0)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Image(
                painter = painterResource(R.drawable.milou),
                contentDescription = null,
                modifier = Modifier
                    .size(200.dp)
                    .align(Alignment.Center),
                colorFilter = ColorFilter.tint(
                    Color.Gray.copy(alpha = 0.1f)
                )
            )

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        "DISCOVER",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Find your next game",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMinervaMode) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.primary
                        ) {
                            TextButton(onClick = { isMinervaMode = false }) {
                                Text(
                                    "My Library",
                                    color = if (!isMinervaMode) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.padding(start = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMinervaMode) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            TextButton(onClick = { isMinervaMode = true }) {
                                Text(
                                    "Game Store",
                                    color = if (isMinervaMode) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                SearchSection(viewModel = viewModel, modifier = Modifier)

                if (isMinervaMode) {
                    MinervaConsoleFilterButton(
                        consoles = consoles,
                        selectedConsoleId = consoles.firstOrNull { it.id in selectedConsoles }?.id,
                        onSelectConsole = { consoleId ->
                            viewModel.clearConsoleFilters()
                            viewModel.toggleConsoleFilter(consoleId)
                        },
                        onClearSelection = { viewModel.clearConsoleFilters() }
                    )
                }

                if (isMinervaMode) {
                    val selectedConsole = consoles.firstOrNull { it.id in selectedConsoles }
                    MinervaRomList(
                        roms = minervaResults,
                        consoleId = selectedConsole?.id.orEmpty(),
                        consoleName = selectedConsole?.name ?: "Select one system",
                        loading = minervaLoading,
                        error = minervaError,
                        hasMore = minervaHasMore,
                        onRomClick = { rom ->
                            if (selectedConsole != null) viewModel.openMinervaDetails(rom)
                        },
                        onLoadMore = { scope.launch { viewModel.searchMinerva(reset = false) } }
                    )
                } else {
                RomList(
                    library = results,
                    getConsoleName = getConsoleName,
                    isGridView = isGridView,
                    onToggleView = { isGridView = !isGridView },
                    onFileClick = { fileWithTags ->
                        scope.launch { viewModel.startDownload(fileWithTags, context) }
                        snackbarJob.value?.cancel()
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarJob.value = scope.launch {
                            snackbarHostState.showSnackbar(
                                message = "Download of \"${fileWithTags.file.name}\" has been started",
                                duration = androidx.compose.material3.SnackbarDuration.Short
                            )
                        }
                    },
                    hasMoreResults = hasMoreResults,
                    isLoadingMore = isLoadingMore,
                    onLoadMore = {
                        scope.launch {
                            viewModel.loadMore()
                        }
                    }
                )
                }
            }
            if (selectedMinervaRom != null) {
                val rom = selectedMinervaRom!!
                AlertDialog(
                    onDismissRequest = { viewModel.closeMinervaDetails() },
                    title = { Text(rom.title) },
                    text = {
                        Column {
                            CoverArtImage(
                                consoleId = consoles.firstOrNull { it.id in selectedConsoles }?.id.orEmpty(),
                                gameName = rom.fileName,
                                height = 180
                            )
                            Text("NTSC-U", modifier = Modifier.padding(vertical = 6.dp))
                            if (synopsisLoading) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                    Text("Looking up online synopsis…", modifier = Modifier.padding(start = 8.dp))
                                }
                            } else if (gameSynopsis != null) {
                                Text(gameSynopsis!!.description, style = MaterialTheme.typography.bodyMedium)
                                Text("Source: Wikipedia", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp))
                            } else if (synopsisError != null) {
                                Text(synopsisError!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (minervaDownloadPreparing) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                                Text(
                                    "Fetching the collection torrent metadata. This can take a little while…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (minervaError != null) {
                                Text(minervaError!!, color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !minervaDownloadPreparing,
                            onClick = {
                                // Leave the details dialog immediately. The PREPARING row is
                                // inserted before the potentially slow torrent metadata lookup.
                                viewModel.closeMinervaDetails()
                                navController.navigate(NavRoutes.Downloads.route) {
                                    launchSingleTop = true
                                }
                                scope.launch {
                                    viewModel.startMinervaDownload(rom, context)
                                }
                            }
                        ) {
                            if (minervaDownloadPreparing) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Preparing…", modifier = Modifier.padding(start = 8.dp))
                                }
                            } else Text("Download")
                        }
                    },
                    dismissButton = { TextButton(onClick = { viewModel.closeMinervaDetails() }) { Text("Close") } }
                )
            }
        }
    }
}