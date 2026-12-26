package com.santiifm.milou.util

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Builds a cover-art URL from the Libretro thumbnail repositories on GitHub.
 *
 * The old thumbnails.libretro.com host is currently offline. The same artwork
 * is available from the per-system libretro-thumbnails repositories through
 * GitHub's raw-content CDN.
 *
 * Keep region/revision text in the ROM filename: Libretro's Named_Boxarts
 * files commonly include suffixes such as "(USA)" in their actual filenames.
 */
object CoverArtUrl {
    private val thumbnailRepositories = mapOf(
        "nintendo_gameboy_advance" to "Nintendo_-_Game_Boy_Advance",
        "nintendo_gameboy_color" to "Nintendo_-_Game_Boy_Color",
        "nintendo_gameboy" to "Nintendo_-_Game_Boy",
        "nintendo_super_nintendo_entertainment_system" to "Nintendo_-_Super_Nintendo_Entertainment_System",
        "nintendo_nintendo_64" to "Nintendo_-_Nintendo_64",
        "nintendo_nintendo_entertainment_system" to "Nintendo_-_Nintendo_Entertainment_System",
        "nintendo_nintendo_ds" to "Nintendo_-_Nintendo_DS",
        "nintendo_nintendo_3ds" to "Nintendo_-_Nintendo_3DS",
        "nintendo_gamecube" to "Nintendo_-_GameCube",
        "sony_playstation_portable" to "Sony_-_PlayStation_Portable",
        "sony_playstation_2" to "Sony_-_PlayStation_2",
        "sony_playstation" to "Sony_-_PlayStation",
        "sega_master_system" to "Sega_-_Master_System",
        "sega_genesis" to "Sega_-_Mega_Drive_-_Genesis",
        "sega_dreamcast" to "Sega_-_Dreamcast",
        "sega_cd" to "Sega_-_Mega-CD_-_Sega_CD"
    )

    fun forGame(consoleId: String, gameName: String): String? {
        val repository = thumbnailRepositories[consoleId.lowercase()] ?: return null
        val title = normalizeTitle(gameName).takeIf { it.isNotBlank() } ?: return null
        val filename = encodePathSegment(title)
        return "https://raw.githubusercontent.com/libretro-thumbnails/$repository/master/Named_Boxarts/$filename.png"
    }

    /**
     * Remove only the ROM/archive extension. Do not remove "(USA)" or other
     * region metadata because those labels are part of Libretro's filenames.
     */
    internal fun normalizeTitle(gameName: String): String {
        val title = gameName.trim()
            .replace(Regex("""\.[A-Za-z0-9]{1,8}$"""), "")
            // Archive filenames may include dump-quality tags such as [!] or [b1]
            // that are not part of Libretro's Named_Boxarts filenames.
            .replace(Regex("""\s*\[[^]]*]"""), "")
            .trim()

        // Libretro replaces filesystem-reserved characters with underscores
        // in thumbnail filenames (for example, "Q*bert" becomes "Q_bert").
        return title.replace(Regex("""[&*/:<>?\\|]"""), "_")
    }

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
