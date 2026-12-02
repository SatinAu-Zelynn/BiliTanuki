package cn.satinau.bilitanuki.ui.screens.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.transformedHeight
import coil3.compose.AsyncImage
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.util.FormatUtil
import cn.satinau.bilitanuki.data.repository.DownloadRepository
import cn.satinau.bilitanuki.data.repository.UserRepository
import cn.satinau.bilitanuki.data.repository.VideoRepository
import cn.satinau.bilitanuki.model.*
import cn.satinau.bilitanuki.ui.components.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VideoInfoViewModel @Inject constructor(
    private val videoRepo: VideoRepository,
    private val userRepo: UserRepository,
    private val downloadRepo: DownloadRepository,
    private val prefsRepo: AppPreferencesRepository
) : ViewModel() {
    data class UiState(
        val info: VideoInfo? = null,
        val related: List<VideoCard> = emptyList(),
        val loading: Boolean = true,
        val error: String? = null,
        val toast: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var loadedKey: Pair<Long, String>? = null

    fun load(aid: Long, bvid: String, forceRefresh: Boolean = false) {
        val key = aid to bvid
        if (!forceRefresh && loadedKey == key && _state.value.info != null) return
        loadedKey = key
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            videoRepo.getVideoInfo(aid = aid.takeIf { it > 0L }, bvid = bvid.takeIf { it.isNotBlank() })
                .onSuccess { info ->
                    val related = videoRepo.getRelatedVideos(info.aid).getOrDefault(emptyList())
                    _state.update { it.copy(info = info, related = related, loading = false) }
                }
                .onFailure { err ->
                    _state.update { it.copy(loading = false, error = err.message ?: "加载失败") }
                }
        }
    }

    fun toggleLike() = viewModelScope.launch {
        val info = _state.value.info ?: return@launch
        val next = !info.stats.liked
        videoRepo.likeVideo(info.aid, next).onSuccess {
            _state.update {
                it.copy(
                    info = info.copy(stats = info.stats.copy(liked = next, like = info.stats.like + if (next) 1 else -1)),
                    toast = if (next) "已点赞" else "已取消点赞"
                )
            }
        }
    }

    fun coin(count: Int = 1) = viewModelScope.launch {
        val info = _state.value.info ?: return@launch
        videoRepo.coinVideo(info.aid, count).onSuccess {
            _state.update {
                it.copy(
                    info = info.copy(stats = info.stats.copy(coined = info.stats.coined + count, coin = info.stats.coin + count)),
                    toast = "已投币 $count 枚"
                )
            }
        }
    }

    fun triple() = viewModelScope.launch {
        val info = _state.value.info ?: return@launch
        videoRepo.tripleVideo(info.aid).onSuccess {
            _state.update {
                it.copy(
                    info = info.copy(stats = info.stats.copy(liked = true, coined = 2, favoured = true)),
                    toast = "一键三连成功！"
                )
            }
        }
    }

    fun addWatchLater() = viewModelScope.launch {
        val info = _state.value.info ?: return@launch
        userRepo.addWatchLater(info.aid).onSuccess {
            _state.update { it.copy(toast = "已加入稍后再看") }
        }
    }

    fun enqueueDownload(pageIndex: Int = 0, audioOnly: Boolean = false) = viewModelScope.launch {
        val info = _state.value.info ?: return@launch
        val page = info.pages.getOrNull(pageIndex) ?: return@launch
        val qn = prefsRepo.current().defaultQualityQn
        downloadRepo.enqueueDownload(
            aid = info.aid,
            bvid = info.bvid,
            cid = page.cid,
            title = info.title,
            partName = page.partTitle,
            coverUrl = info.coverUrl,
            qualityQn = qn,
            audioOnly = audioOnly
        )
        _state.update { it.copy(toast = if (audioOnly) "已加入仅音频缓存" else "已加入视频离线缓存") }
    }
}

