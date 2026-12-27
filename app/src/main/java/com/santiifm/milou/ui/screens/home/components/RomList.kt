package com.santiifm.milou.ui.screens.home.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.santiifm.milou.ui.components.*
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

data class GameTile(val id: String, val system: String, val title: String, val file: String,
                    val local: Boolean = false, val open: () -> Unit)

@Composable
fun RomList(games: List<GameTile>, reset: String, hasMore: Boolean = false,
            loading: Boolean = false, more: () -> Unit = {}) {
    var mode by rememberSaveable { mutableStateOf("Covers") }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("Covers", "List", "Wide", "Cover Flow").forEach { option ->
            StoreButton(option, selected = mode == option) { mode = option }
        }
        Text("   ${games.size}${if (hasMore) "+" else ""} games", color = Mint, style = MaterialTheme.typography.labelMedium)
    }
    key(reset, mode) {
        if (games.isEmpty() && !hasMore) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No matching games") }
        } else if (mode == "Cover Flow") {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val w = (maxHeight * .58f).coerceAtMost(maxWidth * .63f).coerceAtLeast(60.dp)
                val state = rememberPagerState { games.size + if (hasMore) 1 else 0 }
                val scope = rememberCoroutineScope()
                HorizontalPager(state, Modifier.fillMaxSize(), pageSize = PageSize.Fixed(w),
                    contentPadding = PaddingValues(horizontal = ((maxWidth - w) / 2).coerceAtLeast(0.dp)),
                    pageSpacing = 10.dp) { index ->
                    val game = games.getOrNull(index)
                    if (game == null) {
                        if (!loading) StoreButton("Load more", Mint, action = more) else CircularProgressIndicator()
                    } else {
                        Column(Modifier.fillMaxSize().graphicsLayer {
                            val distance = ((state.currentPage - index) + state.currentPageOffsetFraction).coerceIn(-1f, 1f)
                            scaleX = 1f - distance.absoluteValue * .16f
                            scaleY = scaleX
                            rotationY = distance * 20f
                            alpha = 1f - distance.absoluteValue * .38f
                        }.storeClick(game.title, state.currentPage == index, onFocus = {
                            scope.launch { state.animateScrollToPage(index) }
                        }, click = game.open).background(Panel)) {
                            CoverArtImage(game.system, game.file, Modifier.weight(1f).fillMaxWidth(), fit = true)
                            Caption(game)
                        }
                    }
                }
            }
        } else {
            val list = mode == "List"
            val wide = mode == "Wide"
            LazyVerticalGrid(if (list) GridCells.Fixed(1) else GridCells.Adaptive(if (wide) 245.dp else 100.dp),
                Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 5.dp, 16.dp, 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(games, key = { it.id }) { game ->
                    val tile = Modifier.fillMaxWidth().storeClick(game.title, click = game.open).background(Panel)
                    if (list) {
                        Row(tile, verticalAlignment = Alignment.CenterVertically) {
                            CoverArtImage(game.system, game.file, Modifier.size(52.dp, 66.dp))
                            Caption(game)
                        }
                    } else {
                        Column(tile) {
                            CoverArtImage(game.system, game.file, Modifier.fillMaxWidth()
                                .aspectRatio(if (wide) 2.3f else .73f), bannerTitle = if (wide) game.title else null)
                            Caption(game)
                        }
                    }
                }
                if (hasMore) item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                        if (loading) CircularProgressIndicator() else StoreButton("Load more", Mint, action = more)
                    }
                }
            }
        }
    }
}

@Composable
private fun Caption(game: GameTile) {
    Column(Modifier.padding(8.dp)) {
        Text(game.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp,
            lineHeight = 15.sp, fontWeight = FontWeight.Bold)
        Text((if (game.local) "✓  " else "") + if (game.system.isBlank()) "On device" else systemLabel(game.system),
            color = if (game.local) Mint else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, lineHeight = 14.sp)
    }
}
