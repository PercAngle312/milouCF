package com.santiifm.milou.util

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Multiple mirrors and filename variants cover Redump/No-Intro naming differences. */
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

    fun candidates(consoleId: String, gameName: String): List<String> {
        val repository = thumbnailRepositories[consoleId.lowercase()] ?: return emptyList()
        val names = titleCandidates(gameName)
        val folder = repository.replace("_", " ")
        return names.flatMap { title ->
            val filename = encodePathSegment(title) + ".png"
            listOf(
                "https://raw.githubusercontent.com/libretro-thumbnails/$repository/master/Named_Boxarts/$filename",
                "https://thumbnails.libretro.com/${encodePathSegment(folder)}/Named_Boxarts/$filename"
            )
        }.distinct()
    }

    fun forGame(consoleId: String, gameName: String): String? =
        candidates(consoleId, gameName).firstOrNull()

    internal fun titleCandidates(gameName: String): List<String> {
        val base = gameName.substringAfterLast('/').trim()
            .replace(Regex("""\.[A-Za-z0-9]{1,8}$"""), "")
            .replace(Regex("""\s*\[[^]]*]"""), "")
            .trim()
            .replace(Regex("""[*\\/:<>?\\|]"""), "_")
        if (base.isBlank()) return emptyList()

        val candidates = linkedSetOf(base)
        val withoutDisc = base.replace(
            Regex("""\s*\((?:Disc|Disk)\s*\d+(?:\s+of\s+\d+)?\)""", RegexOption.IGNORE_CASE), ""
        ).replace(Regex("""\s*\(Rev(?:ision)?\s*\d+\)""", RegexOption.IGNORE_CASE), "").trim()
        if (withoutDisc.isNotBlank()) candidates += withoutDisc
        val withoutRegion = withoutDisc.replace(
            Regex("""\s*\((?:USA|US|World|Europe|Japan)(?:[, /][^)]*)?\)""", RegexOption.IGNORE_CASE), ""
        ).trim()
        val plain = withoutRegion
            .replace(Regex("""\s*\((?:[A-Za-z]{2,3},\s*)+[A-Za-z]{2,3}\)"""), "")
            .replace(Regex("""\s*\((?:Rev [A-Z]|v\d+(?:\.\d+)*)\)""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (plain.isNotBlank()) {
            candidates += "$plain (USA)"
            candidates += plain
        }
        return candidates.toList()
    }

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
