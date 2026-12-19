package dev.keel.launcher.core.shizuku

data class ExecutionAuditEntry(
    val commandId: ShizukuCommandId,
    val rollback: Boolean,
    val command: String,
    val ok: Boolean,
    val output: String,
    val timestampMs: Long,
)

/**
 * Secure wrapper for privileged shell execution.
 * Enforces allowlisted IDs, package validation, rollback pairing, and audit history.
 */
object ShizukuExecutor {
    private const val MAX_LOG = 40
    private val pkgRegex = Regex("^[a-zA-Z0-9._]+$")
    private val auditLog = ArrayDeque<ExecutionAuditEntry>()

    fun validate(id: ShizukuCommandId, packageName: String, ready: Boolean): String? {
        if (!pkgRegex.matches(packageName)) return "Rejected invalid package name"
        val pair = ShizukuCommands.build(id, packageName)
        if (pair.apply.isBlank() || pair.rollback.isBlank()) return "Missing rollback command"
        if (!ready) return "Shizuku is not connected or authorized"
        return null
    }

    fun execute(
        id: ShizukuCommandId,
        packageName: String,
        rollback: Boolean = false,
        dryRun: Boolean = false,
    ): ShellResult {
        val ready = ShizukuBridge.status() == ShizukuStatus.READY
        val error = validate(id, packageName, ready || dryRun)
        if (error != null) return ShellResult(false, error)

        val pair = ShizukuCommands.build(id, packageName)
        val cmd = if (rollback) pair.rollback else pair.apply
        val result = if (dryRun) {
            ShellResult(true, "dry-run: $cmd")
        } else {
            ShizukuBridge.run(id, packageName, rollback)
        }
        record(ExecutionAuditEntry(id, rollback, cmd, result.ok, result.output, System.currentTimeMillis()))
        return result
    }

    fun history(): List<ExecutionAuditEntry> = auditLog.toList()

    private fun record(entry: ExecutionAuditEntry) {
        auditLog.addFirst(entry)
        while (auditLog.size > MAX_LOG) auditLog.removeLast()
    }
}
