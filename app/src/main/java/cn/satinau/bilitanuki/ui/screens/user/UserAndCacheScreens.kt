package cn.satinau.bilitanuki.ui.screens.user

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.transformedHeight
import cn.satinau.bilitanuki.core.database.DownloadTaskEntity
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.util.FormatUtil
import cn.satinau.bilitanuki.data.repository.AuthRepository
import cn.satinau.bilitanuki.data.repository.DownloadRepository
import cn.satinau.bilitanuki.data.repository.SocialRepository
import cn.satinau.bilitanuki.data.repository.UserRepository
import cn.satinau.bilitanuki.model.*
import cn.satinau.bilitanuki.ui.components.*
import cn.satinau.bilitanuki.ui.navigation.WearRoutes
import cn.satinau.bilitanuki.ui.screens.social.DynamicFeedCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class UserListMode { HISTORY, WATCH_LATER, BANGUMI, FAVORITE }

@HiltViewModel
class UserCenterViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val socialRepo: SocialRepository,
    private val authRepo: AuthRepository,
    prefsRepo: AppPreferencesRepository
) : ViewModel() {
    val myMid = prefsRepo.preferencesFlow.map { it.mid }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val userProfile = MutableStateFlow<UserSummary?>(null)
    val dynamics = MutableStateFlow<List<DynamicItem>>(emptyList())
    val videos = MutableStateFlow<List<VideoCard>>(emptyList())
    val articles = MutableStateFlow<List<ArticleCard>>(emptyList())
    val selectedProfileTab = MutableStateFlow(0) // 0=动态, 1=视频, 2=专栏
    val followings = MutableStateFlow<List<UserSummary>>(emptyList())
    val folders = MutableStateFlow<List<FavoriteFolder>>(emptyList())
    val medals = MutableStateFlow<List<MedalInfo>>(emptyList())
    val vipInfo = MutableStateFlow<VipInfo?>(null)
    val creativeStat = MutableStateFlow<CreativeStat?>(null)
    val logs = MutableStateFlow<List<AccountLogEntry>>(emptyList())
    val loading = MutableStateFlow(false)

    fun loadProfile(mid: Long) = viewModelScope.launch {
        loading.value = true
        userRepo.getUserInfo(mid).onSuccess { userProfile.value = it }
        launch { socialRepo.getUserDynamics(mid).onSuccess { (list, _) -> dynamics.value = list } }
        launch { userRepo.getUserVideos(mid).onSuccess { videos.value = it } }
        launch { userRepo.getUserArticles(mid).onSuccess { articles.value = it } }
        loading.value = false
    }

    fun toggleFollow(mid: Long, currentFollowed: Boolean) = viewModelScope.launch {
        userRepo.toggleFollow(mid, !currentFollowed).onSuccess {
            userProfile.update { it?.copy(isFollowed = !currentFollowed) }
        }
    }

    fun loadVideoList(mode: UserListMode, mid: Long, mediaId: Long) = viewModelScope.launch {
        loading.value = true
        val res = when (mode) {
            UserListMode.HISTORY -> userRepo.getHistory()
            UserListMode.WATCH_LATER -> userRepo.getWatchLater()
            UserListMode.BANGUMI -> userRepo.getFollowingBangumis(mid)
            UserListMode.FAVORITE -> userRepo.getFavoriteVideos(mediaId)
        }
        res.onSuccess { videos.value = it }
        loading.value = false
    }

    fun loadFollowings(mid: Long) = viewModelScope.launch {
        userRepo.getFollowings(mid).onSuccess { followings.value = it }
    }

    fun loadFavorites(mid: Long) = viewModelScope.launch {
        userRepo.getFavoriteFolders(mid).onSuccess { folders.value = it }
    }

    fun createFolder(title: String, mid: Long) = viewModelScope.launch {
        userRepo.createFavoriteFolder(title, "", false).onSuccess { loadFavorites(mid) }
    }

    fun deleteFolder(mediaId: Long, mid: Long) = viewModelScope.launch {
        userRepo.deleteFavoriteFolder(mediaId).onSuccess { loadFavorites(mid) }
    }

    fun loadMedals(mid: Long) = viewModelScope.launch {
        userRepo.getMedalWall(mid).onSuccess { medals.value = it }
    }

    fun loadVip() = viewModelScope.launch {
        userRepo.getVipInfo().onSuccess { vipInfo.value = it }
    }

    fun loadCreative() = viewModelScope.launch {
        userRepo.getCreativeStat().onSuccess { creativeStat.value = it }
    }

    fun loadLogs(type: String) = viewModelScope.launch {
        userRepo.getAccountLogs(type).onSuccess { logs.value = it }
    }

    fun updateSign(sign: String) = viewModelScope.launch {
        userRepo.updateSign(sign)
    }

    fun logout(onDone: () -> Unit) = viewModelScope.launch {
        authRepo.logout()
        onDone()
    }
}

