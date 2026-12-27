package com.santiifm.milou.data.service

import android.content.Context
import android.net.Uri
import android.util.Log
import com.santiifm.milou.util.ArchiveExtractionUtils
import com.santiifm.milou.util.Constants
import com.santiifm.milou.util.StorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.IInStream
import net.sf.sevenzipjbinding.ISeekableStream
import net.sf.sevenzipjbinding.ISequentialOutStream
import net.sf.sevenzipjbinding.PropID
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ArchiveExtractorService"

@Singleton
class ArchiveExtractorService @Inject constructor() {

    /**
     * Extracts an archive from a SAF URI (used for HTTP downloads where the file
     * lands in SAF storage directly).
     */
    suspend fun extractArchive(
        context: Context,
        archiveUri: Uri,
        destinationUri: Uri,
        subPath: String = "",
        onProgress: (Float) -> Unit = {}
    ): List<String> = withContext(Dispatchers.IO) {
        val extractDir = File(context.cacheDir, "extraction_temp/${java.util.UUID.randomUUID()}")
        extractDir.mkdirs()

        try {
            // Open the SAF archive as a seekable FileChannel — no need to copy the archive
            // to a temp file first, saving potentially gigabytes of cache space.
            val pfd = context.contentResolver.openFileDescriptor(archiveUri, "r")
                ?: return@withContext emptyList<String>().also {
                    Log.e(TAG, "Could not open file descriptor for $archiveUri")
                }

            val cachedFiles = pfd.use {
                FileInputStream(it.fileDescriptor).use { fis ->
                    extractToCache(fis, extractDir, onProgress)
                }
            }
            if (cachedFiles.isEmpty()) return@withContext emptyList<String>()

            copyToSaf(context, cachedFiles, destinationUri, subPath)
        } catch (e: Throwable) {
            Log.e(TAG, "Extraction failed: ${e.message}", e)
            emptyList()
        } finally {
            extractDir.deleteRecursively()
        }
    }

    /**
     * Extracts an archive that is already on the local filesystem (used for torrent
     * downloads where the file lives in cacheDir). Avoids writing the compressed
     * archive to SAF at all — extracts straight to a temp dir then copies to SAF.
     */
    suspend fun extractArchiveFile(
        context: Context,
        archiveFile: File,
        destinationUri: Uri,
        subPath: String = "",
        onProgress: (Float) -> Unit = {}
    ): List<String> = withContext(Dispatchers.IO) {
        val extractDir = File(context.cacheDir, "extraction_temp/${java.util.UUID.randomUUID()}")
        extractDir.mkdirs()

        try {
            val cachedFiles = FileInputStream(archiveFile).use { fis ->
                extractToCache(fis, extractDir, onProgress)
            }
            if (cachedFiles.isEmpty()) return@withContext emptyList<String>()

            copyToSaf(context, cachedFiles, destinationUri, subPath)
        } catch (e: Throwable) {
            Log.e(TAG, "Extraction of ${archiveFile.name} failed: ${e.message}", e)
            emptyList()
        } finally {
            extractDir.deleteRecursively()
        }
    }

    private fun extractToCache(
        fis: FileInputStream,
        extractDir: File,
        onProgress: (Float) -> Unit
    ): List<File> {
        val results = mutableListOf<File>()
        val channel = fis.channel
        val channelSize = channel.size()

        // Implement IInStream over a FileChannel so SevenZip can seek through the archive
        // without requiring a copy to a RandomAccessFile.
        val inStream = object : IInStream {
            override fun read(data: ByteArray): Int {
                val n = channel.read(ByteBuffer.wrap(data))
                return if (n == -1) 0 else n
            }

            override fun seek(offset: Long, seekOrigin: Int): Long {
                val newPos = when (seekOrigin) {
                    ISeekableStream.SEEK_SET -> offset
                    ISeekableStream.SEEK_CUR -> channel.position() + offset
                    ISeekableStream.SEEK_END -> channelSize + offset
                    else -> throw SevenZipException("Unknown seek origin: $seekOrigin")
                }
                channel.position(newPos)
                return channel.position()
            }

            override fun close() {
                // The channel is closed by the FileInputStream.use block
            }
        }

        try {
            SevenZip.openInArchive(null, inStream).use { archive ->
                val total = archive.numberOfItems
                require(total > 0 && ArchiveExtractionUtils.validateEntryCount(total))
                val seen = mutableSetOf<String>()
                var remaining = minOf(32L shl 30, extractDir.usableSpace - (64L shl 20))

                archive.extract(null, false, object : IArchiveExtractCallback {
                    var out: OutputStream? = null
                    var dest: File? = null
                    var skip = false
                    var done = 0

                    override fun getStream(index: Int, mode: ExtractAskMode): ISequentialOutStream? {
                        val isFolder = archive.getProperty(index, PropID.IS_FOLDER) as? Boolean ?: false
                        if (isFolder) { skip = true; return null }

                        val rawPath = (archive.getProperty(index, PropID.PATH) as? String) ?: "file_$index"
                        val name = safeEntryName(rawPath)
                        require(seen.add(name.lowercase()))
                        val file = File(extractDir, name)
                        require(file.canonicalFile.parentFile == extractDir.canonicalFile)
                        dest = file
                        val stream = BufferedOutputStream(FileOutputStream(file), Constants.EXTRACTION_BUFFER_SIZE)
                        out = stream
                        skip = false

                        return ISequentialOutStream { data ->
                            remaining -= data.size
                            require(remaining >= 0)
                            stream.write(data)
                            data.size }
                    }

                    override fun prepareOperation(mode: ExtractAskMode) {}

                    override fun setOperationResult(result: ExtractOperationResult) {
                        out?.close()
                        out = null

                        if (!skip && result == ExtractOperationResult.OK) {
                            dest?.let { results.add(it); done++ }
                            onProgress(if (total > 0) done.toFloat() / total else 1f)
                        } else if (!skip) {
                            error("Invalid archive entry: $result")
                        }
                        dest = null
                        skip = false
                    }

                    override fun setCompleted(complete: Long) {}
                    override fun setTotal(total: Long) {}
                })
            }
        } catch (e: SevenZipException) {
            throw e
        }

        return results
    }

    private fun copyToSaf(
        context: Context,
        files: List<File>,
        destinationUri: Uri,
        subPath: String
    ): List<String> {
        val created = mutableListOf<androidx.documentfile.provider.DocumentFile>()
        try {
            for (file in files) {
                val doc = StorageHelper.createFile(context = context, uriString = destinationUri.toString(),
                    subPath = subPath, fileName = file.name, overwrite = false)
                    ?: error("Destination exists or cannot be created.")
                created.add(doc)
                val written = requireNotNull(context.contentResolver.openOutputStream(doc.uri)).use { out ->
                    file.inputStream().use { it.copyTo(out, Constants.EXTRACTION_BUFFER_SIZE) }
                }
                check(written == file.length())
            }
            return files.map { it.name }
        } catch (e: Throwable) {
            created.forEach { runCatching { it.delete() } }
            throw e
        }
    }
}

internal fun safeEntryName(path: String): String {
    val parts = path.replace(92.toChar(), '/').split('/')
    require(parts.none { it.isBlank() || it.trim() in setOf(".", "..") ||
        ':' in it || it.any { c -> c.code < 32 } })
    val name = parts.last()
    require(name.substringAfterLast('.').lowercase() !in
        setOf("apk","dex","sh","exe","bat","cmd","so","sav","srm","state"))
    return name
}
