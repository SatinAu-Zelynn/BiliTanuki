package cn.satinau.bilitanuki.core.network

import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.QueryMap
import retrofit2.http.Url

/**
 * Bilibili 核心接口端点定义
 */
interface BiliApiService {

    // --- 1. 登录 / 鉴权 / Cookie 刷新 (LoginApi, CookiesApi, CookieRefreshApi) ---
    @GET("https://passport.bilibili.com/x/passport-login/web/qrcode/generate")
    suspend fun generateLoginQr(
        @Query("source") source: String = "main-fe-header",
        @Query("go_url") goUrl: String = "https://www.bilibili.com/"
    ): JsonElement

    @GET("https://passport.bilibili.com/x/passport-login/web/qrcode/poll")
    suspend fun pollLoginQr(
        @Query("qrcode_key") qrcodeKey: String,
        @Query("source") source: String = "main-fe-header"
    ): Response<JsonElement>

    @GET("https://passport.bilibili.com/x/passport-login/web/cookie/info")
    suspend fun checkCookieRefreshInfo(): JsonElement

    @FormUrlEncoded
    @POST("https://passport.bilibili.com/x/passport-login/web/sso/list")
    suspend fun requestSsoList(@Field("csrf") csrf: String): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/nav")
    suspend fun getNavInfo(): JsonElement

    // --- 2. 首页推荐 / 热门 / 入站必刷 / 排行榜 / 时间线 (RecommendApi, RankingApi, TimelineApi) ---
    @GET("https://api.bilibili.com/x/web-interface/wbi/index/top/feed/rcmd")
    suspend fun getRecommendFeed(
        @Query("web_location") webLocation: Int = 1430650,
        @Query("feed_version") feedVersion: String = "V8",
        @Query("homepage_ver") homepageVer: Int = 1,
        @Query("ps") pageSize: Int = 12,
        @Query("fresh_idx") freshIdx: Int = 1
    ): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/popular")
    suspend fun getPopularVideos(
        @Query("pn") page: Int,
        @Query("ps") pageSize: Int = 12
    ): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/popular/precious")
    suspend fun getPreciousVideos(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int = 12
    ): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/ranking/v2")
    suspend fun getRankingVideos(
        @Query("rid") rid: Int = 0,
        @Query("type") type: String = "all"
    ): JsonElement

    @GET("https://api.bilibili.com/pgc/web/timeline")
    suspend fun getBangumiTimeline(
        @Query("types") types: Int = 1,
        @Query("before") before: Int = 6,
        @Query("after") after: Int = 6
    ): JsonElement

    // --- 3. 视频详情 / 互动操作 / 播放流 / 弹幕 / 互动视频 / 合集系列 ---
    @GET("https://api.bilibili.com/x/web-interface/view")
    suspend fun getVideoInfo(
        @Query("aid") aid: Long? = null,
        @Query("bvid") bvid: String? = null
    ): JsonElement

    @GET("https://api.bilibili.com/x/tag/archive/tags")
    suspend fun getVideoTags(
        @Query("aid") aid: Long? = null,
        @Query("bvid") bvid: String? = null
    ): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/archive/related")
    suspend fun getRelatedVideos(@Query("aid") aid: Long): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/archive/has/like")
    suspend fun hasLikedVideo(@Query("aid") aid: Long): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/archive/coins")
    suspend fun hasCoinedVideo(@Query("aid") aid: Long): JsonElement