@Composable
fun MySpaceScreen(
    onNavigate: (String) -> Unit,
    viewModel: UserCenterViewModel = hiltViewModel()
) {
    val mid by viewModel.myMid.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()

    LaunchedEffect(mid) { if (mid > 0L) viewModel.loadProfile(mid) }

    BiliListScreen(title = "我的空间") { spec ->
        profile?.let { u ->
            item {
                Card(
                    onClick = { onNavigate(WearRoutes.userInfo(u.mid)) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BiliUserAvatar(avatarUrl = u.avatarUrl, name = u.name, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = u.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                BiliLevelBadge(level = u.level, isSeniorMember = u.isSeniorMember, height = 15.dp)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "粉丝 ${FormatUtil.toWan(u.followerCount)} · 关注 ${u.followingCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        val entries = listOf(
            "历史记录" to WearRoutes.history(),
            "稍后再看" to WearRoutes.watchLater(),
            "我的收藏夹" to WearRoutes.favoriteFolders(mid),
            "我的关注" to WearRoutes.followUsers(mid),
            "我的追番" to WearRoutes.followingBangumis(mid),
            "粉丝勋章墙" to WearRoutes.medalWall(mid),
            "我的大会员" to WearRoutes.vipInfo(),
            "创作中心" to WearRoutes.creativeCenter(),
            "硬币记录" to WearRoutes.accountLogs("coin"),
            "经验记录" to WearRoutes.accountLogs("exp"),
            "登录记录" to WearRoutes.accountLogs("login"),
            "切换账号" to WearRoutes.ACCOUNTS
        )
        items(entries) { (label, route) ->
            Button(
                onClick = { onNavigate(route) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text(label) }
            )
        }
        item {
            WearRemoteInputButton(
                label = "修改个性签名",
                promptHint = "输入新签名",
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                onResult = { viewModel.updateSign(it) }
            )
        }
        item {
            Button(
                onClick = { viewModel.logout { onNavigate(WearRoutes.MENU) } },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                label = { Text("退出登录") }
            )
        }
    }
}

@Composable
fun UserProfileScreen(
    mid: Long,
    onOpenVideo: (VideoCard) -> Unit,
    onOpenDynamicDetail: (String) -> Unit = {},
    onOpenOpus: (Long) -> Unit = {},
    viewModel: UserCenterViewModel = hiltViewModel()
) {
    val myMid by viewModel.myMid.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val dynamics by viewModel.dynamics.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedProfileTab.collectAsStateWithLifecycle()
    LaunchedEffect(mid) { viewModel.loadProfile(mid) }

    BiliListScreen(title = "UP主主页") { spec ->
        profile?.let { u ->
            item {
                var signExpanded by remember(u.mid) { mutableStateOf(false) }
                Card(
                    onClick = { if (u.sign.isNotBlank()) signExpanded = !signExpanded },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BiliUserAvatar(avatarUrl = u.avatarUrl, name = u.name, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = u.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                BiliLevelBadge(level = u.level, isSeniorMember = u.isSeniorMember, height = 15.dp)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "粉丝 ${FormatUtil.toWan(u.followerCount)}" + if (u.sign.isNotBlank()) " · ${u.sign}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (signExpanded) Int.MAX_VALUE else 2,
                                overflow = if (signExpanded) TextOverflow.Clip else TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (myMid == 0L || u.mid != myMid) {
                item {
                    Button(
                        onClick = { viewModel.toggleFollow(u.mid, u.isFollowed) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        label = { Text(if (u.isFollowed) "已关注（点击取关）" else "+ 关注 UP 主") }
                    )
                }
            }
        }
        item {
            Card(
                onClick = {},
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                ButtonGroup(modifier = Modifier.fillMaxWidth()) {
                    listOf(0 to "动态", 1 to "视频", 2 to "专栏").forEach { (idx, label) ->
                        TextToggleButton(
                            checked = selectedTab == idx,
                            onCheckedChange = { viewModel.selectedProfileTab.value = idx },
                            modifier = Modifier.weight(1f).height(36.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        when (selectedTab) {
            0 -> {
                if (dynamics.isEmpty()) {
                    item {
                        Text(
                            text = "暂无动态",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(dynamics, key = { it.id }) { dyn ->
                        DynamicFeedCard(
                            dyn = dyn,
                            transformationSpec = spec,
                            onOpenDynamicDetail = onOpenDynamicDetail,
                            onOpenVideo = onOpenVideo,
                            onOpenUser = {}
                        )
                    }
                }
            }
            1 -> {
                if (videos.isEmpty()) {
                    item {
                        Text(
                            text = "暂无视频投稿",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(videos, key = { it.bvid.ifBlank { it.aid.toString() } }) { v ->
                        VideoMd3eCard(video = v, transformationSpec = spec) { onOpenVideo(v) }
                    }
                }
            }
            else -> {
                if (articles.isEmpty()) {
                    item {
                        Text(
                            text = "暂无专栏投稿",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(articles, key = { it.id }) { art ->
                        TitleCard(
                            onClick = { onOpenOpus(art.id) },
                            title = { Text(art.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                            subtitle = { Text(art.viewText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserVideoListScreen(
    mode: UserListMode,
    mid: Long = 0L,
    mediaId: Long = 0L,
    customTitle: String = "",
    onOpenVideo: (VideoCard) -> Unit,
    viewModel: UserCenterViewModel = hiltViewModel()
) {
    val list by viewModel.videos.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    LaunchedEffect(mode, mid, mediaId) { viewModel.loadVideoList(mode, mid, mediaId) }

    val title = customTitle.ifBlank {
        when (mode) {
            UserListMode.HISTORY -> "历史记录"
            UserListMode.WATCH_LATER -> "稍后再看"
            UserListMode.BANGUMI -> "追番列表"
            UserListMode.FAVORITE -> "收藏夹"
        }
    }
    if (loading) {
        WearLoadingBox("加载$title...")
        return
    }
    BiliListScreen(title = title) { spec ->
        items(list, key = { "${it.aid}_${it.bvid}_${it.seasonId}" }) { v ->
            VideoMd3eCard(video = v, transformationSpec = spec) { onOpenVideo(v) }
        }
    }
}

@Composable
fun FollowUsersScreen(mid: Long, onOpenUser: (Long) -> Unit, viewModel: UserCenterViewModel = hiltViewModel()) {
    val list by viewModel.followings.collectAsStateWithLifecycle()
    LaunchedEffect(mid) { viewModel.loadFollowings(mid) }
    BiliListScreen(title = "关注列表") { spec ->
        items(list, key = { it.mid }) { u ->
            Card(
                onClick = { onOpenUser(u.mid) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BiliUserAvatar(avatarUrl = u.avatarUrl, name = u.name, size = 32.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (u.sign.isNotBlank()) {
                            Text(
                                text = u.sign,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoriteFoldersScreen(mid: Long, onOpenFolder: (Long, String) -> Unit, viewModel: UserCenterViewModel = hiltViewModel()) {
    val list by viewModel.folders.collectAsStateWithLifecycle()
    var pendingDeleteFolder by remember { mutableStateOf<FavoriteFolder?>(null) }
    LaunchedEffect(mid) { viewModel.loadFavorites(mid) }
    BiliListScreen(title = "收藏夹") { spec ->
        item {
            WearRemoteInputButton(
                label = "新建收藏夹",
                promptHint = "输入收藏夹名称",
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                onResult = { viewModel.createFolder(it, mid) }
            )
        }
        items(list, key = { it.id }) { f ->
            Button(
                onClick = { onOpenFolder(f.id, f.title) },
                onLongClick = if (f.title != "默认收藏夹") {
                    { pendingDeleteFolder = f }
                } else null,
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text(f.title) },
                secondaryLabel = { Text("${f.mediaCount} 个视频") }
            )
        }
    }

    pendingDeleteFolder?.let { folder ->
        Dialog(
            onDismissRequest = { pendingDeleteFolder = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                BiliListScreen(
                    title = "收藏夹操作",
                    edgeButtonText = "取消",
                    onEdgeButtonClick = { pendingDeleteFolder = null }
                ) { spec ->
                    item {
                        Text(
                            text = folder.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                viewModel.deleteFolder(folder.id, mid)
                                pendingDeleteFolder = null
                            },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            icon = { Icon(BiliIcons.ExitToApp, contentDescription = null) },
                            label = { Text("删除收藏夹") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MedalWallScreen(mid: Long, viewModel: UserCenterViewModel = hiltViewModel()) {
    val list by viewModel.medals.collectAsStateWithLifecycle()
    LaunchedEffect(mid) { viewModel.loadMedals(mid) }
    BiliListScreen(title = "粉丝勋章墙") { spec ->
        items(list) { m ->
            TitleCard(
                onClick = {},
                title = { Text("${m.name} Lv.${m.level}") },
                subtitle = { Text("${m.targetName} · ${if (m.isLighted) "已点亮" else "未点亮"}") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
    }
}

@Composable
fun VipInfoScreen(viewModel: UserCenterViewModel = hiltViewModel()) {
    val vip by viewModel.vipInfo.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadVip() }
    BiliListScreen(title = "我的大会员") { spec ->
        item {
            TitleCard(
                onClick = {},
                title = { Text(vip?.labelText ?: "加载中...") },
                subtitle = { Text("到期时间: ${vip?.dueDateText ?: "-"} · ${vip?.vipPayType ?: ""}") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
    }
}

@Composable
fun CreativeCenterScreen(viewModel: UserCenterViewModel = hiltViewModel()) {
    val stat by viewModel.creativeStat.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadCreative() }
    BiliListScreen(title = "创作中心") { spec ->
        stat?.let { s ->
            val rows = listOf(
                "总播放" to FormatUtil.toWan(s.totalView),
                "总粉丝" to FormatUtil.toWan(s.totalFans),
                "总点赞" to FormatUtil.toWan(s.totalLike),
                "总投币" to FormatUtil.toWan(s.totalCoin),
                "总评论" to FormatUtil.toWan(s.totalReply),
                "总弹幕" to FormatUtil.toWan(s.totalDanmaku)
            )
            items(rows) { (k, v) ->
                TitleCard(
                    onClick = {},
                    title = { Text(k) },
                    subtitle = { Text(v) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                )
            }
        }
    }
}

@Composable
fun AccountLogsScreen(logType: String, viewModel: UserCenterViewModel = hiltViewModel()) {
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    LaunchedEffect(logType) { viewModel.loadLogs(logType) }
    val title = when (logType) { "coin" -> "硬币记录"; "exp" -> "经验记录"; else -> "登录记录" }
    BiliListScreen(title = title) { spec ->
        items(logs) { e ->
            TitleCard(
                onClick = {},
                title = { Text(e.title) },
                time = { Text(e.time) },
                subtitle = { Text(e.detail) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
    }
}

// ==================== 离线缓存与下载队列 ====================
@HiltViewModel
class CacheViewModel @Inject constructor(private val repo: DownloadRepository) : ViewModel() {
    val completed = repo.observeCompletedCaches().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allTasks = repo.observeAllTasks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun delete(task: DownloadTaskEntity) = viewModelScope.launch { repo.deleteCache(task) }
}

@Composable
fun LocalCacheScreen(
    onPlayLocal: (DownloadTaskEntity) -> Unit,
    onOpenDownloadQueue: () -> Unit,
    viewModel: CacheViewModel = hiltViewModel()
) {
    val list by viewModel.completed.collectAsStateWithLifecycle()
    BiliListScreen(
        title = "离线缓存 (${list.size})",
        edgeButtonText = "下载队列",
        onEdgeButtonClick = onOpenDownloadQueue
    ) { spec ->
        items(list, key = { it.cid }) { task ->
            TitleCard(
                onClick = { onPlayLocal(task) },
                title = { Text(task.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                subtitle = { Text("${task.partName} · ${if (task.downloadType == "audio_only") "仅音频" else "视频"}") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
    }
}

@Composable
fun DownloadListScreen(viewModel: CacheViewModel = hiltViewModel()) {
    val tasks by viewModel.allTasks.collectAsStateWithLifecycle()
    BiliListScreen(title = "下载队列") { spec ->
        items(tasks, key = { it.cid }) { task ->
            TitleCard(
                onClick = { viewModel.delete(task) },
                title = { Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                subtitle = { Text("${task.status} · ${task.progress}% (点击删除)") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
    }
}
