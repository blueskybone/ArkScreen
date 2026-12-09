package com.blueskybone.arkscreen.platform.recruit.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RecruitTraceTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun requestsKeepTheirOwnStepsAndStopWhenDisabled() {
        val start = RecruitTrace.steps.value.size
        val first = RecruitTrace.begin(temp.root, "快捷磁贴")
        val second = RecruitTrace.begin(temp.root, "悬浮球")
        first.step("已授权")
        second.step("截图失败")
        RecruitTrace.stopRecording()
        first.step("延迟返回")
        RecruitTrace.begin(temp.root, "重新开启")
        val events = RecruitTrace.steps.value.drop(start)
        assertEquals(listOf("快捷磁贴", "悬浮球", "已授权", "截图失败", "重新开启"), events.map { it.text })
        assertEquals(events[0].request, events[2].request)
        assertEquals(events[1].request, events[3].request)
    }

    @Test fun removesPreviousProcessImages() {
        val old = File(temp.root, "recruit-traces/old-process")
        old.mkdirs()
        File(old, "screen.png").writeText("old")
        RecruitTrace.cleanPreviousRuns(temp.root)
        assertFalse(old.exists())
    }
}