    @GET("https://api.bilibili.com/x/v2/fav/video/favoured")
    suspend fun hasFavouredVideo(@Query("aid") aid: Long): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/web-interface/archive/like")
    suspend fun likeVideo(
        @Field("aid") aid: Long,
        @Field("like") like: Int, // 1=点赞, 2=取消
        @Field("csrf") csrf: String
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/web-interface/coin/add")
    suspend fun coinVideo(
        @Field("aid") aid: Long,
        @Field("multiply") multiply: Int,
        @Field("select_like") selectLike: Int = 1,
        @Field("csrf") csrf: String
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/web-interface/archive/like/triple")
    suspend fun tripleVideo(
        @Field("aid") aid: Long,
        @Field("csrf") csrf: String
    ): JsonElement

    @GET("https://api.bilibili.com/x/player/wbi/playurl")
    suspend fun getVideoPlayUrl(
        @Query("avid") aid: Long,
        @Query("cid") cid: Long,
        @Query("qn") qn: Int,
        @Query("fnval") fnval: Int = 16, // 16=DASH, 1=MP4
        @Query("fnver") fnver: Int = 0,
        @Query("platform") platform: String = "pc",
        @Query("voice_balance") voiceBalance: Int = 1
    ): JsonElement

    @GET("https://api.bilibili.com/pgc/player/web/playurl")
    suspend fun getBangumiPlayUrl(
        @Query("ep_id") epId: Long,
        @Query("cid") cid: Long,
        @Query("qn") qn: Int,
        @Query("fnval") fnval: Int = 16
    ): JsonElement

    @GET("https://api.bilibili.com/x/player/wbi/v2")
    suspend fun getPlayerV2Info(
        @Query("aid") aid: Long,
        @Query("cid") cid: Long
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v2/history/report")
    suspend fun reportPlayProgress(
        @Field("aid") aid: Long,
        @Field("cid") cid: Long,
        @Field("progress") progressSec: Long,
        @Field("csrf") csrf: String
    ): JsonElement

    @GET
    suspend fun downloadRawBytes(@Url url: String): ResponseBody

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v2/dm/post")
    suspend fun sendDanmaku(
        @Field("type") type: Int = 1,
        @Field("oid") cid: Long,
        @Field("msg") msg: String,
        @Field("progress") progressMs: Long,
        @Field("color") color: Int = 16777215,
        @Field("fontsize") fontSize: Int = 25,
        @Field("mode") mode: Int = 1,
        @Field("csrf") csrf: String
    ): JsonElement

    @GET("https://api.bilibili.com/x/stein/edgeinfo_v2")
    suspend fun getInteractionEdgeInfo(
        @Query("aid") aid: Long,
        @Query("graph_version") graphVersion: Long,
        @Query("edge_id") edgeId: Long = 0L
    ): JsonElement

    @GET("https://api.bilibili.com/pgc/view/web/season")
    suspend fun getBangumiSeasonInfo(
        @Query("season_id") seasonId: Long? = null,
        @Query("ep_id") epId: Long? = null
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/pgc/web/follow/add")
    suspend fun followBangumi(
        @Field("season_id") seasonId: Long,
        @Field("csrf") csrf: String
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/pgc/web/follow/del")
    suspend fun unfollowBangumi(
        @Field("season_id") seasonId: Long,
        @Field("csrf") csrf: String
    ): JsonElement

    @GET("https://api.bilibili.com/x/series/archives")
    suspend fun getSeriesArchives(
        @Query("mid") mid: Long,
        @Query("series_id") seriesId: Long,
        @Query("pn") page: Int,
        @Query("ps") pageSize: Int = 20
    ): JsonElement

    // --- 4. 评论与表情包 (ReplyApi, EmoteApi) ---
    @GET("https://api.bilibili.com/x/v2/reply/wbi/main")
    suspend fun getReplies(
        @Query("oid") oid: Long,
        @Query("type") type: Int,
        @Query("mode") mode: Int = 3, // 3=热门, 2=时间
        @Query("plat") plat: Int = 1,
        @Query("web_location") webLocation: String = "1315875",
        @Query("pagination_str") paginationStr: String = "{\"offset\":\"\"}"
    ): JsonElement

    @GET("https://api.bilibili.com/x/v2/reply/reply")
    suspend fun getSubReplies(
        @Query("oid") oid: Long,
        @Query("type") type: Int,
        @Query("root") root: Long,
        @Query("pn") page: Int = 1,
        @Query("ps") pageSize: Int = 20,
        @Query("sort") sort: Int = 0 // 0=时间, 1=点赞
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v2/reply/add")
    suspend fun addReply(
        @Field("oid") oid: Long,
        @Field("type") type: Int,
        @Field("message") message: String,
        @Field("root") root: Long = 0L,
        @Field("parent") parent: Long = 0L,
        @Field("csrf") csrf: String
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v2/reply/action")
    suspend fun likeReply(
        @Field("oid") oid: Long,
        @Field("type") type: Int,
        @Field("rpid") rpid: Long,
        @Field("action") action: Int,
        @Field("csrf") csrf: String
    ): JsonElement

    @GET("https://api.bilibili.com/x/emote/user/panel/web")
    suspend fun getEmotePackages(@Query("business") business: String = "reply"): JsonElement

    // --- 5. 动态与图文专栏 (DynamicApi, OpusApi, ArticleApi) ---
    @GET("https://api.bilibili.com/x/polymer/web-dynamic/v1/feed/all")
    suspend fun getDynamicFeed(
        @Query("type") type: String = "all",
        @Query("offset") offset: String = "",
        @Query("features") features: String = "itemOpusStyle,listOnlyfans,opusBigCover,onlyfansVote,forwardListHidden,decorationCard,commentsNewVersion"
    ): JsonElement

    @GET("https://api.bilibili.com/x/polymer/web-dynamic/v1/feed/space")
    suspend fun getUserDynamics(
        @Query("host_mid") hostMid: Long,
        @Query("offset") offset: String = "",
        @Query("platform") platform: String = "web",
        @Query("web_location") webLocation: String = "333.1387",
        @Query("features") features: String = "itemOpusStyle,listOnlyfans,opusBigCover,onlyfansVote,forwardListHidden,decorationCard,commentsNewVersion"
    ): JsonElement

    @GET("https://api.bilibili.com/x/polymer/web-dynamic/v1/feed/all/update")
    suspend fun checkDynamicUpdate(
        @Query("type") type: String = "all",
        @Query("update_baseline") baseline: Long = 0L
    ): JsonElement

    @GET("https://api.bilibili.com/x/polymer/web-dynamic/v1/detail")
    suspend fun getDynamicDetail(
        @Query("id") dynamicId: String,
        @Query("timezone_offset") timezoneOffset: Int = -480,
        @Query("features") features: String = "itemOpusStyle,listOnlyfans,opusBigCover,onlyfansVote,forwardListHidden,decorationCard,commentsNewVersion"
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.vc.bilibili.com/dynamic_svr/v1/dynamic_svr/create")
    suspend fun sendTextDynamic(
        @Field("content") content: String,
        @Field("csrf") csrf: String,
        @Field("dynamic_id") dynamicId: Long = 0L,
        @Field("type") type: Int = 4
    ): JsonElement

    @GET("https://api.bilibili.com/x/polymer/web-dynamic/v1/opus/detail")
    suspend fun getOpusDetail(@Query("id") opusId: Long): JsonElement

    @GET("https://api.bilibili.com/x/article/viewinfo")
    suspend fun getArticleViewInfo(@Query("id") cvid: Long): JsonElement

    // --- 6. 直播 (LiveApi) ---
    @GET("https://api.live.bilibili.com/xlive/web-interface/v1/second/getUserRecommend")
    suspend fun getRecommendLive(@Query("page") page: Int = 1): JsonElement

    @GET("https://api.live.bilibili.com/xlive/web-ucenter/user/following")
    suspend fun getFollowingLive(@Query("page") page: Int = 1, @Query("page_size") pageSize: Int = 15): JsonElement

    @GET("https://api.live.bilibili.com/room/v1/Room/get_info")
    suspend fun getLiveRoomInfo(@Query("room_id") roomId: Long): JsonElement

    @GET("https://api.live.bilibili.com/xlive/web-room/v2/index/getRoomPlayInfo")
    suspend fun getLivePlayInfo(
        @Query("room_id") roomId: Long,
        @Query("protocol") protocol: String = "0,1",
        @Query("format") format: String = "0,1,2",
        @Query("codec") codec: String = "0,1",
        @Query("qn") qn: Int = 150
    ): JsonElement

    // --- 7. 搜索 (SearchApi) ---
    @GET("https://api.bilibili.com/x/web-interface/wbi/search/type")
    suspend fun searchByType(
        @Query("keyword") keyword: String,
        @Query("search_type") searchType: String, // video / media_bangumi / bili_user / article / live
        @Query("page") page: Int = 1
    ): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/wbi/search/default")
    suspend fun getDefaultSearchWord(): JsonElement

    // --- 8. 消息与私信 (MessageApi, PrivateMsgApi) ---
    @GET("https://api.bilibili.com/x/msgfeed/unread")
    suspend fun getMessageUnread(): JsonElement

    @GET("https://api.vc.bilibili.com/session_svr/v1/session_svr/single_unread")
    suspend fun getPrivateMsgUnread(): JsonElement

    @GET("https://api.bilibili.com/x/msgfeed/reply")
    suspend fun getReplyNotices(): JsonElement

    @GET("https://api.bilibili.com/x/msgfeed/at")
    suspend fun getAtNotices(): JsonElement

    @GET("https://api.bilibili.com/x/msgfeed/like")
    suspend fun getLikeNotices(): JsonElement

    @GET("https://api.vc.bilibili.com/session_svr/v1/session_svr/get_sessions")
    suspend fun getPrivateSessions(@Query("session_type") sessionType: Int = 1): JsonElement

    @GET("https://api.vc.bilibili.com/svr_sync/v1/svr_sync/fetch_session_msgs")
    suspend fun getPrivateMessages(
        @Query("talker_id") talkerId: Long,
        @Query("session_type") sessionType: Int = 1,
        @Query("size") size: Int = 20
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.vc.bilibili.com/web_im/v1/web_im/send_msg")
    suspend fun sendPrivateMessage(@FieldMap fields: Map<String, String>): JsonElement

    @GET("https://api.vc.bilibili.com/account/v1/user/cards")
    suspend fun getUserCards(@Query("uids") uids: String): JsonElement

    // --- 9. 个人空间 / 用户 / 收藏 / 历史 / 稍后再看 / 追番 / 大会员 / 创作中心 / 日志 ---
    @GET("https://api.bilibili.com/x/web-interface/card")
    suspend fun getUserCard(@Query("mid") mid: Long): JsonElement

    @GET("https://api.bilibili.com/x/space/wbi/acc/info")
    suspend fun getUserInfo(@Query("mid") mid: Long): JsonElement

    @GET("https://api.bilibili.com/x/relation/stat")
    suspend fun getUserRelationStat(@Query("vmid") mid: Long): JsonElement

    @GET("https://api.bilibili.com/x/space/wbi/arc/search")
    suspend fun getUserVideos(
        @Query("mid") mid: Long,
        @Query("pn") page: Int = 1,
        @Query("ps") pageSize: Int = 15
    ): JsonElement

    @GET("https://api.bilibili.com/x/space/wbi/article")
    suspend fun getUserArticles(
        @Query("mid") mid: Long,
        @Query("pn") page: Int = 1,
        @Query("ps") pageSize: Int = 20,
        @Query("order") order: String = "pubdate"
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/relation/modify")
    suspend fun modifyFollowRelation(
        @Field("fid") fid: Long,
        @Field("act") act: Int, // 1=关注, 2=取关
        @Field("csrf") csrf: String
    ): JsonElement

    @GET("https://api.bilibili.com/x/relation/followings")
    suspend fun getFollowingUsers(
        @Query("vmid") mid: Long,
        @Query("pn") page: Int = 1,
        @Query("ps") pageSize: Int = 20
    ): JsonElement

    @GET("https://api.bilibili.com/x/space/bangumi/follow/list")
    suspend fun getFollowingBangumis(
        @Query("vmid") mid: Long,
        @Query("type") type: Int = 1,
        @Query("pn") page: Int = 1,
        @Query("ps") pageSize: Int = 15
    ): JsonElement

    @GET("https://api.bilibili.com/x/web-interface/history/cursor")
    suspend fun getHistory(
        @Query("max") max: Long = 0L,
        @Query("view_at") viewAt: Long = 0L,
        @Query("ps") pageSize: Int = 20
    ): JsonElement

    @GET("https://api.bilibili.com/x/v2/history/toview/web")
    suspend fun getWatchLaterList(): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v2/history/toview/add")
    suspend fun addWatchLater(@Field("aid") aid: Long, @Field("csrf") csrf: String): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v2/history/toview/del")
    suspend fun deleteWatchLater(@Field("aid") aid: Long, @Field("csrf") csrf: String): JsonElement

    @GET("https://api.bilibili.com/x/v3/fav/folder/created/list-all")
    suspend fun getFavoriteFolders(
        @Query("up_mid") mid: Long,
        @Query("rid") rid: Long? = null,
        @Query("type") type: Int? = null
    ): JsonElement

    @GET("https://api.bilibili.com/x/v3/fav/resource/list")
    suspend fun getFavoriteResources(
        @Query("media_id") mediaId: Long,
        @Query("pn") page: Int = 1,
        @Query("ps") pageSize: Int = 20
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v3/fav/resource/deal")
    suspend fun dealFavoriteResource(
        @Field("rid") aid: Long,
        @Field("type") type: Int = 2,
        @Field("add_media_ids") addMediaIds: String = "",
        @Field("del_media_ids") delMediaIds: String = "",
        @Field("csrf") csrf: String
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v3/fav/folder/add")
    suspend fun createFavoriteFolder(
        @Field("title") title: String,
        @Field("intro") intro: String,
        @Field("privacy") privacy: Int,
        @Field("csrf") csrf: String
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v3/fav/folder/del")
    suspend fun deleteFavoriteFolder(
        @Field("media_ids") mediaIds: String,
        @Field("csrf") csrf: String
    ): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/v3/fav/folder/edit")
    suspend fun editFavoriteFolder(
        @Field("media_id") mediaId: Long,
        @Field("title") title: String,
        @Field("intro") intro: String,
        @Field("privacy") privacy: Int,
        @Field("csrf") csrf: String
    ): JsonElement

    @GET("https://api.bilibili.com/x/v3/fav/folder/collected/list")
    suspend fun getFavouriteOpusList(@Query("pn") page: Int = 1, @Query("ps") pageSize: Int = 20): JsonElement

    @GET("https://api.live.bilibili.com/xlive/web-ucenter/user/MedalWall")
    suspend fun getMedalWall(@Query("target_id") mid: Long): JsonElement

    @GET("https://api.bilibili.com/x/vip/web/user/info")
    suspend fun getVipInfo(): JsonElement

    @GET("https://member.bilibili.com/x/web/index/stat")
    suspend fun getCreativeCenterStat(): JsonElement

    @FormUrlEncoded
    @POST("https://api.bilibili.com/x/member/web/sign/update")
    suspend fun updateUserSign(@Field("user_sign") sign: String, @Field("csrf") csrf: String): JsonElement

    @GET("https://api.bilibili.com/x/member/web/coin/log")
    suspend fun getCoinLog(): JsonElement

    @GET("https://api.bilibili.com/x/member/web/exp/log")
    suspend fun getExpLog(): JsonElement

    @GET("https://api.bilibili.com/x/member/web/login/log")
    suspend fun getLoginLog(): JsonElement

    @GET("https://api.bilibili.com/x/ugcpay-rank/elec/month/up")
    suspend fun getElectricUsers(@Query("up_mid") mid: Long): JsonElement
}
