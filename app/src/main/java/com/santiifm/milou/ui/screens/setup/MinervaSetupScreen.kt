package com.santiifm.milou.ui.screens.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MinervaSetupScreen(viewModel: MinervaSetupViewModel) {
    val state by viewModel.progress.collectAsState()
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("MILOU", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(18.dp))
            Text("Preparing your game library", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            Text(state.current, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(22.dp))
            if (state.error == null) {
                LinearProgressIndicator(
                    progress = { state.percent / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("${state.percent}%", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("${state.loadedGames} games indexed", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(20.dp))
                CircularProgressIndicator()
            } else {
                Text(state.error!!, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(16.dp))
                Button(onClick = viewModel::retry) { Text("Try again") }
            }
        }
    }
}
