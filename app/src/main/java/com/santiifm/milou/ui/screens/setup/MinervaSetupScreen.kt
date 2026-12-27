package com.santiifm.milou.ui.screens.setup

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.santiifm.milou.ui.components.*

@Composable
fun MinervaSetupScreen(viewModel: MinervaSetupViewModel) {
    val state by viewModel.progress.collectAsState()
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.background(Brush.linearGradient(listOf(Color(0xFF283A48), Ink, Color(0xFF251B24))))
            .safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 500.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Brand()
                Text("Preparing your collection", style = MaterialTheme.typography.headlineSmall)
                Text(state.current, color = Peach)
                LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth())
                Text("${state.percent}%   ·   ${state.loadedGames} games loaded this session")
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StoreButton("Browse now", Mint, action = viewModel::browseNow)
                    if (state.error != null) StoreButton("Try again", action = viewModel::retry)
                }
            }
        }
    }
}
