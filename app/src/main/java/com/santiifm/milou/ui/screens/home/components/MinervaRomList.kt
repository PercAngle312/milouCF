package com.santiifm.milou.ui.screens.home.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.santiifm.milou.ui.components.*
import com.santiifm.milou.ui.screens.home.*

@Composable
fun MinervaRomList(vm: HomeViewModel) {
    val id by vm.system.collectAsState()
    val consoles by vm.consoles.collectAsState()
    val query by vm.catalogQuery.collectAsState()
    val games by vm.minervaResults.collectAsState()
    val loading by vm.minervaLoading.collectAsState()
    val error by vm.minervaError.collectAsState()
    val device by vm.device.collectAsState()
    val request by vm.focusSearch.collectAsState()
    val requester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    var popular by rememberSaveable { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        if (id.isNotEmpty() && games.isEmpty() && !loading && error == null) vm.selectSystem(id)
    }
    LaunchedEffect(request) {
        if (request) {
            requester.requestFocus()
            vm.focusSearch.value = false
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            StoreButton(systemLabel(id) + "  ▾") { picker = true }
            DropdownMenu(expanded = picker, onDismissRequest = { picker = false }) {
                systemOrder.filter { key -> consoles.any { it.id == key } }.forEach { system ->
                    DropdownMenuItem(text = { Text(systemLabel(system)) }, onClick = {
                        vm.selectSystem(system)
                        picker = false
                    })
                }
            }
        }
        OutlinedTextField(query, { vm.catalogQuery.value = it }, modifier = Modifier.weight(1f).focusRequester(requester),
            singleLine = true, placeholder = { Text("Search games", maxLines = 1) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            trailingIcon = if (query.isEmpty()) null else ({ IconButton(onClick = { vm.catalogQuery.value = "" }) { Text("×") } }))
        StoreButton(if (popular) "Popular" else "A–Z") { popular = !popular }
    }
    if (loading || id.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (loading) CircularProgressIndicator() else Text("Choose a supported system in Sources.")
        }
    } else if (error != null || games.isEmpty()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(error ?: "No games found for ${systemLabel(id)}.")
            StoreButton("Retry", Mint) { vm.selectSystem(id) }
        }
    } else {
        val ordered = remember(games, id, popular) {
            if (popular) (popularGames(id, games) + games).distinctBy { it.archivePath } else games
        }
        val installed = remember(device, id) {
            device.games.filter { it.system == id }.map { titleKey(it.file.substringBefore(" (").substringBeforeLast('.',
                it.file.substringBefore(" ("))) }.toSet()
        }
        val entries = remember(ordered, query, installed, id) {
            ordered.filter { it.title.contains(query.trim(), ignoreCase = true) }.map { rom ->
                GameTile(rom.archivePath, id, rom.title, rom.fileName, titleKey(rom.title) in installed) {
                    vm.openMinervaDetails(rom, id)
                }
            }
        }
        RomList(entries, "$id/$query/$popular")
    }
}
