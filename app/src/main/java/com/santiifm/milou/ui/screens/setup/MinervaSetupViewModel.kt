package com.santiifm.milou.ui.screens.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ensureActive
import com.santiifm.milou.data.service.MinervaArchiveService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
    private var task: kotlinx.coroutines.Job? = null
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
        task?.cancel()
        task = viewModelScope.launch(Dispatchers.IO) {
            try {
                val pending = systems.filter { !prefs.contains("catalog_${it.first}") }
                var count = systems.size - pending.size
                var loaded = 0
                for ((id, label) in pending) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    _progress.value = SetupProgress(percent = count * 100 / systems.size,
                        current = "Loading $label", loadedGames = loaded)
                    loaded += archive.searchEntireCatalog(id).size
                    count++
                }
                _progress.value = SetupProgress(ready = true, percent = 100, loadedGames = loaded)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _progress.value = _progress.value.copy(
                    error = error.message ?: "Could not prepare the game library."
                )
            }
        }
    }

    fun browseNow() {
        task?.cancel()
        _progress.value = _progress.value.copy(ready = true)
    }

    fun retry() {
        _progress.value = SetupProgress()
        prepareCatalog()
    }
}
