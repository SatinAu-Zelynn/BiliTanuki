package cn.satinau.biliclient.wear.core.network

import cn.satinau.biliclient.wear.core.datastore.AppPreferencesRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.Response
import java.net.Inet4Address
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton

object BiliHeaders {
    const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"
    const val REFERER = "https://www.bilibili.com/"
    const val ORIGIN = "https://www.bilibili.com"
}

/**
 * 保留原版 Inet4Selector，避免部分运营商 IPv6 访问 B 站接口异常
 */
class IPv4PreferredDns : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val all = Dns.SYSTEM.lookup(hostname)
        val ipv4 = all.filterIsInstance<Inet4Address>()
        return ipv4.ifEmpty { all }
    }
}

@Singleton
class BiliAuthHeaderInterceptor @Inject constructor(
    private val prefsRepository: AppPreferencesRepository,
    private val wbiSigner: WbiSigner
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val prefs = runBlocking { prefsRepository.current() }
        val url = if (original.url.encodedPath.contains("/wbi/")) {
            runBlocking { wbiSigner.signUrl(original.url) }
        } else {
            original.url
        }

        val builder = original.newBuilder()
            .url(url)
            .header("User-Agent", BiliHeaders.WEB_USER_AGENT)
            .header("Referer", BiliHeaders.REFERER)
            .header("Origin", BiliHeaders.ORIGIN)

        if (prefs.cookies.isNotBlank() && original.header("Cookie") == null) {
            builder.header("Cookie", prefs.cookies)
        }

        val response = chain.proceed(builder.build())

        // 自动合并服务端下发的 Set-Cookie（保留原版 CookieSaveInterceptor 功能）
        val setCookies = response.headers("Set-Cookie")
        if (setCookies.isNotEmpty() && prefs.cookies.isNotBlank()) {
            val merged = mergeCookies(prefs.cookies, setCookies)
            if (merged != prefs.cookies) {
                val csrf = extractCookieValue(merged, "bili_jct").ifBlank { prefs.csrf }
                val mid = extractCookieValue(merged, "DedeUserID").toLongOrNull() ?: prefs.mid
                runBlocking { prefsRepository.saveAuthSession(merged, mid, csrf) }
            }
        }
        return response
    }

    companion object {
        fun mergeCookies(existing: String, setCookies: List<String>): String {
            val map = linkedMapOf<String, String>()
            existing.split(";").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) map[pair.substring(0, idx).trim()] = pair.substring(idx + 1).trim()
            }
            setCookies.forEach { raw ->
                val first = raw.substringBefore(';')
                val idx = first.indexOf('=')
                if (idx > 0) map[first.substring(0, idx).trim()] = first.substring(idx + 1).trim()
            }
            return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
        }

        fun extractCookieValue(cookieStr: String, key: String): String {
            return cookieStr.split(";")
                .map { it.trim() }
                .firstOrNull { it.startsWith("$key=") }
                ?.substringAfter('=')
                .orEmpty()
        }
    }
}
