package cn.satinau.bilitanuki.data.repository

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import cn.satinau.bilitanuki.core.database.DownloadTaskDao
import cn.satinau.bilitanuki.core.database.DownloadTaskEntity
import cn.satinau.bilitanuki.core.database.PlaybackProgressDao
import cn.satinau.bilitanuki.core.database.SavedAccountDao
import cn.satinau.bilitanuki.core.database.SavedAccountEntity
import cn.satinau.bilitanuki.core.database.SearchHistoryDao
import cn.satinau.bilitanuki.core.database.SearchHistoryEntity
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.network.BiliApiService
import cn.satinau.bilitanuki.core.network.BiliAuthHeaderInterceptor
import cn.satinau.bilitanuki.core.util.BilibiliIdConverter
import cn.satinau.bilitanuki.core.util.FormatUtil
import cn.satinau.bilitanuki.model.*
import cn.satinau.bilitanuki.worker.MediaDownloadWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private val HTML_TAG_REGEX = Regex("<[^>]+>")

private suspend fun <T> bgCatching(block: suspend () -> T): Result<T> =
    withContext(Dispatchers.IO) {
        runCatching { block() }.onFailure { if (it is CancellationException) throw it }
    }

private fun JsonObject.str(key: String, def: String = ""): String =
    this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull ?: def

private fun JsonObject.lng(key: String, def: Long = 0L): Long =
    this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.longOrNull ?: def

private fun JsonObject.int(key: String, def: Int = 0): Int =
    this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.intOrNull ?: def

private fun JsonObject.bool(key: String, def: Boolean = false): Boolean =
    this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.booleanOrNull ?: def

private fun JsonObject.obj(key: String): JsonObject? =
    this[key]?.takeUnless { it is JsonNull } as? JsonObject

private fun JsonObject.arr(key: String): JsonArray =
    (this[key]?.takeUnless { it is JsonNull } as? JsonArray) ?: JsonArray(emptyList())

