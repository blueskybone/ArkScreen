package com.blueskybone.arkscreen

import com.blueskybone.arkscreen.platform.recruit.ocr.RecruitTrace
import android.app.Application
import android.os.Build
import android.util.Log
import android.view.Gravity
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.request.CachePolicy
import coil.util.DebugLogger
import com.blueskybone.arkscreen.core.logger.CrashLogger
import com.blueskybone.arkscreen.core.logger.FileLoggingTree
import com.blueskybone.arkscreen.data.local.pref.InnerPrefManager
import com.blueskybone.arkscreen.data.network.skillCachePath
import com.blueskybone.arkscreen.data.network.skinCachePath
import com.blueskybone.arkscreen.di.appModule
import com.blueskybone.arkscreen.di.databaseModule
import com.blueskybone.arkscreen.di.preferenceModule
import com.blueskybone.arkscreen.di.recruitScreenshotModule
import com.blueskybone.arkscreen.di.repositoryModule
import com.blueskybone.arkscreen.di.screenshotModule
import com.blueskybone.arkscreen.di.useCaseModule
import com.blueskybone.arkscreen.di.viewModelModule
import com.blueskybone.arkscreen.platform.notification.RecoveryReminderController
import com.blueskybone.arkscreen.platform.theme.AppThemeController
import com.blueskybone.arkscreen.util.getDensityDpi
import com.hjq.toast.Toaster
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import timber.log.Timber
import java.io.File

/**
 *   Created by blueskybone
 *   Date: 2024/12/30
 */

lateinit var APP: App

class App : Application() {

    companion object {
        var screenDpi: Float = 0F
    }

    init {
        APP = this
        Toaster.init(this)
    }

    private fun setCoilDiskCache() {
        val imageLoader = ImageLoader.Builder(this)
            .apply {
                if (BuildConfig.DEBUG) logger(DebugLogger())
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(this.cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .respectCacheHeaders(false)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
        Coil.setImageLoader(imageLoader)
    }

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch { RecruitTrace.cleanPreviousRuns(cacheDir) }
        Toaster.setGravity(
            Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            0,
            (64 * resources.displayMetrics.density).toInt(),
        )
        val koinApplication = startKoin {
            if (BuildConfig.DEBUG) androidLogger()
            androidContext(this@App)
            modules(
                appModule,
                databaseModule,
                preferenceModule,
                repositoryModule,
                useCaseModule,
                viewModelModule,
                screenshotModule,
                recruitScreenshotModule,
            )
        }
        // 必须在首个 Activity 创建前恢复主题，否则启动页会先使用错误主题再重建。
        koinApplication.koin.get<AppThemeController>().applySavedTheme()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            val inner = koinApplication.koin.get<InnerPrefManager>()
            val reminders = koinApplication.koin.get<RecoveryReminderController>()
            inner.currentAccountSkUid.flow().collect { uid ->
                reminders.onAccountChanged(uid)
            }
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            val accounts = koinApplication.koin.get<com.blueskybone.arkscreen.domain.repository.AccountRepository>()
            kotlinx.coroutines.flow.combine(accounts.observeSkAcc(), accounts.observeCurrentSkAcc()) { list, selected ->
                list.map { it.channelMasterId to it.uid } to (selected?.channelMasterId to selected?.uid)
            }.collect {
                koinApplication.koin.get<com.blueskybone.arkscreen.platform.widget.WidgetUpdateDispatcher>().renderAll()
            }
        }
        val screenDensityDpi = getDensityDpi(this)
        setScreenDpi(screenDensityDpi)

        // 初始化日志系统
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        val fileLoggingTree = FileLoggingTree(
            context = this,
            minimumPriority = if (BuildConfig.DEBUG) Log.DEBUG else Log.WARN,
            infoTags = setOf(
                "Attendance",
                "AppUpdate",
                "AppStartup",
                "RecruitCapture",
                "RecruitFlow",
                "RecruitOCR",
                "Widget",
                "RecoveryReminder",
            ),
        )
        Timber.plant(fileLoggingTree)
        CrashLogger.install(fileLoggingTree)
        koinApplication.koin.get<RecoveryReminderController>().restoreAfterBoot()
        com.blueskybone.arkscreen.platform.widget.WidgetWorkScheduler.ensureScheduled(this, preserveExisting = true)
        koinApplication.koin.get<com.blueskybone.arkscreen.platform.schedule.AttendanceAlarmController>()
            .restoreSchedule()
        Timber.tag("AppStartup").i(
            "App started: version=%s versionCode=%d sdk=%d device=%s/%s debug=%s",
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
            Build.VERSION.SDK_INT,
            Build.MANUFACTURER,
            Build.MODEL,
            BuildConfig.DEBUG,
        )

        createFolder(skinCachePath)
        createFolder(skillCachePath)

        setCoilDiskCache()

    }

    private fun createFolder(path: String) {
        val folder = File(path)
        if (!folder.exists()) folder.mkdirs()
    }

    private fun setScreenDpi(densityDpi: Int) {
        screenDpi = if (densityDpi > 480) {
            3F
        } else if (densityDpi > 320) {
            2F
        } else if (densityDpi > 240) {
            1.5F
        } else if (densityDpi > 160) {
            1F
        } else {
            0.75F
        }
    }

}
