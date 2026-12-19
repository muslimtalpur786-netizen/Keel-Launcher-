package dev.keel.launcher.core.shizuku

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

enum class ShizukuStatus { NOT_RUNNING, NEEDS_PERMISSION, READY }

data class ShellResult(val ok: Boolean, val output: String)

/** Thin safe wrapper around Shizuku binder APIs. Never throws on missing service. */
object ShizukuBridge {
    private const val REQ_CODE = 1004
    private const val TIMEOUT_SEC = 8L

    @Volatile
    private var binderAlive: Boolean = false

    fun init() {
        try {
            Shizuku.addBinderReceivedListenerSticky { binderAlive = true }
            Shizuku.addBinderDeadListener { binderAlive = false }
        } catch (_: Throwable) {
            binderAlive = false
        }
    }

    fun status(): ShizukuStatus = try {
        if (!binderAlive && !Shizuku.pingBinder()) ShizukuStatus.NOT_RUNNING
        else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) ShizukuStatus.READY
        else ShizukuStatus.NEEDS_PERMISSION
    } catch (_: Throwable) {
        ShizukuStatus.NOT_RUNNING
    }

    fun requestPermission(): Boolean = try {
        if (status() == ShizukuStatus.NEEDS_PERMISSION && !Shizuku.shouldShowRequestPermissionRationale()) {
            Shizuku.requestPermission(REQ_CODE)
            true
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }

    fun run(id: ShizukuCommandId, packageName: String, rollback: Boolean = false): ShellResult {
        if (status() != ShizukuStatus.READY) {
            return ShellResult(false, "Shizuku is not ready")
        }
        val pair = ShizukuCommands.build(id, packageName)
        val cmd = if (rollback) pair.rollback else pair.apply
        return execShell(cmd)
    }

    private fun execShell(command: String): ShellResult = try {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        )
        method.isAccessible = true
        val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        val finished = process.waitFor(TIMEOUT_SEC, TimeUnit.SECONDS)
        if (!finished) {
            process.destroy()
            ShellResult(false, "Command timed out")
        } else {
            val out = BufferedReader(InputStreamReader(process.inputStream)).readText().trim()
            val err = BufferedReader(InputStreamReader(process.errorStream)).readText().trim()
            val ok = process.exitValue() == 0
            ShellResult(ok, (if (ok) out else err).ifBlank { if (ok) "ok" else "exit ${process.exitValue()}" })
        }
    } catch (e: Throwable) {
        ShellResult(false, e.message ?: "Shizuku execution failed")
    }
}
