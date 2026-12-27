package com.santiifm.milou.ui.screens.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import com.santiifm.milou.ui.screens.home.bannerId
import com.santiifm.milou.util.CoverArtUrl

@Composable
fun CoverArtImage(consoleId: String, gameName: String, modifier: Modifier = Modifier, height: Int = 154,
                  bannerTitle: String? = null, fit: Boolean = false) {
    val context = LocalContext.current
    val model by produceState<java.io.File?>(null, consoleId, gameName) {
        value = withContext(Dispatchers.IO) {
            com.santiifm.milou.data.service.CoverCache.file(context, consoleId, gameName).takeIf { it.isFile }
        }
    }
    val shade = remember(gameName) { Color.hsv((gameName.hashCode() and 0xffff) % 360f, .52f, .42f) }
    Box(modifier.fillMaxWidth().height(height.dp).background(Brush.linearGradient(listOf(shade, Color(0xFF171D2D)))),
        contentAlignment = Alignment.Center) {
        if (bannerTitle == null && model == null) {
            val title = remember(gameName) {
                gameName.substringBeforeLast('.').substringBefore(" (").replace(" - ", " ")
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(3.dp)) {
                val wordLength = title.split(" ").maxOfOrNull { it.length } ?: 1
                val size = (maxWidth.value / (wordLength.coerceAtLeast(1) * .66f)).coerceIn(8f, 12f)
                Text(title, Modifier.fillMaxWidth(), color = Color.White, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, fontSize = size.sp, lineHeight = (size + 2).sp,
                    maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        model?.let { file ->
            AsyncImage(model = file, contentDescription = gameName, modifier = Modifier.fillMaxSize(),
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop)
        }
    }
}