// ==================== 1. 认证与登录仓库 ====================
@Singleton
class AuthRepository @Inject constructor(
    private val api: BiliApiService,
    private val prefs: AppPreferencesRepository,
    private val savedAccountDao: SavedAccountDao
) {
    data class QrSession(val qrUrl: String, val qrcodeKey: String)

    sealed interface QrPollStatus {
        data object WaitingScan : QrPollStatus
        data object ScannedWaitingConfirm : QrPollStatus
        data object Expired : QrPollStatus
        data class Success(val mid: Long) : QrPollStatus
        data class Error(val message: String) : QrPollStatus
    }

    fun observeSavedAccounts(): Flow<List<SavedAccountEntity>> = savedAccountDao.observeAll()

    suspend fun generateQrSession(): Result<QrSession> = bgCatching {
        val data = api.generateLoginQr().jsonObject.obj("data") ?: error("获取二维码失败")
        QrSession(qrUrl = data.str("url"), qrcodeKey = data.str("qrcode_key"))
    }

    suspend fun pollQrLogin(qrcodeKey: String): QrPollStatus = bgCatching {
        val resp = api.pollLoginQr(qrcodeKey)
        val data = resp.body()?.jsonObject?.obj("data") ?: return@bgCatching QrPollStatus.Error("空响应")
        when (val code = data.int("code", -1)) {
            0 -> {
                val cookies = BiliAuthHeaderInterceptor.mergeCookies("", resp.headers().values("Set-Cookie"))
                val mid = BiliAuthHeaderInterceptor.extractCookieValue(cookies, "DedeUserID").toLongOrNull() ?: 0L
                val csrf = BiliAuthHeaderInterceptor.extractCookieValue(cookies, "bili_jct")
                val refreshToken = data.str("refresh_token")
                prefs.saveAuthSession(cookies, mid, csrf, refreshToken)
                runCatching { api.requestSsoList(csrf) }
                saveAccountSnapshot(mid, cookies, csrf, refreshToken)
                QrPollStatus.Success(mid)
            }
            86101 -> QrPollStatus.WaitingScan
            86090 -> QrPollStatus.ScannedWaitingConfirm
            86038 -> QrPollStatus.Expired
            else -> QrPollStatus.Error(data.str("message", "状态码: $code"))
        }
    }.getOrElse { QrPollStatus.Error(it.message ?: "轮询失败") }

    suspend fun loginWithRawCookie(rawCookie: String): Result<Long> = bgCatching {
        val cleaned = rawCookie.trim()
        val mid = BiliAuthHeaderInterceptor.extractCookieValue(cleaned, "DedeUserID").toLongOrNull()
            ?: error("Cookie 缺少 DedeUserID")
        val csrf = BiliAuthHeaderInterceptor.extractCookieValue(cleaned, "bili_jct")
        prefs.saveAuthSession(cleaned, mid, csrf)
        saveAccountSnapshot(mid, cleaned, csrf, "")
        mid
    }

    private suspend fun saveAccountSnapshot(mid: Long, cookies: String, csrf: String, refreshToken: String) {
        if (mid <= 0L) return
        val navData = runCatching { api.getNavInfo().jsonObject.obj("data") }.getOrNull()
        val name = navData?.str("uname").orEmpty().ifBlank { "用户$mid" }
        val avatar = navData?.str("face").orEmpty()
        savedAccountDao.upsert(
            SavedAccountEntity(
                mid = mid,
                name = name,
                avatar = avatar,
                cookies = cookies,
                csrf = csrf,
                refreshToken = refreshToken,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun switchAccount(mid: Long): Result<Unit> = bgCatching {
        val account = savedAccountDao.getByMid(mid) ?: error("未找到该账号")
        prefs.saveAuthSession(account.cookies, account.mid, account.csrf, account.refreshToken)
        prefs.saveWbiKey("", 0)
        savedAccountDao.upsert(account.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun removeSavedAccount(mid: Long) {
        val currentMid = prefs.current().mid
        savedAccountDao.deleteByMid(mid)
        if (currentMid == mid) {
            prefs.clearAuthSession()
        }
    }

    suspend fun logout() = prefs.clearAuthSession()
}

// ==================== 2. 首页流与排行榜/时间线仓库 ====================
@Singleton
class FeedRepository @Inject constructor(
    private val api: BiliApiService
) {
    suspend fun getRecommend(freshIdx: Int = 1): Result<List<VideoCard>> = bgCatching {
        val items = api.getRecommendFeed(freshIdx = freshIdx).jsonObject.obj("data")?.arr("item") ?: return@bgCatching emptyList()
        items.mapNotNull { el ->
            val obj = el.jsonObject
            val bvid = obj.str("bvid")
            if (bvid.isBlank()) return@mapNotNull null // 过滤广告卡片
            val stat = obj.obj("stat")
            VideoCard(
                aid = obj.lng("id"),
                bvid = bvid,
                title = obj.str("title"),
                upName = obj.obj("owner")?.str("name").orEmpty(),
                ownerMid = obj.obj("owner")?.lng("mid") ?: 0L,
                viewText = "${FormatUtil.toWan(stat?.lng("view") ?: 0L)}观看",
                coverUrl = obj.str("pic"),
                durationText = FormatUtil.toDuration(obj.lng("duration"))
            )
        }
    }

    suspend fun getPopular(page: Int): Result<List<VideoCard>> = bgCatching {
        parseVideoList(api.getPopularVideos(page).jsonObject.obj("data")?.arr("list"))
    }

    suspend fun getPrecious(page: Int): Result<List<VideoCard>> = bgCatching {
        parseVideoList(api.getPreciousVideos(page).jsonObject.obj("data")?.arr("list"))
    }

    suspend fun getRanking(rid: Int = 0): Result<List<VideoCard>> = bgCatching {
        parseVideoList(api.getRankingVideos(rid).jsonObject.obj("data")?.arr("list"))
    }

    suspend fun getTimeline(): Result<List<TimelineDay>> = bgCatching {
        val result = api.getBangumiTimeline().jsonObject.arr("result")
        result.map { el ->
            val day = el.jsonObject
            val eps = day.arr("episodes").map { ep ->
                val e = ep.jsonObject
                TimelineItem(
                    seasonId = e.lng("season_id"),
                    title = e.str("title"),
                    pubIndex = e.str("pub_index"),
                    pubTime = e.str("pub_time"),
                    coverUrl = e.str("square_cover").ifBlank { e.str("cover") }
                )
            }
            TimelineDay(
                date = day.str("date"),
                dayOfWeek = "周${day.int("day_of_week")}",
                isToday = day.int("is_today") == 1,
                episodes = eps
            )
        }
    }

    private fun parseVideoList(arr: JsonArray?): List<VideoCard> = arr?.map { el ->
        val obj = el.jsonObject
        val stat = obj.obj("stat")
        val aid = obj.lng("aid")
        VideoCard(
            aid = aid,
            bvid = obj.str("bvid").ifBlank { BilibiliIdConverter.aidToBvid(aid) },
            title = obj.str("title"),
            upName = obj.obj("owner")?.str("name").orEmpty(),
            ownerMid = obj.obj("owner")?.lng("mid") ?: 0L,
            viewText = "${FormatUtil.toWan(stat?.lng("view") ?: 0L)}观看",
            coverUrl = obj.str("pic"),
            durationText = FormatUtil.toDuration(obj.lng("duration"))
        )
    }.orEmpty()
}

// ==================== 3. 视频详情 / 播放流 / 互动 / 评论仓库 ====================
@Singleton
class VideoRepository @Inject constructor(
    private val api: BiliApiService,
    private val prefs: AppPreferencesRepository
) {
    suspend fun getVideoInfo(aid: Long? = null, bvid: String? = null): Result<VideoInfo> = bgCatching {
        val data = api.getVideoInfo(aid = aid, bvid = bvid).jsonObject.obj("data") ?: error("视频不存在")
        val resolvedAid = data.lng("aid")
        val resolvedBvid = data.str("bvid").ifBlank { BilibiliIdConverter.aidToBvid(resolvedAid) }
        val statObj = data.obj("stat")
        val rights = data.obj("rights")

        val liked = runCatching { api.hasLikedVideo(resolvedAid).jsonObject.int("data") == 1 }.getOrDefault(false)
        val coined = runCatching { api.hasCoinedVideo(resolvedAid).jsonObject.obj("data")?.int("multiply") ?: 0 }.getOrDefault(0)
        val favoured = runCatching { api.hasFavouredVideo(resolvedAid).jsonObject.obj("data")?.bool("favoured") ?: false }.getOrDefault(false)

        val pages = data.arr("pages").map { p ->
            val po = p.jsonObject
            VideoPage(
                cid = po.lng("cid"),
                page = po.int("page", 1),
                partTitle = po.str("part", "P1"),
                durationSec = po.lng("duration")
            )
        }

        val staff = if (rights?.int("is_cooperation") == 1) {
            data.arr("staff").map { s ->
                val so = s.jsonObject
                UserSummary(
                    mid = so.lng("mid"),
                    name = so.str("name"),
                    avatarUrl = so.str("face"),
                    title = so.str("title")
                )
            }
        } else {
            val owner = data.obj("owner")
            listOfNotNull(owner?.let {
                UserSummary(mid = it.lng("mid"), name = it.str("name"), avatarUrl = it.str("face"), title = "UP主")
            })
        }

        val collection = data.obj("ugc_season")?.let { ugc ->
            val eps = ugc.arr("sections").flatMap { sec ->
                sec.jsonObject.arr("episodes").map { ep ->
                    val eo = ep.jsonObject
                    CollectionEpisode(
                        id = eo.lng("id"),
                        aid = eo.lng("aid"),
                        bvid = eo.str("bvid"),
                        cid = eo.lng("cid"),
                        title = eo.str("title")
                    )
                }
            }
            UgcCollection(
                id = ugc.lng("id"),
                title = ugc.str("title"),
                intro = ugc.str("intro"),
                coverUrl = ugc.str("cover"),
                episodes = eps
            )
        }

        val tags = runCatching {
            api.getVideoTags(aid = resolvedAid).jsonObject.arr("data").map { it.jsonObject.str("tag_name") }
        }.getOrDefault(emptyList())

        VideoInfo(
            aid = resolvedAid,
            bvid = resolvedBvid,
            title = data.str("title"),
            coverUrl = data.str("pic"),
            description = data.str("desc"),
            pubDateText = FormatUtil.formatTimestamp(data.lng("pubdate")),
            durationText = FormatUtil.toDuration(data.lng("duration")),
            tags = tags,
            stats = VideoStats(
                view = statObj?.lng("view") ?: 0L,
                like = statObj?.lng("like") ?: 0L,
                coin = statObj?.lng("coin") ?: 0L,
                favorite = statObj?.lng("favorite") ?: 0L,
                danmaku = statObj?.lng("danmaku") ?: 0L,
                reply = statObj?.lng("reply") ?: 0L,
                liked = liked,
                coined = coined,
                favoured = favoured,
                coinLimit = if (data.int("copyright", 1) == 2) 1 else 2
            ),
            pages = pages,
            staff = staff,
            collection = collection,
            isInteraction = rights?.int("is_stein_gate") == 1,
            is360 = rights?.int("is_360") == 1,
            upowerExclusive = data.bool("is_upower_exclusive", false)
        )
    }

    suspend fun getRelatedVideos(aid: Long): Result<List<VideoCard>> = bgCatching {
        api.getRelatedVideos(aid).jsonObject.arr("data").map { el ->
            val obj = el.jsonObject
            val stat = obj.obj("stat")
            VideoCard(
                aid = obj.lng("aid"),
                bvid = obj.str("bvid"),
                title = obj.str("title"),
                upName = obj.obj("owner")?.str("name").orEmpty(),
                viewText = "${FormatUtil.toWan(stat?.lng("view") ?: 0L)}观看",
                coverUrl = obj.str("pic")
            )
        }
    }

    suspend fun getPlayStream(aid: Long, bvid: String, cid: Long, title: String, qn: Int): Result<PlayStreamInfo> = bgCatching {
        val data = api.getVideoPlayUrl(aid = aid, cid = cid, qn = qn, fnval = 16).jsonObject.obj("data")
            ?: error("无法获取播放地址")
        val descs = data.arr("accept_description").map { it.jsonPrimitive.content }
        val qns = data.arr("accept_quality").map { it.jsonPrimitive.int }
        val qualities = qns.zip(descs) { q, label -> QualityOption(q, label) }

        val dash = data.obj("dash")
        val (videoUrl, audioUrl, isDash) = if (dash != null) {
            val videos = dash.arr("video").map { it.jsonObject }
            val pickedVideo = videos.firstOrNull { it.int("id") == qn } ?: videos.firstOrNull()
            val pickedAudio = dash.arr("audio").firstOrNull()?.jsonObject
            Triple(
                pickedVideo?.str("baseUrl").orEmpty().ifBlank { pickedVideo?.str("base_url").orEmpty() },
                pickedAudio?.str("baseUrl").orEmpty().ifBlank { pickedAudio?.str("base_url").orEmpty() },
                true
            )
        } else {
            val durl = data.arr("durl").firstOrNull()?.jsonObject?.str("url").orEmpty()
            Triple(durl, "", false)
        }

        val syncedLastPlayMs = runCatching {
            val v2 = api.getPlayerV2Info(aid = aid, cid = cid).jsonObject.obj("data")
            val lastCid = v2?.lng("last_play_cid") ?: 0L
            val lastTime = v2?.lng("last_play_time") ?: 0L
            if (lastTime > 3000L && (lastCid == 0L || lastCid == cid)) lastTime else 0L
        }.getOrDefault(0L)

        PlayStreamInfo(
            aid = aid,
            bvid = bvid,
            cid = cid,
            title = title,
            videoUrl = videoUrl,
            audioUrl = audioUrl,
            danmakuUrl = "https://comment.bilibili.com/$cid.xml",
            currentQn = data.int("quality", qn),
            availableQualities = qualities,
            lastPlayTimeMs = syncedLastPlayMs.takeIf { it > 0L } ?: data.lng("last_play_time", 0L),
            isDash = isDash
        )
    }

    suspend fun likeVideo(aid: Long, like: Boolean): Result<Unit> = bgCatching {
        val csrf = prefs.current().csrf
        api.likeVideo(aid, if (like) 1 else 2, csrf)
    }

    suspend fun coinVideo(aid: Long, multiply: Int = 1): Result<Unit> = bgCatching {
        api.coinVideo(aid, multiply, 1, prefs.current().csrf)
    }

    suspend fun tripleVideo(aid: Long): Result<Unit> = bgCatching {
        api.tripleVideo(aid, prefs.current().csrf)
    }

    suspend fun reportProgress(aid: Long, cid: Long, progressSec: Long) {
        val csrf = prefs.current().csrf
        if (csrf.isNotBlank()) runCatching { api.reportPlayProgress(aid, cid, progressSec, csrf) }
    }

    suspend fun sendDanmaku(cid: Long, text: String, progressMs: Long): Result<Unit> = bgCatching {
        api.sendDanmaku(cid = cid, msg = text, progressMs = progressMs, csrf = prefs.current().csrf)
    }

    suspend fun getSubtitleTracks(aid: Long, cid: Long): Result<List<SubtitleTrack>> = bgCatching {
        if (aid <= 0L || cid <= 0L) return@bgCatching emptyList()
        val data = api.getPlayerV2Info(aid = aid, cid = cid).jsonObject.obj("data") ?: return@bgCatching emptyList()
        val subtitles = data.obj("subtitle")?.arr("subtitles") ?: return@bgCatching emptyList()
        subtitles.mapNotNull { el ->
            val o = el.jsonObject
            val rawUrl = o.str("subtitle_url")
            if (rawUrl.isBlank()) return@mapNotNull null
            val url = if (rawUrl.startsWith("//")) "https:$rawUrl" else rawUrl
            SubtitleTrack(
                id = o.lng("id"),
                lan = o.str("lan"),
                lanDoc = o.str("lan_doc").ifBlank { o.str("lan") },
                url = url
            )
        }
    }

    suspend fun loadSubtitleCues(url: String): Result<List<SubtitleCue>> = bgCatching {
        val raw = api.downloadRawBytes(url).string()
        val body = Json.parseToJsonElement(raw).jsonObject.arr("body")
        body.mapNotNull { el ->
            val o = el.jsonObject
            val from = o["from"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val to = o["to"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val content = o.str("content")
            if (content.isBlank()) null else SubtitleCue(from, to, content)
        }
    }

    suspend fun getBangumiDetail(seasonId: Long): Result<BangumiDetail> = bgCatching {
        val result = api.getBangumiSeasonInfo(seasonId = seasonId).jsonObject.obj("result")
            ?: error("番剧信息不存在")
        val episodes = result.arr("episodes").map { el ->
            val e = el.jsonObject
            BangumiEpisode(
                epId = e.lng("id"),
                aid = e.lng("aid"),
                bvid = e.str("bvid"),
                cid = e.lng("cid"),
                title = e.str("title"),
                longTitle = e.str("long_title"),
                badge = e.str("badge"),
                coverUrl = e.str("cover")
            )
        }
        val seasons = result.arr("seasons").mapNotNull { el ->
            val s = el.jsonObject
            val sid = s.lng("season_id")
            if (sid <= 0L) null else BangumiSeasonOption(
                seasonId = sid,
                title = s.str("season_title").ifBlank { s.str("title") }
            )
        }
        val rating = result.obj("rating")
        val score = rating?.get("score")?.jsonPrimitive?.contentOrNull.orEmpty()
        val isFollowed = result.obj("user_status")?.int("follow") == 1
        BangumiDetail(
            seasonId = result.lng("season_id", seasonId),
            title = result.str("title"),
            coverUrl = result.str("cover"),
            evaluate = result.str("evaluate"),
            score = score,
            statusText = result.obj("new_ep")?.str("desc").orEmpty(),
            isFollowed = isFollowed,
            episodes = episodes,
            seasons = seasons
        )
    }

    suspend fun toggleFollowBangumi(seasonId: Long, follow: Boolean): Result<Boolean> = bgCatching {
        val csrf = prefs.current().csrf
        if (csrf.isBlank()) error("请先登录")
        if (follow) {
            api.followBangumi(seasonId, csrf)
        } else {
            api.unfollowBangumi(seasonId, csrf)
        }
        follow
    }

    suspend fun getReplies(
        oid: Long,
        type: Int = 1,
        mode: Int = 3,
        offset: String = ""
    ): Result<ReplyPageResult> = bgCatching {
        val paginationStr = buildJsonObject { put("offset", offset) }.toString()
        val data = api.getReplies(oid = oid, type = type, mode = mode, paginationStr = paginationStr)
            .jsonObject.obj("data") ?: return@bgCatching ReplyPageResult()
        val cursor = data.obj("cursor")
        val totalCount = cursor?.int("all_count") ?: 0
        val isBegin = cursor?.bool("is_begin", offset.isEmpty()) ?: offset.isEmpty()
        val nextOffset = cursor?.obj("pagination_reply")?.str("next_offset").orEmpty()
        val isEnd = (cursor?.bool("is_end", false) ?: false) || nextOffset.isBlank()
        val upMid = data.obj("upper")?.lng("mid") ?: 0L

        val topReplies = if (isBegin && offset.isEmpty()) {
            data.arr("top_replies").map {
                parseReply(it.jsonObject, oid, type, isRoot = true, forceTop = true)
            }
        } else {
            emptyList()
        }
        val normalReplies = data.arr("replies").map {
            parseReply(it.jsonObject, oid, type, isRoot = true)
        }

        ReplyPageResult(
            replies = (topReplies + normalReplies).distinctBy { it.rpid },
            totalCount = totalCount,
            upMid = upMid,
            nextOffset = nextOffset,
            isEnd = isEnd
        )
    }

    suspend fun getSubReplies(
        oid: Long,
        type: Int,
        root: Long,
        page: Int = 1,
        sort: Int = 0
    ): Result<SubReplyPageResult> = bgCatching {
        val data = api.getSubReplies(oid = oid, type = type, root = root, page = page, sort = sort)
            .jsonObject.obj("data") ?: return@bgCatching SubReplyPageResult()
        val rootReply = data.obj("root")?.let { parseReply(it, oid, type, isRoot = true) }
        val pageObj = data.obj("page")
        val totalCount = pageObj?.int("count") ?: rootReply?.replyCount ?: 0
        val pageSize = (pageObj?.int("size") ?: 20).coerceAtLeast(1)
        val upMid = data.obj("upper")?.lng("mid") ?: 0L
        val subList = data.arr("replies").map { parseReply(it.jsonObject, oid, type, isRoot = false) }
        val isEnd = subList.isEmpty() || page * pageSize >= totalCount

        SubReplyPageResult(
            rootReply = rootReply,
            replies = subList,
            totalCount = totalCount,
            upMid = upMid,
            isEnd = isEnd
        )
    }

    suspend fun sendReply(oid: Long, type: Int, message: String, root: Long = 0L, parent: Long = 0L): Result<Unit> = bgCatching {
        api.addReply(oid, type, message, root, parent, prefs.current().csrf)
    }

    suspend fun likeReply(oid: Long, type: Int, rpid: Long, like: Boolean): Result<Unit> = bgCatching {
        api.likeReply(oid, type, rpid, if (like) 1 else 0, prefs.current().csrf)
    }

    suspend fun getEmotePackages(): Result<List<EmotePackage>> = bgCatching {
        val pkgs = api.getEmotePackages().jsonObject.obj("data")?.arr("packages") ?: return@bgCatching emptyList()
        pkgs.map { p ->
            val po = p.jsonObject
            EmotePackage(
                id = po.lng("id"),
                name = po.str("text"),
                emotes = po.arr("emote").map { e ->
                    EmoteItem(text = e.jsonObject.str("text"), url = e.jsonObject.str("url"))
                }
            )
        }
    }

    suspend fun getInteractionEdge(aid: Long, graphVersion: Long, edgeId: Long = 0L): Result<InteractionState> = bgCatching {
        val data = api.getInteractionEdgeInfo(aid, graphVersion, edgeId).jsonObject.obj("data") ?: error("无互动节点")
        val choices = data.obj("edges")?.arr("questions")?.firstOrNull()?.jsonObject?.arr("choices")?.map { c ->
            val co = c.jsonObject
            InteractionChoice(id = co.lng("id"), cid = co.lng("cid"), optionText = co.str("option"))
        }.orEmpty()
        val vars = data.arr("hidden_vars").associate { v ->
            val vo = v.jsonObject
            vo.str("name") to vo.int("value")
        }
        InteractionState(title = data.str("title"), edgeId = edgeId, choices = choices, hiddenVars = vars)
    }

    private fun parseReply(
        obj: JsonObject,
        oid: Long,
        type: Int,
        isRoot: Boolean = true,
        forceTop: Boolean = false
    ): ReplyItem {
        val member = obj.obj("member")
        val vipObj = member?.obj("vip")
        val medal = member?.obj("fans_detail")
        val contentObj = obj.obj("content")
        val replyCtrl = obj.obj("reply_control")
        val upAction = obj.obj("up_action")

        val rawLocation = replyCtrl?.str("location").orEmpty()
        val cleanLocation = rawLocation
            .removePrefix("IP属地：")
            .removePrefix("IP属地:")
            .trim()

        val emotes = contentObj?.obj("emote")?.entries?.mapNotNull { (emoteKey, emoteVal) ->
            val eo = emoteVal as? JsonObject ?: return@mapNotNull null
            val url = eo.str("url").ifBlank { eo.str("gif_url") }
            if (emoteKey.isBlank() || url.isBlank()) return@mapNotNull null
            val size = (eo.obj("meta")?.int("size", 1) ?: 1).coerceIn(1, 2)
            ReplyEmote(key = emoteKey, url = url, size = size)
        }.orEmpty()

        val pictures = if (isRoot) {
            contentObj?.arr("pictures")?.mapNotNull { p ->
                p.jsonObject.str("img_src").takeIf { it.isNotBlank() }
            }.orEmpty()
        } else {
            emptyList()
        }

        val atMap = contentObj?.obj("at_name_to_mid")?.entries?.mapNotNull { (name, midEl) ->
            val midVal = midEl.takeUnless { it is JsonNull }?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            name to midVal
        }?.toMap().orEmpty()

        val childPreviews = if (isRoot) {
            obj.arr("replies").take(3).map { childEl ->
                parseReply(childEl.jsonObject, oid, type, isRoot = false)
            }
        } else {
            emptyList()
        }

        return ReplyItem(
            rpid = obj.lng("rpid"),
            oid = obj.lng("oid", oid),
            type = type,
            root = obj.lng("root"),
            parent = obj.lng("parent"),
            author = UserSummary(
                mid = member?.lng("mid") ?: 0L,
                name = member?.str("uname").orEmpty(),
                avatarUrl = member?.str("avatar").orEmpty(),
                level = member?.obj("level_info")?.int("current_level") ?: 0,
                isSeniorMember = (member?.int("is_senior_member") ?: 0) == 1,
                isVip = (vipObj?.int("vipStatus") ?: 0) == 1,
                vipNicknameColor = vipObj?.str("nickname_color").orEmpty()
            ),
            content = FormatUtil.unescapeHtml(contentObj?.str("message").orEmpty()),
            pubTimeText = FormatUtil.formatReplyTime(obj.lng("ctime"), replyCtrl?.str("time_desc").orEmpty()),
            locationText = cleanLocation,
            likeCount = obj.int("like"),
            liked = obj.int("action") == 1,
            replyCount = obj.int("rcount").coerceAtLeast(childPreviews.size),
            upLiked = upAction?.bool("like") ?: false,
            upReplied = upAction?.bool("reply") ?: false,
            isTop = forceTop || (replyCtrl?.bool("is_up_top") ?: false),
            medalName = medal?.str("medal_name").orEmpty(),
            medalLevel = medal?.int("level") ?: 0,
            emotes = emotes,
            pictures = pictures,
            atNameToMid = atMap,
            childReplies = childPreviews
        )
    }
}

// ==================== 4. 动态 / 图文专栏 / 直播 / 搜索仓库 ====================
@Singleton
class SocialRepository @Inject constructor(
    private val api: BiliApiService,
    private val prefs: AppPreferencesRepository,
    private val searchHistoryDao: SearchHistoryDao
) {
    suspend fun getDynamicFeed(offset: String = ""): Result<Pair<List<DynamicItem>, String>> = bgCatching {
        val data = api.getDynamicFeed(offset = offset).jsonObject.obj("data") ?: return@bgCatching emptyList<DynamicItem>() to ""
        val nextOffset = data.str("offset")
        val items = data.arr("items").map { parseDynamic(it.jsonObject) }
        items to nextOffset
    }

    suspend fun getUserDynamics(mid: Long, offset: String = ""): Result<Pair<List<DynamicItem>, String>> = bgCatching {
        val data = api.getUserDynamics(hostMid = mid, offset = offset).jsonObject.obj("data")
            ?: return@bgCatching emptyList<DynamicItem>() to ""
        val nextOffset = data.str("offset")
        val items = data.arr("items").map { parseDynamic(it.jsonObject) }
        items to nextOffset
    }

    suspend fun getDynamicDetail(dynamicId: String): Result<DynamicItem> = bgCatching {
        val item = api.getDynamicDetail(dynamicId).jsonObject.obj("data")?.obj("item")
            ?: error("动态不存在")
        parseDynamic(item)
    }

    suspend fun sendDynamic(content: String): Result<Unit> = bgCatching {
        api.sendTextDynamic(content = content, csrf = prefs.current().csrf)
    }

    suspend fun getOpusDetail(opusId: Long): Result<OpusDetail> = bgCatching {
        val item = api.getOpusDetail(opusId).jsonObject.obj("data")?.obj("item") ?: error("图文不存在")
        val modules = item.arr("modules")
        var title = ""
        var author = UserSummary()
        val paragraphs = mutableListOf<String>()
        val images = mutableListOf<String>()
        modules.forEach { m ->
            val mo = m.jsonObject
            when (mo.str("module_type")) {
                "MODULE_TYPE_TITLE" -> title = mo.obj("module_title")?.str("text").orEmpty()
                "MODULE_TYPE_AUTHOR" -> mo.obj("module_author")?.let { a ->
                    author = UserSummary(mid = a.lng("mid"), name = a.str("name"), avatarUrl = a.str("face"))
                }
                "MODULE_TYPE_CONTENT" -> mo.obj("module_content")?.arr("paragraphs")?.forEach { p ->
                    val po = p.jsonObject
                    po.obj("text")?.arr("nodes")?.joinToString("") { it.jsonObject.obj("word")?.str("words").orEmpty() }
                        ?.takeIf { it.isNotBlank() }?.let { paragraphs.add(it) }
                    po.obj("pic")?.arr("pics")?.forEach { pic ->
                        pic.jsonObject.str("url").takeIf { it.isNotBlank() }?.let { images.add(it) }
                    }
                }
            }
        }
        OpusDetail(id = opusId, title = title.ifBlank { "专栏图文" }, author = author, pubTimeText = "", paragraphs = paragraphs, images = images)
    }

    suspend fun getRecommendLive(page: Int = 1): Result<List<LiveRoom>> = bgCatching {
        api.getRecommendLive(page).jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            LiveRoom(
                roomId = o.lng("roomid"),
                title = o.str("title"),
                uname = o.str("uname"),
                coverUrl = o.str("cover"),
                avatarUrl = o.str("face"),
                areaName = o.str("area_name"),
                onlineCount = o.lng("online")
            )
        }.orEmpty()
    }

    suspend fun getFollowingLive(page: Int = 1): Result<List<LiveRoom>> = bgCatching {
        api.getFollowingLive(page).jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            LiveRoom(
                roomId = o.lng("roomid"),
                title = o.str("title"),
                uname = o.str("uname"),
                coverUrl = o.str("pic").ifBlank { o.str("face") },
                avatarUrl = o.str("face"),
                areaName = o.str("area_name_v2"),
                isLiving = o.int("live_status") == 1
            )
        }.orEmpty()
    }

    suspend fun getLivePlayStream(roomId: Long): Result<PlayStreamInfo> = bgCatching {
        val info = api.getLiveRoomInfo(roomId).jsonObject.obj("data")
        val play = api.getLivePlayInfo(roomId).jsonObject.obj("data")
        val stream = play?.obj("playurl_info")?.obj("playurl")?.arr("stream")?.firstOrNull()?.jsonObject
        val format = stream?.arr("format")?.firstOrNull()?.jsonObject
        val codec = format?.arr("codec")?.firstOrNull()?.jsonObject
        val urlInfo = codec?.arr("url_info")?.firstOrNull()?.jsonObject
        val fullUrl = (urlInfo?.str("host").orEmpty()) + (codec?.str("base_url").orEmpty()) + (urlInfo?.str("extra").orEmpty())
        PlayStreamInfo(
            aid = roomId,
            bvid = "live_$roomId",
            cid = roomId,
            title = info?.str("title").orEmpty().ifBlank { "直播间 $roomId" },
            videoUrl = fullUrl,
            isLive = true
        )
    }

    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecent()

    suspend fun clearSearchHistory() = searchHistoryDao.clearAll()

    suspend fun searchVideos(keyword: String, searchType: String = "video", page: Int = 1): Result<List<VideoCard>> = bgCatching {
        if (keyword.isNotBlank()) searchHistoryDao.upsert(SearchHistoryEntity(keyword.trim()))
        val results = api.searchByType(keyword, searchType, page).jsonObject.obj("data")?.arr("result")
            ?: return@bgCatching emptyList()
        results.map { el ->
            val o = el.jsonObject
            val rawTitle = o.str("title").replace(HTML_TAG_REGEX, "")
            val pic = o.str("pic").let { if (it.startsWith("//")) "https:$it" else it }
            VideoCard(
                aid = o.lng("aid"),
                bvid = o.str("bvid"),
                title = rawTitle,
                upName = o.str("author").ifBlank { o.str("uname") },
                viewText = "${FormatUtil.toWan(o.lng("play"))}观看",
                coverUrl = pic,
                durationText = o.str("duration"),
                seasonId = o.lng("season_id"),
                isBangumi = searchType == "media_bangumi"
            )
        }
    }

    suspend fun searchUsers(keyword: String, page: Int = 1): Result<List<UserSummary>> = bgCatching {
        if (keyword.isNotBlank()) searchHistoryDao.upsert(SearchHistoryEntity(keyword.trim()))
        val results = api.searchByType(keyword, "bili_user", page).jsonObject.obj("data")?.arr("result")
            ?: return@bgCatching emptyList()
        results.map { el ->
            val o = el.jsonObject
            UserSummary(
                mid = o.lng("mid"),
                name = o.str("uname").replace(HTML_TAG_REGEX, ""),
                avatarUrl = o.str("upic").ifBlank { o.str("face") },
                sign = o.str("usign"),
                level = o.int("level"),
                followerCount = o.lng("fans")
            )
        }
    }

    private fun parseDynamic(obj: JsonObject): DynamicItem {
        val modules = obj.obj("modules")
        val author = modules?.obj("module_author")
        val dynamic = modules?.obj("module_dynamic")
        val stat = modules?.obj("module_stat")
        val major = dynamic?.obj("major")
        val majorType = major?.str("type").orEmpty()

        val videoObj = when (majorType) {
            "MAJOR_TYPE_ARCHIVE" -> major?.obj("archive")
            "MAJOR_TYPE_UGC_SEASON" -> major?.obj("ugc_season")
            else -> major?.obj("archive") ?: major?.obj("ugc_season")
        }
        val pgcObj = major?.obj("pgc")
        val linkedVideo = when {
            videoObj != null -> {
                val playText = videoObj.obj("stat")?.str("play").orEmpty()
                VideoCard(
                    aid = videoObj.str("aid").toLongOrNull() ?: videoObj.lng("aid"),
                    bvid = videoObj.str("bvid"),
                    title = FormatUtil.unescapeHtml(videoObj.str("title")),
                    upName = author?.str("name").orEmpty(),
                    viewText = if (playText.isNotBlank()) "${playText}观看" else "",
                    coverUrl = videoObj.str("cover"),
                    durationText = videoObj.str("duration_text")
                )
            }
            pgcObj != null -> VideoCard(
                aid = pgcObj.lng("epid"),
                title = FormatUtil.unescapeHtml(pgcObj.str("title")),
                upName = author?.str("name").orEmpty(),
                viewText = pgcObj.obj("stat")?.str("play").orEmpty(),
                coverUrl = pgcObj.str("cover"),
                isBangumi = true
            )
            else -> null
        }

        val opusObj = major?.obj("opus")
        val articleObj = major?.obj("article")
        val opusTitle = opusObj?.str("title").orEmpty().takeUnless { it == "null" }.orEmpty()
        val articleTitle = articleObj?.str("title").orEmpty()
        val resolvedTitle = opusTitle.ifBlank { articleTitle }

        val opusImages = opusObj?.arr("pics")?.mapNotNull { it.jsonObject.str("url").takeIf(String::isNotBlank) }.orEmpty()
        val drawImages = major?.obj("draw")?.arr("items")?.mapNotNull { it.jsonObject.str("src").takeIf(String::isNotBlank) }.orEmpty()
        val articleImages = articleObj?.arr("covers")?.mapNotNull { it.jsonPrimitive.contentOrNull?.takeIf(String::isNotBlank) }.orEmpty()

        // 参考哔哩终端 DynamicApi：依次兼容 desc、opus.summary、article.desc 与 topic
        val descText = extractRichNodesText(dynamic?.obj("desc")?.arr("rich_text_nodes"))
            .ifBlank { dynamic?.obj("desc")?.str("text").orEmpty() }
        val opusText = extractRichNodesText(opusObj?.obj("summary")?.arr("rich_text_nodes"))
            .ifBlank { opusObj?.obj("summary")?.str("text").orEmpty() }
        val articleDesc = articleObj?.str("desc").orEmpty()
        val topicName = dynamic?.obj("topic")?.str("name").orEmpty()
        val baseText = descText.ifBlank { opusText }.ifBlank { articleDesc }.ifBlank {
            if (obj.str("type") == "DYNAMIC_TYPE_NONE") "[动态不存在]" else ""
        }
        val resolvedText = FormatUtil.unescapeHtml(
            if (topicName.isNotBlank() && !baseText.contains(topicName)) "#$topicName# $baseText".trim() else baseText
        )

        val forwardedItem = obj.obj("orig")?.let { parseDynamic(it) }

        return DynamicItem(
            id = obj.str("id_str"),
            type = obj.str("type"),
            author = UserSummary(
                mid = author?.lng("mid") ?: 0L,
                name = author?.str("name").orEmpty(),
                avatarUrl = author?.str("face").orEmpty()
            ),
            pubTimeText = author?.str("pub_time").orEmpty(),
            title = FormatUtil.unescapeHtml(resolvedTitle),
            text = resolvedText,
            images = opusImages.ifEmpty { drawImages }.ifEmpty { articleImages },
            linkedVideo = linkedVideo,
            forwarded = forwardedItem,
            opusId = when (majorType) {
                "MAJOR_TYPE_OPUS" -> obj.str("id_str").toLongOrNull() ?: 0L
                "MAJOR_TYPE_ARTICLE" -> articleObj?.lng("id") ?: 0L
                else -> 0L
            },
            commentId = obj.obj("basic")?.str("comment_id_str")?.toLongOrNull() ?: 0L,
            commentType = obj.obj("basic")?.int("comment_type", 17) ?: 17,
            likeCount = stat?.obj("like")?.int("count") ?: 0,
            commentCount = stat?.obj("comment")?.int("count") ?: 0
        )
    }

    private fun extractRichNodesText(nodes: JsonArray?): String {
        if (nodes == null || nodes.isEmpty()) return ""
        return buildString {
            nodes.forEach { el ->
                val node = el.jsonObject
                val part = node.str("orig_text").ifBlank { node.str("text") }
                if (part.isNotEmpty()) append(part)
            }
        }.trim()
    }
}

// ==================== 5. 个人空间 / 用户 / 收藏 / 历史 / 稍后再看 / 通知消息仓库 ====================
@Singleton
class UserRepository @Inject constructor(
    private val api: BiliApiService,
    private val prefs: AppPreferencesRepository
) {
    suspend fun getUserInfo(mid: Long): Result<UserSummary> = bgCatching {
        // 参考哔哩终端优先使用 /x/web-interface/card 避免空间接口 -352 风控导致头像与昵称无法加载
        val cardData = runCatching { api.getUserCard(mid).jsonObject.obj("data") }.getOrNull()
        val card = cardData?.obj("card")
        if (card != null) {
            val vip = card.obj("vip")
            return@bgCatching UserSummary(
                mid = card.lng("mid", mid),
                name = card.str("name"),
                avatarUrl = card.str("face"),
                sign = card.str("sign"),
                level = card.obj("level_info")?.int("current_level") ?: 0,
                isSeniorMember = card.int("is_senior_member") == 1,
                isVip = (vip?.int("status") ?: 0) == 1,
                vipNicknameColor = vip?.str("nickname_color").orEmpty(),
                followerCount = cardData.lng("follower"),
                followingCount = card.lng("attention"),
                isFollowed = cardData.bool("following")
            )
        }

        val acc = api.getUserInfo(mid).jsonObject.obj("data") ?: error("用户不存在")
        val stat = bgCatching { api.getUserRelationStat(mid).jsonObject.obj("data") }.getOrNull()
        val vip = acc.obj("vip")
        UserSummary(
            mid = acc.lng("mid", mid),
            name = acc.str("name"),
            avatarUrl = acc.str("face"),
            sign = acc.str("sign"),
            level = acc.int("level"),
            isSeniorMember = acc.int("is_senior_member") == 1,
            isVip = (vip?.int("status") ?: 0) == 1,
            vipNicknameColor = vip?.str("nickname_color").orEmpty(),
            followerCount = stat?.lng("follower") ?: 0L,
            followingCount = stat?.lng("following") ?: 0L,
            isFollowed = acc.bool("is_followed")
        )
    }

    suspend fun getUserVideos(mid: Long, page: Int = 1): Result<List<VideoCard>> = bgCatching {
        api.getUserVideos(mid, page).jsonObject.obj("data")?.obj("list")?.arr("vlist")?.map { el ->
            val o = el.jsonObject
            VideoCard(
                aid = o.lng("aid"),
                bvid = o.str("bvid"),
                title = o.str("title"),
                upName = o.str("author"),
                viewText = "${FormatUtil.toWan(o.lng("play"))}观看",
                coverUrl = o.str("pic"),
                durationText = o.str("length")
            )
        }.orEmpty()
    }

    suspend fun getUserArticles(mid: Long, page: Int = 1): Result<List<ArticleCard>> = bgCatching {
        api.getUserArticles(mid, page).jsonObject.obj("data")?.arr("articles")?.map { el ->
            val o = el.jsonObject
            val stats = o.obj("stats")
            val author = o.obj("author")
            ArticleCard(
                id = o.lng("id"),
                title = FormatUtil.unescapeHtml(o.str("title")),
                authorName = author?.str("name").orEmpty(),
                viewText = "${FormatUtil.toWan(stats?.lng("view") ?: 0L)}阅读",
                coverUrl = o.str("banner_url").ifBlank {
                    o.arr("image_urls").firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()
                }
            )
        }.orEmpty()
    }

    suspend fun toggleFollow(fid: Long, follow: Boolean): Result<Unit> = bgCatching {
        api.modifyFollowRelation(fid, if (follow) 1 else 2, prefs.current().csrf)
    }

    suspend fun blockUser(mid: Long, block: Boolean = true): Result<Unit> = bgCatching {
        val csrf = prefs.current().csrf
        if (csrf.isBlank()) error("请先登录")
        api.modifyFollowRelation(mid, if (block) 5 else 6, csrf)
    }

    suspend fun getFollowings(mid: Long, page: Int = 1): Result<List<UserSummary>> = bgCatching {
        api.getFollowingUsers(mid, page).jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            UserSummary(mid = o.lng("mid"), name = o.str("uname"), avatarUrl = o.str("face"), sign = o.str("sign"), isFollowed = true)
        }.orEmpty()
    }

    suspend fun getFollowingBangumis(mid: Long, page: Int = 1): Result<List<VideoCard>> = bgCatching {
        api.getFollowingBangumis(mid, page = page).jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            VideoCard(
                seasonId = o.lng("season_id"),
                title = o.str("title"),
                upName = o.str("progress").ifBlank { o.str("season_type_name") },
                coverUrl = o.str("cover"),
                isBangumi = true
            )
        }.orEmpty()
    }

    suspend fun getHistory(): Result<List<VideoCard>> = bgCatching {
        api.getHistory().jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            val h = o.obj("history")
            VideoCard(
                aid = h?.lng("oid") ?: 0L,
                bvid = h?.str("bvid").orEmpty(),
                title = o.str("title"),
                upName = o.str("author_name"),
                coverUrl = o.str("cover"),
                viewText = FormatUtil.formatTimestamp(o.lng("view_at"), "MM-dd HH:mm")
            )
        }.orEmpty()
    }

    suspend fun getWatchLater(): Result<List<VideoCard>> = bgCatching {
        api.getWatchLaterList().jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            VideoCard(
                aid = o.lng("aid"),
                bvid = o.str("bvid"),
                title = o.str("title"),
                upName = o.obj("owner")?.str("name").orEmpty(),
                coverUrl = o.str("pic"),
                durationText = FormatUtil.toDuration(o.lng("duration"))
            )
        }.orEmpty()
    }

    suspend fun addWatchLater(aid: Long): Result<Unit> = bgCatching {
        api.addWatchLater(aid, prefs.current().csrf)
    }

    suspend fun deleteWatchLater(aid: Long): Result<Unit> = bgCatching {
        api.deleteWatchLater(aid, prefs.current().csrf)
    }

    suspend fun getFavoriteFolders(mid: Long, rid: Long? = null): Result<List<FavoriteFolder>> = bgCatching {
        api.getFavoriteFolders(mid, rid, if (rid != null) 2 else null).jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            FavoriteFolder(
                id = o.lng("id"),
                title = o.str("title"),
                mediaCount = o.int("media_count"),
                containsCurrentVideo = o.int("fav_state") == 1
            )
        }.orEmpty()
    }

    suspend fun getFavoriteVideos(mediaId: Long, page: Int = 1): Result<List<VideoCard>> = bgCatching {
        api.getFavoriteResources(mediaId, page).jsonObject.obj("data")?.arr("medias")?.map { el ->
            val o = el.jsonObject
            VideoCard(
                aid = o.lng("id"),
                bvid = o.str("bvid"),
                title = o.str("title"),
                upName = o.obj("upper")?.str("name").orEmpty(),
                coverUrl = o.str("cover"),
                durationText = FormatUtil.toDuration(o.lng("duration"))
            )
        }.orEmpty()
    }

    suspend fun updateVideoFavorites(aid: Long, addIds: List<Long>, delIds: List<Long>): Result<Unit> = bgCatching {
        api.dealFavoriteResource(
            aid = aid,
            addMediaIds = addIds.joinToString(","),
            delMediaIds = delIds.joinToString(","),
            csrf = prefs.current().csrf
        )
    }

    suspend fun createFavoriteFolder(title: String, intro: String, isPrivate: Boolean): Result<Unit> = bgCatching {
        api.createFavoriteFolder(title, intro, if (isPrivate) 1 else 0, prefs.current().csrf)
    }

    suspend fun deleteFavoriteFolder(mediaId: Long): Result<Unit> = bgCatching {
        val csrf = prefs.current().csrf
        if (csrf.isBlank()) error("请先登录")
        api.deleteFavoriteFolder(mediaId.toString(), csrf)
    }

    suspend fun getMedalWall(mid: Long): Result<List<MedalInfo>> = bgCatching {
        api.getMedalWall(mid).jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            val mi = o.obj("medal_info")
            MedalInfo(
                name = mi?.str("medal_name").orEmpty(),
                level = mi?.int("level") ?: 0,
                targetName = o.str("target_name"),
                isLighted = (mi?.int("is_lighted") ?: 0) == 1
            )
        }.orEmpty()
    }

    suspend fun getVipInfo(): Result<VipInfo> = bgCatching {
        val d = api.getVipInfo().jsonObject.obj("data") ?: error("未获取到大会员信息")
        VipInfo(
            isVip = d.int("vip_status") == 1,
            labelText = d.obj("label")?.str("text").orEmpty().ifBlank { "普通用户" },
            dueDateText = if (d.lng("vip_due_date") > 0) FormatUtil.formatTimestamp(d.lng("vip_due_date") / 1000, "yyyy-MM-dd") else "未开通",
            vipPayType = if (d.int("vip_pay_type") == 1) "自动续费" else "单次开通"
        )
    }

    suspend fun getCreativeStat(): Result<CreativeStat> = bgCatching {
        val d = api.getCreativeCenterStat().jsonObject.obj("data") ?: error("获取创作数据失败")
        CreativeStat(
            totalView = d.lng("total_click"),
            totalFans = d.lng("total_fans"),
            totalLike = d.lng("total_like"),
            totalCoin = d.lng("total_coin"),
            totalReply = d.lng("total_reply"),
            totalDanmaku = d.lng("total_dm")
        )
    }

    suspend fun updateSign(sign: String): Result<Unit> = bgCatching {
        api.updateUserSign(sign, prefs.current().csrf)
    }

    suspend fun getAccountLogs(logType: String): Result<List<AccountLogEntry>> = bgCatching {
        val raw = when (logType) {
            "coin" -> api.getCoinLog()
            "exp" -> api.getExpLog()
            else -> api.getLoginLog()
        }
        raw.jsonObject.obj("data")?.arr("list")?.map { el ->
            val o = el.jsonObject
            AccountLogEntry(
                time = o.str("time").ifBlank { FormatUtil.formatTimestamp(o.lng("time_at")) },
                title = o.str("reason").ifBlank { o.str("ip") },
                detail = o.str("delta").ifBlank { o.str("geo") }
            )
        }.orEmpty()
    }
}

