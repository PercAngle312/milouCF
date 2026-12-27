package com.santiifm.milou

import androidx.test.platform.app.InstrumentationRegistry
import com.santiifm.milou.data.local.entity.DownloadableFileEntity
import com.santiifm.milou.data.service.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.File

class OfflineTransferTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun publisherDownload() = runBlocking {
        val tracker = DownloadProgressTracker()
        val (part, file) = DirectProvider.fetch(context,DirectProvider.cityGame,tracker)
        check(part.length()==131072L && file.fileExtension=="gbc")
        check(tracker.getDownloads().single().downloadedBytes==131072L)
        check(part.delete())
    }

    @Test fun transfer() = runBlocking {
        val root = "https://raw.githubusercontent.com/PercAngle312/milouCF/master/tools/fixtures"
        val prefs = context.getSharedPreferences("direct", 0)
        val id = "0".repeat(32)
        val part = DirectProvider.partial(context,id)
        val marker = File(part.path+".hash")
        val tracker = DownloadProgressTracker()
        val file = DownloadableFileEntity(name="Fixture",fileName="Fixture (USA).zip",
            consoleId="nintendo_gamecube",downloadUrl="catalog:$id")
        try {
            prefs.edit().putString("roots","$root/missing\n$root").commit()
            part.writeText("MilouCF HTTPS transfer test. No game data.\n")
            marker.writeText("c227467b247b46696f1ca6de4da0af0e6139d9c2945bbdde7968b3a990bea03b")
            DirectProvider.fetch(context,file,tracker)
            check(part.length()==4300L && tracker.getDownloads().single().progress==1f)
            part.writeBytes(ByteArray(4300))
            check(runCatching { DirectProvider.fetch(context,file,tracker) }.isFailure)
            check(!part.exists())
        } finally {
            part.delete()
            marker.delete()
            prefs.edit().clear().commit()
        }
    }

    @Test fun installThenReadOffline() = runBlocking {
        val service = MinervaArchiveService(context)
        for (system in listOf("nintendo_gamecube","nintendo_nintendo_ds")) {
            val games = service.searchEntireCatalog(system)
            check(games.size > 400 && games.distinctBy { it.id }.size == games.size)
            val game = games.first { it.title.startsWith("Mario Kart") && it.blob.length == 40 }
            val file = CoverCache.file(context,system,game.fileName)
            file.parentFile!!.mkdirs()
            File(file.path+".tmp").writeText("interrupted")
            CoverCache.install(context,system,game)
            val saved = file.lastModified()
            CoverCache.install(context,system,game.copy(artwork="https://invalid.invalid/missing"))
            check(saved == file.lastModified())
            check(android.graphics.BitmapFactory.decodeFile(file.path).width == 300)
        }
    }
}
