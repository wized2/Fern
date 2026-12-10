package com.endroid.fern.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Shares text as a real file through a content URI. Putting a large CSV into EXTRA_TEXT can exceed the
 * binder transaction limit (about 1 MB) and the share sheet then fails without a useful error.
 */
internal object ShareFile {
    private const val DIR = "export"
    private const val KEEP_MS = 24L * 3_600_000L

    /** Writes [text] into the cache (blocking IO: call off the main thread) and returns its content URI. */
    fun write(ctx: Context, name: String, text: String): Uri? = try {
        val dir = File(ctx.cacheDir, DIR).apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - KEEP_MS
        dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
        val file = File(dir, name.filter { c -> c.isLetterOrDigit() || c == '.' || c == '_' || c == '-' })
        file.writeText(text)
        FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
    } catch (_: Exception) {
        null
    }

    fun share(ctx: Context, uri: Uri, mime: String, subject: String, chooserTitle: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, chooserTitle)
        if (ctx !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(chooser) }
    }
}
