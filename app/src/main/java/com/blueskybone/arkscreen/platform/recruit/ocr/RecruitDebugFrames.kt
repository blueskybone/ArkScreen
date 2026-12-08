package com.blueskybone.arkscreen.platform.recruit.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val filenameTime = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")

internal suspend fun saveDebugFrames(
    context: Context, folder: String, screen: Bitmap, roi: Bitmap, details: String,
) = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    var partial: Uri? = null
    try {
        val tree = Uri.parse(folder)
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val name = "recruit-${LocalDateTime.now().format(filenameTime)}.zip"
        val target = DocumentsContract.createDocument(resolver, parent, "application/zip", name)
            ?: throw IOException("Cannot create debug archive")
        partial = target
        val stream = resolver.openOutputStream(target) ?: throw IOException("Cannot open debug archive")
        ZipOutputStream(stream.buffered()).use { zip ->
            zip.setLevel(0)
            for ((filename, image) in listOf("01-screen.png" to screen, "02-ocr-region.png" to roi)) {
                zip.putNextEntry(ZipEntry(filename))
                if (!image.compress(Bitmap.CompressFormat.PNG, 100, zip)) throw IOException("PNG encoding failed")
                zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry("03-result.txt"))
            zip.write(details.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        partial = null
        Timber.tag("RecruitOCR").i("Debug capture saved: %s %s", name, details)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Timber.tag("RecruitOCR").w(error, "Unable to save debug capture")
    } finally {
        partial?.let { runCatching { DocumentsContract.deleteDocument(resolver, it) } }
    }
}
