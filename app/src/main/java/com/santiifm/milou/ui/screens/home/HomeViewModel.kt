package com.santiifm.milou.ui.screens.home

import android.content.Context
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

    private val _minervaHasMore = MutableStateFlow(false)
    val minervaHasMore: StateFlow<Boolean> = _minervaHasMore.asStateFlow()

    private val _selectedMinervaRom = MutableStateFlow<MinervaRom?>(null)
    val selectedMinervaRom: StateFlow<MinervaRom?> = _selectedMinervaRom.asStateFlow()

    private val _gameSynopsis = MutableStateFlow<GameSynopsis?>(null)
    val gameSynopsis: StateFlow<GameSynopsis?> = _gameSynopsis.asStateFlow()

    private val _synopsisLoading = MutableStateFlow(false)
    val synopsisLoading: StateFlow<Boolean> = _synopsisLoading.asStateFlow()

    private val _synopsisError = MutableStateFlow<String?>(null)
    val synopsisError: StateFlow<String?> = _synopsisError.asStateFlow()

    fun openMinervaDetails(rom: MinervaRom) {
        _selectedMinervaRom.value = rom
        _gameSynopsis.value = null
        _synopsisError.value = null
        _synopsisLoading.value = true
        viewModelScope.launch {
            try {
                val consoleName = _consoles.value.firstOrNull { it.id in _selectedConsoles.value }?.name.orEmpty()
                _gameSynopsis.value = gameSynopsisService.lookup(rom.title, consoleName)
                if (_gameSynopsis.value == null) {
                    _synopsisError.value = "No online synopsis was found for this title."
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _synopsisError.value = "The online synopsis service could not be reached."
            } finally {
                _synopsisLoading.value = false
            }
        }
    }

    fun closeMinervaDetails() {
        _selectedMinervaRom.value = null
        _gameSynopsis.value = null
        _synopsisError.value = null
    }

    private var minervaOffset = 0
    private var minervaRequestId = 0L
    private val minervaPageSize = 100

    private var currentOffset = 0
    private val pageSize = 100

    init {
        // Keep the console picker live while first-run default sources are inserted.
        // This lets the cover browser populate immediately instead of waiting for the
        // initial scrape of every source to finish.
        viewModelScope.launch {
            consoleRepository.getAllConsoles().collect { allConsoles ->
                _consoles.value = allConsoles.sortedBy {
                    ConsoleFormatter.getConsoleDisplayName(it.id)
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
            }.collect { params ->
                currentOffset = 0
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
        currentOffset = 0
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
        val allConsoles = consoleRepository.getAllConsoles().first()
        _consoles.value = allConsoles.sortedBy { ConsoleFormatter.getConsoleDisplayName(it.id) }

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
        currentOffset += pageSize

        val newResults = repository.searchFilesWithTags(
            query = _searchQuery.value,
            consoleIds = _selectedConsoles.value,
            tags = _activeTags.value,
            matchAllTags = _tagFilterMode.value == FilterMode.AND,
            sortAsc = _sortAsc.value,
            limit = pageSize,
            offset = currentOffset
        )

        if (newResults.isEmpty()) {
            _hasMoreResults.value = false
        } else {
            _results.value += newResults
            if (newResults.size < pageSize) _hasMoreResults.value = false
        }

        _isLoadingMore.value = false
    }


    /**
     * Search MiNERVA for one explicitly selected console. The console name comes from
     * Milou's configured console record and is passed as MiNERVA's exact filter value.
     */
    suspend fun searchMinerva(reset: Boolean = true) {
        if (!reset && _minervaLoading.value) return
        val requestId = ++minervaRequestId
        val selected = _selectedConsoles.value
        if (selected.size != 1) {
            _minervaLoading.value = false
            _minervaResults.value = emptyList()
            _minervaHasMore.value = false
            _minervaError.value = "Select exactly one system in Console filters to browse MiNERVA."
            return
        }
        val console = _consoles.value.firstOrNull { it.id == selected.single() }
        if (console == null) {
            _minervaLoading.value = false
            _minervaError.value = "That system is not available in Milou's console list."
            return
        }
        val minervaConsoles = MinervaArchiveService.consoleFiltersFor(console.id)
        if (minervaConsoles.isEmpty()) {
            _minervaLoading.value = false
            _minervaError.value = "MiNERVA does not currently have a mapped catalog for ${console.name}."
            return
        }

        if (reset) {
            minervaOffset = 0
            _minervaResults.value = emptyList()
        }
        _minervaLoading.value = true
        _minervaError.value = null
        try {
            val pageResults: List<MinervaRom>
            val moreAvailable: Boolean
            if (_searchQuery.value.isBlank() && reset) {
                // Selecting a console opens its complete NTSC-U cover catalog automatically.
                pageResults = minervaArchiveService.searchEntireCatalog(console.id)
                moreAvailable = false
            } else {
                val pages = minervaConsoles.map { filterName ->
                    minervaArchiveService.searchPage(
                        query = _searchQuery.value,
                        console = filterName,
                        offset = minervaOffset,
                        pageSize = minervaPageSize
                    )
                }
                pageResults = MinervaArchiveService.deduplicateGames(pages.flatMap { it.results })
                moreAvailable = pages.any { it.hasMore }
            }
            if (requestId == minervaRequestId) {
                if (reset) _minervaResults.value = pageResults else {
                    _minervaResults.value = MinervaArchiveService.deduplicateGames(_minervaResults.value + pageResults)
                }
                if (moreAvailable) minervaOffset += minervaPageSize
                _minervaHasMore.value = moreAvailable
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (requestId == minervaRequestId) {
                _minervaError.value = error.message ?: "MiNERVA search failed. Try again."
            }
        } finally {
            if (requestId == minervaRequestId) _minervaLoading.value = false
        }
    }

    suspend fun startMinervaDownload(rom: MinervaRom, context: Context): Boolean {
        if (_minervaDownloadPreparing.value) return false
        _minervaDownloadPreparing.value = true
        _minervaError.value = null

        if (downloadProgressTracker.isActiveDownload(rom.fileName)) {
            _minervaError.value = "This game is already in your Downloads list."
            _minervaDownloadPreparing.value = false
            return false
        }

        // Put the item in Downloads before any storage or torrent metadata work.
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
                statusMessage = "Checking storage and locating this game in the collection torrent…"
            )
        )

        return try {
            val selected = _selectedConsoles.value
            check(selected.size == 1) { "Select exactly one system before downloading." }
            val consoleId = selected.single()
            val downloadDirectory = settingsRepository.consoleDownloadDirectories.first()[consoleId]
                ?: settingsRepository.downloadDirectory.first()
            check(downloadDirectory.isNotEmpty() && StorageHelper.isValidUri(context, downloadDirectory)) {
                "Set and grant access to a download folder in settings first."
            }

            // MiNERVA magnets point to collections. Resolve the exact archive path
            // before handing the file to libtorrent so sibling games are not downloaded.
            val file = minervaTorrentFileResolver.resolve(rom, consoleId)
            downloadService.startDownload(file)
            true
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            downloadProgressTracker.updateDownloadFailure(rom.fileName, "Download preparation was cancelled.")
            throw cancelled
        } catch (error: Exception) {
            val message = error.message ?: "Could not prepare this MiNERVA file."
            _minervaError.value = message
            downloadProgressTracker.updateDownloadFailure(rom.fileName, message)
            false
        } finally {
            _minervaDownloadPreparing.value = false
        }
    }

    suspend fun startDownload(fileWithTags: DownloadableFileWithTags, context: Context) {
        val downloadDirectory = settingsRepository.downloadDirectory.first()
        if (downloadDirectory.isEmpty()) {
            ToastUtil.showError(context, "Download directory not configured. Please set a download folder in settings.")
            return
        }

        if (!StorageHelper.isValidUri(context, downloadDirectory)) {
            ToastUtil.showError(context, "Download directory is not accessible. Please check your folder permissions in settings.")
            return
        }

        downloadService.startDownload(fileWithTags.file)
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