@Singleton
class MessageRepository @Inject constructor(
    private val api: BiliApiService,
    private val prefs: AppPreferencesRepository
) {
    suspend fun getUnread(): Result<MessageUnread> = bgCatching {
        val msg = api.getMessageUnread().jsonObject.obj("data")
        val pm = api.getPrivateMsgUnread().jsonObject.obj("data")
        MessageUnread(
            reply = msg?.int("reply") ?: 0,
            at = msg?.int("at") ?: 0,
            like = msg?.int("like") ?: 0,
            sysMsg = msg?.int("sys_msg") ?: 0,
            privateMsg = (pm?.int("unfollow_unread") ?: 0) + (pm?.int("follow_unread") ?: 0)
        )
    }

    suspend fun getNotices(kind: String): Result<List<NoticeItem>> = bgCatching {
        val raw = when (kind) {
            "at" -> api.getAtNotices()
            "like" -> api.getLikeNotices()
            else -> api.getReplyNotices()
        }
        val data = raw.jsonObject.obj("data") ?: return@bgCatching emptyList()
        val rawItems = if (kind == "like") {
            val latest = data.obj("latest")?.arr("items").orEmpty()
            val total = data.obj("total")?.arr("items").orEmpty()
            (latest + total).distinctBy { it.jsonObject.lng("id") }
        } else {
            data.arr("items")
        }
        val bvRegex = Regex("BV[0-9A-Za-z]{10}")
        val avRegex = Regex("(?:video/av|bilibili://video/)(\\d+)")
        val rootIdRegex = Regex("comment_root_id=(\\d+)")

        rawItems.map { el ->
            val o = el.jsonObject
            val usersArr = o.arr("users")
            val user = o.obj("user") ?: usersArr.firstOrNull()?.jsonObject
            val item = o.obj("item")
            val uri = item?.str("uri").orEmpty()
            val nativeUri = item?.str("native_uri").orEmpty()
            val itemType = item?.str("type").orEmpty()
            val businessId = item?.int("business_id") ?: 0
            val parsedBvid = bvRegex.find(uri)?.value ?: bvRegex.find(nativeUri)?.value.orEmpty()
            val parsedAid = avRegex.find(nativeUri)?.groupValues?.getOrNull(1)?.toLongOrNull()
                ?: avRegex.find(uri)?.groupValues?.getOrNull(1)?.toLongOrNull()
                ?: 0L
            val uriRootId = rootIdRegex.find(nativeUri)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L

            val subjectId = item?.lng("subject_id")?.takeIf { it > 0L }
                ?: parsedAid.takeIf { it > 0L }
                ?: if (itemType == "video") item?.lng("item_id") ?: 0L else 0L
            val rootRpid = item?.lng("root_id")?.takeIf { it > 0L }
                ?: uriRootId.takeIf { it > 0L }
                ?: item?.lng("source_id")?.takeIf { it > 0L && (itemType == "reply" || kind != "like") }
                ?: if (kind == "like" && itemType == "reply") item?.lng("item_id") ?: 0L else 0L
            val replyType = businessId.takeIf { it > 0 }
                ?: if (parsedAid > 0L || parsedBvid.isNotBlank()) 1 else 0

            val counts = o.int("counts")
            val baseName = user?.str("nickname").orEmpty()
            val displayName = if (kind == "like" && counts > 1 && baseName.isNotBlank()) {
                "${baseName} 等${counts}人赞了"
            } else {
                baseName
            }
            val ts = o.lng("reply_time").takeIf { it > 0L }
                ?: o.lng("at_time").takeIf { it > 0L }
                ?: o.lng("like_time")

            NoticeItem(
                id = o.lng("id"),
                mid = user?.lng("mid") ?: 0L,
                userName = displayName,
                avatarUrl = user?.str("avatar").orEmpty(),
                title = item?.str("title").orEmpty(),
                content = item?.str("source_content").orEmpty().ifBlank { item?.str("title").orEmpty() },
                timeText = if (ts > 0L) FormatUtil.formatReplyTime(ts) else "",
                subjectId = subjectId,
                rootRpid = rootRpid,
                replyType = replyType,
                targetAid = parsedAid.takeIf { it > 0L } ?: if (itemType == "video") subjectId else 0L,
                targetBvid = parsedBvid,
                itemType = itemType
            )
        }
    }

    suspend fun getPrivateSessions(): Result<List<PrivateSession>> = bgCatching {
        val rawSessions = api.getPrivateSessions().jsonObject.obj("data")?.arr("session_list")
            ?.map { it.jsonObject }
            ?.filter { it.lng("talker_id") > 0L }
            .orEmpty()
        val userMap = fetchUserBriefMap(rawSessions.map { it.lng("talker_id") })
        rawSessions.map { o ->
            val tid = o.lng("talker_id")
            val user = userMap[tid]
            val lastMsg = o.obj("last_msg")
            PrivateSession(
                talkerId = tid,
                name = user?.first?.takeIf { it.isNotBlank() } ?: "UID $tid",
                avatarUrl = user?.second.orEmpty(),
                lastMessage = parsePrivateMsgPreview(lastMsg?.int("msg_type") ?: 1, lastMsg?.str("content").orEmpty()),
                unreadCount = o.int("unread_count"),
                timestamp = o.lng("session_ts")
            )
        }
    }

    suspend fun getPrivateMessages(talkerId: Long): Result<List<PrivateMessage>> = bgCatching {
        val myMid = prefs.current().mid
        val rawList = api.getPrivateMessages(talkerId).jsonObject.obj("data")?.arr("messages")
            ?.map { it.jsonObject }
            .orEmpty()
        val uids = buildSet {
            if (talkerId > 0L) add(talkerId)
            if (myMid > 0L) add(myMid)
            rawList.forEach { add(it.lng("sender_uid")) }
        }
        val userMap = fetchUserBriefMap(uids)
        val bvRegex = Regex("BV[0-9A-Za-z]{10}")
        rawList.map { o ->
            val senderUid = o.lng("sender_uid")
            val user = userMap[senderUid]
            val msgType = o.int("msg_type", 1)
            val rawContent = o.str("content")
            val parsedText = parsePrivateMsgPreview(msgType, rawContent)
            val linkedVideo = parsePrivateMsgVideo(msgType, rawContent, parsedText, bvRegex)
            val imageUrl = if (msgType == 2 && rawContent.startsWith("{")) {
                runCatching { Json.parseToJsonElement(rawContent).jsonObject.str("url") }.getOrDefault("")
            } else ""
            PrivateMessage(
                msgKey = o.lng("msg_key"),
                senderUid = senderUid,
                senderName = user?.first?.takeIf { it.isNotBlank() } ?: "UID $senderUid",
                senderAvatarUrl = user?.second.orEmpty(),
                content = parsedText,
                timestamp = o.lng("timestamp"),
                linkedVideo = linkedVideo,
                imageUrl = imageUrl
            )
        }.reversed()
    }

    private fun parsePrivateMsgVideo(
        msgType: Int,
        rawContent: String,
        parsedText: String,
        bvRegex: Regex
    ): VideoCard? {
        if (rawContent.startsWith("{") && rawContent.endsWith("}")) {
            val obj = runCatching { Json.parseToJsonElement(rawContent).jsonObject }.getOrNull()
            if (obj != null) {
                val bvid = obj.str("bvid")
                val id = obj.lng("id")
                val source = obj.int("source")
                val thumb = obj.str("thumb").ifBlank { obj.str("cover") }
                val title = obj.str("title")
                if (msgType == 7 || source == 5 || bvid.isNotBlank() || (id > 0L && thumb.isNotBlank() && title.isNotBlank())) {
                    return VideoCard(
                        aid = id,
                        bvid = bvid,
                        title = title.ifBlank { bvid.ifBlank { "av$id" } },
                        upName = obj.str("author"),
                        coverUrl = thumb
                    )
                }
            }
        }
        val bvMatch = bvRegex.find(parsedText)?.value
        if (!bvMatch.isNullOrBlank()) {
            return VideoCard(bvid = bvMatch, title = bvMatch)
        }
        return null
    }

    private suspend fun fetchUserBriefMap(uids: Collection<Long>): Map<Long, Pair<String, String>> {
        val validUids = uids.filter { it > 0L }.distinct()
        if (validUids.isEmpty()) return emptyMap()
        val map = mutableMapOf<Long, Pair<String, String>>()
        runCatching {
            val dataEl = api.getUserCards(validUids.joinToString(",")).jsonObject["data"]
            when (dataEl) {
                is JsonArray -> dataEl.forEach { item ->
                    val u = item.jsonObject
                    val mid = u.lng("mid")
                    if (mid > 0L) map[mid] = u.str("name") to u.str("face")
                }
                is JsonObject -> dataEl.values.forEach { item ->
                    val u = (item as? JsonObject) ?: return@forEach
                    val mid = u.lng("mid")
                    if (mid > 0L) map[mid] = u.str("name") to u.str("face")
                }
                else -> Unit
            }
        }
        return map
    }

    private fun parsePrivateMsgPreview(msgType: Int, rawContent: String): String {
        if (rawContent.isBlank()) return ""
        return when (msgType) {
            2 -> "[图片消息]"
            5 -> "[撤回消息]"
            else -> {
                if (rawContent.startsWith("{") && rawContent.endsWith("}")) {
                    runCatching {
                        val obj = Json.parseToJsonElement(rawContent).jsonObject
                        obj.str("content")
                            .ifBlank { obj.str("title") }
                            .ifBlank { obj.str("reply_content") }
                            .ifBlank { rawContent }
                    }.getOrDefault(rawContent)
                } else {
                    rawContent
                }
            }
        }
    }

    suspend fun sendPrivateMessage(receiverId: Long, text: String): Result<Unit> = bgCatching {
        val p = prefs.current()
        api.sendPrivateMessage(
            mapOf(
                "msg[sender_uid]" to p.mid.toString(),
                "msg[receiver_id]" to receiverId.toString(),
                "msg[receiver_type]" to "1",
                "msg[msg_type]" to "1",
                "msg[content]" to buildJsonObject { put("content", text) }.toString(),
                "msg[timestamp]" to (System.currentTimeMillis() / 1000L).toString(),
                "csrf" to p.csrf
            )
        )
    }
}

