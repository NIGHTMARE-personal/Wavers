package com.example.diagnostics

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashLogEntry(
    val fileName: String,
    val timestampLabel: String,
    val summary: String,
    val content: String,
)

/**
 * Privacy-safe, on-device crash reporter that captures real uncaught exceptions (including
 * device model, Android version, app version, thread name, and stack trace) inside app-private
 * storage so users can inspect or share diagnostic reports without sending data automatically.
 */
object CrashReporter {

    private const val CRASH_DIR = "crash_logs"
    private const val MAX_REPORTS = 10
    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordCrash(appContext, thread.name, throwable)
            } catch (_: Exception) {
                // Never mask the original crash if disk write fails.
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    private fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        val dir = File(context.filesDir, CRASH_DIR).apply { mkdirs() }
        val now = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date(now))
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stack = sw.toString()

        val report = buildString {
            appendLine("Wavers Crash Report")
            appendLine("Time: $timeFmt")
            appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Build: ${if (BuildConfig.DEBUG) "debug" else "release"}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Thread: $threadName")
            appendLine("Error: ${throwable::class.java.simpleName}: ${throwable.message ?: "No message"}")
            appendLine()
            appendLine(stack)
        }

        File(dir, "crash_$now.txt").writeText(report)
        pruneOldLogs(dir)
    }

    fun readLogs(context: Context): List<CrashLogEntry> {
        val dir = File(context.filesDir, CRASH_DIR)
        if (!dir.exists()) return emptyList()
        val displayFmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".txt") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val text = try {
                    file.readText()
                } catch (_: Exception) {
                    "Unable to read log file."
                }
                val summary = text.lineSequence()
                    .firstOrNull { it.startsWith("Error: ") }
                    ?.removePrefix("Error: ")
                    ?.trim()
                    ?.ifBlank { "Unexpected error" }
                    ?: "Unexpected error"
                CrashLogEntry(
                    fileName = file.name,
                    timestampLabel = displayFmt.format(Date(file.lastModified())),
                    summary = summary,
                    content = text,
                )
            }
            .orEmpty()
    }

    fun buildCombinedReport(context: Context): String {
        val logs = readLogs(context)
        if (logs.isEmpty()) {
            return buildString {
                appendLine("Wavers Diagnostic Summary")
                appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                appendLine("Crash logs recorded: 0")
            }
        }
        return logs.joinToString("\n\n----------------------------------------\n\n") { it.content }
    }

    fun clearLogs(context: Context) {
        val dir = File(context.filesDir, CRASH_DIR)
        dir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun pruneOldLogs(dir: File) {
        val files = dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".txt") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        if (files.size > MAX_REPORTS) {
            files.drop(MAX_REPORTS).forEach { runCatching { it.delete() } }
        }
    }
}
