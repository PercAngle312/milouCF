package com.santiifm.milou.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads only the APK attached to the latest release in this project's GitHub repository.
 * The release asset's SHA-256 digest is checked before Android's package installer is opened.
 */
object MilouUpdater {
    private const val RELEASE_API =
        "https://api.github.com/repos/PercAngle312/milouCF/releases/latest"
    private const val APK_ASSET_NAME = "milou.apk"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_APK_BYTES = 300L * 1024L * 1024L

    data class UpdateInfo(
        val versionName: String,
        val downloadUrl: String,
        val sha256: String
    )

    sealed interface CheckResult {
        data object UpToDate : CheckResult
        data class Available(val update: UpdateInfo) : CheckResult
    }

    suspend fun checkForUpdate(context: Context): CheckResult = withContext(Dispatchers.IO) {
        val json = readJson(RELEASE_API)
        val assets = json.getJSONArray("assets")
        var selected: JSONObject? = null
        for (index in 0 until assets.length()) {
            val candidate = assets.getJSONObject(index)
            if (candidate.optString("name") == APK_ASSET_NAME) {
                selected = candidate
                break
            }
        }
        val asset = selected ?: error("The latest GitHub release does not contain $APK_ASSET_NAME.")
        val url = asset.getString("browser_download_url")
        require(url.startsWith("https://")) { "Update download must use HTTPS." }
        val digest = asset.optString("digest")
        require(Regex("sha256:[a-fA-F0-9]{64}").matches(digest)) {
            "The release APK has no valid SHA-256 digest. Update blocked."
        }

        val versionName = json.optString("tag_name", "Latest release").removePrefix("v")
        val installedName = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        if (compareVersions(versionName, installedName) <= 0) {
            CheckResult.UpToDate
        } else {
            CheckResult.Available(
                UpdateInfo(
                    versionName = versionName,
                    downloadUrl = url,
                    sha256 = digest.removePrefix("sha256:").lowercase()
                )
            )
        }
    }

    suspend fun downloadAndInstall(context: Context, update: UpdateInfo): String =
        withContext(Dispatchers.IO) {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apk = File(updatesDir, APK_ASSET_NAME)
            download(update.downloadUrl, apk)

            val actualDigest = sha256(apk)
            require(actualDigest.equals(update.sha256, ignoreCase = true)) {
                apk.delete()
                "Update integrity check failed. The APK was not opened."
            }

            val archiveInfo = context.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
                ?: run {
                    apk.delete()
                    error("Downloaded update is not a valid Android APK.")
                }
            require(archiveInfo.packageName == context.packageName) {
                apk.delete()
                "This update is for a different app. Installation blocked."
            }
            val installedCode = currentVersionCode(context)
            val candidateCode = if (Build.VERSION.SDK_INT >= 28) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }
            require(candidateCode > installedCode) {
                apk.delete()
                "No newer app version was found in the release."
            }

            withContext(Dispatchers.Main) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
                ) {
                    val settingsIntent = Intent(
                        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(settingsIntent)
                    "Enable permission to install Milou updates, then tap Install update again."
                } else {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.provider",
                        apk
                    )
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(installIntent)
                    "Verified update downloaded. Confirm installation in Android."
                }
            }
        }

    private fun compareVersions(left: String, right: String): Int {
        val a = Regex("\\d+").findAll(left).map { it.value.toIntOrNull() ?: 0 }.toList()
        val b = Regex("\\d+").findAll(right).map { it.value.toIntOrNull() ?: 0 }.toList()
        for (index in 0 until maxOf(a.size, b.size)) {
            val comparison = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
            if (comparison != 0) return comparison
        }
        return 0
    }

    private fun currentVersionCode(context: Context): Long {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    private fun readJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "Milou-Android-Updater")
        }
        try {
            require(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "GitHub update check failed (HTTP ${connection.responseCode})."
            }
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun download(address: String, destination: File) {
        require(address.startsWith("https://")) { "Update download must use HTTPS." }
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Milou-Android-Updater")
        }
        try {
            require(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "Update download failed (HTTP ${connection.responseCode})."
            }
            require(connection.url.protocol.equals("https", ignoreCase = true)) {
                "Update server redirected away from HTTPS. Download blocked."
            }
            val declaredLength = connection.contentLengthLong
            require(declaredLength <= MAX_APK_BYTES) { "Update APK is larger than the allowed size." }
            var total = 0L
            connection.inputStream.use { input ->
                destination.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_APK_BYTES) { "Update APK is larger than the allowed size." }
                        output.write(buffer, 0, count)
                    }
                }
            }
        } catch (error: Exception) {
            destination.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
