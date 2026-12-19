package dev.keel.launcher.core.shizuku

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.util.concurrent.TimeUnit

enum class ShizukuStatus { NOT_RUNNING, NEEDS_PERMISSION, READY }

data class ShellResult(val ok: Boolean, val output: String)

data class BatchShellSummary(
    val total: Int,
    val succeeded: Int,
    val failed: Int,
    val timedOut: Int,
)

/** Thin safe wrapper around Shizuku binder APIs. Drains streams concurrently, times out safely, never throws. */
object ShizukuBridge {
    private const val REQ_CODE = 1004
    const val TIMEOUT_SEC = 5L
    private const val MAX_CAPTURE_BYTES = 8 * 1024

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

    /** Executes a sequence of allowlisted commands safely (call from a background thread). */
    fun runBatch(ids: List<ShizukuCommandId>, packageName: String): BatchShellSummary {
        var succeeded = 0
        var failed = 0
        var timedOut = 0
        ids.forEach { id ->
            val res = run(id, packageName)
            when {
                res.ok -> succeeded += 1
                res.output.contains("timed out", ignoreCase = true) -> {
                    timedOut += 1
                    failed += 1
                }
                else -> failed += 1
            }
        }
        return BatchShellSummary(total = ids.size, succeeded = succeeded, failed = failed, timedOut = timedOut)
    }

    /** Safe process runner exposed for unit testing with local mock Processes. */
    fun runProcessSafely(process: Process, timeoutSec: Long = TIMEOUT_SEC): ShellResult {
        val outBuf = StringBuilder()
        val errBuf = StringBuilder()
        val outThread = spawnDrainer(process.inputStream, outBuf, "keel-shizuku-out")
        val errThread = spawnDrainer(process.errorStream, errBuf, "keel-shizuku-err")
        return try {
            val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
            if (!finished) {
                destroySafely(process)
                ShellResult(false, "Command timed out")
            } else {
                joinQuietly(outThread, 400L)
                joinQuietly(errThread, 400L)
                val code: Int? = try {
                    process.exitValue()
                } catch (_: IllegalThreadStateException) {
                    destroySafely(process)
                    null
                }
                if (code == null) {
                    ShellResult(false, "Command timed out")
                } else {
                    val out = outBuf.toString().trim()
                    val err = errBuf.toString().trim()
                    val ok = code == 0
                    ShellResult(ok, (if (ok) out else err).ifBlank { if (ok) "ok" else "exit $code" })
                }
            }
        } catch (e: Throwable) {
            destroySafely(process)
            ShellResult(false, e.message ?: "Shizuku execution failed")
        } finally {
            closeQuietly(process.inputStream)
            closeQuietly(process.errorStream)
            closeQuietly(process.outputStream)
            destroySafely(process)
        }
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
        runProcessSafely(process, TIMEOUT_SEC)
    } catch (e: Throwable) {
        ShellResult(false, e.message ?: "Shizuku execution failed")
    }

    private fun spawnDrainer(stream: InputStream, target: StringBuilder, name: String): Thread =
        Thread({
            try {
                val buf = ByteArray(1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    if (total < MAX_CAPTURE_BYTES) {
                        val take = minOf(read, MAX_CAPTURE_BYTES - total)
                        synchronized(target) {
                            target.append(String(buf, 0, take, Charsets.UTF_8))
                        }
                        total += take
                    }
                }
            } catch (_: Throwable) {
                // Stream closed or process destroyed — ignore cleanly.
            }
        }, name).apply {
            isDaemon = true
            start()
        }

    private fun joinQuietly(thread: Thread, millis: Long) {
        try {
            thread.join(millis)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private fun destroySafely(process: Process) {
        try {
            if (process.isAlive) {
                process.destroy()
                if (!process.waitFor(250L, TimeUnit.MILLISECONDS)) {
                    process.destroyForcibly()
                }
            }
        } catch (_: Throwable) {
            try {
                process.destroyForcibly()
            } catch (_: Throwable) {
                // Ignore if remote binder already died.
            }
        }
    }

    private fun closeQuietly(closeable: java.io.Closeable?) {
        try {
            closeable?.close()
        } catch (_: Throwable) {
            // Ignore.
        }
    }
}
