package com.santiifm.milou

import com.santiifm.milou.data.service.MinervaArchiveService
import com.santiifm.milou.data.service.MinervaRom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MinervaArchiveServiceTest {
    @Test
    fun parsesMiNERVASearchRowsAndPreservesExactArchivePath() {
        val json = """
            [
              {
                "id": 42,
                "full_path": "./Redump/Nintendo/Game (USA).zip",
                "magnet": "magnet:?xt=urn:btih:0123456789abcdef",
                "so_id": 7
              }
            ]
        """.trimIndent()

        val result = MinervaArchiveService.parseSearchResponse(json)

        assertEquals(1, result.size)
        assertEquals("./Redump/Nintendo/Game (USA).zip", result.single().archivePath)
        assertEquals("Game", result.single().title)
        assertEquals("magnet:?xt=urn:btih:0123456789abcdef", result.single().magnet)
        assertTrue(result.single().isNtscU)
    }

    @Test
    fun mapsMilouConsoleIdsToMiNERVAConsoleFilterNames() {
        assertEquals(
            listOf("Nintendo GameCube"),
            MinervaArchiveService.consoleFiltersFor("nintendo_gamecube")
        )
        assertEquals(
            listOf("Nintendo Entertainment System", "Nintendo Famicom"),
            MinervaArchiveService.consoleFiltersFor("nintendo_nintendo_entertainment_system")
        )
        assertEquals(
            listOf("Super Nintendo Entertainment System", "Nintendo Super Famicom"),
            MinervaArchiveService.consoleFiltersFor("nintendo_super_nintendo_entertainment_system")
        )
        assertEquals(
            listOf("Sony PlayStation 2"),
            MinervaArchiveService.consoleFiltersFor("sony_playstation_2")
        )
        assertEquals(
            listOf(
                "Sega Mega Drive", "Sega Genesis", "Sega Mega Drive - Genesis",
                "Sega Mega Drive & Genesis"
            ),
            MinervaArchiveService.consoleFiltersFor("sega_genesis")
        )
        assertEquals(emptyList<String>(), MinervaArchiveService.consoleFiltersFor("rompacks_proper_romsets"))
    }

    @Test
    fun acceptsUsRegionAndRejectsOtherRegions() {
        assertTrue(rom("Game (US).zip").isNtscU)
        assertTrue(rom("Game (USA, Europe).zip").isNtscU)
        assertFalse(rom("Game (Europe).zip").isNtscU)
        assertFalse(rom("Game (World).zip").isNtscU)
        assertFalse(rom("Game (Japan).zip").isNtscU)
    }

    @Test
    fun excludesHacksPrototypesBetasDemosAndUnofficialReleases() {
        listOf(
            "Game (USA) (Hack).zip",
            "Game (USA) (Hacks).zip",
            "Game (USA) (Proto).zip",
            "Game (USA) (Prototypes).zip",
            "Game (USA) (Beta).zip",
            "Game (USA) (Demos).zip",
            "Game (USA) (Translation).zip",
            "Game (USA) (Unlicensed).zip",
            "Game (USA) (Unofficial).zip"
        ).forEach { assertTrue("$it should be excluded", rom(it).isExcludedRelease) }

        assertFalse(rom("Game (USA) (Rev 1).zip").isExcludedRelease)
    }

    private fun rom(filename: String) = MinervaRom(
        id = "1",
        archivePath = "./Nintendo/$filename",
        fileName = filename,
        title = filename.substringBeforeLast('.'),
        magnet = "magnet:?xt=urn:btih:0123456789abcdef",
        torrentId = "1"
    )
}
