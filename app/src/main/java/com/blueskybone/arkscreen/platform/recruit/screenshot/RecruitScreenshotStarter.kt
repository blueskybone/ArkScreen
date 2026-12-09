package com.blueskybone.arkscreen.platform.recruit.screenshot

import com.blueskybone.arkscreen.platform.recruit.ocr.RecruitTrace
import android.content.Context
import android.provider.Settings
import com.blueskybone.arkscreen.R
import com.blueskybone.arkscreen.data.local.pref.SettingPrefManager
import com.blueskybone.arkscreen.domain.model.recruit.AutoRecruitSession
import com.blueskybone.arkscreen.platform.screenshot.ScreenshotCaptureService
import com.blueskybone.arkscreen.platform.screenshot.ScreenshotPermissionActivity
import com.blueskybone.arkscreen.platform.screenshot.ScreenshotSession
import com.blueskybone.arkscreen.platform.screenshot.ScreenshotStartSource
import com.blueskybone.arkscreen.platform.screenshot.ScreenshotTaskFlowStore
import com.hjq.toast.Toaster
import timber.log.Timber

class RecruitScreenshotStarter(
    private val screenshotSession: ScreenshotSession,
    private val taskFlowStore: ScreenshotTaskFlowStore,
    private val recruitScreenshotFlow: RecruitScreenshotFlow,
    private val settings: SettingPrefManager,
) {

    fun start(
        context: Context,
        source: ScreenshotStartSource,
        onComplete: ((Boolean) -> Unit)? = null,
        autoSession: AutoRecruitSession? = null,
    ) {
        val trace = if (settings.recruitDebugEnabled.get()) {
            RecruitTrace.begin(context.cacheDir, if (source == ScreenshotStartSource.QuickTile) "快捷磁贴" else "悬浮球")
        } else null
        Timber.tag("RecruitCapture").i(
            "Recruit capture requested: source=%s sessionAvailable=%s",
            source,
            screenshotSession.hasPermission(),
        )
        if (!Settings.canDrawOverlays(context)) {
            Timber.tag("RecruitCapture").w("Recruit capture rejected: overlay permission missing")
            trace?.step("缺少悬浮窗权限")
            Toaster.show(context.getString(R.string.floating_permission_denied))
            autoSession?.active = false
            onComplete?.invoke(false)
            return
        }

        val accepted = taskFlowStore.offer(
            RecruitScreenshotTaskFlow(
                trace = trace,
                source = source,
                autoSession = autoSession,
                onComplete = onComplete,
                recruitScreenshotFlow = recruitScreenshotFlow,
                captureDelayMillis = captureDelayMillis(source),
            )
        )
        if (!accepted) {
            trace?.step("已有截图请求等待处理")
            autoSession?.active = false
            onComplete?.invoke(false)
            return
        }
        if (!screenshotSession.hasPermission()) {
            Timber.tag("RecruitCapture").i("Request MediaProjection permission")
            trace?.step("请求录屏授权")
            context.startActivity(
                ScreenshotPermissionActivity.createIntent(context)
            )
        } else {
            Timber.tag("RecruitCapture").i("Reuse active MediaProjection session")
            trace?.step("复用已授权的录屏会话")
            ScreenshotCaptureService.start(context)
        }
    }

    private fun captureDelayMillis(source: ScreenshotStartSource): Long =
        if (source == ScreenshotStartSource.FloatingBall) {
            FLOATING_BALL_DELAY_MS
        } else {
            settings.screenShotDelay.get().toLongOrNull() ?: QUICK_TILE_DEFAULT_DELAY_MS
        }

    private companion object {
        const val FLOATING_BALL_DELAY_MS = 150L
        const val QUICK_TILE_DEFAULT_DELAY_MS = 1_000L
    }
}
