package cn.satinau.biliclient.wear.core.network

import cn.satinau.biliclient.wear.core.datastore.AppPreferencesRepository
import cn.satinau.biliclient.wear.core.util.FormatUtil
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * 严格保留原版 ConfInfoApi 的 WBI 签名表与每日缓存刷新机制
 */
@Singleton
class WbiSigner @Inject constructor(
    private val prefsRepository: AppPreferencesRepository,
    @Named("rawOkHttp") private val rawOkHttpClient: OkHttpClient,
    private val json: Json
) {
    private val mutex = Mutex()

    private val mixinKeyEncTab = intArrayOf(
        46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
        27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
        37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
        22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52
    )

    suspend fun signUrl(url: HttpUrl): HttpUrl {
        val mixinKey = getOrRefreshMixinKey()
        val wts = (System.currentTimeMillis() / 1000L).toString()
        val params = sortedMapOf<String, String>()
        for (i in 0 until url.querySize) {
            val name = url.queryParameterName(i)
            val value = url.queryParameterValue(i).orEmpty()
                .replace(Regex("[!'()*]"), "")
            params[name] = value
        }
        params["wts"] = wts

        val queryStr = params.entries.joinToString("&") { (k, v) ->
            "${encodeComponent(k)}=${encodeComponent(v)}"
        }
        val wRid = FormatUtil.md5(queryStr + mixinKey)
        return url.newBuilder()
            .setQueryParameter("wts", wts)
            .setQueryParameter("w_rid", wRid)
            .build()
    }

    private suspend fun getOrRefreshMixinKey(): String = mutex.withLock {
        val prefs = prefsRepository.current()
        val today = currentDateInt()
        if (prefs.lastWbiDate >= today && prefs.wbiMixinKey.length == 32) {
            return prefs.wbiMixinKey
        }
        val req = Request.Builder()
            .url("https://api.bilibili.com/x/web-interface/nav")
            .header("User-Agent", BiliHeaders.WEB_USER_AGENT)
            .header("Referer", BiliHeaders.REFERER)
            .apply {
                if (prefs.cookies.isNotBlank()) header("Cookie", prefs.cookies)
            }
            .build()
        val rawBody = rawOkHttpClient.newCall(req).execute().use { it.body?.string().orEmpty() }
        val root = json.parseToJsonElement(rawBody).jsonObject
        val wbiImg = root["data"]?.jsonObject?.get("wbi_img")?.jsonObject
        val imgKey = extractKeyName(wbiImg?.get("img_url")?.jsonPrimitive?.content.orEmpty())
        val subKey = extractKeyName(wbiImg?.get("sub_url")?.jsonPrimitive?.content.orEmpty())
        val rawKey = imgKey + subKey
        if (rawKey.length < 64) return prefs.wbiMixinKey
        val mixin = buildString(32) {
            for (i in 0 until 32) append(rawKey[mixinKeyEncTab[i]])
        }
        prefsRepository.saveWbiKey(mixin, today)
        mixin
    }

    private fun extractKeyName(url: String): String {
        val file = url.substringAfterLast('/')
        return file.substringBeforeLast('.')
    }

    private fun encodeComponent(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun currentDateInt(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.YEAR) * 10000 + c.get(Calendar.MONTH) * 100 + c.get(Calendar.DATE)
    }
}
