package com.santiifm.milou.ui.screens.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.santiifm.milou.data.service.MinervaArchiveService
import com.santiifm.milou.data.service.MinervaRom
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SetupProgress(
    val ready: Boolean = false,
    val percent: Int = 0,
    val current: String = "Preparing your game library",
    val loadedGames: Int = 0,
    val error: String? = null
)

@HiltViewModel
class MinervaSetupViewModel @Inject constructor(
    application: Application,
    private val archive: MinervaArchiveService
) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("minerva_catalog_cache", 0)
    private val gson = Gson()
    private val _progress = MutableStateFlow(SetupProgress())
    val progress = _progress.asStateFlow()

    private val systems = listOf(
        "nintendo_nintendo_entertainment_system" to "Nintendo Entertainment System",
        "nintendo_super_nintendo_entertainment_system" to "Super Nintendo",
        "nintendo_nintendo_64" to "Nintendo 64",
        "nintendo_gameboy" to "Game Boy",
        "nintendo_gameboy_color" to "Game Boy Color",
        "nintendo_gameboy_advance" to "Game Boy Advance",
        "nintendo_nintendo_ds" to "Nintendo DS",
        "nintendo_nintendo_3ds" to "Nintendo 3DS",
        "nintendo_gamecube" to "GameCube",
        "sony_playstation" to "PlayStation",
        "sony_playstation_2" to "PlayStation 2",
        "sony_playstation_portable" to "PSP",
        "sega_master_system" to "Master System",
        "sega_genesis" to "Genesis",
        "sega_dreamcast" to "Dreamcast",
        "sega_cd" to "Sega CD"
    )

    init { prepareCatalog() }

    private fun prepareCatalog() {
        viewModelScope.launch {
            try {
                val completed = systems.count { prefs.contains("catalog_${it.first}") }
                var loaded = systems.sumOf { system ->
                    cached(system.first).size
                }
                _progress.value = SetupProgress(percent = completed * 100 / systems.size,
                    current = "Preparing your game library", loadedGames = loaded)
                systems.forEachIndexed { index, (id, label) ->
                    if (!prefs.contains("catalog_$id")) {
                        _progress.value = _progress.value.copy(
                            percent = (index * 100 / systems.size).coerceAtMost(99),
                            current = "Loading $label"
                        )
                        val games = archive.searchEntireCatalog(id)
                        prefs.edit().putString("catalog_$id", gson.toJson(games)).commit()
                        loaded += games.size
                    }
                    _progress.value = _progress.value.copy(
                        percent = ((index + 1) * 100 / systems.size).coerceAtMost(99),
                        current = "Loaded $label",
                        loadedGames = loaded
                    )
                }
                _progress.value = SetupProgress(
                    ready = true, percent = 100, current = "Your library is ready",
                    loadedGames = loaded
                )
            } catch (error: Exception) {
                _progress.value = _progress.value.copy(
                    error = error.message ?: "Could not prepare the game library."
                )
            }
        }
    }

    private fun cached(consoleId: String): List<MinervaRom> {
        val json = prefs.getString("catalog_$consoleId", null) ?: return emptyList()
        val type = object : TypeToken<List<MinervaRom>>() {}.type
        return runCatching { gson.fromJson<List<MinervaRom>>(json, type) }.getOrNull().orEmpty()
    }

    fun retry() {
        _progress.value = SetupProgress()
        prepareCatalog()
    }
}
