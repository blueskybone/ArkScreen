package com.blueskybone.arkscreen.platform.recruit.ocr

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

data class RecruitStep(val request: Int, val time: String, val text: String, val image: File? = null)

class RecruitTrace private constructor(private val id: Int, private val dir: File) :
    AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<RecruitTrace> {
        private val history = MutableStateFlow<List<RecruitStep>>(emptyList())
        val steps = history.asStateFlow()
        private val clock = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
        private val session = UUID.randomUUID().toString()
        private var sequence = 0
        private var generation = 0

        var recordingEnabled: Boolean = false
            @Synchronized get
            @Synchronized set(value) {
                if (field && !value) generation++
                field = value
            }

        @Synchronized fun begin(cache: File, source: String): RecruitTrace? {
            if (!recordingEnabled) return null
            val dir = File(File(cache, "recruit-traces"), session)
            return RecruitTrace(++sequence, dir).also { it.step(source) }
        }

        fun cleanPreviousRuns(cache: File) {
            File(cache, "recruit-traces").listFiles()?.filter { it.name != session }?.forEach { it.deleteRecursively() }
        }
    }

    private val startedGeneration = generation

    fun step(text: String, image: File? = null) = synchronized(Key) {
        if (generation == startedGeneration) {
            history.value += RecruitStep(id, LocalTime.now().format(clock), text, image)
        }
    }

    suspend fun picture(text: String, bitmap: Bitmap) {
        if (synchronized(Key) { generation != startedGeneration }) return
        withContext(Dispatchers.IO) {
            try {
                dir.mkdirs()
                val file = File.createTempFile("step-", ".png", dir)
                file.outputStream().buffered().use {
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) throw IOException("PNG")
                }
                step(text, file)
            } catch (e: IOException) {
                step("$text（图片缓存失败）")
            }
        }
    }
}
