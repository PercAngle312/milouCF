package com.santiifm.milou

import com.santiifm.milou.data.service.MinervaTorrentFileResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MinervaTorrentFileResolverTest {
    @Test
    fun selectsOnlyTheExactArchivePath() {
        val paths = listOf(
            "Collection/Other Game (USA).iso",
            "Collection/Game (USA).iso",
            "Collection/Game (Europe).iso"
        )
        assertEquals(1, MinervaTorrentFileResolver.findExactFileIndex(
            paths, "Collection/Game (USA).iso"
        ))
    }

    @Test
    fun acceptsUniqueCaseInsensitivePath() {
        assertEquals(0, MinervaTorrentFileResolver.findExactFileIndex(
            listOf("Collection/Game (USA).iso"), "collection/game (usa).ISO"
        ))
    }

    @Test
    fun rejectsMissingOrAmbiguousPath() {
        assertNull(MinervaTorrentFileResolver.findExactFileIndex(
            listOf("Collection/Other.iso"), "Collection/Game.iso"
        ))
        assertEquals(0, MinervaTorrentFileResolver.findExactFileIndex(
            listOf("Collection/Game.iso", "collection/game.ISO"), "Collection/Game.iso"
        ))
        assertNull(MinervaTorrentFileResolver.findExactFileIndex(
            listOf("collection/game.iso", "COLLECTION/GAME.ISO"), "Collection/Game.iso"
        ))
    }
}
