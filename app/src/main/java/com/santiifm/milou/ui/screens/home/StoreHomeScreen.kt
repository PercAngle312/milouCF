package com.santiifm.milou.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.santiifm.milou.data.service.MinervaArchiveService
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.ui.screens.home.components.CoverArtImage
import com.santiifm.milou.util.ConsoleFormatter

@Composable
fun StoreHomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val consoles by viewModel.consoles.collectAsState()
    val selectedConsoles by viewModel.selectedConsoles.collectAsState()
    val games by viewModel.minervaResults.collectAsState()
    val library by viewModel.results.collectAsState()
    val loading by viewModel.minervaLoading.collectAsState()
    val catalogError by viewModel.minervaError.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val supportedConsoles = consoles.filter {
        MinervaArchiveService.consoleFiltersFor(it.id).isNotEmpty()
    }

    LaunchedEffect(consoles) {
        if (selectedConsoles.isEmpty() && supportedConsoles.isNotEmpty()) {
            val preferred = supportedConsoles.firstOrNull { it.id == "nintendo_gamecube" }
                ?: supportedConsoles.first()
            viewModel.toggleConsoleFilter(preferred.id)
            viewModel.searchMinerva()
        }
    }

    val selectedConsole = consoles.firstOrNull { it.id in selectedConsoles }
    val selectedConsoleId = selectedConsole?.id.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(
                "WELCOME BACK",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Your game store",
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Discover cover art and browse the NTSC-U collection.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { navController.navigate(NavRoutes.Catalog.route) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Browse all games")
                }
                TextButton(onClick = { navController.navigate(NavRoutes.Library.route) }) {
                    Text("My library  (${library.size})")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::setSearch,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Search NTSC-U games") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.searchMinerva() })
                )
                Button(
                    onClick = {
                        viewModel.searchMinerva()
                        navController.navigate(NavRoutes.Catalog.route)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Search")
                }
            }
        }

        if (games.isNotEmpty()) {
            val featured = games.first()
            Card(
                onClick = {
                    viewModel.openMinervaDetails(featured)
                    navController.navigate(NavRoutes.Catalog.route)
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(22.dp))
                ) {
                    CoverArtImage(consoleId = selectedConsoleId, gameName = featured.fileName, height = 270)
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.94f)
                                )
                            )
                        )
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)
                    ) {
                        Text(
                            "FEATURED FROM THE COLLECTION",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            featured.title,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 5.dp)
                        )
                        Text(
                            "OPEN CATALOG  ›",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        } else if (loading) {
            Box(
                modifier = Modifier.fillMaxWidth().height(220.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
        } else if (catalogError != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Store catalog unavailable",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        catalogError ?: "The NTSC-U catalog could not be loaded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                    Button(
                        onClick = { viewModel.searchMinerva() },
                        modifier = Modifier.padding(top = 10.dp)
                    ) {
                        Text("Try again")
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
            Text(
                "BROWSE BY SYSTEM",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(supportedConsoles, key = { it.id }) { console ->
                    Card(
                        onClick = {
                            viewModel.clearConsoleFilters()
                            viewModel.toggleConsoleFilter(console.id)
                            navController.navigate(NavRoutes.Catalog.route)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                ConsoleFormatter.getConsoleDisplayName(console.id),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "NTSC-U GAMES",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        if (library.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "YOUR LIBRARY",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${library.size} games on this device",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { navController.navigate(NavRoutes.Library.route) }) {
                        Text("SEE ALL")
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(library.take(10), key = { it.file.id }) { localGame ->
                        Card(
                            onClick = { navController.navigate(NavRoutes.Library.route) },
                            modifier = Modifier.width(150.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column {
                                CoverArtImage(
                                    consoleId = localGame.file.consoleId,
                                    gameName = localGame.file.name,
                                    height = 174
                                )
                                Text(
                                    localGame.file.name.substringBeforeLast("."),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (games.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                Text(
                    "EXPLORE THE COLLECTION",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(games.take(10), key = { it.id.ifBlank { it.archivePath } }) { game ->
                        Card(
                            onClick = {
                                viewModel.openMinervaDetails(game)
                                navController.navigate(NavRoutes.Catalog.route)
                            },
                            modifier = Modifier.width(170.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Column {
                                CoverArtImage(
                                    consoleId = selectedConsoleId,
                                    gameName = game.fileName,
                                    height = 170
                                )
                                Text(
                                    game.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
