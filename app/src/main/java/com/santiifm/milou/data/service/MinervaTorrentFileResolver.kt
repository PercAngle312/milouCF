package com.santiifm.milou.data.service

import com.santiifm.milou.data.local.entity.DownloadableFileEntity
import org.libtorrent4j.TorrentInfo
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Converts a MiNERVA result into Milou's existing selective-torrent download model.
 *
 * A MiNERVA magnet can represent a very large collection. This resolver only
 * returns a downloadable entity after finding the exact archive path in the
 * torrent metadata. A missing or ambiguous path is a hard failure.
 */
@Singleton
class MinervaTorrentFileResolver @Inject constructor(
    private val metadataFetcher: TorrentMetadataFetcher
) {
    suspend fun resolve(rom: MinervaRom, consoleId: String): DownloadableFileEntity {
        require(rom.isNtscU && !rom.isExcludedRelease) {
            "Only eligible NTSC-U retail releases can be resolved"
        }
        require(consoleId.isNotBlank()) { "A Milou console ID is required" }

        val info = metadataFetcher.fetch(rom.magnet)
        val paths = (0 until info.numFiles()).map { info.files().filePath(it) }
        val fileIndex = findExactFileIndex(paths, rom.archivePath)
            ?: throw IllegalStateException(
                "MiNERVA path was not found uniquely in its collection torrent: ${rom.archivePath}"
            )

        val fileName = paths[fileIndex].replace('\\\\', '/').substringAfterLast('/')
        val size = info.files().fileSize(fileIndex)
        require(size > 0L) { "Selected torrent entry has no data: ${rom.archivePath}" }

        return DownloadableFileEntity(
            name = rom.title,
            fileName = fileName,
            consoleId = consoleId,
            downloadUrl = rom.magnet,
            fileSize = size,
            fileExtension = fileName.substringAfterLast('.', "").lowercase(),
            torrentFileIndex = fileIndex,
            torrentMagnet = rom.magnet
        )
    }

    companion object {
        /**
         * Prefer a byte-for-byte path match. Case-insensitive matching is only
         * accepted when it identifies exactly one entry, preventing accidental
         * selection of a similarly named sibling.
         */
        internal fun findExactFileIndex(paths: List<String>, archivePath: String): Int? {
            fun normalize(path: String) = path.replace('\\\\', '/').removePrefix("./").trimStart('/')

            val expected = normalize(archivePath)
            val exact = paths.indices.filter { normalize(paths[it]) == expected }
            if (exact.size == 1) return exact.single()
            if (exact.size > 1) return null

            val folded = paths.indices.filter {
                normalize(paths[it]).equals(expected, ignoreCase = true)
            }
            return folded.singleOrNull()
        }
    }
}
