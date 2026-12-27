package com.santiifm.milou.ui.screens.home

import com.santiifm.milou.data.service.MinervaRom
import java.text.Normalizer

// Curated best sellers and well-known releases, matched against actual local catalog rows.
// Storefront order is editorial. The archive does not report live chart positions.
private val picks = linkedMapOf(
    "nintendo_gamecube" to "Super Smash Bros Melee|Mario Kart Double Dash|Super Mario Sunshine|Legend of Zelda Wind Waker|Luigi's Mansion|Metroid Prime|Animal Crossing|Mario Party 4|Pokemon Colosseum|Sonic Adventure 2 Battle|Paper Mario Thousand Year Door|Star Fox Adventures|Pikmin|Resident Evil 4|Kirby Air Ride|Mario Party 5|Sonic Heroes",
    "nintendo_nintendo_64" to "Super Mario 64|Mario Kart 64|GoldenEye 007|Legend of Zelda Ocarina of Time|Super Smash Bros|Pokemon Stadium|Donkey Kong 64|Diddy Kong Racing|Star Fox 64|Banjo Kazooie|Legend of Zelda Majora's Mask|Star Wars Episode I Racer|Wave Race 64|Yoshi's Story|Mario Party|Paper Mario|Perfect Dark",
    "nintendo_gameboy_advance" to "Pokemon Ruby|Pokemon FireRed|Pokemon Emerald|Mario Kart Super Circuit|Super Mario World|Super Mario Advance|Super Mario Advance 4|Namco Museum|Pac Man Collection|Yoshi's Island|Wario Land 4|Mario Luigi Superstar Saga|Kirby Nightmare in Dream Land|Metroid Fusion|Legend of Zelda Minish Cap|Golden Sun|Advance Wars",
    "sony_playstation_2" to "Grand Theft Auto San Andreas|Gran Turismo 3|Grand Theft Auto Vice City|Gran Turismo 4|Grand Theft Auto III|Tekken 5|Final Fantasy X|Metal Gear Solid 2|Final Fantasy XII|Kingdom Hearts|Final Fantasy X 2|Kingdom Hearts II|Dragon Quest VIII|God of War|Madden NFL 2005|Tekken 4|Jak and Daxter",
    "sony_playstation" to "Gran Turismo|Gran Turismo 2|Final Fantasy VII|Final Fantasy VIII|Crash Bandicoot 2|Crash Bandicoot Warped|Tomb Raider|Metal Gear Solid|Crash Bandicoot|Tomb Raider II|Tomb Raider III|Crash Team Racing|Spyro the Dragon|Tekken 3|Resident Evil 2|Tony Hawk's Pro Skater",
    "sony_playstation_portable" to "Grand Theft Auto Liberty City Stories|Gran Turismo|Ratchet Clank Size Matters|Monster Hunter Freedom Unite|God of War Chains of Olympus|Crisis Core|Monster Hunter Freedom 2|Daxter|Tekken Dark Resurrection|Metal Gear Solid Peace Walker|Dissidia Final Fantasy|Midnight Club 3|Need for Speed Most Wanted|Kingdom Hearts Birth by Sleep|Grand Theft Auto Vice City Stories|Lumines",
    "nintendo_nintendo_ds" to "New Super Mario Bros|Pokemon Diamond|Pokemon Platinum|Pokemon Black|Pokemon White 2|Nintendogs|Mario Kart DS|Brain Age|Brain Age 2|Pokemon HeartGold|Animal Crossing Wild World|Super Mario 64 DS|Mario Party DS|Big Brain Academy|Dragon Quest IX|Kirby Super Star Ultra",
    "nintendo_nintendo_3ds" to "Mario Kart 7|Pokemon X|Pokemon Sun|Pokemon Omega Ruby|New Super Mario Bros 2|Animal Crossing New Leaf|Super Mario 3D Land|Super Smash Bros|Pokemon Ultra Moon|Yo Kai Watch 2|Tomodachi Life|Luigi's Mansion|Legend of Zelda Ocarina of Time|Nintendogs|Monster Hunter Generations|Fire Emblem Awakening",
    "nintendo_super_nintendo_entertainment_system" to "Super Mario World|Super Mario All Stars|Donkey Kong Country|Super Mario Kart|Street Fighter II|Legend of Zelda Link to the Past|Donkey Kong Country 2|Super Metroid|Yoshi's Island|Star Fox|F Zero|Super Mario RPG|Chrono Trigger|EarthBound|Mega Man X|Kirby Super Star",
    "nintendo_nintendo_entertainment_system" to "Super Mario Bros|Duck Hunt|Super Mario Bros 3|Super Mario Bros 2|Legend of Zelda|Tetris|Dr Mario|Zelda II|Excitebike|Metroid|Kirby's Adventure|Punch Out|Contra|Castlevania|Mega Man 2|Ninja Gaiden",
    "nintendo_gameboy" to "Tetris|Pokemon Red|Pokemon Blue|Pokemon Yellow|Super Mario Land|Super Mario Land 2|Dr Mario|Kirby's Dream Land|Donkey Kong|Legend of Zelda Link's Awakening|Wario Land|Metroid II|Kirby's Dream Land 2|Final Fantasy Adventure|Mega Man|Mario's Picross",
    "nintendo_gameboy_color" to "Pokemon Gold|Pokemon Silver|Pokemon Crystal|Pokemon Pinball|Super Mario Bros Deluxe|Legend of Zelda Link's Awakening DX|Legend of Zelda Oracle of Ages|Legend of Zelda Oracle of Seasons|Pokemon Trading Card Game|Wario Land 3|Mario Tennis|Mario Golf|Donkey Kong Country|Shantae|Tetris DX|Dragon Warrior",
    "sega_genesis" to "Sonic the Hedgehog|Sonic the Hedgehog 2|Mortal Kombat|Aladdin|John Madden Football 93|NHL 94|Jurassic Park|NBA Jam|Mortal Kombat II|Street Fighter II|Eternal Champions|FIFA Soccer 95|Altered Beast|X Men|Streets of Rage 2|Sonic Knuckles",
    "sega_dreamcast" to "Sonic Adventure|Crazy Taxi|Shenmue|Sonic Adventure 2|SoulCalibur|Resident Evil Code Veronica|Power Stone|Jet Grind Radio|Marvel vs Capcom 2|Sega Rally 2|Virtua Tennis|NFL 2K|Skies of Arcadia|Phantasy Star Online|Grandia II|Space Channel 5",
    "sega_master_system" to "Alex Kidd in Miracle World|Wonder Boy|Phantasy Star|Shinobi|Space Harrier|Out Run|After Burner|Golden Axe|R Type|Double Dragon|Fantasy Zone|Zillion|Hang On|Choplifter|Ghouls n Ghosts|Penguin Land",
    "sega_cd" to "Sonic CD|Lunar Silver Star|Lunar Eternal Blue|Final Fight CD|Snatcher|Sewer Shark|Night Trap|Earthworm Jim|Ecco the Dolphin|Mortal Kombat|Road Rash|Silpheed|Popful Mail|Robo Aleste|Batman Returns|Lethal Enforcers"
)

