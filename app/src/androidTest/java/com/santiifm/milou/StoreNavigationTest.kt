package com.santiifm.milou

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import com.santiifm.milou.data.service.MinervaRom
import com.santiifm.milou.ui.screens.home.systemOrder
import org.junit.Rule
import org.junit.Test
import java.io.File

class StoreNavigationTest {
    @get:Rule val ui = createEmptyComposeRule()

    @Test fun shelfToCatalogToDetails() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val prefs = context.getSharedPreferences("minerva_catalog_cache", 0)
        check(prefs.all.isEmpty()) { "Use a fresh test emulator." }
        val editor = prefs.edit()
        val cube = listOf("Super Smash Bros. Melee", "Mario Kart - Double Dash!!", "Super Mario Sunshine",
            "Legend of Zelda, The - The Wind Waker", "Luigi's Mansion", "Metroid Prime", "Animal Crossing",
            "Mario Party 4", "Pokemon Colosseum", "Sonic Adventure 2 - Battle", "Paper Mario - The Thousand-Year Door",
            "Star Fox Adventures", "Pikmin", "Resident Evil 4", "Kirby Air Ride", "F-Zero GX")
        val n64 = listOf("Super Mario 64", "Mario Kart 64", "GoldenEye 007", "Legend of Zelda, The - Ocarina of Time",
            "Super Smash Bros.", "Pokemon Stadium", "Donkey Kong 64", "Diddy Kong Racing", "Star Fox 64", "Banjo-Kazooie")
        systemOrder.forEach { system ->
            val names = when (system) {
                "nintendo_gamecube" -> cube
                "nintendo_nintendo_64" -> n64
                else -> listOf("Test game")
            }
            val games = names.mapIndexed { i, name ->
                val languages = if (name == "Sonic Adventure 2 - Battle") " (En,Ja,Fr,De,Es)" else ""
                val file = "$name (USA)$languages.zip"
                MinervaRom(i.toString(), "./$system/$file", file, name, "magnet:?test", "fixture")
            }
            editor.putString("catalog_$system", Gson().toJson(games))
        }
        check(editor.commit())
        fun waitFor(matcher: SemanticsMatcher) {
            ui.waitUntil(30000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        }
        fun capture(name: String) {
            ui.waitForIdle()
            val target = if (name == "game-page") ui.onNode(isDialog()) else ui.onRoot()
            val image = target.captureToImage().asAndroidBitmap()
            File(context.filesDir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            image.recycle()
        }
        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                waitFor(hasContentDescription("Super Smash Bros. Melee"))
                ui.onNodeWithText("Game page").assertIsDisplayed()
                Thread.sleep(16000) // Let external art settle for the review image only.
                capture("discover")
                ui.onNodeWithTag("shelf-nintendo_gamecube").performScrollToIndex(15)
                ui.onNodeWithContentDescription("View all GameCube games").assertIsDisplayed().performClick()
                waitFor(hasText("16 games", substring = true))
                ui.onNodeWithText("GameCube  ▾").assertIsDisplayed()
                Thread.sleep(7500)
                capture("games")
                ui.onNodeWithContentDescription("Animal Crossing").performClick()
                waitFor(hasText("Download"))
                ui.onNodeWithText("Download").assertIsDisplayed()
                Thread.sleep(2500)
                capture("game-page")
                ui.onNodeWithText("Close").performClick()
                ui.onNodeWithText("Discover").performClick()
                waitFor(hasTestTag("console-list"))
                ui.onNodeWithTag("console-list").performScrollToIndex(1)
                waitFor(hasTestTag("shelf-nintendo_nintendo_64"))
                ui.onNodeWithTag("shelf-nintendo_nintendo_64").performScrollToIndex(10)
                ui.onNodeWithContentDescription("View all Nintendo 64 games").performClick()
                waitFor(hasText("10 games", substring = true))
                ui.onNodeWithText("Nintendo 64  ▾").assertIsDisplayed()
                ui.onNodeWithContentDescription("Banjo-Kazooie").performClick()
                waitFor(hasText("Download"))
                ui.onNodeWithText("Download").performClick()
                val warning = "Choose a writable ROMs folder in Settings."
                waitFor(hasText(warning))
                ui.onNodeWithText(warning).assertIsDisplayed()
                capture("missing-folder")
            }
        } finally {
            prefs.edit().clear().commit()
        }
    }
}
