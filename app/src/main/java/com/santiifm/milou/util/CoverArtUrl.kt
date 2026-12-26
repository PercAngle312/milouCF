package com.santiifm.milou.util

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Builds a Libretro thumbnail URL for the named-box-art set.
 *
 * Archive/ROM filenames commonly carry region and dump metadata that is not
 * part of Libretro's Named_Boxarts filenames. Normalize those suffixes before
 * building the URL so e.g. "Game Name (USA).iso" resolves to "Game Name.png".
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
        val title = normalizeTitle(gameName).takeIf { it.isNotBlank() } ?: return null
        val encodedTitle = encodePathSegment(title)
        val encodedFolder = encodePathSegment(folder)
        return "https://thumbnails.libretro.com/$encodedFolder/Named_Boxarts/$encodedTitle.png"
    }

    internal fun normalizeTitle(gameName: String): String {
        var title = gameName.trim()
            .replace(Regex("""\.[A-Za-z0-9]{1,4}$"""), "")
            .trim()

        // Strip known trailing region/revision labels, not arbitrary parentheses
        // that may be part of a game's actual title.
        val metadataSuffix = Regex(
            """\s*\((?i:USA|US|Europe|Japan|World|En|Fr|De|Es|It|Nl|Sv|No|Da|Fi|Rev(?:ision)?\s*\d+)(?:[, /+_-]+(?:USA|US|Europe|Japan|World|En|Fr|De|Es|It|Nl|Sv|No|Da|Fi|Rev(?:ision)?\s*\d+))*\)\s*$"""
        )
        while (metadataSuffix.containsMatchIn(title)) {
            title = title.replace(metadataSuffix, "").trim()
        }

        // Remove common No-Intro dump flags such as [!] and [b1].
        title = title.replace(Regex("""\s*\[(?:!|b\d*|h\d*|o\d*|p\d*|t\+?[^]]*)\]\s*$""", RegexOption.IGNORE_CASE), "").trim()
        return title
    }

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
