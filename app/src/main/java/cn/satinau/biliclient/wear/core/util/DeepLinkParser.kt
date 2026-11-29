package cn.satinau.biliclient.wear.core.util

sealed interface DeepLinkTarget {
    data class VideoByBvid(val bvid: String) : DeepLinkTarget
    data class VideoByAid(val aid: Long) : DeepLinkTarget
    data class Opus(val id: Long) : DeepLinkTarget
    data class User(val mid: Long) : DeepLinkTarget
    data class Live(val roomId: Long) : DeepLinkTarget
    data class Bangumi(val seasonId: Long) : DeepLinkTarget
    data class ShortLink(val url: String) : DeepLinkTarget
}

object DeepLinkParser {
    private val bvRegex = Regex("(BV[0-9A-Za-z]{10})")
    private val avRegex = Regex("av(\\d+)", RegexOption.IGNORE_CASE)
    private val cvRegex = Regex("cv(\\d+)", RegexOption.IGNORE_CASE)
    private val spaceRegex = Regex("space\\.bilibili\\.com/(\\d+)")
    private val liveRegex = Regex("live\\.bilibili\\.com/(\\d+)")
    private val ssRegex = Regex("ss(\\d+)", RegexOption.IGNORE_CASE)

    fun parse(rawUrl: String): DeepLinkTarget? {
        if (rawUrl.contains("b23.tv")) return DeepLinkTarget.ShortLink(rawUrl)
        bvRegex.find(rawUrl)?.let { return DeepLinkTarget.VideoByBvid(it.groupValues[1]) }
        avRegex.find(rawUrl)?.let { return DeepLinkTarget.VideoByAid(it.groupValues[1].toLong()) }
        cvRegex.find(rawUrl)?.let { return DeepLinkTarget.Opus(it.groupValues[1].toLong()) }
        spaceRegex.find(rawUrl)?.let { return DeepLinkTarget.User(it.groupValues[1].toLong()) }
        liveRegex.find(rawUrl)?.let { return DeepLinkTarget.Live(it.groupValues[1].toLong()) }
        ssRegex.find(rawUrl)?.let { return DeepLinkTarget.Bangumi(it.groupValues[1].toLong()) }
        return null
    }
}
