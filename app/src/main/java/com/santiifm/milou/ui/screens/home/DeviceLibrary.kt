package com.santiifm.milou.ui.screens.home

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.santiifm.milou.util.ConsoleFormatter
import com.santiifm.milou.util.FileParsingUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class DeviceGame(val system: String, val file: String, val uri: Uri)
data class DeviceLibrary(val games: List<DeviceGame> = emptyList(), val warning: String? = null)

private val extensions = setOf("7z","zip","rar","iso","cso","chd","cue","gdi","bin","img","pbp",
    "rvz","gcm","gcz","ciso","nkit","gb","gbc","gba","nes","sfc","smc","n64","z64","v64",
    "nds","3ds","cia","cci","md","smd","gen","sms","cdi","m3u","wbfs","wad","gg","pce")

// Query entire directories with a single provider call. Never create folders during discovery.
suspend fun scanLibrary(context: Context, root: String, overrides: Map<String, String>,
                        ids: List<String>): DeviceLibrary = withContext(Dispatchers.IO) {
    val games = linkedMapOf<Uri, DeviceGame>()
    var warning: String? = if (root.isBlank()) "Choose your ROMs folder in Settings." else null
    val folders = ids.filterNot { overrides.containsKey(it) }.associateBy {
        FileParsingUtils.sanitizeFolderName(ConsoleFormatter.getConsoleFolderName(it)).lowercase()
    }
    suspend fun read(tree: Uri, parent: String, system: String?) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        val pending = mutableListOf<Pair<String,String>>()
        context.contentResolver.query(children, columns, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val doc = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                if (c.getString(2) == Document.MIME_TYPE_DIR) {
                    if (system == null) folders[name.lowercase()]?.let { pending.add(doc to it) }
                } else if (!name.startsWith('.') && name.substringAfterLast('.', "").lowercase() in extensions) {
                    val uri = DocumentsContract.buildDocumentUriUsingTree(tree, doc)
                    games[uri] = DeviceGame(system.orEmpty(), name, uri)
                }
            }
        } ?: error("Folder unavailable")
        for ((child, id) in pending) read(tree, child, id)
    }
    for ((id, location) in listOf(null to root) + overrides.toList()) {
        if (location.isBlank()) continue
        try {
            val uri = Uri.parse(location)
            read(uri, DocumentsContract.getTreeDocumentId(uri), id)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            warning = "A folder could not be read. Check access in Settings or Sources."
        }
    }
    DeviceLibrary(games.values.sortedBy { it.file.lowercase() }, warning)
}
