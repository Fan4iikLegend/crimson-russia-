package com.multirium.mobile

import android.app.Application
import com.liulishuo.filedownloader.FileDownloader

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        com.multirium.mobile.core.BootDiagnostics.install(this)
        try {
            FileDownloader.setup(this)
        } catch (error: Throwable) {
            com.multirium.mobile.core.BootDiagnostics.mark(
                "FileDownloader setup failed: " + android.util.Log.getStackTraceString(error)
            )
        }
    }
}