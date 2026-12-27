package com.santiifm.milou.ui.screens.setup

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import com.santiifm.milou.data.service.CoverCache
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
    val total: Int = 0,
    val loadedGames: Int = 0,
    val error: String? = null
)

@HiltViewModel
class MinervaSetupViewModel @Inject constructor(
    application: Application,
    private val archive: MinervaArchiveService
) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("minerva_catalog_cache", 0)
    private val version = application.packageManager.getPackageInfo(application.packageName, 0).lastUpdateTime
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
                if (prefs.getLong("artVersion", -1L) == version) {
                    _progress.value = SetupProgress(ready = true)
                    return@launch
                }
                val games = systems.sortedBy { it.first !in setOf("nintendo_gamecube","nintendo_nintendo_ds") }
                    .flatMap { (id, _) -> archive.searchEntireCatalog(id).filter { !it.artwork.isNullOrBlank() }.map { id to it } }
                val consecutive = java.util.concurrent.atomic.AtomicInteger()
                val next = java.util.concurrent.atomic.AtomicInteger()
                val done = java.util.concurrent.atomic.AtomicInteger()
                val failed = java.util.concurrent.atomic.AtomicInteger()
                _progress.value = SetupProgress(total = games.size)
                coroutineScope {
                    repeat(4) {
                        launch {
                            while (isActive && consecutive.get() < 16) {
                                val (id, game) = games.getOrNull(next.getAndIncrement()) ?: break
                                try {
                                    CoverCache.install(getApplication(), id, game)
                                    ensureActive()
                                    consecutive.set(0)
                                    synchronized(done) {
                                        val n = done.incrementAndGet()
                                        _progress.value = SetupProgress(percent = n * 100 / games.size,
                                            total = games.size, loadedGames = n)
                                    }
                                } catch (e: CancellationException) { throw e }
                                catch (_: java.io.FileNotFoundException) { failed.incrementAndGet() }
                                catch (_: Exception) {
                                    consecutive.incrementAndGet()
                                    failed.incrementAndGet()
                                }
                            }
                        }
                    }
                }
                if (failed.get() == 0 || next.get() >= games.size && done.get() > 0) {
                    prefs.edit().putLong("artVersion",version).apply()
                    _progress.value = SetupProgress(ready = true, percent = 100)
                } else _progress.value = _progress.value.copy(error = "Some covers are unavailable. Retry or browse offline.")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _progress.value = _progress.value.copy(
                    error = "Cover setup interrupted. Retry or browse offline."
                )
            }
        }
    }

    fun browseNow() {
        task?.cancel()
        prefs.edit().putLong("artVersion", version).apply()
        _progress.value = _progress.value.copy(ready = true)
    }

    fun retry() {
        _progress.value = SetupProgress()
        prepareCatalog()
    }
}
