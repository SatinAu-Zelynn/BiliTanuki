package cn.satinau.biliclient.wear.core.util

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtil {
    fun toWan(count: Long): String = when {
        count >= 100_000_000L -> String.format(Locale.CHINA, "%.1f亿", count / 100_000_000.0)
        count >= 10_000L -> String.format(Locale.CHINA, "%.1f万", count / 10_000.0)
        else -> count.toString()
    }

    fun toDuration(seconds: Long): String {
        val s = seconds.coerceAtLeast(0L)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
        } else {
            String.format(Locale.US, "%02d:%02d", m, sec)
        }
    }

    fun formatTimestamp(epochSeconds: Long, pattern: String = "yyyy-MM-dd HH:mm"): String {
        return SimpleDateFormat(pattern, Locale.CHINA).format(Date(epochSeconds * 1000L))
    }

    fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
