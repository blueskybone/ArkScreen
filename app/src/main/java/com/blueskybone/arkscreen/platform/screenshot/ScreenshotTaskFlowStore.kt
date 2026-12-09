package com.blueskybone.arkscreen.platform.screenshot

class ScreenshotTaskFlowStore {

    private var pendingFlow: ScreenshotTaskFlow? = null

    fun offer(flow: ScreenshotTaskFlow): Boolean {
        if (pendingFlow != null) return false
        pendingFlow = flow
        return true
    }

    fun consume(): ScreenshotTaskFlow? {
        val flow = pendingFlow
        pendingFlow = null
        return flow
    }

    fun recordStep(text: String) { pendingFlow?.recordStep(text) }

    fun clear() {
        recordStep("截图已停止")
        pendingFlow = null
    }
}