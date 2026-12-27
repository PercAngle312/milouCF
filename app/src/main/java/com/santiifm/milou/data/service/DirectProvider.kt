package com.santiifm.milou.data.service

import android.content.Context
import com.santiifm.milou.data.local.entity.DownloadableFileEntity
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import org.json.JSONObject

internal object DirectProvider {
    const val CITY = "9422ee2ca7b7ea1d46b58b2a429fff3f"
    val cityGame = DownloadableFileEntity(name = "µCity 1.3", fileName = "uCity (World) (v1.3).gbc",
        consoleId = "nintendo_gameboy_color", downloadUrl = "catalog:$CITY", fileExtension = "gbc")

    private fun cityRecord() = JSONObject()
        .put("id", CITY).put("release", cityGame.fileName.substringBeforeLast('.'))
        .put("url", "https://github.com/AntonioND/ucity/releases/download/v1.3/ucity.gbc")
        .put("bytes", 131072).put("extension","gbc")
        .put("sha256","9422ee2ca7b7ea1d46b58b2a429fff3f354dfd3e732dee1e7ae6220f148ce6e0")

    fun partial(context: Context, id: String): File {
        require(id.matches(Regex("[a-f0-9]{32}")))
        return File(context.noBackupFilesDir, "$id.part")
    }

    private fun connect(address: String, offset: Long = 0): HttpsURLConnection {
        var url = URL(address)
        repeat(6) {
            require(url.protocol == "https" && url.userInfo == null && url.host.isNotBlank())
            val c = url.openConnection() as HttpsURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 10000
            c.readTimeout = 20000
            c.setRequestProperty("Accept-Encoding", "identity")
            if (offset > 0) c.setRequestProperty("Range", "bytes=$offset-")
            try {
                when (val code = c.responseCode) {
                    200, 206 -> return c
                    301,302,303,307,308 -> url = URL(url, requireNotNull(c.getHeaderField("Location")))
                    else -> error("Provider returned HTTP $code.")
                }
            } catch (e: Exception) { c.disconnect(); throw e }
            c.disconnect()
        }
        error("Too many redirects.")
    }

    private fun record(root: String, id: String): JSONObject {
        val index = connect("$root/$id.json")
        return try {
            index.inputStream.bufferedReader().use { reader ->
                val text = StringBuilder()
                while (true) {
                    val ch = reader.read()
                    if (ch == -1) break
                    require(text.length < 16384)
                    text.append(ch.toChar())
                }
                JSONObject(text.toString())
            }
        } finally { index.disconnect() }
    }

    suspend fun fetch(context: Context, file: DownloadableFileEntity, tracker: DownloadProgressTracker): Pair<File, DownloadableFileEntity> {
        val roots = if (file == cityGame) listOf("builtin") else context.getSharedPreferences("direct",0).getString("roots","").orEmpty()
            .lines().map { it.trim().trimEnd('/') }.filter { it.isNotEmpty() }.distinct()
        check(roots.isNotEmpty()) { "Add an authorized HTTPS repository in Settings, then retry." }
        val id = file.downloadUrl.removePrefix("catalog:")
        val part = partial(context,id)
        val marker = File(part.path+".hash")
        var reason = "No matching file."
        for (root in roots) {
            currentCoroutineContext().ensureActive()
            try {
                val row = if (file == cityGame) cityRecord() else record(root, id)
                val ext = row.getString("extension").lowercase()
                val size = row.getLong("bytes")
                val hash = row.getString("sha256").lowercase()
                require(row.getString("id") == id && row.getString("release") == file.fileName.substringBeforeLast('.'))
                require(ext in setOf("zip","7z","chd","iso","rvz","nds","3ds","nes","sfc","gba","gb","gbc","sms","md","z64","n64","cso","gcm","bin"))
                require(size in 1..(32L shl 30) && hash.matches(Regex("[0-9a-f]{64}")))
                if (!marker.isFile || marker.readText() != hash || part.length() > size) {
                    check(!part.exists() || part.delete())
                    marker.writeText(hash)
                }
                val actual = file.copy(fileSize=size, fileExtension=ext)
                tracker.addDownload(com.santiifm.milou.data.model.DownloadItemModel(actual.name, actual.fileName, 0f, 0f, size, 0L, com.santiifm.milou.data.model.DownloadStatus.DOWNLOADING))
                if (part.length() < size) {
                    val c = connect(row.getString("url"),part.length())
                    try {
                        val append = c.responseCode == 206
                        var count = if (append) part.length() else 0L
                        if (append) require(c.getHeaderField("Content-Range") == "bytes $count-${size-1}/$size")
                        var last = android.os.SystemClock.elapsedRealtime()
                        var previous = count
                        c.inputStream.use { input ->
                            FileOutputStream(part, append).buffered().use { output ->
                                val buffer = ByteArray(65536)
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val n = input.read(buffer)
                                    if (n < 0) break
                                    count += n
                                    require(count <= size)
                                    output.write(buffer,0,n)
                                    val now = android.os.SystemClock.elapsedRealtime()
                                    if (now-last >= 500 || count == size) {
                                        val speed = (count-previous)*1000f/(now-last).coerceAtLeast(1)/1048576f
                                        tracker.updateDownloadProgress(file.fileName,count.toFloat()/size,speed,count)
                                        last = now
                                        previous = count
                                    }
                                }
                            }
                        }
                        check(count == size) { "Incomplete transfer. Retry to resume." }
                    } finally { c.disconnect() }
                }
                val md = MessageDigest.getInstance("SHA-256")
                part.inputStream().use { input ->
                    val b = ByteArray(131072)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(b)
                        if (n < 0) break
                        md.update(b,0,n)
                    }
                }
                if (md.digest().joinToString("") { "%02x".format(it) } != hash) {
                    part.delete()
                    error("SHA-256 mismatch. Rejected file.")
                }
                return part to actual
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                reason = when (e) {
                    is IllegalStateException -> e.message ?: "Invalid response."
                    is java.io.IOException -> "Connection or storage error. Check Wi-Fi and free space."
                    else -> "Invalid provider record or mismatched edition."
                }
            }
        }
        error("All providers failed. $reason")
    }
}
