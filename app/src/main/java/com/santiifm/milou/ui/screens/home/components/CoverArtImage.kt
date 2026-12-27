package com.santiifm.milou.ui.screens.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.santiifm.milou.util.CoverArtUrl

@Composable
fun CoverArtImage(
    consoleId: String,
    gameName: String,
    modifier: Modifier = Modifier,
    height: Int = 154
) {
    val urls = remember(consoleId, gameName) { CoverArtUrl.candidates(consoleId, gameName) }
    var candidateIndex by remember(consoleId, gameName) { mutableIntStateOf(0) }
    if (urls.isEmpty() || candidateIndex >= urls.size) {
        Box(modifier = modifier.fillMaxWidth().height(height.dp), contentAlignment = Alignment.Center) {
            Text("Cover unavailable", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        AsyncImage(
            model = urls[candidateIndex],
            contentDescription = "$gameName cover art",
            modifier = modifier.fillMaxWidth().height(height.dp),
            onError = { if (candidateIndex + 1 < urls.size) candidateIndex++ }
        )
    }
}