val systemOrder = picks.keys.toList()
private val articles = Regex("""\b(the|a|an|and)\b""")
internal fun titleKey(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
    .replace(articles, "").filter { it in 'a'..'z' || it.isDigit() }

internal fun popularGames(id: String, games: List<MinervaRom>): List<MinervaRom> {
    val titles = games.distinctBy { titleKey(it.title) }.associateBy { titleKey(it.title) }
    val selected = linkedSetOf<MinervaRom>()
    for (name in picks[id].orEmpty().split('|')) {
        val key = titleKey(name)
        if (key.isBlank()) continue
        val match = titles[key] ?: titles.entries.firstOrNull { it.key.startsWith(key) }?.value
        if (match != null) selected.add(match)
        if (selected.size == 15) break
    }
    // Fill a partial collection without giving every system the same alphabetical first page.
    if (selected.size < 15) {
        for (game in titles.values.sortedBy { it.title.hashCode() }) {
            selected.add(game)
            if (selected.size == 15) break
        }
    }
    return selected.toList()
}

internal fun bannerId(title: String): Int? = when (titleKey(title)) {
    "sonicadventure2battle", "sonicadventure2" -> 213610
    "sonicadventuredx", "sonicadventuredxdirectorscut" -> 71250
    "crazytaxi" -> 71230
    "residentevil4" -> 254700
    "jetgrindradio" -> 205950
    else -> null
}

data class Shelf(val games: List<MinervaRom> = emptyList(), val error: String? = null)
