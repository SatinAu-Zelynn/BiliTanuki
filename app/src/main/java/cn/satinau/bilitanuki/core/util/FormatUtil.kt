package cn.satinau.bilitanuki.core.util

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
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
        if (epochSeconds <= 0L) return ""
        return SimpleDateFormat(pattern, Locale.CHINA).format(Date(epochSeconds * 1000L))
    }

    /**
     * 参考哔哩终端格式化评论时间：3 天内优先使用服务端相对时间描述或本地相对时间，当年省略年份以适配手表窄屏
     */
    fun formatReplyTime(epochSeconds: Long, timeDesc: String = ""): String {
        val cleanedDesc = timeDesc.replace("发布", "").trim()
        val timeMs = epochSeconds * 1000L
        val nowMs = System.currentTimeMillis()
        val diffMs = nowMs - timeMs
        if (diffMs < 3L * 24 * 3600 * 1000 && cleanedDesc.isNotBlank()) {
            return cleanedDesc
        }
        if (epochSeconds <= 0L) return cleanedDesc
        return when {
            diffMs < 60_000L -> "刚刚"
            diffMs < 3_600_000L -> "${(diffMs / 60_000L).coerceAtLeast(1)}分钟前"
            diffMs < 86_400_000L -> "${diffMs / 3_600_000L}小时前"
            diffMs < 2 * 86_400_000L -> "昨天 " + SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(timeMs))
            else -> {
                val nowCal = Calendar.getInstance()
                val targetCal = Calendar.getInstance().apply { timeInMillis = timeMs }
                val pattern = if (nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)) {
                    "MM-dd HH:mm"
                } else {
                    "yy-MM-dd HH:mm"
                }
                SimpleDateFormat(pattern, Locale.CHINA).format(Date(timeMs))
            }
        }
    }

    fun unescapeHtml(raw: String): String {
        if (raw.isEmpty() || !raw.contains('&')) return raw
        return raw
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&#60;", "<")
            .replace("&#62;", ">")
            .replace("&#38;", "&")
            .replace("&amp;", "&")
    }

    fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
