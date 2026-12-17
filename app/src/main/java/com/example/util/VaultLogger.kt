package com.example.util

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * %100 يەرلىك قۇرۇلمىلىق خاتىرە سىستېمىسى (filesDir/logs/vault.log).
 * ھېچقانداق ئۇچۇر سىرتقا يوللانمايدۇ، شەخسىي ئۇچۇرلار سۈزۈلىدۇ.
 */
class VaultLogger(context: Context) {

    private val logsDir = File(context.filesDir, "logs").apply { mkdirs() }
    private val logFile = File(logsDir, "vault.log")
    private val backupLogFile = File(logsDir, "vault.log.1")
    private val lock = Any()

    fun info(tag: String, message: String) = write("INFO", tag, message)

    fun warn(tag: String, message: String) = write("WARN", tag, message)

    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val detail = throwable?.javaClass?.simpleName ?: ""
        val combined = if (detail.isNotBlank()) "$message [$detail]" else message
        write("ERROR", tag, combined)
    }

    fun readRecentLogs(maxLines: Int = 60): List<String> = synchronized(lock) {
        if (!logFile.exists()) return emptyList()
        return try {
            val lines = logFile.readLines(Charsets.UTF_8)
            lines.takeLast(maxLines).reversed()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearLogs() = synchronized(lock) {
        try {
            if (logFile.exists()) logFile.delete()
            if (backupLogFile.exists()) backupLogFile.delete()
        } catch (_: Exception) {
        }
    }

    fun logDirectoryPath(): String = logsDir.absolutePath

    private fun write(level: String, tag: String, message: String) {
        synchronized(lock) {
            try {
                if (logFile.exists() && logFile.length() > MAX_LOG_BYTES) {
                    if (backupLogFile.exists()) backupLogFile.delete()
                    logFile.renameTo(backupLogFile)
                }
                val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val sanitized = sanitizePii(message)
                logFile.appendText("[$ts] [$level] [$tag] $sanitized\n", Charsets.UTF_8)
            } catch (_: Exception) {
                // خاتىرە يېزىش مەغلۇبىيىتى ئەپنى توختىتىپ قويماسلىقى كېرەك
            }
        }
    }

    companion object {
        private const val MAX_LOG_BYTES = 512 * 1024L
        private val PATH_REGEX = Regex("(/data/[^\\s]+|content://[^\\s]+|file://[^\\s]+)")
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

        fun sanitizePii(input: String): String {
            return input
                .replace(PATH_REGEX, "[يەرلىك_يول]")
                .replace(EMAIL_REGEX, "[ئېلخەت]")
                .replace("\n", " ")
                .take(400)
        }
    }
}
