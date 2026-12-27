package com.santiifm.milou.ui.screens.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.santiifm.milou.data.model.DownloadableFileWithTags
import com.santiifm.milou.ui.theme.WarmOrange
import com.santiifm.milou.util.CoverArtUrl

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"

    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var size = bytes.toDouble()
    var unitIndex = 0

    while (size >= 1024 && unitIndex < units.size - 1) {
        size /= 1024
        unitIndex++
    }

    return if (unitIndex == 0) {
        "${size.toInt()} ${units[unitIndex]}"
    } else {
        String.format("%.1f %s", size, units[unitIndex])
    }
}

private fun cleanGameName(name: String): String {
    return name.trim().replace(Regex("""\.[A-Za-z0-9]{1,4}$"""), "").trim()
}

@Composable
fun RomList(
    library: List<DownloadableFileWithTags>,
    getConsoleName: (String) -> String = { it },
    viewMode: String = "Covers",
    onViewModeChange: (String) -> Unit = {},
    onFileClick: (DownloadableFileWithTags) -> Unit = {},
    hasMoreResults: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {}
) {
    when (viewMode) {
        "Covers" -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 132.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ViewModeHeader(viewMode, onViewModeChange)
                }
                items(items = library, key = { it.file.id }) { item ->
                    RomCard(item, getConsoleName(item.file.consoleId), true, { onFileClick(item) })
                }
                if (hasMoreResults) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LoadMoreFooter(isLoadingMore, onLoadMore)
                    }
                }
            }
        }
        "Wide" -> {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item { ViewModeHeader(viewMode, onViewModeChange) }
                items(items = library, key = { it.file.id }) { item ->
                    RomWideCard(
                        item = item,
                        consoleName = getConsoleName(item.file.consoleId),
                        onClick = { onFileClick(item) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
                if (hasMoreResults) {
                    item { LoadMoreFooter(isLoadingMore, onLoadMore) }
                }
            }
        }
        "Cover Flow" -> {
            Column(modifier = Modifier.fillMaxSize()) {
                ViewModeHeader(viewMode, onViewModeChange)
                Text(
                    "${library.size} GAMES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(items = library, key = { it.file.id }) { item ->
                        RomCard(
                            item = item,
                            consoleName = getConsoleName(item.file.consoleId),
                            isGridView = true,
                            onClick = { onFileClick(item) },
                            modifier = Modifier.size(width = 190.dp, height = 310.dp)
                        )
                    }
                }
                if (hasMoreResults) LoadMoreFooter(isLoadingMore, onLoadMore)
            }
        }
        else -> {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item { ViewModeHeader("List", onViewModeChange) }
                items(items = library, key = { it.file.id }) { item ->
                    RomCard(
                        item = item,
                        consoleName = getConsoleName(item.file.consoleId),
                        isGridView = false,
                        onClick = { onFileClick(item) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
                if (hasMoreResults) {
                    item { LoadMoreFooter(isLoadingMore, onLoadMore) }
                }
            }
        }
    }
}

@Composable
private fun ViewModeHeader(viewMode: String, onViewModeChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("Covers", "Wide", "List", "Cover Flow").forEach { mode ->
            androidx.compose.material3.FilterChip(
                selected = viewMode == mode,
                onClick = { onViewModeChange(mode) },
                label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}

@Composable
private fun RomWideCard(
    item: DownloadableFileWithTags,
    consoleName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val game = item.file
    val title = cleanGameName(game.name)
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoverArt(
                title = title,
                imageUrl = CoverArtUrl.forGame(game.consoleId, game.name),
                modifier = Modifier.size(width = 112.dp, height = 78.dp)
            )
            Column(
                modifier = Modifier.weight(1f).padding(start = 14.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    consoleName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (game.fileSize > 0) {
                    Text(
                        formatFileSize(game.fileSize),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RomCard(
    item: DownloadableFileWithTags,
    consoleName: String,
    isGridView: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val game = item.file
    val title = cleanGameName(game.name)
    val coverUrl = CoverArtUrl.forGame(game.consoleId, game.name)

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    ) {
        if (isGridView) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CoverArt(
                    title = title,
                    imageUrl = coverUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp)
                )
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        minLines = 2
                    )
                    Text(
                        text = consoleName.replace("\n", " "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    if (game.fileSize > 0) {
                        Text(
                            text = formatFileSize(game.fileSize),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    title = title,
                    imageUrl = coverUrl,
                    modifier = Modifier.size(width = 76.dp, height = 104.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = consoleName,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    if (game.fileSize > 0) {
                        Text(
                            text = formatFileSize(game.fileSize),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    GameTags(item)
                }
            }
        }
    }
}

@Composable
private fun CoverArt(title: String, imageUrl: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "NO COVER ART",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "$title cover art",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun GameTags(item: DownloadableFileWithTags) {
    val tags = buildList {
        addAll(item.tags)
        if (item.file.fileExtension.isNotEmpty()) add(item.file.fileExtension.uppercase())
    }.take(5)

    if (tags.isNotEmpty()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tags.forEach { tag ->
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .background(WarmOrange.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun LoadMoreFooter(isLoadingMore: Boolean, onLoadMore: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isLoadingMore) {
            CircularProgressIndicator()
        } else {
            Button(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                Text("Load 100 More")
            }
        }
    }
}
