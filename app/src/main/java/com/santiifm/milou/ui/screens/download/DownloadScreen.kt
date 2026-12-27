package com.santiifm.milou.ui.screens.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.santiifm.milou.R
import com.santiifm.milou.data.model.DownloadStatus

@Composable
fun DownloadScreen(
    navController: NavController,
    viewModel: DownloadViewModel = hiltViewModel()
) {
    val downloads by viewModel.downloads.collectAsState()
    var selectedFilter by remember { mutableStateOf("All") }
    val activeCount = downloads.count { it.status in setOf(DownloadStatus.PREPARING, DownloadStatus.DOWNLOADING, DownloadStatus.COPYING, DownloadStatus.UNZIPPING) }
    val finishedCount = downloads.count { it.status == DownloadStatus.COMPLETED }
    val issues = downloads.size - activeCount - finishedCount
    val visibleDownloads = when (selectedFilter) {
        "Active" -> downloads.filter { it.status in setOf(DownloadStatus.PREPARING, DownloadStatus.DOWNLOADING, DownloadStatus.COPYING, DownloadStatus.UNZIPPING) }
        "Finished" -> downloads.filter { it.status == DownloadStatus.COMPLETED }
        "Issues" -> downloads.filter { it.status == DownloadStatus.FAILED || it.status == DownloadStatus.STOPPED }
        else -> downloads
    }
    val showDeleteConfirmation by viewModel.showDeleteConfirmation.collectAsState()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!isLandscape) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "YOUR DOWNLOADS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "$activeCount active  ·  $finishedCount finished",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            mapOf("All" to downloads.size, "Active" to activeCount, "Finished" to finishedCount, "Issues" to issues).forEach { (filter, count) ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text("$filter  $count") }
                )
            }
        }
        if (downloads.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Your downloads will appear here", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Choose a game from the catalog and tap Download to start.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        } else if (visibleDownloads.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Nothing in this filter", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Try another download status above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 64.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleDownloads, key = { it.fileName }) { item ->
                    DownloadItem(item = item, viewModel = viewModel)
                }
            }
        }
    }
    
    showDeleteConfirmation?.let { fileName ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteConfirmation() },
            title = {
                Text(text = stringResource(R.string.delete_download_title))
            },
            text = {
                Text(text = stringResource(R.string.delete_download_message))
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmDeleteRemoveFile(fileName) }
                ) {
                    Text(stringResource(R.string.delete_file))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.confirmDeleteKeepFile(fileName) }
                ) {
                    Text(stringResource(R.string.keep_file))
                }
            }
        )
    }
}