// ==================== 6. 离线缓存与下载管理仓库 ====================
@Singleton
class DownloadRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: DownloadTaskDao
) {
    fun observeAllTasks(): Flow<List<DownloadTaskEntity>> = dao.observeAll()
    fun observeCompletedCaches(): Flow<List<DownloadTaskEntity>> = dao.observeCompleted()

    suspend fun enqueueDownload(
        aid: Long,
        bvid: String,
        cid: Long,
        title: String,
        partName: String,
        coverUrl: String,
        qualityQn: Int,
        audioOnly: Boolean = false
    ) {
        val entity = DownloadTaskEntity(
            cid = cid,
            aid = aid,
            bvid = bvid,
            title = title,
            partName = partName,
            coverUrl = coverUrl,
            qualityQn = qualityQn,
            downloadType = if (audioOnly) "audio_only" else "video",
            status = "QUEUED",
            progress = 0
        )
        dao.upsert(entity)
        val input = Data.Builder()
            .putLong("aid", aid)
            .putString("bvid", bvid)
            .putLong("cid", cid)
            .putString("title", title)
            .putInt("qn", qualityQn)
            .putBoolean("audioOnly", audioOnly)
            .build()
        val req = OneTimeWorkRequestBuilder<MediaDownloadWorker>()
            .setInputData(input)
            .build()
        WorkManager.getInstance(context).enqueue(req)
    }

    suspend fun deleteCache(task: DownloadTaskEntity) {
        if (task.localMediaPath.isNotBlank()) File(task.localMediaPath).delete()
        if (task.localDanmakuPath.isNotBlank()) File(task.localDanmakuPath).delete()
        dao.deleteByCid(task.cid)
    }
}
