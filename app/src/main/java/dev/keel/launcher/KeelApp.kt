package dev.keel.launcher

import android.app.Application
import dev.keel.launcher.core.healer.CrashGuard
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class KeelApp : Application() {

    val crashGuard: CrashGuard by lazy { CrashGuard(this) }

    override fun onCreate() {
        super.onCreate()
        crashGuard.install()
    }
}
