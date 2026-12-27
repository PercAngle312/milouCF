package com.santiifm.milou.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.navigation.NavController
import com.santiifm.milou.R
import com.santiifm.milou.ui.navigation.NavRoutes
import com.santiifm.milou.ui.screens.home.HomeViewModel

val Ink = Color(0xFF101521)
val Mint = Color(0xFF40EBDC)
val Panel = Color(0xEE131B2B)
val Peach = Color(0xFFF3B38F)
val Tile = RoundedCornerShape(6.dp)

fun NavController.openStore(route: NavRoutes) {
    if (currentDestination?.route == route.route) return
    navigate(route.route) {
        popUpTo(NavRoutes.Home.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun Modifier.storeClick(label: String, active: Boolean = false, onFocus: () -> Unit = {}, click: () -> Unit): Modifier {
    var focused by remember { mutableStateOf(false) }
    return this.onFocusChanged {
        focused = it.isFocused
        if (it.isFocused) onFocus()
    }.then(if (focused || active) Modifier.border(2.dp, if (focused) Mint else Color.White, Tile) else Modifier)
        .clip(Tile).semantics { contentDescription = label }
        .clickable(role = Role.Button, onClick = click)
}

@Composable
fun StoreButton(text: String, color: Color = Panel, selected: Boolean = false, action: () -> Unit) {
    val light = selected || color == Mint || color == Peach
    Box(Modifier.storeClick(text, click = action).background(if (selected) Color.White else color)
        .heightIn(min = 32.dp).padding(horizontal = 11.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (light) Ink else Color.White, fontSize = 12.sp, lineHeight = 15.sp,
            fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_gamepad), null, Modifier.size(24.dp), tint = Mint)
        Spacer(Modifier.width(5.dp))
        Text(buildAnnotatedString {
            append("Milou")
            withStyle(SpanStyle(color = Mint)) { append("CF") }
        }, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp)
    }
}

@Composable
fun StoreHeader(nav: NavController, route: String, vm: HomeViewModel) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 630.dp
        val inset = (maxWidth * .039f).coerceIn(12.dp, 52.dp)
        Row(Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (!compact) Brand()
            Box(Modifier.weight(1f), contentAlignment = if (compact) Alignment.CenterStart else Alignment.Center) {
                Row(Modifier.clip(Tile).background(Panel).horizontalScroll(rememberScrollState()).padding(2.dp)) {
                    NavRoutes.storeTabs.filterNot { it == NavRoutes.Downloads }.forEach { tab ->
                        StoreButton(tab.label, Color.Transparent, tab.route == route) { nav.openStore(tab) }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            if (!compact) {
                StoreButton("Downloads", Mint, route == NavRoutes.Downloads.route) { nav.openStore(NavRoutes.Downloads) }
            } else {
                Icon(painterResource(R.drawable.ic_arrow_down), "Downloads", Modifier.size(34.dp)
                    .storeClick("Downloads", route == NavRoutes.Downloads.route) { nav.openStore(NavRoutes.Downloads) }
                    .background(Mint).padding(7.dp), tint = Ink)
            }
            Spacer(Modifier.width(6.dp))
            Icon(painterResource(R.drawable.ic_search), "Search", Modifier.size(34.dp).storeClick("Search games") {
                vm.focusSearch.value = true
                nav.openStore(NavRoutes.Catalog)
            }.background(Panel).padding(8.dp), tint = Color.White)
        }
    }
}

@Composable
fun InfoStrip(nav: NavController, vm: HomeViewModel) {
    val system by vm.system.collectAsState()
    val games by vm.minervaResults.collectAsState()
    val consoles by vm.consoles.collectAsState()
    val count = consoles.count { it.id in com.santiifm.milou.ui.screens.home.systemOrder }
    BoxWithConstraints(Modifier.fillMaxWidth().background(Color(0xFF191B26))) {
        val availableWidth = maxWidth
        Row(Modifier.fillMaxWidth().padding(horizontal = (maxWidth * .039f).coerceIn(12.dp, 52.dp)),
            verticalAlignment = Alignment.CenterVertically) {
            Text("●", color = Mint, fontSize = 9.sp)
            Text(if (availableWidth >= 550.dp && games.isNotEmpty()) "  NTSC-U   /   ${games.size} games   /   ${systemLabel(system)}"
                else if (availableWidth >= 550.dp) "  NTSC-U collection    /    $count systems"
                else "  MilouCF    /    NTSC-U", Modifier.weight(1f), maxLines = 1,
                overflow = TextOverflow.Ellipsis, color = Color(0xFFDBDFE8), fontSize = 10.sp, lineHeight = 13.sp)
            if (availableWidth >= 600.dp) Text("L1    Switch tabs    R1     ", color = Color(0xFFB4BBCB), fontSize = 10.sp)
            listOf(NavRoutes.Sources, NavRoutes.Contact).forEach {
                Text(it.label, Modifier.storeClick(it.label) { nav.openStore(it) }.padding(horizontal = 7.dp, vertical = 5.dp),
                    fontSize = 10.sp, lineHeight = 13.sp, color = Color.White)
            }
        }
    }
}

fun systemLabel(id: String) = when (id) {
    "nintendo_gamecube" -> "GameCube"
    "nintendo_nintendo_64" -> "Nintendo 64"
    "nintendo_nintendo_entertainment_system" -> "NES"
    "nintendo_super_nintendo_entertainment_system" -> "SNES"
    "nintendo_gameboy_advance" -> "Game Boy Advance"
    "nintendo_gameboy" -> "Game Boy"
    "nintendo_gameboy_color" -> "Game Boy Color"
    "nintendo_nintendo_ds" -> "Nintendo DS"
    "nintendo_nintendo_3ds" -> "Nintendo 3DS"
    "sony_playstation" -> "PlayStation"
    "sony_playstation_2" -> "PlayStation 2"
    "sony_playstation_portable" -> "PSP"
    "sega_master_system" -> "Master System"
    "sega_genesis" -> "Genesis"
    "sega_dreamcast" -> "Dreamcast"
    "sega_cd" -> "Sega CD"
    "" -> "All systems"
    else -> id.substringAfter('_').replace('_', ' ')
}
