package com.santiifm.milou

import com.santiifm.milou.data.service.MinervaArchiveService
import com.santiifm.milou.data.service.MinervaRom
import com.santiifm.milou.ui.screens.home.*
import com.santiifm.milou.util.CoverArtUrl
import org.junit.Assert.*
import org.junit.Test

class StoreTest {
    private fun game(name: String, tag: String = "") = MinervaRom(
        name, "./$name$tag", "$name (USA)$tag.zip", name, "magnet:?test", "1"
    )

    @Test fun shelvesAreBoundedAndDistinct() {
        val games = (1..30).map { game("Game $it") } + game("Super Smash Bros. Melee")
        val shelf = popularGames("nintendo_gamecube", games + games)
        assertEquals(15, shelf.size)
        assertEquals("Super Smash Bros. Melee", shelf.first().title)
        assertEquals(15, shelf.map { it.title }.distinct().size)
        assertTrue(games.containsAll(shelf))
        assertEquals(games.take(1), popularGames("nintendo_gamecube", games.take(1)))
    }

    @Test fun eachSystemHasAPickListAndArchiveMapping() {
        assertEquals(16, systemOrder.distinct().size)
        for (system in systemOrder) {
            assertTrue(system, MinervaArchiveService.consoleFiltersFor(system).isNotEmpty())
            assertTrue(system, CoverArtUrl.candidates(system, "A Game (USA).zip").isNotEmpty())
        }
    }

    @Test fun shelvesUseTheRequestedConsole() {
        val games = listOf(game("Pokémon - Ruby Version"), game("Mario Kart 64"))
        assertEquals(games.first(), popularGames("nintendo_gameboy_advance", games).first())
        assertEquals(games.last(), popularGames("nintendo_nintendo_64", games).first())
    }

    @Test fun revisionsDoNotHideDiscs() {
        val game = game("Example")
        val releases = MinervaArchiveService.deduplicateGames(listOf(
            game("Example", " (Rev 1)"), game, game("Example", " (Disc 2)")))
        assertEquals(2, releases.size)
        assertTrue(game in releases)
        assertTrue(game("Test", " [Beta]").isExcludedRelease)
    }

    @Test fun coverLookupTriesPlainUsaTitle() {
        val names = CoverArtUrl.titleCandidates("Folder/Test (USA) (En,Fr) (Rev 2).rvz")
        assertTrue("Test (USA)" in names)
        assertTrue("Test" in names)
    }

    @Test fun languageSuffixDoesNotHideBoxArt() {
        val alias = "Diddy Kong Racing (USA) (En,Fr)"
        val map = mapOf(CoverArtUrl.aliasKey(alias) to alias)
        val urls = CoverArtUrl.candidates("nintendo_nintendo_64", "Diddy Kong Racing (USA).z64", map)
        assertTrue(urls.first().contains("En%2CFr"))
        assertTrue(urls.any { it.endsWith("%28USA%29.png") })
        assertTrue(urls.any { it.contains("cdn.jsdelivr.net") })
    }
}
