package dev.keel.launcher

import android.app.Application
import dev.keel.launcher.core.device.DeviceAdaptationEngine
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.shizuku.ShizukuBridge

class KeelApp : Application() {
    lateinit var crashGuard: CrashGuard
        private set

    override fun onCreate() {
        super.onCreate()
        crashGuard = CrashGuard(this).also { it.install() }
        DeviceAdaptationEngine.detect(this)
        ShizukuBridge.init()
    }
}
