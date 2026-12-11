package cn.satinau.bilitanuki.ui.screens.video

import android.app.RemoteInput
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.wear.input.RemoteInputIntentHelper
import cn.satinau.bilitanuki.compat.WearRemoteInputCompatActivity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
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

    fun clearToast() {
        _state.update { it.copy(toast = null) }
    }

    fun updateFavoured(favoured: Boolean) {
        _state.update { cur ->
            val info = cur.info ?: return@update cur
            cur.copy(
                info = info.copy(stats = info.stats.copy(favoured = favoured)),
                toast = if (favoured) "已更新收藏" else "已取消收藏"
            )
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
    favouredResult: Boolean? = null,
    onFavouredResultConsumed: () -> Unit = {},
    onPlay: (Long, String, Long, String) -> Unit,
    onOpenReplies: (Long, Long) -> Unit,
    onOpenUser: (Long) -> Unit,
    onAddFavorite: (Long) -> Unit,
    onOpenRelatedVideo: (VideoCard) -> Unit,
    viewModel: VideoInfoViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(aid, bvid) { viewModel.load(aid, bvid) }
    LaunchedEffect(favouredResult) {
        if (favouredResult != null) {
            viewModel.updateFavoured(favouredResult)
            onFavouredResultConsumed()
        }
    }
    LaunchedEffect(state.toast) {
        state.toast?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    when {
        state.loading -> WearLoadingBox("加载视频详情...")
        state.error != null || state.info == null -> WearErrorBox(state.error ?: "视频加载失败") { viewModel.load(aid, bvid, forceRefresh = true) }
        else -> {
            val info = state.info!!
            val firstCid = info.pages.firstOrNull()?.cid ?: 0L
            var showCollectionDialog by remember { mutableStateOf(false) }
            var showCoverViewer by remember { mutableStateOf(false) }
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
                            model = toWearThumbUrl(info.coverUrl, 360, 204),
                            contentDescription = info.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCoverViewer = true }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(info.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${FormatUtil.toWan(info.stats.view)}播放 · ${FormatUtil.toWan(info.stats.danmaku)}弹幕 · ${info.durationText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (info.pubDateText.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "发布于 ${info.pubDateText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // MD3E Expressive ButtonGroup: 点赞（长按一键三连）/ 投币 / 收藏
                item {
                    val haptics = LocalHapticFeedback.current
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
                            @OptIn(ExperimentalFoundationApi::class)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(IconButtonDefaults.DefaultButtonSize)
                                    .clip(CircleShape)
                                    .background(
                                        if (info.stats.liked) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    )
                                    .combinedClickable(
                                        onClick = { viewModel.toggleLike() },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.triple()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = BiliIcons.ThumbUp,
                                    contentDescription = "点赞（长按三连）",
                                    tint = if (info.stats.liked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconToggleButton(
                                checked = info.stats.coined > 0,
                                onCheckedChange = { viewModel.coin(1) }
                            ) { Icon(BiliIcons.MonetizationOn, contentDescription = "投币") }
                            IconToggleButton(
                                checked = info.stats.favoured,
                                onCheckedChange = { onAddFavorite(info.aid) }
                            ) {
                                Icon(
                                    if (info.stats.favoured) BiliIcons.Star else BiliIcons.StarBorder,
                                    contentDescription = "收藏"
                                )
                            }
                        }
                    }
                }

                // UP主 / 联合投稿（展示真实圆形头像）
                items(info.staff) { member ->
                    Button(
                        onClick = { onOpenUser(member.mid) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { BiliUserAvatar(avatarUrl = member.avatarUrl, name = member.name, size = 28.dp) },
                        label = { Text(member.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        secondaryLabel = { Text(member.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }

                // 评论 / 稍后再看 / 离线缓存视频 / 仅缓存音频
                item {
                    val primaryUpMid = info.staff.firstOrNull()?.mid ?: 0L
                    Button(
                        onClick = { onOpenReplies(info.aid, primaryUpMid) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        icon = { Icon(BiliIcons.Comment, contentDescription = null) },
                        label = { Text("评论 (${FormatUtil.toWan(info.stats.reply)})") }
                    )
                }
                item {
                    Button(
                        onClick = { viewModel.addWatchLater() },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { Icon(BiliIcons.WatchLater, contentDescription = null) },
                        label = { Text("加入稍后再看") }
                    )
                }
                item {
                    Button(
                        onClick = { viewModel.enqueueDownload(0, audioOnly = false) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { Icon(BiliIcons.Download, contentDescription = null) },
                        label = { Text("离线缓存视频") }
                    )
                }
                item {
                    Button(
                        onClick = { viewModel.enqueueDownload(0, audioOnly = true) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = { Icon(BiliIcons.Headphones, contentDescription = null) },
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
                            icon = { Icon(BiliIcons.VideoLibrary, contentDescription = null) },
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

            if (showCoverViewer && info.coverUrl.isNotBlank()) {
                BiliImageViewerDialog(
                    imageUrls = listOf(info.coverUrl),
                    onDismiss = { showCoverViewer = false }
                )
            }
        }
    }
}

private val BiliPink = Color(0xFFFB7299)
private val BiliUpBadgeBg = Color(0xFFCF4B5F)
private val BiliMentionBlue = Color(0xFF8CD0FF)

@HiltViewModel
class RepliesViewModel @Inject constructor(
    private val videoRepo: VideoRepository
) : ViewModel() {
    val replies = MutableStateFlow<List<ReplyItem>>(emptyList())
    val totalCount = MutableStateFlow(0)
    val upMid = MutableStateFlow(0L)
    val sortMode = MutableStateFlow(3) // 3=热度排序, 2=时间排序
    val isEnd = MutableStateFlow(false)
    val loading = MutableStateFlow(true)
    val loadingMore = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    private var nextOffset = ""
    private var loadedKey: Pair<Long, Int>? = null

    fun ensureLoaded(oid: Long, type: Int) {
        val key = oid to type
        if (loadedKey == key && replies.value.isNotEmpty()) return
        loadedKey = key
        load(oid, type, reset = true)
    }

    fun load(oid: Long, type: Int, reset: Boolean = true) {
        if (!reset && (loadingMore.value || isEnd.value)) return
        viewModelScope.launch {
            if (reset) {
                loading.value = true
                nextOffset = ""
            } else {
                loadingMore.value = true
            }
            videoRepo.getReplies(oid = oid, type = type, mode = sortMode.value, offset = nextOffset)
                .onSuccess { page ->
                    nextOffset = page.nextOffset
                    isEnd.value = page.isEnd
                    if (page.totalCount > 0) totalCount.value = page.totalCount
                    if (page.upMid > 0L) upMid.value = page.upMid
                    replies.value = if (reset) {
                        page.replies
                    } else {
                        (replies.value + page.replies).distinctBy { it.rpid }
                    }
                    error.value = null
                }
                .onFailure {
                    if (reset) error.value = it.message ?: "加载评论失败"
                }
            loading.value = false
            loadingMore.value = false
        }
    }

    fun toggleSort(oid: Long, type: Int) {
        sortMode.value = if (sortMode.value == 3) 2 else 3
        load(oid, type, reset = true)
    }

    fun send(oid: Long, type: Int, text: String) {
        viewModelScope.launch {
            videoRepo.sendReply(oid, type, text).onSuccess { load(oid, type, reset = true) }
        }
    }

    fun toggleLike(item: ReplyItem) {
        viewModelScope.launch {
            val next = !item.liked
            videoRepo.likeReply(item.oid, item.type, item.rpid, next).onSuccess {
                replies.update { list ->
                    list.map {
                        if (it.rpid == item.rpid) {
                            it.copy(liked = next, likeCount = (it.likeCount + if (next) 1 else -1).coerceAtLeast(0))
                        } else it
                    }
                }
            }
        }
    }
}

@Composable
fun RepliesScreen(
    oid: Long,
    type: Int,
    initialUpMid: Long = 0L,
    onOpenUser: (Long) -> Unit,
    onOpenSubReplies: (ReplyItem, Long) -> Unit,
    viewModel: RepliesViewModel = hiltViewModel()
) {
    val list by viewModel.replies.collectAsStateWithLifecycle()
    val totalCount by viewModel.totalCount.collectAsStateWithLifecycle()
    val fetchedUpMid by viewModel.upMid.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val isEnd by viewModel.isEnd.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadingMore by viewModel.loadingMore.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val resolvedUpMid = if (fetchedUpMid > 0L) fetchedUpMid else initialUpMid

    LaunchedEffect(oid, type) { viewModel.ensureLoaded(oid, type) }

    when {
        loading && list.isEmpty() -> WearLoadingBox("加载评论...")
        error != null && list.isEmpty() -> WearErrorBox(error!!) { viewModel.load(oid, type, reset = true) }
        else -> {
            val context = LocalContext.current
            val displayCount = if (totalCount > 0) FormatUtil.toWan(totalCount.toLong()) else list.size.toString()
            BiliListScreen(
                title = "评论区 ($displayCount)",
                onLoadMore = if (isEnd) null else ({ viewModel.load(oid, type, reset = false) })
            ) { spec ->
                item(key = "reply_toolbar") {
                    Card(
                        onClick = {},
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WearRemoteInputButton(
                                label = "发表评论",
                                promptHint = "输入评论内容",
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                onResult = { viewModel.send(oid, type, it) }
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    val nextLabel = if (sortMode == 3) "已切换为时间排序" else "已切换为热度排序"
                                    viewModel.toggleSort(oid, type)
                                    Toast.makeText(context, nextLabel, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    BiliIcons.SwapVert,
                                    contentDescription = if (sortMode == 3) "当前热度排序，点击切时间" else "当前时间排序，点击切热度",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                items(list, key = { it.rpid }) { reply ->
                    ReplyMd3eCard(
                        reply = reply,
                        upMid = resolvedUpMid,
                        isDetail = false,
                        transformationSpec = spec,
                        onCardClick = { onOpenSubReplies(reply, resolvedUpMid) },
                        onAvatarClick = { if (reply.author.mid > 0L) onOpenUser(reply.author.mid) },
                        onLikeClick = { viewModel.toggleLike(reply) }
                    )
                }
                if (loadingMore) {
                    item(key = "replies_loading_more") {
                        Text(
                            text = "正在加载更多...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ==================== 子评论详情页（参考哔哩终端 ReplyInfoActivity） ====================
@HiltViewModel
class ReplyDetailViewModel @Inject constructor(
    private val videoRepo: VideoRepository
) : ViewModel() {
    val rootReply = MutableStateFlow<ReplyItem?>(null)
    val subReplies = MutableStateFlow<List<ReplyItem>>(emptyList())
    val totalCount = MutableStateFlow(0)
    val upMid = MutableStateFlow(0L)
    val isEnd = MutableStateFlow(false)
    val loading = MutableStateFlow(true)
    val loadingMore = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    private var page = 1

    fun load(oid: Long, type: Int, rootRpid: Long, reset: Boolean = true) {
        if (!reset && (loadingMore.value || isEnd.value)) return
        viewModelScope.launch {
            if (reset) {
                loading.value = true
                page = 1
            } else {
                loadingMore.value = true
            }
            videoRepo.getSubReplies(oid = oid, type = type, root = rootRpid, page = page)
                .onSuccess { res ->
                    if (res.rootReply != null) rootReply.value = res.rootReply
                    if (res.totalCount > 0) totalCount.value = res.totalCount
                    if (res.upMid > 0L) upMid.value = res.upMid
                    isEnd.value = res.isEnd
                    subReplies.value = if (reset) {
                        res.replies
                    } else {
                        (subReplies.value + res.replies).distinctBy { it.rpid }
                    }
                    page++
                    error.value = null
                }
                .onFailure {
                    if (reset) error.value = it.message ?: "加载子评论失败"
                }
            loading.value = false
            loadingMore.value = false
        }
    }

    fun sendSubReply(oid: Long, type: Int, rootRpid: Long, parentRpid: Long, text: String) {
        viewModelScope.launch {
            videoRepo.sendReply(oid, type, text, root = rootRpid, parent = parentRpid)
                .onSuccess { load(oid, type, rootRpid, reset = true) }
        }
    }

    fun toggleLike(item: ReplyItem) {
        viewModelScope.launch {
            val next = !item.liked
            videoRepo.likeReply(item.oid, item.type, item.rpid, next).onSuccess {
                if (rootReply.value?.rpid == item.rpid) {
                    rootReply.update { cur ->
                        cur?.copy(liked = next, likeCount = (cur.likeCount + if (next) 1 else -1).coerceAtLeast(0))
                    }
                }
                subReplies.update { list ->
                    list.map {
                        if (it.rpid == item.rpid) {
                            it.copy(liked = next, likeCount = (it.likeCount + if (next) 1 else -1).coerceAtLeast(0))
                        } else it
                    }
                }
            }
        }
    }
}

@Composable
fun ReplyDetailScreen(
    oid: Long,
    type: Int,
    rootRpid: Long,
    initialUpMid: Long = 0L,
    onOpenUser: (Long) -> Unit,
    viewModel: ReplyDetailViewModel = hiltViewModel()
) {
    val root by viewModel.rootReply.collectAsStateWithLifecycle()
    val list by viewModel.subReplies.collectAsStateWithLifecycle()
    val totalCount by viewModel.totalCount.collectAsStateWithLifecycle()
    val fetchedUpMid by viewModel.upMid.collectAsStateWithLifecycle()
    val isEnd by viewModel.isEnd.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadingMore by viewModel.loadingMore.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val resolvedUpMid = if (fetchedUpMid > 0L) fetchedUpMid else initialUpMid
    var pendingReplyTarget by remember { mutableStateOf<ReplyItem?>(null) }
    val replyInputKey = "wear_sub_reply_input"
    val subReplyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data: Intent = result.data ?: return@rememberLauncherForActivityResult
        val input = RemoteInput.getResultsFromIntent(data)?.getCharSequence(replyInputKey)?.toString()?.trim()
        val target = pendingReplyTarget
        pendingReplyTarget = null
        if (!input.isNullOrEmpty() && target != null) {
            val message = if (target.rpid == rootRpid) {
                input
            } else {
                "回复 @${target.author.name} : $input"
            }
            viewModel.sendSubReply(oid, type, rootRpid, target.rpid, message)
        }
    }
    fun launchReplyFor(target: ReplyItem) {
        pendingReplyTarget = target
        val hint = if (target.rpid == rootRpid) "回复评论" else "回复 @${target.author.name}"
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(
            intent,
            listOf(RemoteInput.Builder(replyInputKey).setLabel(hint).build())
        )
        subReplyLauncher.launch(WearRemoteInputCompatActivity.resolveOrFallback(context, intent))
    }

    LaunchedEffect(oid, type, rootRpid) { viewModel.load(oid, type, rootRpid, reset = true) }

    when {
        loading && root == null && list.isEmpty() -> WearLoadingBox("加载评论详情...")
        error != null && root == null && list.isEmpty() -> WearErrorBox(error!!) {
            viewModel.load(oid, type, rootRpid, reset = true)
        }
        else -> BiliListScreen(
            title = "评论详情",
            onLoadMore = if (isEnd) null else ({ viewModel.load(oid, type, rootRpid, reset = false) })
        ) { spec ->
            root?.let { rootItem ->
                item(key = "root_${rootItem.rpid}") {
                    ReplyMd3eCard(
                        reply = rootItem,
                        upMid = resolvedUpMid,
                        isDetail = true,
                        transformationSpec = spec,
                        onCardClick = { launchReplyFor(rootItem) },
                        onAvatarClick = { if (rootItem.author.mid > 0L) onOpenUser(rootItem.author.mid) },
                        onLikeClick = { viewModel.toggleLike(rootItem) }
                    )
                }
            }
            item {
                WearRemoteInputButton(
                    label = "回复评论",
                    promptHint = "输入回复内容",
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    onResult = { viewModel.sendSubReply(oid, type, rootRpid, rootRpid, it) }
                )
            }
            item {
                val countLabel = if (totalCount > 0) totalCount else list.size
                ListSubHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    Text("相关回复 ($countLabel)")
                }
            }
            if (list.isEmpty()) {
                item {
                    Text(
                        text = "暂无更多子评论",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(list, key = { it.rpid }) { sub ->
                    ReplyMd3eCard(
                        reply = sub,
                        upMid = resolvedUpMid,
                        isDetail = true,
                        transformationSpec = spec,
                        onCardClick = { launchReplyFor(sub) },
                        onAvatarClick = { if (sub.author.mid > 0L) onOpenUser(sub.author.mid) },
                        onLikeClick = { viewModel.toggleLike(sub) }
                    )
                }
            }
        }
    }
}

/**
 * 参考哔哩终端 cell_reply_list.xml 重构的 Wear OS MD3E 评论卡片：
 * - 头部：左侧圆形头像 + 右侧两行（第1行 UP 标识/大会员昵称/等级；第2行 相对时间与 IP 属地）
 * - 正文：支持 B 站评论表情（大小表情内联图片）、[置顶] 标签、@高亮、图片缩略图
 * - 底部：独立点赞按钮 + 回复数，列表页附带最多 2 条子评论预览卡片，点击卡片进入子评论详情
 */
@Composable
private fun TransformingLazyColumnItemScope.ReplyMd3eCard(
    reply: ReplyItem,
    upMid: Long,
    isDetail: Boolean,
    transformationSpec: TransformationSpec,
    onCardClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onLikeClick: () -> Unit
) {
    val isUp = upMid > 0L && reply.author.mid == upMid
    val nameColor = remember(reply.author.isVip, reply.author.vipNicknameColor) {
        if (reply.author.isVip) {
            runCatching {
                if (reply.author.vipNicknameColor.startsWith("#")) {
                    Color(android.graphics.Color.parseColor(reply.author.vipNicknameColor))
                } else BiliPink
            }.getOrDefault(BiliPink)
        } else {
            Color.Unspecified
        }
    }
    val metaTimeText = remember(reply.pubTimeText, reply.locationText) {
        buildString {
            append(reply.pubTimeText)
            if (reply.locationText.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(reply.locationText)
            }
        }
    }

    var showPictureViewer by remember { mutableStateOf(false) }

    Card(
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec),
        transformation = remember(transformationSpec) { SurfaceTransformation(transformationSpec) }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. 头部：头像 + 昵称/等级 + 时间/IP
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BiliUserAvatar(
                    avatarUrl = reply.author.avatarUrl,
                    name = reply.author.name,
                    size = 32.dp,
                    onClick = onAvatarClick
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isUp) {
                            Text(
                                text = "UP",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(BiliUpBadgeBg)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = reply.author.name.ifBlank { "未知用户" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (nameColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else nameColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (reply.author.level >= 0) {
                            BiliLevelBadge(
                                level = reply.author.level,
                                isSeniorMember = reply.author.isSeniorMember,
                                height = 14.dp
                            )
                        }
                    }
                    if (metaTimeText.isNotBlank() || reply.medalName.isNotBlank()) {
                        Spacer(Modifier.height(1.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (metaTimeText.isNotBlank()) {
                                Text(
                                    text = metaTimeText,
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            if (reply.medalName.isNotBlank()) {
                                Text(
                                    text = "${reply.medalName}${reply.medalLevel}",
                                    fontSize = 9.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0x8C9EBAE8))
                                        .padding(horizontal = 3.dp, vertical = 0.5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. 评论正文（含内联表情、置顶标识、@高亮）
            Spacer(Modifier.height(6.dp))
            RichReplyText(
                content = reply.content,
                emotes = reply.emotes,
                isTop = reply.isTop,
                atNames = reply.atNameToMid.keys,
                fontSize = 13.sp,
                lineHeight = 18.5.sp
            )

            // 3. 评论配图缩略图（若有）
            if (reply.pictures.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { showPictureViewer = true }
                ) {
                    AsyncImage(
                        model = toWearThumbUrl(reply.pictures.first(), 280, 160),
                        contentDescription = "评论图片",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (reply.pictures.size > 1) {
                        Text(
                            text = "共${reply.pictures.size}张图",
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x99000000))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // 4. 底部互动栏（独立点赞 + UP主觉得很赞 + 回复数）
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onLikeClick)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (reply.liked) BiliIcons.ThumbUp else BiliIcons.ThumbUpOffAlt,
                            contentDescription = "点赞",
                            modifier = Modifier.size(13.dp),
                            tint = if (reply.liked) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtil.toWan(reply.likeCount.toLong()),
                            fontSize = 11.sp,
                            color = if (reply.liked) BiliPink else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (reply.upLiked) {
                        Text(
                            text = "UP觉得很赞",
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                if (!isDetail) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = BiliIcons.ChatBubbleOutline,
                            contentDescription = "查看子评论",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (reply.replyCount > 0) FormatUtil.toWan(reply.replyCount.toLong()) else "回复",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 5. 子评论预览卡片（参考哔哩终端 repliesCard）
            if (!isDetail && (reply.replyCount > 0 || reply.childReplies.isNotEmpty())) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    reply.childReplies.take(2).forEach { child ->
                        RichReplyText(
                            content = child.content,
                            emotes = child.emotes,
                            prefixAuthor = child.author.name,
                            isPrefixUp = upMid > 0L && child.author.mid == upMid,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            maxLines = 2
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (reply.upReplied) {
                                "UP主在内 共${FormatUtil.toWan(reply.replyCount.toLong())}条回复"
                            } else {
                                "共${FormatUtil.toWan(reply.replyCount.toLong())}条回复"
                            },
                            fontSize = 11.sp,
                            color = BiliPink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = BiliIcons.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = BiliPink
                        )
                    }
                }
            }
        }
    }

    if (showPictureViewer && reply.pictures.isNotEmpty()) {
        BiliImageViewerDialog(
            imageUrls = reply.pictures,
            onDismiss = { showPictureViewer = false }
        )
    }
}

/**
 * 支持 B 站评论大小表情内联图片渲染、[置顶] 标签与 @提及高亮的富文本组件
 */
@Composable
private fun RichReplyText(
    content: String,
    emotes: List<ReplyEmote>,
    isTop: Boolean = false,
    atNames: Set<String> = emptySet(),
    prefixAuthor: String? = null,
    isPrefixUp: Boolean = false,
    fontSize: TextUnit = 13.sp,
    lineHeight: TextUnit = 18.sp,
    maxLines: Int = Int.MAX_VALUE
) {
    val context = LocalContext.current
    val textColor = MaterialTheme.colorScheme.onSurface
    val subAuthorColor = MaterialTheme.colorScheme.secondary

    val emoteMap = remember(emotes) { emotes.associateBy { it.key } }
    val sortedEmoteKeys = remember(emotes) {
        emotes.map { it.key }.filter { it.isNotEmpty() }.distinct().sortedByDescending { it.length }
    }

    val annotated = remember(content, sortedEmoteKeys, isTop, atNames, prefixAuthor, isPrefixUp) {
        buildAnnotatedString {
            if (!prefixAuthor.isNullOrBlank()) {
                if (isPrefixUp) {
                    withStyle(SpanStyle(color = BiliPink, fontWeight = FontWeight.Bold)) {
                        append("[UP] ")
                    }
                }
                withStyle(SpanStyle(color = subAuthorColor, fontWeight = FontWeight.Medium)) {
                    append(prefixAuthor)
                    append("：")
                }
            }
            if (isTop) {
                withStyle(SpanStyle(color = BiliPink, fontWeight = FontWeight.Bold)) {
                    append("[置顶] ")
                }
            }

            if (sortedEmoteKeys.isEmpty()) {
                appendWithAtHighlight(content, atNames)
            } else {
                var idx = 0
                val len = content.length
                val buffer = StringBuilder()
                while (idx < len) {
                    var matchedKey: String? = null
                    if (content[idx] == '[') {
                        for (k in sortedEmoteKeys) {
                            if (content.startsWith(k, idx)) {
                                matchedKey = k
                                break
                            }
                        }
                    }
                    if (matchedKey != null) {
                        if (buffer.isNotEmpty()) {
                            appendWithAtHighlight(buffer.toString(), atNames)
                            buffer.setLength(0)
                        }
                        appendInlineContent(id = matchedKey, alternateText = matchedKey)
                        idx += matchedKey.length
                    } else {
                        buffer.append(content[idx])
                        idx++
                    }
                }
                if (buffer.isNotEmpty()) {
                    appendWithAtHighlight(buffer.toString(), atNames)
                }
            }
        }
    }

    val inlineContent = remember(emoteMap, fontSize) {
        emoteMap.mapValues { (_, emote) ->
            val iconSp = if (emote.size >= 2) (fontSize.value * 2.3f).sp else (fontSize.value * 1.32f).sp
            val reqPx = if (emote.size >= 2) 112 else 64
            val resolvedUrl = normalizeBiliImageUrl(emote.url)
            InlineTextContent(
                placeholder = Placeholder(
                    width = iconSp,
                    height = iconSp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                val req = remember(context, resolvedUrl, reqPx) {
                    ImageRequest.Builder(context)
                        .data(resolvedUrl)
                        .size(reqPx, reqPx)
                        .build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = emote.key,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    Text(
        text = annotated,
        inlineContent = inlineContent,
        fontSize = fontSize,
        lineHeight = lineHeight,
        letterSpacing = 0.1.sp,
        color = textColor,
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis
    )
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.appendWithAtHighlight(
    segment: String,
    atNames: Set<String>
) {
    if (segment.isEmpty()) return
    if (atNames.isEmpty() && !segment.contains('@')) {
        append(segment)
        return
    }
    val replyPrefixRegex = Regex("回复 @[^\\s:：]+\\s*[:：]|@[^\\s:：@]+")
    var last = 0
    for (match in replyPrefixRegex.findAll(segment)) {
        val range = match.range
        if (range.first > last) {
            append(segment.substring(last, range.first))
        }
        val matched = match.value
        val atIdx = matched.indexOf('@')
        if (atIdx > 0) {
            append(matched.substring(0, atIdx))
            withStyle(SpanStyle(color = BiliMentionBlue)) {
                append(matched.substring(atIdx))
            }
        } else {
            withStyle(SpanStyle(color = BiliMentionBlue)) {
                append(matched)
            }
        }
        last = range.last + 1
    }
    if (last < segment.length) {
        append(segment.substring(last))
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

    fun save(aid: Long, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val add = (selectedIds.value - initialIds).toList()
        val del = (initialIds - selectedIds.value).toList()
        if (add.isNotEmpty() || del.isNotEmpty()) {
            userRepo.updateVideoFavorites(aid, add, del)
        }
        onDone(selectedIds.value.isNotEmpty())
    }
}

@Composable
fun AddFavoriteScreen(
    aid: Long,
    onDone: (Boolean) -> Unit,
    viewModel: AddFavoriteViewModel = hiltViewModel()
) {
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selected by viewModel.selectedIds.collectAsStateWithLifecycle()

    LaunchedEffect(aid) { viewModel.load(aid) }

    Box(modifier = Modifier.fillMaxSize()) {
        BiliListScreen(title = "添加到收藏夹") { spec ->
            items(folders, key = { it.id }) { folder ->
                CheckboxButton(
                    checked = folder.id in selected,
                    onCheckedChange = { viewModel.toggle(folder.id) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    label = { Text(folder.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = { Text("${folder.mediaCount} 个内容") }
                )
            }
            item { Spacer(Modifier.height(42.dp)) }
        }
        CompactButton(
            onClick = { viewModel.save(aid, onDone) },
            colors = ButtonDefaults.buttonColors(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            label = { Text("保存") }
        )
    }
}

@HiltViewModel
class BangumiDetailViewModel @Inject constructor(
    private val videoRepo: VideoRepository
) : ViewModel() {
    data class UiState(
        val detail: BangumiDetail? = null,
        val loading: Boolean = true,
        val error: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load(seasonId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            videoRepo.getBangumiDetail(seasonId)
                .onSuccess { d -> _state.update { it.copy(detail = d, loading = false) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message ?: "加载失败") } }
        }
    }

    fun toggleFollow() {
        val current = _state.value.detail ?: return
        val target = !current.isFollowed
        viewModelScope.launch {
            videoRepo.toggleFollowBangumi(current.seasonId, target).onSuccess { followed ->
                _state.update { it.copy(detail = current.copy(isFollowed = followed)) }
            }
        }
    }
}

@Composable
fun BangumiDetailScreen(
    seasonId: Long,
    onPlayEpisode: (BangumiEpisode) -> Unit,
    viewModel: BangumiDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(seasonId) { viewModel.load(seasonId) }

    when {
        state.loading && state.detail == null -> WearLoadingBox("加载番剧...")
        state.error != null && state.detail == null -> WearErrorBox(state.error ?: "加载失败") { viewModel.load(seasonId) }
        else -> {
            val detail = state.detail ?: return
            BiliListScreen(title = detail.title) { spec ->
                item {
                    Card(
                        onClick = {},
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (detail.coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = detail.coverUrl,
                                    contentDescription = detail.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val meta = buildList {
                                if (detail.score.isNotBlank()) add("评分 ${detail.score}")
                                if (detail.statusText.isNotBlank()) add(detail.statusText)
                            }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (detail.evaluate.isNotBlank()) {
                                Text(
                                    text = detail.evaluate,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                item {
                    Button(
                        onClick = { viewModel.toggleFollow() },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = if (detail.isFollowed) {
                            ButtonDefaults.filledTonalButtonColors()
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        icon = {
                            Icon(
                                if (detail.isFollowed) BiliIcons.Star else BiliIcons.StarBorder,
                                contentDescription = null
                            )
                        },
                        label = { Text(if (detail.isFollowed) "已追番" else "追番") }
                    )
                }
                if (detail.seasons.size > 1) {
                    item {
                        Text(
                            text = "系列季",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(detail.seasons, key = { "s_${it.seasonId}" }) { season ->
                        val active = season.seasonId == detail.seasonId
                        Button(
                            onClick = { if (!active) viewModel.load(season.seasonId) },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) },
                            colors = if (active) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                            label = { Text(season.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
                item {
                    Text(
                        text = "选集 (${detail.episodes.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(detail.episodes, key = { it.epId }) { ep ->
                    val label = if (ep.longTitle.isNotBlank()) "第${ep.title}话 ${ep.longTitle}" else ep.title
                    Button(
                        onClick = { onPlayEpisode(ep) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) },
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        secondaryLabel = ep.badge.takeIf { it.isNotBlank() }?.let { { Text(it) } }
                    )
                }
            }
        }
    }
}
