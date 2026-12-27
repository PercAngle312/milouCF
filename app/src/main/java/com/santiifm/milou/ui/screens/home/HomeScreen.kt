package com.santiifm.milou.ui.screens.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.santiifm.milou.data.model.DownloadableFileWithTags
import com.santiifm.milou.ui.components.*
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.ui.screens.home.components.*
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(nav: NavController, showMinervaCatalog: Boolean, viewModel: HomeViewModel) {
    Column(Modifier.fillMaxSize()) {
        if (showMinervaCatalog) MinervaRomList(viewModel) else Library(nav, viewModel)
    }
}

@Composable
private fun Library(nav: NavController, vm: HomeViewModel) {
    var sources by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf<GameTile?>(null) }
    var source by remember { mutableStateOf<DownloadableFileWithTags?>(null) }
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StoreButton("On device", selected = !sources) { sources = false }
        StoreButton("Source listings", selected = sources) { sources = true }
        if (!sources) StoreButton("Refresh") { vm.rescan() }
        else StoreButton("Manage") { nav.openStore(NavRoutes.Sources) }
        if (!sources) StoreButton("Download free µCity · GBC") {
            vm.downloadCity()
            nav.openStore(NavRoutes.Downloads)
        }
    }
    if (sources) {
        val results by vm.results.collectAsState()
        val hasMore by vm.hasMoreResults.collectAsState()
        val loading by vm.isLoadingMore.collectAsState()
        SearchSection(vm)
        val entries = remember(results) {
            results.distinctBy { it.file.id }.map { item ->
                val file = item.file
                GameTile(file.id.toString(), file.consoleId, file.name, file.fileName) { source = item }
            }
        }
        RomList(entries, entries.firstOrNull()?.id.orEmpty(), hasMore, loading) { scope.launch { vm.loadMore() } }
    } else {
        val device by vm.device.collectAsState()
        LaunchedEffect(Unit) { vm.rescan() }
        if (device.games.isEmpty()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                Text("On device", style = MaterialTheme.typography.headlineSmall)
                Text(device.warning ?: "No games found in the selected ROMs folder or its console folders.")
                StoreButton("Folder settings", Mint) { nav.openStore(NavRoutes.Settings) }
            }
        } else {
            device.warning?.let { Text(it, Modifier.padding(horizontal = 16.dp), color = Peach) }
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true, placeholder = { Text("Search by game or system") })
            val entries = remember(query, device) {
                device.games.filter { it.file.contains(query, true) || systemLabel(it.system).contains(query, true) }
                    .map { game ->
                        val title = game.file.substringBeforeLast('.').substringBefore(" (")
                        GameTile(game.uri.toString(), game.system, title, game.file, true) {
                            selected = GameTile(game.uri.toString(), game.system, title, game.file, true) {}
                        }
                    }
            }
            RomList(entries, query)
        }
    }
    val local = selected
    val remote = source
    if (local != null || remote != null) {
        val file = remote?.file
        val system = local?.system ?: file!!.consoleId
        val title = local?.title ?: file!!.name
        val name = local?.file ?: file!!.fileName
        var summary by remember(name) { mutableStateOf<String?>(null) }
        LaunchedEffect(name) {
            try { summary = vm.preview(title, systemLabel(system))?.description }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: Exception) { /* File details are available offline. */ }
        }
        fun close() { selected = null; source = null }
        DetailPanel(title, system, name, summary ?: name, ::close) {
            if (remote != null) StoreButton("Download", Mint) {
                vm.queueSource(remote)
                close()
                nav.openStore(NavRoutes.Downloads)
            }
        }
    }
}

@Composable
fun GameDetails(nav: NavController, vm: HomeViewModel) {
    val selected by vm.selectedMinervaRom.collectAsState()
    val game = selected ?: return
    val summary by vm.gameSynopsis.collectAsState()
    val error by vm.synopsisError.collectAsState()
    val preparing by vm.minervaDownloadPreparing.collectAsState()
    val downloads by vm.transfers.collectAsState()
    val active = downloads.any { it.fileName == game.fileName && it.status.name in
        setOf("PREPARING", "DOWNLOADING", "UNZIPPING", "COPYING") }
    DetailPanel(game.title, vm.detailSystem, game.fileName,
        game.metadata.orEmpty().let { if (it.isBlank()) "" else "$it\n\n" } + (summary?.let { it.description + "\n\nWikipedia  ·  " + it.title } ?: error ?: "Loading synopsis…"),
        vm::closeMinervaDetails) {
        if (preparing && !active) Text("Preparing another game…", color = Peach, fontSize = 12.sp)
        else StoreButton(if (active) "View download" else "Download", Mint) {
            if (!active) vm.queueGame(game)
            vm.closeMinervaDetails()
            nav.openStore(NavRoutes.Downloads)
        }
    }
}

@Composable
private fun DetailPanel(title: String, system: String, name: String, synopsis: String,
                        close: () -> Unit, action: @Composable RowScope.() -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(.9f).widthIn(max = 840.dp).fillMaxHeight(.86f), shape = Tile, color = Ink) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (LocalConfiguration.current.screenWidthDp > 510) {
                    CoverArtImage(system, name, Modifier.fillMaxHeight().weight(.34f).clip(Tile), fit = true)
                }
                Column(Modifier.weight(.66f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(if (system.isBlank()) "On device" else systemLabel(system), color = Peach, fontWeight = FontWeight.Bold)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(synopsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        action()
                        StoreButton("Close", action = close)
                    }
                }
            }
        }
    }
}
