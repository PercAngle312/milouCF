package com.santiifm.milou.data.service

import android.util.Log
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Read-only client for MiNERVA's public ROM search API.
 *
 * MiNERVA returns file rows with a collection-level magnet and the archive
 * path of the matching file. The magnet itself is NOT a direct file URL.
 * Callers must use [MinervaRom.archivePath] with a torrent client's
 * selective-file support; never hand the collection magnet to a normal
 * "download this game" flow.
 */
@Singleton
class MinervaArchiveService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val cachePrefs by lazy { context.getSharedPreferences("minerva_catalog_cache", Context.MODE_PRIVATE) }
    private val gson = Gson()
    suspend fun search(
        query: String = "",
        console: String = "",
        offset: Int = 0,
        pageSize: Int = PAGE_SIZE
    ): List<MinervaRom> = searchPage(query, console, offset, pageSize).results

    suspend fun searchPage(
        query: String = "",
        console: String = "",
        offset: Int = 0,
        pageSize: Int = PAGE_SIZE
    ): MinervaSearchPage = withContext(Dispatchers.IO) {
        require(offset >= 0) { "Offset cannot be negative" }
        require(pageSize in 1..100) { "Page size must be between 1 and 100" }

        val params = linkedMapOf(
            "query" to query,
            "offset" to offset.toString(),
            "tokenised" to "false",
            "group" to "",
            "console" to console,
            "region" to "USA"
        )
        val queryString = params.entries.joinToString("&") { (key, value) ->
            "${key}=${URLEncoder.encode(value, "UTF-8")}"
        }
        val connection = (URL("$API_BASE?$queryString").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }

        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw MinervaApiException("MiNERVA returned HTTP $status: ${body.take(240)}")
            }
            val rawRows = parseSearchResponse(body)
            MinervaSearchPage(
                results = rawRows.asSequence()
                    .filter { it.isNtscU && !it.isExcludedRelease }
                    .take(pageSize)
                    .toList(),
                hasMore = rawRows.size >= PAGE_SIZE,
                pageKey = rawRows.joinToString("\n") { it.archivePath }
            )
        } catch (error: Exception) {
            Log.w(TAG, "MiNERVA search failed", error)
            throw error
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Loads the complete eligible catalog for a console. MiNERVA paginates each
     * console alias independently, so walk every page before merging aliases.
     * The UI can then browse the catalog without requiring a search or Load More.
     */
    suspend fun searchEntireCatalog(consoleId: String): List<MinervaRom> =
        withContext(Dispatchers.IO) {
            val cacheKey = "catalog_$consoleId"
            val cachedJson = cachePrefs.getString(cacheKey, null)
            if (!cachedJson.isNullOrBlank()) {
                val type = object : TypeToken<List<MinervaRom>>() {}.type
                runCatching { gson.fromJson<List<MinervaRom>>(cachedJson, type) }
                    .getOrNull()?.takeIf { it.isNotEmpty() }?.let { cached ->
                        return@withContext deduplicateGames(cached.filter { it.isNtscU && !it.isExcludedRelease })
                    }
            }
            val aliases = consoleFiltersFor(consoleId)
            require(aliases.isNotEmpty()) { "MiNERVA does not support this console yet." }
            val merged = linkedMapOf<String, MinervaRom>()
            for (alias in aliases) {
                var offset = 0
                val seenPages = hashSetOf<String>()
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val page = searchPage(console = alias, offset = offset, pageSize = PAGE_SIZE)
                    page.results.forEach { merged.putIfAbsent(it.archivePath, it) }
                    if (!page.hasMore) break
                    check(seenPages.add(page.pageKey)) { "The catalog repeated a page. Please retry later." }
                    offset += PAGE_SIZE
                }
            }
            deduplicateGames(merged.values).also { games ->
                if (games.isNotEmpty()) cachePrefs.edit().putString(cacheKey, gson.toJson(games)).commit()
            }
        }

    companion object {
        const val API_BASE = "https://minerva-archive.org/v1/api/rom/search"
        const val PAGE_SIZE = 100

        /**
         * Different MiNERVA archive paths can describe the same USA release
         * (for example, alternate collection folders or revision-labelled copies).
         * Keep one representative per normalized game title for a clean catalog.
         */
        private val edition = Regex("""\s*\((?:Rev(?:ision)?\s*[0-9A-Z]+|v\d+(?:\.\d+)*)\)""", RegexOption.IGNORE_CASE)

        fun deduplicateGames(roms: Iterable<MinervaRom>): List<MinervaRom> {
            fun key(rom: MinervaRom): String =
                rom.fileName
                    .replace(edition, "")
                    .replace(Regex("""\.[A-Za-z0-9]{1,8}$"""), "")
                    .replace(Regex("""\s*\((?:USA|US)(?:[^)]*)\)""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\s*\[[^]]*]"""), "")
                    .lowercase()
                    .replace(Regex("[^a-z0-9]"), "")
            fun preference(rom: MinervaRom): Int {
                val name = rom.fileName.lowercase()
                return when {
                    edition.containsMatchIn(name) -> 3
                    " (usa)." in name || "(usa)" in name -> 0
                    "(us)" in name -> 1
                    else -> 2
                }
            }
            return roms
                .groupBy(::key)
                .values
                .mapNotNull { copies -> copies.minByOrNull(::preference) }
                .sortedBy { it.title.lowercase() }
        }

        /**
         * Milou's bundled console IDs mapped to MiNERVA's own filter vocabulary.
         * These are not interchangeable with Milou's short display names.
         */
        fun consoleFiltersFor(consoleId: String): List<String> = when (consoleId.lowercase()) {
            "nintendo_nintendo_entertainment_system" -> listOf(
                "Nintendo Entertainment System", "Nintendo Famicom"
            )
            "nintendo_super_nintendo_entertainment_system" -> listOf(
                "Super Nintendo Entertainment System", "Nintendo Super Famicom"
            )
            "nintendo_nintendo_64" -> listOf("Nintendo 64")
            "nintendo_gameboy" -> listOf("Nintendo Game Boy", "Game Boy")
            "nintendo_gameboy_color" -> listOf("Nintendo Game Boy Color", "Game Boy Color")
            "nintendo_gameboy_advance" -> listOf("Nintendo Game Boy Advance")
            "nintendo_nintendo_ds" -> listOf("Nintendo DS")
            "nintendo_nintendo_3ds" -> listOf("Nintendo 3DS")
            "nintendo_gamecube" -> listOf("Nintendo GameCube")
            "sony_playstation" -> listOf("Sony PlayStation")
            "sony_playstation_2" -> listOf("Sony PlayStation 2")
            "sony_playstation_portable" -> listOf("Sony PlayStation Portable", "Sony PSP")
            "sega_master_system" -> listOf(
                "Sega Master System", "Master System", "Sega Mark III & Master System"
            )
            "sega_genesis" -> listOf(
                "Sega Mega Drive", "Sega Genesis", "Sega Mega Drive - Genesis",
                "Sega Mega Drive & Genesis"
            )
            "sega_dreamcast" -> listOf("Sega Dreamcast")
            "sega_cd" -> listOf("Sega CD", "Sega Mega CD", "Mega CD & Sega CD")
            else -> emptyList()
        }
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 45_000
        private const val TAG = "MinervaArchive"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        internal fun parseSearchResponse(body: String): List<MinervaRom> {
            val parsed = JsonParser.parseString(body.trim())
            val rows: JsonArray = when {
                parsed.isJsonArray -> parsed.asJsonArray
                parsed.isJsonObject -> {
                    val root = parsed.asJsonObject
                    sequenceOf("results", "data")
                        .mapNotNull { root.get(it) }
                        .firstOrNull { it.isJsonArray }
                        ?.asJsonArray ?: JsonArray()
                }
                else -> JsonArray()
            }

            fun JsonElement?.stringOrEmpty(): String {
                return if (this == null || isJsonNull) "" else asString
            }

            return buildList {
                for (row in rows) {
                    if (!row.isJsonObject) continue
                    val obj = row.asJsonObject
                    val path = obj.get("full_path").stringOrEmpty().takeIf { it.isNotBlank() } ?: continue
                    val magnet = obj.get("magnet").stringOrEmpty().takeIf { it.startsWith("magnet:?") } ?: continue
                    val normalizedPath = path.replace('\\', '/')
                    val filename = normalizedPath.substringAfterLast('/')
                    add(
                        MinervaRom(
                            id = obj.get("id").stringOrEmpty(),
                            archivePath = normalizedPath,
                            fileName = filename,
                            title = filename.substringBeforeLast('.', filename)
                                .replace(Regex("\\s*\\([^)]*\\)"), "")
                                .trim(),
                            magnet = magnet,
                            torrentId = obj.get("so_id").stringOrEmpty()
                        )
                    )
                }
            }
        }
    }
}

data class MinervaSearchPage(val results: List<MinervaRom>, val hasMore: Boolean, val pageKey: String = "")

data class MinervaRom(
    val id: String,
    /** Exact relative path returned by MiNERVA; required for selective torrent downloads. */
    val archivePath: String,
    val fileName: String,
    val title: String,
    /** Collection magnet shared by many search rows, not a direct per-ROM URL. */
    val magnet: String,
    val torrentId: String
) {
    val isNtscU: Boolean get() = usRegion.containsMatchIn(fileName)
    val isExcludedRelease: Boolean get() = excluded.containsMatchIn(fileName)

    private companion object {
        val usRegion = Regex("""\((USA|US)(?:[, )])""", RegexOption.IGNORE_CASE)
        val excluded = Regex(
            """(?:^|[\s._(\[-])(?:bonus disc|debug|hacks?|protos?|prototypes?|betas?|demos?|translations?|translated|pirated?|unlicensed|homebrew|samples?|unofficial|preview|alpha\s*\d+|unl)(?:$|[\s._)\]-])""",
            RegexOption.IGNORE_CASE
        )
    }
}

class MinervaApiException(message: String) : Exception(message)
