package com.santiifm.milou.ui.screens.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.santiifm.milou.data.service.MinervaRom
import com.santiifm.milou.ui.components.*
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.ui.screens.home.components.CoverArtImage
import kotlinx.coroutines.delay

@Composable
fun StoreHomeScreen(nav: NavController, vm: HomeViewModel) {
    val consoles by vm.consoles.collectAsState()
    val systems = remember(consoles) { systemOrder.filter { id -> consoles.any { it.id == id } } }
    val shelves by vm.shelves.collectAsState()
    var focusId by rememberSaveable { mutableStateOf("") }
    var focusPath by rememberSaveable { mutableStateOf("") }
    val firstId = systems.firstOrNull { shelves[it]?.games?.isNotEmpty() == true }
        ?: systems.firstOrNull().orEmpty()
    val primary = shelves[firstId]?.games.orEmpty()
    val focused = shelves[focusId]?.games?.firstOrNull { it.archivePath == focusPath }
    val featured = focused ?: primary.firstOrNull { bannerId(it.title) == 213610 } ?: primary.firstOrNull()
    val id = if (focused != null) focusId else firstId
    fun all(system: String) {
        if (system.isNotBlank()) vm.selectSystem(system)
        nav.openStore(NavRoutes.Catalog)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val inset = (maxWidth * .039f).coerceIn(12.dp, 52.dp)
        val gap = (maxWidth * .009f).coerceIn(6.dp, 14.dp)
        val count = when {
            maxWidth < 480.dp -> 5
            maxWidth < 590.dp -> 7
            maxWidth < maxHeight * 1.48f -> 8
            else -> 10
        }
        val width = ((maxWidth - inset * 2 - gap * (count - 1)) / count).coerceIn(54.dp, 148.dp)
        val height = width * 1.5f
        val hero = (maxHeight * .535f).coerceIn(206.dp, 420.dp)
        val state = rememberLazyListState()
        val atTop by remember { derivedStateOf { state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset < 12 } }
        LazyColumn(Modifier.fillMaxSize().testTag("console-list"), state = state, contentPadding = PaddingValues(bottom = 40.dp)) {
            item(key = "spotlight") {
                Spotlight(vm, featured, id, hero, inset, { all(id) })
            }
            items(systems, key = { it }) { system ->
                val shelf = shelves[system]
                LaunchedEffect(system) { vm.loadShelf(system) }
                Column(Modifier.fillMaxWidth().padding(bottom = gap)) {
                    Text(systemLabel(system) + "   ·   Popular picks", Modifier.padding(horizontal = inset, vertical = 5.dp),
                        fontWeight = FontWeight.Bold, fontSize = (width.value * .18f).coerceIn(13f, 21f).sp,
                        color = Color.White, maxLines = 1)
                    LazyRow(modifier = Modifier.testTag("shelf-$system"), contentPadding = PaddingValues(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        if (shelf == null) {
                            items(count) { Box(Modifier.size(width, height).background(Panel, Tile)) }
                        } else if (shelf.games.isEmpty()) {
                            item {
                                Column(Modifier.heightIn(min = height), verticalArrangement = Arrangement.Center) {
                                    Text(shelf.error ?: "No matching games", style = MaterialTheme.typography.bodySmall)
                                    StoreButton("Retry") { vm.loadShelf(system, retry = true) }
                                }
                            }
                        } else {
                            items(shelf.games, key = { it.archivePath }) { game ->
                                val isFeatured = id == system && featured?.archivePath == game.archivePath
                                Box(Modifier.size(width, height).storeClick(game.title, isFeatured, onFocus = {
                                    focusId = system
                                    focusPath = game.archivePath
                                }) { vm.openMinervaDetails(game, system) }) {
                                    CoverArtImage(system, game.fileName, Modifier.fillMaxSize())
                                }
                            }
                        }
                        item(key = "all-$system") {
                            Column(Modifier.size(width, height).storeClick("View all ${systemLabel(system)} games") { all(system) }
                                .background(Brush.verticalGradient(listOf(Color(0xFF243848), Ink))),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text("→", color = Mint, fontSize = 23.sp)
                                Text("View all", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
            if (systems.isEmpty()) item {
                Box(Modifier.padding(horizontal = inset)) {
                    StoreButton("Manage sources", Mint) { nav.openStore(NavRoutes.Sources) }
                }
            }
        }
        Box(Modifier.fillMaxWidth().background(if (atTop) Color.Transparent else Ink)) {
            StoreHeader(nav, NavRoutes.Home.route, vm)
        }
    }
}

@Composable
private fun Spotlight(vm: HomeViewModel, game: MinervaRom?, id: String, height: Dp, inset: Dp, browse: () -> Unit) {
    val shade = MaterialTheme.colorScheme.background
    val small = height < 263.dp
    val label = systemLabel(id)
    var summary by remember(id, game) { mutableStateOf<String?>(null) }
    LaunchedEffect(id, game) {
        if (game != null) {
            delay(450)
            try {
                summary = vm.preview(game.title, label)?.description
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) { /* Still show the catalog metadata offline. */ }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = height)
        .background(Brush.horizontalGradient(listOf(Color(0xFF422F2B), Color(0xFF495267))))) {
        if (game != null) {
            Box(Modifier.matchParentSize()) {
                CoverArtImage(id, game.fileName, Modifier.fillMaxSize(), bannerTitle = game.title)
            }
        }
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to Color(0xF22C2020), .36f to Color(0xBA241D20), .78f to Color.Transparent))
            .background(Brush.verticalGradient(0f to Color(0x770C1018), .34f to Color.Transparent,
                .72f to Color(0x260C1018), 1f to shade)))
        val narrow = maxWidth < 510.dp
        val contentWidth = maxWidth * (if (narrow) .95f else .53f)
        Column(Modifier.align(Alignment.CenterStart).width(contentWidth).padding(start = inset, top = 56.dp, bottom = 9.dp),
            verticalArrangement = Arrangement.spacedBy(if (small) 4.dp else 7.dp)) {
            Text("FEATURED GAME", fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
                fontSize = if (small) 9.sp else 11.sp, lineHeight = 13.sp, color = Peach)
            val app = game?.let { bannerId(it.title) }
            var hasLogo by remember(app) { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth().height(if (small) 41.dp else (height * .22f).coerceAtMost(85.dp)),
                contentAlignment = Alignment.CenterStart) {
                if (!hasLogo) Text(game?.title ?: "MilouCF", color = Color.White,
                    fontWeight = FontWeight.Black, letterSpacing = (-.5).sp,
                    fontSize = if (small) 19.sp else 24.sp, lineHeight = if (small) 20.sp else 25.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (app != null && game != null) key(app) {
                    AsyncImage("https://cdn.cloudflare.steamstatic.com/steam/apps/$app/logo.png", game.title,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart, onSuccess = { hasLogo = true }, onError = { hasLogo = false })
                }
            }
            Text("●   $label     /     NTSC-U" + if (summary != null) "     /     Wikipedia" else "",
                color = Color(0xFFE2D9D2), fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(summary ?: game?.let { "Explore ${it.title} and the rest of the $label collection." }
                ?: "Browse the collection by console.", maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = Color(0xFFF0EEEE), fontSize = if (small) 11.sp else 13.sp, lineHeight = if (small) 13.sp else 17.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (game != null) StoreButton("Game page", Peach) { vm.openMinervaDetails(game, id) }
                StoreButton(if (narrow) "View all" else "All games", action = browse)
            }
        }
    }
}
