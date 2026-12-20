package dev.keel.launcher

import android.app.Application
import dev.keel.launcher.core.device.DeviceAdaptationEngine
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.mind.OneMind
import dev.keel.launcher.core.shizuku.ShizukuBridge

class KeelApp : Application() {
    lateinit var crashGuard: CrashGuard
        private set

    override fun onCreate() {
        super.onCreate()
        crashGuard = CrashGuard(this).also { it.install() }
        DeviceAdaptationEngine.detect(this)
        OneMind.publish(if (crashGuard.isSafeMode) KeelConfig() else ConfigStore(this).load(), recordRollback = false)
        ShizukuBridge.init()
    }
}
