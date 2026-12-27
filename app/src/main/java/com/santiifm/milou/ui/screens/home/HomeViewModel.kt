package com.santiifm.milou.ui.screens.home

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.ensureActive
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.santiifm.milou.data.local.entity.ConsoleEntity
import com.santiifm.milou.data.local.dao.ConsoleWithFileCount
import com.santiifm.milou.data.model.DownloadableFileWithTags
import com.santiifm.milou.data.model.CategorizedTags
import com.santiifm.milou.data.repository.ConsoleRepository
import com.santiifm.milou.data.repository.DownloadableFileRepository
import com.santiifm.milou.data.repository.SettingsRepository
import com.santiifm.milou.data.service.DownloadService
import com.santiifm.milou.data.service.DownloadProgressTracker
import com.santiifm.milou.data.model.DownloadItemModel
import com.santiifm.milou.data.model.DownloadStatus
import com.santiifm.milou.data.service.MinervaArchiveService
import com.santiifm.milou.data.service.MinervaRom
import com.santiifm.milou.data.service.MinervaTorrentFileResolver
import com.santiifm.milou.data.service.GameSynopsis
import com.santiifm.milou.data.service.GameSynopsisService
import com.santiifm.milou.data.state.RescanStateHolder
import com.santiifm.milou.util.ConsoleFormatter
import com.santiifm.milou.util.StorageHelper
import com.santiifm.milou.util.ToastUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: DownloadableFileRepository,
    private val consoleRepository: ConsoleRepository,
    private val downloadService: DownloadService,
    private val downloadProgressTracker: DownloadProgressTracker,
    private val settingsRepository: SettingsRepository,
    private val rescanStateHolder: RescanStateHolder,
    private val minervaArchiveService: MinervaArchiveService,
    private val minervaTorrentFileResolver: MinervaTorrentFileResolver,
    private val gameSynopsisService: GameSynopsisService
) : ViewModel() {

    private val _selectedConsoles = MutableStateFlow<Set<String>>(emptySet())
    val selectedConsoles: StateFlow<Set<String>> = _selectedConsoles

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTags = MutableStateFlow<Set<String>>(emptySet())
    val activeTags: StateFlow<Set<String>> = _activeTags.asStateFlow()

    private val _sortAsc = MutableStateFlow(true)
    val sortAsc: StateFlow<Boolean> = _sortAsc.asStateFlow()

    private val _tagFilterMode = MutableStateFlow(FilterMode.OR)
    val tagFilterMode: StateFlow<FilterMode> = _tagFilterMode

    private val _results = MutableStateFlow<List<DownloadableFileWithTags>>(emptyList())
    val results: StateFlow<List<DownloadableFileWithTags>> = _results

    private val _consoles = MutableStateFlow<List<ConsoleEntity>>(emptyList())
    val consoles: StateFlow<List<ConsoleEntity>> = _consoles

    private val _consolesWithFiles = MutableStateFlow<List<ConsoleWithFileCount>>(emptyList())
    val consolesWithFiles: StateFlow<List<ConsoleWithFileCount>> = _consolesWithFiles

    private val _categorizedTags = MutableStateFlow<CategorizedTags?>(null)
    val categorizedTags: StateFlow<CategorizedTags?> = _categorizedTags

    private val _hasMoreResults = MutableStateFlow(true)
    val hasMoreResults: StateFlow<Boolean> = _hasMoreResults

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore

    private val _minervaResults = MutableStateFlow<List<MinervaRom>>(emptyList())
    val minervaResults: StateFlow<List<MinervaRom>> = _minervaResults.asStateFlow()

    private val _minervaLoading = MutableStateFlow(false)
    val minervaLoading: StateFlow<Boolean> = _minervaLoading.asStateFlow()

    private val _minervaError = MutableStateFlow<String?>(null)
    val minervaError: StateFlow<String?> = _minervaError.asStateFlow()

    private val _minervaDownloadPreparing = MutableStateFlow(false)
    val minervaDownloadPreparing: StateFlow<Boolean> = _minervaDownloadPreparing.asStateFlow()

    private val _system = MutableStateFlow("")
    val system = _system.asStateFlow()
    val catalogQuery = MutableStateFlow("")
    val focusSearch = MutableStateFlow(false)
    val transfers = downloadProgressTracker.downloads
    private val refresh = MutableStateFlow(0)
    fun rescan() { refresh.value++ }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val device = combine(
        settingsRepository.downloadDirectory, settingsRepository.consoleDownloadDirectories,
        consoles.map { list -> list.map { it.id } }.distinctUntilChanged(),
        transfers.map { list -> list.filter { it.status == DownloadStatus.COMPLETED }.map { it.fileName } }
            .distinctUntilChanged(), refresh
    ) { root, overrides, ids, _, _ -> Triple(root, overrides, ids) }
        .mapLatest { (root, overrides, ids) -> scanLibrary(context, root, overrides, ids) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DeviceLibrary())

    private var catalogJob: Job? = null
    private var synopsisJob: Job? = null
    var detailSystem = ""
        private set

    fun selectSystem(id: String) {
        catalogQuery.value = ""
        if (id == _system.value && _minervaResults.value.isNotEmpty()) return
        catalogJob?.cancel()
        _system.value = id
        _minervaResults.value = emptyList()
        _minervaError.value = null
        _minervaLoading.value = true
        catalogJob = viewModelScope.launch {
            try {
                val games = minervaArchiveService.searchEntireCatalog(id)
                _minervaResults.value = games
                if (games.isNotEmpty() && _shelves.value[id]?.games.isNullOrEmpty()) {
                    loadShelf(id, retry = true)
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _minervaError.value = error.message ?: "Unable to load games."
            } finally {
                if (kotlinx.coroutines.currentCoroutineContext()[Job]?.isActive == true) _minervaLoading.value = false
            }
        }
    }

    suspend fun preview(title: String, system: String): GameSynopsis? =
        gameSynopsisService.lookup(title, system)

    private val _selectedMinervaRom = MutableStateFlow<MinervaRom?>(null)
    val selectedMinervaRom: StateFlow<MinervaRom?> = _selectedMinervaRom.asStateFlow()

    private val _gameSynopsis = MutableStateFlow<GameSynopsis?>(null)
    val gameSynopsis: StateFlow<GameSynopsis?> = _gameSynopsis.asStateFlow()

    private val _synopsisLoading = MutableStateFlow(false)
    val synopsisLoading: StateFlow<Boolean> = _synopsisLoading.asStateFlow()

    private val _synopsisError = MutableStateFlow<String?>(null)
    val synopsisError: StateFlow<String?> = _synopsisError.asStateFlow()

    private val _shelves = MutableStateFlow<Map<String, Shelf>>(emptyMap())
    val shelves = _shelves.asStateFlow()
    private val fetching = mutableSetOf<String>()
    private val slots = kotlinx.coroutines.sync.Semaphore(2)

    fun loadShelf(id: String, retry: Boolean = false) {
        if ((!retry && id in _shelves.value) || !fetching.add(id)) return
        viewModelScope.launch {
            try {
                val shelf = slots.withPermit {
                    val games = if (id == system.value && minervaResults.value.isNotEmpty()) {
                        minervaResults.value
                    } else minervaArchiveService.searchEntireCatalog(id)
                    withContext(Dispatchers.Default) { Shelf(popularGames(id, games)) }
                }
                _shelves.update { it + (id to shelf) }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _shelves.update { it + (id to Shelf(error = "Could not load games.")) }
            } finally {
                fetching.remove(id)
            }
        }
    }

    fun openMinervaDetails(rom: MinervaRom, systemId: String = system.value) {
        synopsisJob?.cancel()
        detailSystem = systemId
        _selectedMinervaRom.value = rom
        _gameSynopsis.value = null
        _synopsisError.value = null
        _synopsisLoading.value = true
        synopsisJob = viewModelScope.launch {
            try {
                val consoleName = _consoles.value.firstOrNull { it.id == detailSystem }?.name.orEmpty()
                val synopsis = preview(rom.title, consoleName)
                ensureActive()
                _gameSynopsis.value = synopsis
                if (_gameSynopsis.value == null) {
                    _synopsisError.value = "No online synopsis was found for this title."
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _synopsisError.value = "The online synopsis service could not be reached."
            } finally {
                if (_selectedMinervaRom.value === rom) _synopsisLoading.value = false
            }
        }
    }

    fun closeMinervaDetails() {
        synopsisJob?.cancel()
        _synopsisLoading.value = false
        _selectedMinervaRom.value = null
        _gameSynopsis.value = null
        _synopsisError.value = null
    }

    private var sourceRevision = 0L
    private val pageSize = 100

    init {
        // Keep the console picker live while first-run default sources are inserted.
        // This lets the cover browser populate immediately instead of waiting for the
        // initial scrape of every source to finish.
        viewModelScope.launch {
            consoleRepository.getAllConsoles().collect { allConsoles ->
                _consoles.value = allConsoles.sortedBy { ConsoleFormatter.getConsoleDisplayName(it.id) }
                val supported = allConsoles.filter { MinervaArchiveService.consoleFiltersFor(it.id).isNotEmpty() }
                if (supported.none { it.id == _system.value }) {
                    val initial = supported.firstOrNull { it.id == "nintendo_gamecube" } ?: supported.firstOrNull()
                    catalogJob?.cancel()
                    _system.value = initial?.id.orEmpty()
                    _minervaLoading.value = false
                    _minervaError.value = null
                    _minervaResults.value = emptyList()
                }
            }
        }

        viewModelScope.launch {
            combine(
                combine(_searchQuery, _selectedConsoles, _activeTags) { q, c, t -> Triple(q, c, t) },
                combine(_sortAsc, _tagFilterMode, rescanStateHolder.lastRescanTime) { s, m, r -> Triple(s, m, r) }
            ) { first, second ->
                FilterParams(
                    query = first.first,
                    consoles = first.second,
                    tags = first.third,
                    sortAsc = second.first,
                    tagMode = second.second
                )
            }.collectLatest { params ->
                sourceRevision++
                val initialResults = performSearch(params)
                _results.value = initialResults
                _hasMoreResults.value = initialResults.size >= pageSize
                loadConsoles()
                loadAvailableTags(params.query, params.consoles)
            }
        }
    }

    fun toggleConsoleFilter(consoleId: String) {
        val currentConsoles = _selectedConsoles.value.toMutableSet()
        if (currentConsoles.contains(consoleId)) {
            currentConsoles.remove(consoleId)
        } else {
            currentConsoles.add(consoleId)
        }
        _selectedConsoles.value = currentConsoles
    }

    fun clearConsoleFilters() {
        _selectedConsoles.value = emptySet()
    }

    fun setSearch(query: String) {
        _searchQuery.value = query
    }

    fun toggleTag(tag: String) {
        val currentTags = _activeTags.value.toMutableSet()
        if (currentTags.contains(tag)) {
            currentTags.remove(tag)
        } else {
            currentTags.add(tag)
        }
        _activeTags.value = currentTags
    }

    fun removeTag(tag: String) {
        _activeTags.value = _activeTags.value - tag
    }

    fun removeConsole(consoleId: String) {
        _selectedConsoles.value = _selectedConsoles.value - consoleId
    }

    fun setSortAsc(ascending: Boolean) {
        _sortAsc.value = ascending
    }

    fun clearAllFilters() {
        _searchQuery.value = ""
        _activeTags.value = emptySet()
        _selectedConsoles.value = emptySet()
        _sortAsc.value = true
        _tagFilterMode.value = FilterMode.OR
    }

    fun toggleTagFilterMode() {
        _tagFilterMode.value = if (_tagFilterMode.value == FilterMode.OR) FilterMode.AND else FilterMode.OR
    }

    private suspend fun performSearch(params: FilterParams): List<DownloadableFileWithTags> {
        return repository.searchFilesWithTags(
            query = params.query,
            consoleIds = params.consoles,
            tags = params.tags,
            matchAllTags = params.tagMode == FilterMode.AND,
            sortAsc = params.sortAsc,
            limit = pageSize,
            offset = 0
        )
    }

    private suspend fun loadConsoles() {
        val consolesWithFiles = repository.getConsolesWithFiles(
            query = _searchQuery.value.ifBlank { "*" },
            manufacturer = null
        )
        _consolesWithFiles.value = consolesWithFiles.sortedBy { ConsoleFormatter.getConsoleDisplayName(it.id) }
    }

    private suspend fun loadAvailableTags(query: String, consoleIds: Set<String>) {
        _categorizedTags.value = repository.getCategorizedTags(
            query = query,
            consoleIds = consoleIds
        )
    }

    fun getConsoleName(consoleId: String): String {
        return ConsoleFormatter.formatConsoleField(consoleId)
    }

    suspend fun loadMore() {
        if (_isLoadingMore.value || !_hasMoreResults.value) return

        _isLoadingMore.value = true
        val revision = sourceRevision
        try {
            val newResults = repository.searchFilesWithTags(
                query = _searchQuery.value,
                consoleIds = _selectedConsoles.value,
                tags = _activeTags.value,
                matchAllTags = _tagFilterMode.value == FilterMode.AND,
                sortAsc = _sortAsc.value,
                limit = pageSize,
                offset = _results.value.size
            )

            if (revision != sourceRevision) return
            if (newResults.isEmpty()) {
                _hasMoreResults.value = false
            } else {
                _results.value += newResults
                if (newResults.size < pageSize) _hasMoreResults.value = false
            }

        } finally {
            _isLoadingMore.value = false
        }
    }

    fun downloadCity() {
        val file = com.santiifm.milou.data.service.DirectProvider.cityGame
        if (!downloadProgressTracker.isActiveDownload(file.fileName)) downloadService.startDownload(file)
    }

    fun queueGame(rom: MinervaRom) {
        val consoleId = detailSystem
        if (_minervaDownloadPreparing.value || downloadProgressTracker.isActiveDownload(rom.fileName)) return
        _minervaDownloadPreparing.value = true
        viewModelScope.launch {
            prepareGame(rom, consoleId)
        }
    }

    private suspend fun prepareGame(rom: MinervaRom, consoleId: String) {
        // Put the item in Downloads before checking storage and provider availability.
        // The user can see PREPARING immediately instead of waiting on the game dialog.
        downloadProgressTracker.addDownload(
            DownloadItemModel(
                name = rom.title,
                fileName = rom.fileName,
                downloadSpeed = 0f,
                progress = 0f,
                fileSize = 0L,
                downloadedBytes = 0L,
                status = DownloadStatus.PREPARING,
                statusMessage = "Checking ROMs folder…"
            )
        )

        try {
            withContext(Dispatchers.IO) {
                val file = com.santiifm.milou.data.local.entity.DownloadableFileEntity(
                    name = rom.title, fileName = rom.fileName, consoleId = consoleId,
                    downloadUrl = "catalog:${rom.id}", fileExtension = "zip")
                if (file.fileName != rom.fileName) downloadProgressTracker.removeDownload(rom.fileName)
                downloadService.startDownload(file)
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            downloadProgressTracker.updateDownloadFailure(rom.fileName, "Download preparation was cancelled.")
            throw cancelled
        } catch (error: Exception) {
            downloadProgressTracker.updateDownloadFailure(rom.fileName,
                error.message ?: "Could not prepare this game.")
        } finally {
            _minervaDownloadPreparing.value = false
        }
    }

    private suspend fun checkFolder(consoleId: String) {
        val directory = settingsRepository.consoleDownloadDirectories.first()[consoleId]
            ?: settingsRepository.downloadDirectory.first()
        check(directory.isNotEmpty() && StorageHelper.isValidUri(context, directory)) {
            "Choose a writable ROMs folder in Settings."
        }
    }

    fun queueSource(entry: DownloadableFileWithTags) {
        val file = entry.file
        if (downloadProgressTracker.isActiveDownload(file.fileName)) return
        downloadProgressTracker.addDownload(DownloadItemModel(file.name, file.fileName, 0f, 0f,
            file.fileSize, status = DownloadStatus.PREPARING, statusMessage = "Checking storage…"))
        viewModelScope.launch(Dispatchers.IO) {
            try {
                checkFolder(file.consoleId)
                downloadService.startDownload(file)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                downloadProgressTracker.updateDownloadFailure(file.fileName, error.message ?: "Unable to start download.")
            }
        }
    }
}

data class FilterParams(
    val query: String,
    val consoles: Set<String>,
    val tags: Set<String>,
    val sortAsc: Boolean,
    val tagMode: FilterMode
)

enum class FilterMode {
    AND, OR
}
