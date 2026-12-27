package com.santiifm.milou.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.net.URL
import java.security.MessageDigest

object CoverCache {
    private fun ByteArray.hex() = joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }

    fun file(context: Context, system: String, name: String): File {
        val key = MessageDigest.getInstance("SHA-256").digest((system + "/" + name.substringBeforeLast('.').substringBefore(" (USA").substringBefore(" (World").lowercase()).toByteArray()).hex()
        return File(context.noBackupFilesDir, "art/$key.webp")
    }

    fun install(context: Context, system: String, game: MinervaRom) {
        val target = file(context, system, game.fileName)
        target.parentFile!!.mkdirs()
        val marker = File(target.path + ".version")
        if (target.length() > 0 && marker.isFile && marker.readText() == game.blob) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.path, bounds)
            if (bounds.outWidth == 300 && bounds.outHeight > 0) return
        }
        val connection = URL(game.artwork).openConnection().apply {
            connectTimeout = 6000
            readTimeout = 12000
        }
        val bytes = connection.getInputStream().use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16384)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                require(output.size() + n <= 5_000_000)
                output.write(buffer, 0, n)
            }
            output.toByteArray()
        }
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update("blob ${bytes.size}\u0000".toByteArray())
        if (!game.blob.startsWith("https://art.gametdb.com/")) check(digest.digest(bytes).hex() == game.blob)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        require(opts.outWidth in 32..6000 && opts.outHeight in 32..6000 && opts.outHeight <= 4 * opts.outWidth)
        opts.inJustDecodeBounds = false
        while (opts.outWidth / opts.inSampleSize.coerceAtLeast(1) > 720)
            opts.inSampleSize = opts.inSampleSize.coerceAtLeast(1) * 2
        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts))
        val scaled = Bitmap.createScaledBitmap(bitmap, 300, (300 * bitmap.height / bitmap.width).coerceAtLeast(1), true)
        val tmp = File.createTempFile("cover", ".tmp", target.parentFile)
        try {
            tmp.outputStream().use { check(scaled.compress(Bitmap.CompressFormat.WEBP, 74, it)) }
            check(tmp.renameTo(target))
            marker.writeText(game.blob)
        } finally {
            tmp.delete()
            scaled.recycle()
            if (scaled !== bitmap) bitmap.recycle()
        }
    }
}
