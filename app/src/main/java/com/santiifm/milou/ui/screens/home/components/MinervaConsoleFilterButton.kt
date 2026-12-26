package com.santiifm.milou.ui.screens.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.santiifm.milou.R
import com.santiifm.milou.data.local.entity.ConsoleEntity
import com.santiifm.milou.data.service.MinervaArchiveService
import com.santiifm.milou.util.ConsoleFormatter

/** Dedicated MiNERVA console picker; only systems with a supported archive filter appear. */
@Composable
fun MinervaConsoleFilterButton(
    consoles: List<ConsoleEntity>,
    selectedConsoleId: String?,
    onSelectConsole: (String) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val supportedConsoles = remember(consoles) {
        consoles.filter { MinervaArchiveService.consoleFiltersFor(it.id).isNotEmpty() }
    }

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        IconButton(onClick = { showDialog = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_filter),
                contentDescription = "Filter by downloadable console",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        TextButton(onClick = { showDialog = true }) {
            Text(
                selectedConsoleId?.let { id ->
                    supportedConsoles.firstOrNull { it.id == id }?.let {
                        ConsoleFormatter.getConsoleDisplayName(it.id)
                    }
                } ?: "Choose console"
            )
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Downloadable consoles") },
            text = {
                Column {
                    Text(
                        "Choose one system to browse its NTSC-U games.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    LazyColumn {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onClearSelection()
                                        showDialog = false
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "No console selected",
                                    color = if (selectedConsoleId == null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        items(supportedConsoles, key = { it.id }) { console ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectConsole(console.id)
                                        showDialog = false
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ConsoleFormatter.getConsoleDisplayName(console.id),
                                    color = if (selectedConsoleId == console.id) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) { Text("Done") }
            }
        )
    }
}
