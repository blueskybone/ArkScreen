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
        org.junit.Assert.assertNull(RecruitTrace.begin(temp.root, "未开启"))
        RecruitTrace.recordingEnabled = true
        val first = requireNotNull(RecruitTrace.begin(temp.root, "快捷磁贴"))
        val second = requireNotNull(RecruitTrace.begin(temp.root, "悬浮球"))
        first.step("已授权")
        second.step("截图失败")
        RecruitTrace.recordingEnabled = false
        first.step("延迟返回")
        RecruitTrace.recordingEnabled = true
        RecruitTrace.begin(temp.root, "重新开启")
        RecruitTrace.recordingEnabled = false
        val events = RecruitTrace.steps.value.drop(start)
        assertEquals(listOf("快捷磁贴", "悬浮球", "已授权", "截图失败", "重新开启"), events.map { it.text })
        assertEquals(events[0].request, events[2].request)
        assertEquals(events[1].request, events[3].request)
    }

    @Test fun archiveGroupsInterleavedRequestsAndPreservesImageBytes() {
        val image = temp.newFile("capture.png").apply { writeBytes(byteArrayOf(0, 1, -1)) }
        val steps = listOf(
            RecruitStep(1, "10:00:00", "开始"),
            RecruitStep(2, "10:00:01", "授权失败"),
            RecruitStep(1, "10:00:02", "截图", image),
        )
        java.util.zip.ZipFile(exportRecruitSteps(temp.root, steps)).use { zip ->
            fun bytes(name: String) = zip.getInputStream(zip.getEntry(name)).use { it.readBytes() }
            assertEquals(3, zip.size())
            assertEquals("10:00:00  开始\n10:00:02  截图  [step-2.png]\n", bytes("request-1/steps.txt").decodeToString())
            assertEquals("10:00:01  授权失败\n", bytes("request-2/steps.txt").decodeToString())
            org.junit.Assert.assertArrayEquals(image.readBytes(), bytes("request-1/step-2.png"))
        }
    }

    @Test fun removesPreviousProcessImages() {
        val old = File(temp.root, "recruit-traces/old-process")
        old.mkdirs()
        File(old, "screen.png").writeText("old")
        RecruitTrace.cleanPreviousRuns(temp.root)
        assertFalse(old.exists())
    }
}
