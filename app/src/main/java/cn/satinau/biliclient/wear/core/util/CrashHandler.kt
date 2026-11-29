package cn.satinau.biliclient.wear.core.util

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 保留原版 ErrorCatch 崩溃捕获能力，供应用内崩溃日志页查看
 */
@Singleton
class CrashHandler @Inject constructor(
    @ApplicationContext private val context: Context
) : Thread.UncaughtExceptionHandler {

    private var defaultHandler: Thread.UncaughtExceptionHandler? = null

    fun install() {
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        runCatching {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            crashFile().writeText(
                "Thread: ${thread.name}\nTime: ${System.currentTimeMillis()}\n\n$sw"
            )
        }
        defaultHandler?.uncaughtException(thread, throwable)
    }

    fun readLastCrashLog(): String? = crashFile().takeIf { it.exists() }?.readText()

    fun clearCrashLog() {
        crashFile().delete()
    }

    private fun crashFile(): File = File(context.filesDir, "last_crash_log.txt")
}