@Composable
fun VideoInfoScreen(
    aid: Long,
    bvid: String,
    onPlay: (Long, String, Long, String) -> Unit,
    onOpenReplies: (Long) -> Unit,
    onOpenUser: (Long) -> Unit,
    onAddFavorite: (Long) -> Unit,
    onOpenRelatedVideo: (VideoCard) -> Unit,
    viewModel: VideoInfoViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(aid, bvid) { viewModel.load(aid, bvid) }

    when {
        state.loading -> WearLoadingBox("加载视频详情...")
        state.error != null || state.info == null -> WearErrorBox(state.error ?: "视频加载失败") { viewModel.load(aid, bvid, forceRefresh = true) }
        else -> {
            val info = state.info!!
            val firstCid = info.pages.firstOrNull()?.cid ?: 0L
            var showCollectionDialog by remember { mutableStateOf(false) }
            BiliListScreen(
                title = "视频详情",
                edgeButtonText = "立即播放",
                onEdgeButtonClick = { onPlay(info.aid, info.bvid, firstCid, info.title) }
            ) { spec ->
                // 封面与标题卡片
                item {
                    Card(
                        onClick = { onPlay(info.aid, info.bvid, firstCid, info.title) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) }
                    ) {
                        AsyncImage(
                            model = info.coverUrl,
                            contentDescription = info.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(info.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${FormatUtil.toWan(info.stats.view)}播放 · ${FormatUtil.toWan(info.stats.danmaku)}弹幕 · ${info.durationText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // MD3E Expressive ButtonGroup: 4 个按钮统一样式，并通过 SurfaceTransformation 与其他行同步缩放滚动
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
                            IconToggleButton(
                                checked = info.stats.liked,
                                onCheckedChange = { viewModel.toggleLike() }
                            ) { Icon(Icons.Rounded.ThumbUp, contentDescription = "点赞") }
                            IconToggleButton(
                                checked = info.stats.coined > 0,
                                onCheckedChange = { viewModel.coin(1) }
                            ) { Icon(Icons.Rounded.MonetizationOn, contentDescription = "投币") }
                            IconToggleButton(
                                checked = info.stats.favoured,
                                onCheckedChange = { onAddFavorite(info.aid) }
                            ) {
                                Icon(
                                    if (info.stats.favoured) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "收藏"
                                )
                            }
                            IconToggleButton(
                                checked = info.stats.liked && info.stats.coined > 0 && info.stats.favoured,
                                onCheckedChange = { viewModel.triple() }
                            ) { Icon(Icons.Rounded.Bolt, contentDescription = "三连") }
                        }
                    }
                }

                state.toast?.let { msg ->
                    item {
                        Text(
                            msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // UP主 / 联合投稿
                items(info.staff) { member ->
                    Button(
                        onClick = { onOpenUser(member.mid) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        label = { Text(member.name) },
                        secondaryLabel = { Text(member.title) }
                    )
                }

                // 评论 / 稍后再看 / 离线缓存视频 / 仅缓存音频
                item {
                    Button(
                        onClick = { onOpenReplies(info.aid) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        icon = { Icon(Icons.Rounded.Comment, contentDescription = null) },
                        label = { Text("评论 (${FormatUtil.toWan(info.stats.reply)})") }
                    )
                }
                item {
                    Button(
                        onClick = { viewModel.addWatchLater() },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { Icon(Icons.Rounded.WatchLater, contentDescription = null) },
                        label = { Text("加入稍后再看") }
                    )
                }
                item {
                    Button(
                        onClick = { viewModel.enqueueDownload(0, audioOnly = false) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                        label = { Text("离线缓存视频") }
                    )
                }
                item {
                    Button(
                        onClick = { viewModel.enqueueDownload(0, audioOnly = true) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { Icon(Icons.Rounded.Headphones, contentDescription = null) },
                        label = { Text("仅缓存音频") }
                    )
                }

                // 多 P 分集列表
                if (info.pages.size > 1) {
                    item { ListSubHeader { Text("选集 (${info.pages.size}P)") } }
                    items(info.pages) { p ->
                        Button(
                            onClick = { onPlay(info.aid, info.bvid, p.cid, "${info.title} - ${p.partTitle}") },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) },
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            label = { Text("P${p.page} ${p.partTitle}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }

                // 合集入口（点击进入独立弹窗层级，不在详情页平铺）
                info.collection?.let { col ->
                    item {
                        Button(
                            onClick = { showCollectionDialog = true },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) },
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null) },
                            label = { Text("合集: ${col.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            secondaryLabel = { Text("共 ${col.episodes.size} 个视频") }
                        )
                    }
                }

                // 简介与标签
                if (info.description.isNotBlank()) {
                    item {
                        TitleCard(
                            onClick = {},
                            title = { Text("视频简介") },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) }
                        ) {
                            Text(info.description, style = MaterialTheme.typography.bodySmall)
                            if (info.tags.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    info.tags.joinToString(" #", prefix = "#"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                // 相关推荐
                if (state.related.isNotEmpty()) {
                    item { ListSubHeader { Text("相关推荐") } }
                    items(state.related.take(10)) { rel ->
                        VideoMd3eCard(video = rel, transformationSpec = spec) { onOpenRelatedVideo(rel) }
                    }
                }
            }

            // 视频合集独立弹窗层级（右滑返回仅关闭合集列表，不退出视频详情页）
            val col = info.collection
            if (showCollectionDialog && col != null) {
                Dialog(
                    onDismissRequest = { showCollectionDialog = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        BiliListScreen(
                            title = col.title,
                            edgeButtonText = "返回详情",
                            onEdgeButtonClick = { showCollectionDialog = false }
                        ) { colSpec ->
                            items(col.episodes, key = { it.id }) { ep ->
                                Button(
                                    onClick = {
                                        showCollectionDialog = false
                                        onPlay(ep.aid, ep.bvid, ep.cid, ep.title)
                                    },
                                    modifier = Modifier.fillMaxWidth().transformedHeight(this, colSpec),
                                    transformation = remember(colSpec) { SurfaceTransformation(colSpec) },
                                    colors = ButtonDefaults.filledTonalButtonColors(),
                                    label = { Text(ep.title, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@HiltViewModel
class RepliesViewModel @Inject constructor(
    private val videoRepo: VideoRepository
) : ViewModel() {
    val replies = MutableStateFlow<List<ReplyItem>>(emptyList())
    val loading = MutableStateFlow(true)
    val error = MutableStateFlow<String?>(null)

    fun load(oid: Long, type: Int) {
        viewModelScope.launch {
            loading.value = true
            videoRepo.getReplies(oid, type)
                .onSuccess { replies.value = it; error.value = null }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }

    fun send(oid: Long, type: Int, text: String) {
        viewModelScope.launch {
            videoRepo.sendReply(oid, type, text).onSuccess { load(oid, type) }
        }
    }

    fun toggleLike(item: ReplyItem) {
        viewModelScope.launch {
            val next = !item.liked
            videoRepo.likeReply(item.oid, item.type, item.rpid, next).onSuccess {
                replies.update { list ->
                    list.map { if (it.rpid == item.rpid) it.copy(liked = next, likeCount = it.likeCount + if (next) 1 else -1) else it }
                }
            }
        }
    }
}

@Composable
fun RepliesScreen(
    oid: Long,
    type: Int,
    onOpenUser: (Long) -> Unit,
    viewModel: RepliesViewModel = hiltViewModel()
) {
    val list by viewModel.replies.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(oid, type) { viewModel.load(oid, type) }

    when {
        loading -> WearLoadingBox("加载评论...")
        error != null -> WearErrorBox(error!!) { viewModel.load(oid, type) }
        else -> BiliListScreen(title = "评论区 (${list.size})") { spec ->
            item {
                WearRemoteInputButton(
                    label = "发表评论",
                    promptHint = "输入评论内容",
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    onResult = { viewModel.send(oid, type, it) }
                )
            }
            items(list, key = { it.rpid }) { reply ->
                TitleCard(
                    onClick = { viewModel.toggleLike(reply) },
                    title = { Text(reply.author.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    time = { Text(reply.pubTimeText) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    Text(reply.content, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${if (reply.liked) "♥" else "♡"} ${reply.likeCount} · 回复 ${reply.replyCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@HiltViewModel
class AddFavoriteViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val prefsRepo: AppPreferencesRepository
) : ViewModel() {
    val folders = MutableStateFlow<List<FavoriteFolder>>(emptyList())
    val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private var initialIds: Set<Long> = emptySet()

    fun load(aid: Long) = viewModelScope.launch {
        val mid = prefsRepo.current().mid
        userRepo.getFavoriteFolders(mid, rid = aid).onSuccess { list ->
            folders.value = list
            initialIds = list.filter { it.containsCurrentVideo }.map { it.id }.toSet()
            selectedIds.value = initialIds
        }
    }

    fun toggle(id: Long) {
        selectedIds.update { if (id in it) it - id else it + id }
    }

    fun save(aid: Long, onDone: () -> Unit) = viewModelScope.launch {
        val add = (selectedIds.value - initialIds).toList()
        val del = (initialIds - selectedIds.value).toList()
        userRepo.updateVideoFavorites(aid, add, del)
        onDone()
    }
}

@Composable
fun AddFavoriteScreen(
    aid: Long,
    onDone: () -> Unit,
    viewModel: AddFavoriteViewModel = hiltViewModel()
) {
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selected by viewModel.selectedIds.collectAsStateWithLifecycle()

    LaunchedEffect(aid) { viewModel.load(aid) }

    BiliListScreen(
        title = "添加到收藏夹",
        edgeButtonText = "保存",
        onEdgeButtonClick = { viewModel.save(aid, onDone) }
    ) { spec ->
        items(folders, key = { it.id }) { folder ->
            CheckboxButton(
                checked = folder.id in selected,
                onCheckedChange = { viewModel.toggle(folder.id) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text(folder.title) },
                secondaryLabel = { Text("${folder.mediaCount} 个内容") }
            )
        }
    }
}
