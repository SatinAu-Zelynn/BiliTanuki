package cn.satinau.bilitanuki.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.navigation.NavType
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import cn.satinau.bilitanuki.core.util.DeepLinkTarget
import cn.satinau.bilitanuki.ui.screens.feed.*
import cn.satinau.bilitanuki.ui.screens.player.PlayerScreen
import cn.satinau.bilitanuki.ui.screens.settings.*
import cn.satinau.bilitanuki.ui.screens.social.*
import cn.satinau.bilitanuki.ui.screens.user.*
import cn.satinau.bilitanuki.ui.screens.video.*

object WearRoutes {
    const val MENU = "menu"
    const val LOGIN = "login"
    const val SPECIAL_LOGIN = "special_login"
    const val RECOMMEND = "recommend"
    const val POPULAR = "popular"
    const val PRECIOUS = "precious"
    const val RANKING = "ranking"
    const val TIMELINE = "timeline"
    const val LIVE_HOME = "live_home"
    const val SEARCH = "search"
    const val DYNAMIC = "dynamic"
    const val MY_SPACE = "myspace"
    const val MESSAGE = "message"
    const val LOCAL_CACHE = "local_cache"
    const val DOWNLOAD_LIST = "download_list"
    const val SETTINGS_MAIN = "settings_main"
    const val ACCOUNTS = "accounts"
    const val SETTINGS_MENU_SORT = "settings_menu_sort"
    const val SETTINGS_PLAYER = "settings_player"
    const val SETTINGS_QUALITY = "settings_quality"
    const val SETTINGS_PREF = "settings_pref"
    const val SETTINGS_ABOUT = "settings_about"
    const val CRASH_LOG = "crash_log"
    const val TUTORIAL = "tutorial"

    fun videoInfo(aid: Long, bvid: String) = "video_info/$aid?bvid=${android.net.Uri.encode(bvid)}"
    fun bangumiDetail(seasonId: Long) = "bangumi/$seasonId"
    fun player(aid: Long, bvid: String, cid: Long, title: String, isLive: Boolean = false, localPath: String = "") =
        "player/$aid/$cid?bvid=${android.net.Uri.encode(bvid)}&title=${android.net.Uri.encode(title)}&isLive=$isLive&localPath=${android.net.Uri.encode(localPath)}"
    fun replies(oid: Long, type: Int, upMid: Long = 0L) = "replies/$oid/$type?upMid=$upMid"
    fun replyDetail(oid: Long, type: Int, rootRpid: Long, upMid: Long = 0L) =
        "reply_detail/$oid/$type/$rootRpid?upMid=$upMid"
    fun userInfo(mid: Long) = "user_info/$mid"
    fun dynamicDetail(dynamicId: String) = "dynamic_detail/${android.net.Uri.encode(dynamicId)}"
    fun opusDetail(opusId: Long) = "opus/$opusId"
    fun favoriteVideos(mediaId: Long, title: String) = "fav_videos/$mediaId?title=${android.net.Uri.encode(title)}"
    fun addFavorite(aid: Long) = "add_fav/$aid"
    fun noticeList(kind: String) = "notices/$kind"
    fun privateChat(talkerId: Long) = "pm_chat/$talkerId"
    fun accountLogs(logType: String) = "account_logs/$logType"
    fun history() = "history"
    fun watchLater() = "watch_later"
    fun followUsers(mid: Long) = "follow_users/$mid"
    fun followingBangumis(mid: Long) = "following_bangumis/$mid"
    fun favoriteFolders(mid: Long) = "fav_folders/$mid"
    fun medalWall(mid: Long) = "medal_wall/$mid"
    fun vipInfo() = "vip_info"
    fun creativeCenter() = "creative_center"
}

