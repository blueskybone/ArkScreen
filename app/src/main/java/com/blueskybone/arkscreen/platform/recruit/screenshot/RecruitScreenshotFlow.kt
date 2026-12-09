package com.blueskybone.arkscreen.platform.recruit.screenshot

import com.blueskybone.arkscreen.platform.recruit.ocr.RecruitTrace
import android.graphics.Bitmap
import android.os.SystemClock
import com.blueskybone.arkscreen.R
import com.blueskybone.arkscreen.domain.model.recruit.AutoRecruitSession
import com.blueskybone.arkscreen.domain.usecase.recruit.CalcResultUseCase
import com.blueskybone.arkscreen.platform.recruit.ocr.RecruitTagRecognizer
import com.blueskybone.arkscreen.platform.screenshot.ScreenshotError
import com.blueskybone.arkscreen.platform.screenshot.ScreenshotStartSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

class RecruitScreenshotFlow(
    private val tagRecognizer: RecruitTagRecognizer,
    private val calcRecruitResultUseCase: CalcResultUseCase,
    private val resultDisplayer: RecruitResultSink,
) {

    suspend fun run(
        bitmap: Bitmap,
        source: ScreenshotStartSource,
        autoSession: AutoRecruitSession? = null,
    ): Boolean {
        if (autoSession?.active == false) return false
        val trace = kotlin.coroutines.coroutineContext[RecruitTrace]
        trace?.step("开始识别标签")
        val startedAt = SystemClock.elapsedRealtime()
        Timber.tag("RecruitFlow").i(
            "Recognition started: source=%s bitmap=%dx%d",
            source,
            bitmap.width,
            bitmap.height,
        )
        val tags = tagRecognizer.recognize(bitmap).getOrElse { throwable ->
            trace?.step("识别失败：${throwable.message}")
            Timber.tag("RecruitFlow").e(throwable, "Recognition stage failed")
            if (autoSession?.active != false) resultDisplayer.showError(R.string.recruit_recognition_failed)
            return false
        }

        if (autoSession?.active == false) return false
        trace?.step("识别到 ${tags.size} 个标签：${tags.joinToString()}")
        if (tags.isEmpty()) {
            Timber.tag("RecruitFlow").w(
                "Recognition completed without tags: source=%s durationMs=%d",
                source,
                SystemClock.elapsedRealtime() - startedAt,
            )
            resultDisplayer.showError(R.string.recruit_no_tags)
            return false
        }

        if (autoSession?.isDuplicate(tags) == true) {
            trace?.step("标签重复，跳过计算")
            return true
        }
        trace?.step("计算公招组合")

        Timber.tag("RecruitFlow").i("Calculate combinations: tagCount=%d", tags.size)
        Timber.tag("RecruitFlow").d("Calculate combinations: tags=%s", tags)
        val calculation = withContext(Dispatchers.Default) {
            calcRecruitResultUseCase(tags, filter = true)
        }
        if (autoSession?.active == false) return false
        val results = calculation.getOrElse { throwable ->
            Timber.tag("RecruitFlow").e(throwable, "Recruit calculation failed: tags=%s", tags)
            trace?.step("组合计算失败：${throwable.message}")
            resultDisplayer.showError(R.string.recruit_calculation_failed)
            return false
        }
        Timber.tag("RecruitFlow").i(
            "Recognition completed: source=%s tagCount=%d resultCount=%d durationMs=%d",
            source,
            tags.size,
            results.size,
            SystemClock.elapsedRealtime() - startedAt,
        )
        Timber.tag("RecruitFlow").d(
            "Calculation details: tags=%s results=%s",
            tags,
            results.map { result -> result.tags to result.operators.map { it.name } },
        )

        trace?.step("计算完成，共 ${results.size} 个组合")
        autoSession?.remember(tags)
        resultDisplayer.showResult(
            tags = tags,
            results = results,
        )
        return true
    }

    suspend fun onScreenshotFailed(error: ScreenshotError) {
        error.message?.let(resultDisplayer::showError)
            ?: resultDisplayer.showError(R.string.screenshot_capture_failed)
    }
}
