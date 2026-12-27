package com.santiifm.milou.ui.screens.contact

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.santiifm.milou.R
import com.santiifm.milou.ui.components.*
import androidx.compose.foundation.*
import androidx.compose.material3.Text
import com.santiifm.milou.ui.components.ContactBlock
import com.santiifm.milou.ui.components.PresentationBlock

@Composable
fun ContactScreen(navController: NavController) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Brand()
        Text("Browse by console", style = MaterialTheme.typography.headlineSmall)
        Text("Use the D-pad to move between covers. Press A for details and B to go back. L1 and R1 change tabs.")
        Text("Popular picks are curated from well-known releases available for each system. View all opens the full NTSC-U list.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Artwork from Libretro and Steam. Game summaries from Wikipedia.",
            color = Peach, style = MaterialTheme.typography.bodySmall)
        Text("Original Milou project", style = MaterialTheme.typography.titleMedium)
        PresentationBlock(stringResource(R.string.username), stringResource(R.string.occupation))
        ContactBlock(stringResource(R.string.username), stringResource(R.string.username))
    }
}
