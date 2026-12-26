package com.santiifm.milou.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.santiifm.milou.update.MilouUpdater
import kotlinx.coroutines.launch

@Composable
fun MilouUpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<MilouUpdater.UpdateInfo?>(null) }
    var status by remember { mutableStateOf("Check GitHub for the latest Milou release.") }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Milou updates", style = MaterialTheme.typography.titleMedium)
        Text(status, style = MaterialTheme.typography.bodyMedium)

        OutlinedButton(
            enabled = !busy,
            onClick = {
                scope.launch {
                    busy = true
                    status = "Checking for updates…"
                    update = null
                    try {
                        when (val result = MilouUpdater.checkForUpdate(context)) {
                            MilouUpdater.CheckResult.UpToDate -> status = "You're up to date."
                            is MilouUpdater.CheckResult.Available -> {
                                update = result.update
                                status = "Version ${result.update.versionName} is available."
                            }
                        }
                    } catch (error: Exception) {
                        status = error.message ?: "Couldn't check for updates."
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Please wait…" else "Check for updates")
        }

        update?.let { available ->
            Button(
                enabled = !busy,
                onClick = {
                    scope.launch {
                        busy = true
                        status = "Downloading and verifying update…"
                        try {
                            status = MilouUpdater.downloadAndInstall(context, available)
                        } catch (error: Exception) {
                            status = error.message ?: "Update installation could not be started."
                        } finally {
                            busy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Download and install update")
            }
        }
    }
}
