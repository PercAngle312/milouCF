package com.santiifm.milou.util

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Builds a Libretro thumbnail URL for the named-box-art set.
 *
 * Artwork is optional: the UI keeps a local placeholder visible when a title
 * is not present in the public thumbnail set.
 */
object CoverArtUrl {
    private val thumbnailFolders = mapOf(
        "nintendo_gameboy_advance" to "Nintendo - Game Boy Advance",
        "nintendo_gameboy_color" to "Nintendo - Game Boy Color",
        "nintendo_gameboy" to "Nintendo - Game Boy",
        "nintendo_super_nintendo_entertainment_system" to "Nintendo - Super Nintendo Entertainment System",
        "nintendo_nintendo_64" to "Nintendo - Nintendo 64",
        "nintendo_nintendo_entertainment_system" to "Nintendo - Nintendo Entertainment System",
        "nintendo_nintendo_ds" to "Nintendo - Nintendo DS",
        "nintendo_nintendo_3ds" to "Nintendo - Nintendo 3DS",
        "nintendo_gamecube" to "Nintendo - GameCube",
        "sony_playstation_portable" to "Sony - PlayStation Portable",
        "sony_playstation_2" to "Sony - PlayStation 2",
        "sony_playstation" to "Sony - PlayStation",
        "sega_master_system" to "Sega - Master System",
        "sega_genesis" to "Sega - Mega Drive - Genesis",
        "sega_dreamcast" to "Sega - Dreamcast",
        "sega_cd" to "Sega - Mega-CD - Sega CD"
    )

    fun forGame(consoleId: String, gameName: String): String? {
        val folder = thumbnailFolders[consoleId.lowercase()] ?: return null
        val title = gameName
            .trim()
            .replace(Regex("""\\.[A-Za-z0-9]{1,4}$"""), "")
            .takeIf { it.isNotBlank() } ?: return null
        val encodedTitle = URLEncoder
            .encode(title, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        val encodedFolder = URLEncoder
            .encode(folder, StandardCharsets.UTF_8.name())
            .replace("+", "%20")

        return "https://thumbnails.libretro.com/$encodedFolder/Named_Boxarts/$encodedTitle.png"
    }
}
