package com.santiifm.milou.data.service

import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class GameSynopsis(val title: String, val description: String, val sourceUrl: String)

@Singleton
class GameSynopsisService @Inject constructor() {
    /**
     * Uses Wikipedia's public search and summary endpoints. No API key or account
     * is required; a missing match is represented as null rather than guessed.
     */
    suspend fun lookup(title: String, consoleName: String): GameSynopsis? =
        withContext(Dispatchers.IO) {
            val query = URLEncoder.encode("$title video game $consoleName", "UTF-8")
            val searchUrl = URL("https://en.wikipedia.org/w/rest.php/v1/search/page?q=$query&limit=5")
            val search = request(searchUrl) ?: return@withContext null
            val candidates = search.get("pages")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: return@withContext null
            val titleKey = title.lowercase().filter { it.isLetterOrDigit() }
            val match = candidates.firstOrNull { item ->
                val candidate = item.asJsonObject.get("title")?.asString.orEmpty()
                    .lowercase().filter { it.isLetterOrDigit() }
                candidate == titleKey
            } ?: candidates.firstOrNull { item ->
                val candidate = item.asJsonObject.get("title")?.asString.orEmpty()
                    .lowercase().filter { it.isLetterOrDigit() }
                candidate.startsWith(titleKey) || titleKey.startsWith(candidate)
            }
            // Never display a synopsis for an unrelated search result.
            val pageTitle = match?.asJsonObject?.get("title")?.asString ?: return@withContext null
            val encodedPage = URLEncoder.encode(pageTitle.replace(' ', '_'), "UTF-8")
            val summary = request(URL("https://en.wikipedia.org/api/rest_v1/page/summary/$encodedPage"))
                ?: return@withContext null
            val extract = summary.get("extract")?.takeIf { it.isJsonPrimitive }?.asString
                ?.takeIf { it.isNotBlank() } ?: return@withContext null
            val canonicalTitle = summary.get("title")?.asString ?: pageTitle
            val source = summary.get("content_urls")?.asJsonObject
                ?.get("desktop")?.asJsonObject?.get("page")?.asString
                ?: "https://en.wikipedia.org/wiki/$encodedPage"
            GameSynopsis(canonicalTitle, extract, source)
        }

    private fun request(url: URL) = try {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 18_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MilouAndroid/1.0 (game catalog; contact: github.com/PercAngle312/milouCF)")
        }
        try {
            if (connection.responseCode !in 200..299) null
            else connection.inputStream.bufferedReader().use { JsonParser.parseString(it.readText()).asJsonObject }
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}
