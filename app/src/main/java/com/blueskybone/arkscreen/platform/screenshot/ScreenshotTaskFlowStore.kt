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

    fun clear() {
        pendingFlow = null
    }
}