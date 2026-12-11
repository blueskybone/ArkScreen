package com.blueskybone.arkscreen.platform.recruit.ocr

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal fun exportRecruitSteps(cacheDir: File, snapshot: List<RecruitStep>): File {
    require(snapshot.isNotEmpty())
    val directory = File(cacheDir, "recruit_exports").apply { mkdirs() }
    val archive = File.createTempFile("公招调试日志-", ".zip", directory)
    try {
        ZipOutputStream(archive.outputStream().buffered()).use { zip ->
            for ((request, steps) in snapshot.groupBy { it.request }) {
                val folder = "request-$request/"
                val log = StringBuilder()
                steps.forEachIndexed { index, step ->
                    log.append(step.time).append("  ").append(step.text)
                    step.image?.let { image ->
                        val name = "step-${index + 1}.png"
                        zip.putNextEntry(ZipEntry(folder + name))
                        image.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                        log.append("  [").append(name).append(']')
                    }
                    log.appendLine()
                }
                zip.putNextEntry(ZipEntry(folder + "steps.txt"))
                zip.write(log.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return archive
    } catch (error: Exception) {
        archive.delete()
        throw error
    }
}