@Composable
fun BiliWearApp(
    initialDeepLink: DeepLinkTarget?,
    onDeepLinkConsumed: () -> Unit
) {
    val navController = rememberSwipeDismissableNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val isPlayerRoute = currentBackStackEntry?.destination?.route?.startsWith("player/") == true

    LaunchedEffect(initialDeepLink) {
        when (initialDeepLink) {
            is DeepLinkTarget.VideoByBvid -> navController.navigate(WearRoutes.videoInfo(0L, initialDeepLink.bvid))
            is DeepLinkTarget.VideoByAid -> navController.navigate(WearRoutes.videoInfo(initialDeepLink.aid, ""))
            is DeepLinkTarget.User -> navController.navigate(WearRoutes.userInfo(initialDeepLink.mid))
            is DeepLinkTarget.Opus -> navController.navigate(WearRoutes.opusDetail(initialDeepLink.id))
            is DeepLinkTarget.Live -> navController.navigate(WearRoutes.player(initialDeepLink.roomId, "", initialDeepLink.roomId, "直播", isLive = true))
            else -> Unit
        }
        if (initialDeepLink != null) onDeepLinkConsumed()
    }

    // Wear OS MD3E 顶层 AppScaffold，统一管理全局 TimeText 与过渡动画
    AppScaffold {
        SwipeDismissableNavHost(
            navController = navController,
            startDestination = WearRoutes.MENU,
            userSwipeEnabled = !isPlayerRoute
        ) {
            composable(WearRoutes.MENU) {
                MainMenuScreen(
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
            composable(WearRoutes.LOGIN) {
                LoginScreen(
                    onLoginSuccess = { navController.popBackStack() },
                    onOpenSpecialLogin = { navController.navigate(WearRoutes.SPECIAL_LOGIN) }
                )
            }
            composable(WearRoutes.SPECIAL_LOGIN) {
                SpecialLoginScreen(onSuccess = { navController.popBackStack(WearRoutes.MENU, false) })
            }

            // 首页视频流（推荐 / 热门 / 入站必刷 / 全站排行榜 / 番剧时间线）
            composable(WearRoutes.RECOMMEND) {
                VideoFeedScreen(
                    feedType = FeedType.RECOMMEND,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenMenu = { navController.navigate(WearRoutes.MENU) }
                )
            }
            composable(WearRoutes.POPULAR) {
                VideoFeedScreen(
                    feedType = FeedType.POPULAR,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenMenu = { navController.navigate(WearRoutes.MENU) }
                )
            }
            composable(WearRoutes.PRECIOUS) {
                VideoFeedScreen(
                    feedType = FeedType.PRECIOUS,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenMenu = { navController.navigate(WearRoutes.MENU) }
                )
            }
            composable(WearRoutes.RANKING) {
                VideoFeedScreen(
                    feedType = FeedType.RANKING,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenMenu = { navController.navigate(WearRoutes.MENU) }
                )
            }
            composable(WearRoutes.TIMELINE) {
                TimelineScreen(onOpenSeason = { sid -> navController.navigate(WearRoutes.bangumiDetail(sid)) })
            }
            composable("bangumi/{seasonId}") { backStack ->
                val seasonId = backStack.arguments?.getString("seasonId")?.toLongOrNull() ?: 0L
                BangumiDetailScreen(
                    seasonId = seasonId,
                    onPlayEpisode = { ep ->
                        val epTitle = if (ep.longTitle.isNotBlank()) "${ep.title} ${ep.longTitle}" else ep.title
                        navController.navigate(WearRoutes.player(ep.aid, ep.bvid, ep.cid, epTitle))
                    }
                )
            }

            // 视频详情 / 播放器 / 评论区
            composable(
                route = "video_info/{aid}?bvid={bvid}",
                arguments = listOf(
                    navArgument("aid") { type = NavType.StringType },
                    navArgument("bvid") { type = NavType.StringType; defaultValue = "" }
                )
            ) { backStack ->
                val aid = backStack.arguments?.getString("aid")?.toLongOrNull() ?: 0L
                val bvid = backStack.arguments?.getString("bvid").orEmpty()
                val favouredResult by backStack.savedStateHandle
                    .getStateFlow<Boolean?>("favoured_result", null)
                    .collectAsStateWithLifecycle()
                VideoInfoScreen(
                    aid = aid,
                    bvid = bvid,
                    favouredResult = favouredResult,
                    onFavouredResultConsumed = { backStack.savedStateHandle["favoured_result"] = null },
                    onPlay = { a, bv, cid, title -> navController.navigate(WearRoutes.player(a, bv, cid, title)) },
                    onOpenReplies = { oid, upMid -> navController.navigate(WearRoutes.replies(oid, 1, upMid)) },
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) },
                    onAddFavorite = { a -> navController.navigate(WearRoutes.addFavorite(a)) },
                    onOpenRelatedVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) }
                )
            }
            composable(
                route = "player/{aid}/{cid}?bvid={bvid}&title={title}&isLive={isLive}&localPath={localPath}",
                arguments = listOf(
                    navArgument("aid") { type = NavType.StringType },
                    navArgument("cid") { type = NavType.StringType },
                    navArgument("bvid") { type = NavType.StringType; defaultValue = "" },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                    navArgument("isLive") { type = NavType.BoolType; defaultValue = false },
                    navArgument("localPath") { type = NavType.StringType; defaultValue = "" }
                )
            ) { backStack ->
                val aid = backStack.arguments?.getString("aid")?.toLongOrNull() ?: 0L
                val bvid = backStack.arguments?.getString("bvid").orEmpty()
                val cid = backStack.arguments?.getString("cid")?.toLongOrNull() ?: 0L
                val title = android.net.Uri.decode(backStack.arguments?.getString("title").orEmpty())
                val isLive = backStack.arguments?.getBoolean("isLive") ?: false
                val localPath = android.net.Uri.decode(backStack.arguments?.getString("localPath").orEmpty())
                PlayerScreen(
                    aid = aid,
                    bvid = bvid,
                    cid = cid,
                    title = title,
                    isLive = isLive,
                    localPath = localPath,
                    onClose = { navController.popBackStack() }
                )
            }
            composable(
                route = "replies/{oid}/{type}?upMid={upMid}",
                arguments = listOf(
                    navArgument("oid") { type = NavType.StringType },
                    navArgument("type") { type = NavType.StringType },
                    navArgument("upMid") { type = NavType.StringType; defaultValue = "0" }
                )
            ) { backStack ->
                val oid = backStack.arguments?.getString("oid")?.toLongOrNull() ?: 0L
                val type = backStack.arguments?.getString("type")?.toIntOrNull() ?: 1
                val upMid = backStack.arguments?.getString("upMid")?.toLongOrNull() ?: 0L
                RepliesScreen(
                    oid = oid,
                    type = type,
                    initialUpMid = upMid,
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) },
                    onOpenSubReplies = { reply, resolvedUpMid ->
                        navController.navigate(WearRoutes.replyDetail(oid, type, reply.rpid, resolvedUpMid))
                    }
                )
            }
            composable(
                route = "reply_detail/{oid}/{type}/{rootRpid}?upMid={upMid}",
                arguments = listOf(
                    navArgument("oid") { type = NavType.StringType },
                    navArgument("type") { type = NavType.StringType },
                    navArgument("rootRpid") { type = NavType.StringType },
                    navArgument("upMid") { type = NavType.StringType; defaultValue = "0" }
                )
            ) { backStack ->
                val oid = backStack.arguments?.getString("oid")?.toLongOrNull() ?: 0L
                val type = backStack.arguments?.getString("type")?.toIntOrNull() ?: 1
                val rootRpid = backStack.arguments?.getString("rootRpid")?.toLongOrNull() ?: 0L
                val upMid = backStack.arguments?.getString("upMid")?.toLongOrNull() ?: 0L
                ReplyDetailScreen(
                    oid = oid,
                    type = type,
                    rootRpid = rootRpid,
                    initialUpMid = upMid,
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) }
                )
            }

            // 直播 / 搜索 / 动态 / 图文专栏
            composable(WearRoutes.LIVE_HOME) {
                LiveHomeScreen(
                    onOpenLive = { room ->
                        navController.navigate(WearRoutes.player(room.roomId, "", room.roomId, room.title, isLive = true))
                    }
                )
            }
            composable(WearRoutes.SEARCH) {
                SearchScreen(
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) }
                )
            }
            composable(WearRoutes.DYNAMIC) {
                DynamicFeedScreen(
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenDynamicDetail = { id -> navController.navigate(WearRoutes.dynamicDetail(id)) },
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) },
                    onOpenLive = { navController.navigate(WearRoutes.LIVE_HOME) }
                )
            }
            composable("dynamic_detail/{dynamicId}") { backStack ->
                val dynamicId = android.net.Uri.decode(backStack.arguments?.getString("dynamicId").orEmpty())
                DynamicDetailScreen(
                    dynamicId = dynamicId,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenReplies = { oid, type, upMid -> navController.navigate(WearRoutes.replies(oid, type, upMid)) },
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) },
                    onOpenOpus = { id -> navController.navigate(WearRoutes.opusDetail(id)) }
                )
            }
            composable("opus/{opusId}") { backStack ->
                val opusId = backStack.arguments?.getString("opusId")?.toLongOrNull() ?: 0L
                OpusDetailScreen(
                    opusId = opusId,
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) }
                )
            }

            // 消息中心与私信
            composable(WearRoutes.MESSAGE) {
                MessageCenterScreen(
                    onOpenNotice = { kind -> navController.navigate(WearRoutes.noticeList(kind)) },
                    onOpenPrivateChat = { tid -> navController.navigate(WearRoutes.privateChat(tid)) }
                )
            }
            composable("notices/{kind}") { backStack ->
                NoticeListScreen(
                    kind = backStack.arguments?.getString("kind") ?: "reply",
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) },
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenReplies = { oid, type -> navController.navigate(WearRoutes.replies(oid, type, 0L)) },
                    onOpenReplyDetail = { oid, type, rootRpid -> navController.navigate(WearRoutes.replyDetail(oid, type, rootRpid, 0L)) }
                )
            }
            composable("pm_chat/{talkerId}") { backStack ->
                val talkerId = backStack.arguments?.getString("talkerId")?.toLongOrNull() ?: 0L
                PrivateChatScreen(
                    talkerId = talkerId,
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) },
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) }
                )
            }

            // 个人空间与用户中心
            composable(WearRoutes.MY_SPACE) {
                MySpaceScreen(onNavigate = { route -> navController.navigate(route) })
            }
            composable("user_info/{mid}") { backStack ->
                val mid = backStack.arguments?.getString("mid")?.toLongOrNull() ?: 0L
                UserProfileScreen(
                    mid = mid,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) },
                    onOpenDynamicDetail = { id -> navController.navigate(WearRoutes.dynamicDetail(id)) },
                    onOpenOpus = { id -> navController.navigate(WearRoutes.opusDetail(id)) }
                )
            }
            composable("history") {
                UserVideoListScreen(
                    mode = UserListMode.HISTORY,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) }
                )
            }
            composable("watch_later") {
                UserVideoListScreen(
                    mode = UserListMode.WATCH_LATER,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) }
                )
            }
            composable("follow_users/{mid}") { backStack ->
                val mid = backStack.arguments?.getString("mid")?.toLongOrNull() ?: 0L
                FollowUsersScreen(mid = mid, onOpenUser = { u -> navController.navigate(WearRoutes.userInfo(u)) })
            }
            composable("following_bangumis/{mid}") { backStack ->
                val mid = backStack.arguments?.getString("mid")?.toLongOrNull() ?: 0L
                UserVideoListScreen(
                    mode = UserListMode.BANGUMI,
                    mid = mid,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.bangumiDetail(v.seasonId)) }
                )
            }
            composable("fav_folders/{mid}") { backStack ->
                val mid = backStack.arguments?.getString("mid")?.toLongOrNull() ?: 0L
                FavoriteFoldersScreen(
                    mid = mid,
                    onOpenFolder = { id, title -> navController.navigate(WearRoutes.favoriteVideos(id, title)) }
                )
            }
            composable(
                route = "fav_videos/{mediaId}?title={title}",
                arguments = listOf(
                    navArgument("mediaId") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" }
                )
            ) { backStack ->
                val mediaId = backStack.arguments?.getString("mediaId")?.toLongOrNull() ?: 0L
                val title = android.net.Uri.decode(backStack.arguments?.getString("title").orEmpty())
                UserVideoListScreen(
                    mode = UserListMode.FAVORITE,
                    mediaId = mediaId,
                    customTitle = title,
                    onOpenVideo = { v -> navController.navigate(WearRoutes.videoInfo(v.aid, v.bvid)) }
                )
            }
            composable("add_fav/{aid}") { backStack ->
                val aid = backStack.arguments?.getString("aid")?.toLongOrNull() ?: 0L
                AddFavoriteScreen(
                    aid = aid,
                    onDone = { isFavoured ->
                        navController.previousBackStackEntry?.savedStateHandle?.set("favoured_result", isFavoured)
                        navController.popBackStack()
                    }
                )
            }
            composable("medal_wall/{mid}") { backStack ->
                MedalWallScreen(mid = backStack.arguments?.getString("mid")?.toLongOrNull() ?: 0L)
            }
            composable("vip_info") { VipInfoScreen() }
            composable("creative_center") { CreativeCenterScreen() }
            composable("account_logs/{logType}") { backStack ->
                AccountLogsScreen(logType = backStack.arguments?.getString("logType") ?: "coin")
            }

            // 离线缓存与下载管理
            composable(WearRoutes.LOCAL_CACHE) {
                LocalCacheScreen(
                    onPlayLocal = { task ->
                        navController.navigate(
                            WearRoutes.player(task.aid, task.bvid, task.cid, task.title, isLive = false, localPath = task.localMediaPath)
                        )
                    },
                    onOpenDownloadQueue = { navController.navigate(WearRoutes.DOWNLOAD_LIST) }
                )
            }
            composable(WearRoutes.DOWNLOAD_LIST) { DownloadListScreen() }

            // 全量设置中心
            composable(WearRoutes.SETTINGS_MAIN) {
                SettingsMainScreen(onNavigate = { navController.navigate(it) })
            }
            composable(WearRoutes.ACCOUNTS) {
                AccountManagementScreen(
                    onAddAccount = { navController.navigate(WearRoutes.LOGIN) },
                    onSwitched = { navController.popBackStack(WearRoutes.MENU, false) }
                )
            }
            composable(WearRoutes.SETTINGS_MENU_SORT) { SettingsMenuSortScreen() }
            composable(WearRoutes.SETTINGS_PLAYER) { SettingsPlayerScreen() }
            composable(WearRoutes.SETTINGS_QUALITY) { SettingsQualityScreen() }
            composable(WearRoutes.SETTINGS_PREF) { SettingsPrefScreen() }
            composable(WearRoutes.SETTINGS_ABOUT) {
                SettingsAboutScreen(
                    onOpenCrashLog = { navController.navigate(WearRoutes.CRASH_LOG) },
                    onOpenUser = { mid -> navController.navigate(WearRoutes.userInfo(mid)) }
                )
            }
            composable(WearRoutes.CRASH_LOG) { CrashLogScreen() }
            composable(WearRoutes.TUTORIAL) { TutorialScreen() }
        }
    }
}
