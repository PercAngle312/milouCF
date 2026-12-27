package com.santiifm.milou.ui.screens.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.santiifm.milou.R
import com.santiifm.milou.ui.components.*
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.util.FileParsingUtils
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri ->
            uri?.let {
                context.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                viewModel.onDownloadDirChanged(context, it.toString())
            }
        }
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.Start,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 80.dp
            )
    ) {
        Text("Storage", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Column(Modifier.fillMaxWidth().background(Panel, Tile).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ROMs folder", color = Peach, style = MaterialTheme.typography.labelLarge)
            Text(FileParsingUtils.toUserReadablePath(uiState.downloadDirectory).ifBlank { "No folder selected" },
                style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreButton("Choose folder", Mint) { launcher.launch(null) }
                StoreButton("Console folders") { navController.openStore(NavRoutes.Sources) }
            }
        }
        val art = androidx.compose.runtime.remember { context.getSharedPreferences("minerva_catalog_cache", 0) }
        val repair = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        StoreButton(if (repair.value) "Restart to resume cover setup" else "Check missing covers on next start") {
            art.edit().remove("artVersion").apply()
            repair.value = true
        }
        Text("Downloads", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        val repoPrefs = androidx.compose.runtime.remember { context.getSharedPreferences("direct", 0) }
        val roots = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(repoPrefs.getString("roots", "").orEmpty()) }
        androidx.compose.material3.OutlinedTextField(
            value = roots.value, modifier = Modifier.fillMaxWidth(),
            label = { Text("Authorized HTTPS repositories, one per line") },
            onValueChange = {
                roots.value = it
                repoPrefs.edit().putString("roots", it).apply()
            })
        Text("Each repository serves a JSON record per game ID. Sources are tried in order.", style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.settings_concurrent_downloads, uiState.concurrentDownloads), style = MaterialTheme.typography.titleMedium)
        
        Slider(
            value = uiState.concurrentDownloads.toFloat(),
            onValueChange = { viewModel.onConcurrentDownloadsChanged(context, it.toInt()) },
            valueRange = 1f..10f,
            steps = 8,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(stringResource(R.string.settings_limit_speed, if (uiState.limitSpeed == Float.POSITIVE_INFINITY) stringResource(R.string.settings_unrestricted) else "${uiState.limitSpeed.toInt()} KB/s"), style = MaterialTheme.typography.titleMedium)
        
        val sliderValue = if (uiState.limitSpeed == Float.POSITIVE_INFINITY) 0f else uiState.limitSpeed.coerceIn(1f, 1000f)
        
        Slider(
            value = sliderValue,
            onValueChange = { sliderVal ->
                val actualSpeed = if (sliderVal == 0f) Float.POSITIVE_INFINITY else sliderVal
                viewModel.onLimitSpeedChanged(context, actualSpeed)
            },
            valueRange = 0f..1000f,
            steps = 10,
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_auto_unzip), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = uiState.autoUnzip,
                onCheckedChange = { viewModel.onAutoUnzipChanged(context, it) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_separate_by_console), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = uiState.separateByConsole,
                onCheckedChange = { viewModel.onSeparateByConsoleChanged(context, it) }
            )
        }
    }
}
