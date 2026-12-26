package com.santiifm.milou.data.service

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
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
class MinervaArchiveService @Inject constructor() {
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
                hasMore = rawRows.size >= PAGE_SIZE
            )
        } catch (error: Exception) {
            Log.w(TAG, "MiNERVA search failed", error)
            throw error
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val API_BASE = "https://minerva-archive.org/v1/api/rom/search"
        const val PAGE_SIZE = 100

        /**
         * Milou's bundled console IDs mapped to MiNERVA's own filter vocabulary.
         * These are not interchangeable with Milou's short display names.
         */
        fun consoleFilterFor(consoleId: String): String? = when (consoleId.lowercase()) {
            "nintendo_gameboy_advance" -> "Nintendo Game Boy Advance"
            "nintendo_gameboy_color" -> "Nintendo Game Boy Color"
            "nintendo_gameboy" -> "Nintendo Game Boy"
            "nintendo_super_nintendo_entertainment_system" -> "Nintendo Super Famicom & Super Entertainment System"
            "nintendo_nintendo_64" -> "Nintendo 64"
            "nintendo_nintendo_entertainment_system" -> "Nintendo Entertainment System"
            "nintendo_nintendo_ds" -> "Nintendo DS"
            "nintendo_nintendo_3ds" -> "Nintendo 3DS"
            "nintendo_gamecube" -> "Nintendo GameCube"
            "sony_playstation_portable" -> "Sony PlayStation Portable"
            "sony_playstation_2" -> "Sony PlayStation 2"
            "sony_playstation" -> "Sony PlayStation"
            "sega_master_system" -> "Sega Master System"
            "sega_genesis" -> "Sega Mega Drive"
            "sega_dreamcast" -> "Sega Dreamcast"
            "sega_cd" -> "Sega CD"
            else -> null
        }
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 45_000
        private const val TAG = "MinervaArchive"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        internal fun parseSearchResponse(body: String): List<MinervaRom> {
            val rows = when (val json = body.trim().firstOrNull()) {
                '[' -> JSONArray(body)
                '{' -> {
                    val root = JSONObject(body)
                    when {
                        root.has("results") -> root.getJSONArray("results")
                        root.has("data") -> root.getJSONArray("data")
                        else -> JSONArray()
                    }
                }
                else -> JSONArray()
            }

            return buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.optJSONObject(index) ?: continue
                    val path = row.optString("full_path").takeIf { it.isNotBlank() } ?: continue
                    val magnet = row.optString("magnet").takeIf { it.startsWith("magnet:?") } ?: continue
                    val normalizedPath = path.replace('\\', '/')
                    val filename = normalizedPath.substringAfterLast('/')
                    add(
                        MinervaRom(
                            id = row.optString("id", ""),
                            archivePath = normalizedPath,
                            fileName = filename,
                            title = filename.substringBeforeLast('.', filename)
                                .replace(Regex("\\s*\\([^)]*\\)"), "")
                                .trim(),
                            magnet = magnet,
                            torrentId = row.optString("so_id", "")
                        )
                    )
                }
            }
        }
    }
}

data class MinervaSearchPage(val results: List<MinervaRom>, val hasMore: Boolean)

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
    val isNtscU: Boolean
        get() {
            val name = fileName.uppercase()
            return Regex("\\((USA|US)(?:[, )])").containsMatchIn(name)
        }

    val isExcludedRelease: Boolean
        get() {
            val name = fileName.lowercase()
            val blockedPatterns = listOf(
                "hacks?", "protos?", "prototypes?", "betas?", "demos?",
                "translations?", "translated", "pirated?", "unlicensed",
                "homebrew", "samples?", "unofficial"
            )
            return blockedPatterns.any { pattern ->
                Regex("(?:^|[\\s._(-])(?:$pattern)(?:$|[\\s._)-])", RegexOption.IGNORE_CASE)
                    .containsMatchIn(name)
            }
        }
}

class MinervaApiException(message: String) : Exception(message)
