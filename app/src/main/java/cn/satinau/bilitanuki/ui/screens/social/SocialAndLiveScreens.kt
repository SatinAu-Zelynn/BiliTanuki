package cn.satinau.bilitanuki.ui.screens.social

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.transformedHeight
import coil3.compose.AsyncImage
import cn.satinau.bilitanuki.data.repository.MessageRepository
import cn.satinau.bilitanuki.data.repository.SocialRepository
import cn.satinau.bilitanuki.model.*
import cn.satinau.bilitanuki.ui.components.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// ==================== 直播主页 ====================
@HiltViewModel
class LiveViewModel @Inject constructor(private val repo: SocialRepository) : ViewModel() {
    val recommend = MutableStateFlow<List<LiveRoom>>(emptyList())
    val following = MutableStateFlow<List<LiveRoom>>(emptyList())
    val loading = MutableStateFlow(true)
    val showFollowing = MutableStateFlow(false)

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        loading.value = true
        repo.getRecommendLive().onSuccess { recommend.value = it }
        repo.getFollowingLive().onSuccess { following.value = it }
        loading.value = false
    }
}

@Composable
fun LiveHomeScreen(
    onOpenLive: (LiveRoom) -> Unit,
    viewModel: LiveViewModel = hiltViewModel()
) {
    val rec by viewModel.recommend.collectAsStateWithLifecycle()
    val fol by viewModel.following.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val showFollowing by viewModel.showFollowing.collectAsStateWithLifecycle()

    if (loading) {
        WearLoadingBox("加载直播列表...")
        return
    }

    val list = if (showFollowing) fol else rec
    BiliListScreen(
        title = if (showFollowing) "关注的直播" else "推荐直播",
        edgeButtonText = if (showFollowing) "切到推荐" else "切到关注",
        onEdgeButtonClick = { viewModel.showFollowing.value = !showFollowing }
    ) { spec ->
        items(list, key = { it.roomId }) { room ->
            TitleCard(
                onClick = { onOpenLive(room) },
                title = { Text(room.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                subtitle = { Text("${room.uname} · ${room.areaName}") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
    }
}

// ==================== 搜索页 ====================
@HiltViewModel
class SearchViewModel @Inject constructor(private val repo: SocialRepository) : ViewModel() {
    val history = repo.observeSearchHistory().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val results = MutableStateFlow<List<VideoCard>>(emptyList())
    val searchType = MutableStateFlow("video")
    val currentQuery = MutableStateFlow("")
    val loading = MutableStateFlow(false)

    fun search(keyword: String) = viewModelScope.launch {
        currentQuery.value = keyword
        loading.value = true
        repo.searchVideos(keyword, searchType.value).onSuccess { results.value = it }
        loading.value = false
    }

    fun clearHistory() = viewModelScope.launch { repo.clearSearchHistory() }
}

@Composable
fun SearchScreen(
    onOpenVideo: (VideoCard) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val type by viewModel.searchType.collectAsStateWithLifecycle()
    val query by viewModel.currentQuery.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()

    BiliListScreen(title = if (query.isBlank()) "搜索" else "搜索: $query") { spec ->
        item {
            WearRemoteInputButton(
                label = "输入关键词搜索",
                promptHint = "搜索视频/番剧/UP主",
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                onResult = { viewModel.search(it) }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("video" to "视频", "media_bangumi" to "番剧", "article" to "专栏").forEach { (k, label) ->
                    CompactButton(
                        onClick = {
                            viewModel.searchType.value = k
                            if (query.isNotBlank()) viewModel.search(query)
                        },
                        label = { Text(if (type == k) "[$label]" else label) }
                    )
                }
            }
        }
        if (loading) {
            item { CircularProgressIndicator() }
        } else if (results.isNotEmpty()) {
            items(results, key = { it.bvid.ifBlank { it.aid.toString() + it.title } }) { video ->
                VideoMd3eCard(video = video, transformationSpec = spec) { onOpenVideo(video) }
            }
        } else if (history.isNotEmpty()) {
            item { ListSubHeader { Text("搜索历史") } }
            items(history, key = { it.keyword }) { item ->
                Button(
                    onClick = { viewModel.search(item.keyword) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                    label = { Text(item.keyword) }
                )
            }
            item {
                CompactButton(onClick = { viewModel.clearHistory() }, label = { Text("清空历史") })
            }
        }
    }
}

// ==================== 动态流 ====================
@HiltViewModel
class DynamicViewModel @Inject constructor(private val repo: SocialRepository) : ViewModel() {
    val items = MutableStateFlow<List<DynamicItem>>(emptyList())
    val loading = MutableStateFlow(true)
    val error = MutableStateFlow<String?>(null)
    private var offset = ""

    init { load(refresh = true) }

    fun load(refresh: Boolean = false) = viewModelScope.launch {
        loading.value = true
        if (refresh) offset = ""
        repo.getDynamicFeed(offset)
            .onSuccess { (list, next) ->
                offset = next
                items.value = if (refresh) list else items.value + list
                error.value = null
            }
            .onFailure { error.value = it.message }
        loading.value = false
    }

    fun sendDynamic(text: String) = viewModelScope.launch {
        repo.sendDynamic(text).onSuccess { load(refresh = true) }
    }
}

@Composable
fun DynamicFeedScreen(
    onOpenVideo: (VideoCard) -> Unit,
    onOpenReplies: (Long, Int) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenOpus: (Long) -> Unit,
    viewModel: DynamicViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    when {
        loading && items.isEmpty() -> WearLoadingBox("加载动态...")
        error != null && items.isEmpty() -> WearErrorBox(error!!) { viewModel.load(true) }
        else -> BiliListScreen(
            title = "动态",
            edgeButtonText = "加载更多",
            onEdgeButtonClick = { viewModel.load(false) }
        ) { spec ->
            item {
                WearRemoteInputButton(
                    label = "发布文字动态",
                    promptHint = "分享此刻想法...",
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    onResult = { viewModel.sendDynamic(it) }
                )
            }
            items(items, key = { it.id }) { dyn ->
                TitleCard(
                    onClick = {
                        when {
                            dyn.linkedVideo != null -> onOpenVideo(dyn.linkedVideo)
                            dyn.opusId > 0L -> onOpenOpus(dyn.opusId)
                            dyn.commentId > 0L -> onOpenReplies(dyn.commentId, dyn.commentType)
                            else -> onOpenUser(dyn.author.mid)
                        }
                    },
                    title = { Text(dyn.author.name, maxLines = 1) },
                    time = { Text(dyn.pubTimeText) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    if (dyn.text.isNotBlank()) {
                        Text(dyn.text, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                    dyn.linkedVideo?.let { v ->
                        Spacer(Modifier.height(4.dp))
                        Text("[视频] ${v.title}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 2)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("赞 ${dyn.likeCount} · 评 ${dyn.commentCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ==================== 图文/专栏详情 ====================
@HiltViewModel
class OpusViewModel @Inject constructor(private val repo: SocialRepository) : ViewModel() {
    val detail = MutableStateFlow<OpusDetail?>(null)
    val loading = MutableStateFlow(true)
    fun load(id: Long) = viewModelScope.launch {
        loading.value = true
        repo.getOpusDetail(id).onSuccess { detail.value = it }
        loading.value = false
    }
}

@Composable
fun OpusDetailScreen(opusId: Long, viewModel: OpusViewModel = hiltViewModel()) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    LaunchedEffect(opusId) { viewModel.load(opusId) }

    if (loading) {
        WearLoadingBox("加载专栏图文...")
        return
    }
    val d = detail ?: return WearErrorBox("未找到图文内容") { viewModel.load(opusId) }
    BiliListScreen(title = d.title) { spec ->
        item { ListSubHeader { Text("作者: ${d.author.name}") } }
        items(d.paragraphs) { para ->
            Text(para, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
        items(d.images) { img ->
            AsyncImage(
                model = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp))
            )
        }
    }
}

// ==================== 消息中心与私信 ====================
@HiltViewModel
class MessageViewModel @Inject constructor(private val repo: MessageRepository) : ViewModel() {
    val unread = MutableStateFlow(MessageUnread())
    val sessions = MutableStateFlow<List<PrivateSession>>(emptyList())
    val notices = MutableStateFlow<List<NoticeItem>>(emptyList())
    val messages = MutableStateFlow<List<PrivateMessage>>(emptyList())

    fun loadCenter() = viewModelScope.launch {
        repo.getUnread().onSuccess { unread.value = it }
        repo.getPrivateSessions().onSuccess { sessions.value = it }
    }

    fun loadNotices(kind: String) = viewModelScope.launch {
        repo.getNotices(kind).onSuccess { notices.value = it }
    }

    fun loadChat(talkerId: Long) = viewModelScope.launch {
        repo.getPrivateMessages(talkerId).onSuccess { messages.value = it }
    }

    fun sendPm(talkerId: Long, text: String) = viewModelScope.launch {
        repo.sendPrivateMessage(talkerId, text).onSuccess { loadChat(talkerId) }
    }
}

@Composable
fun MessageCenterScreen(
    onOpenNotice: (String) -> Unit,
    onOpenPrivateChat: (Long) -> Unit,
    viewModel: MessageViewModel = hiltViewModel()
) {
    val unread by viewModel.unread.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadCenter() }

    BiliListScreen(title = "消息中心") { spec ->
        item {
            Button(
                onClick = { onOpenNotice("reply") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("回复我的 (${unread.reply})") }
            )
        }
        item {
            Button(
                onClick = { onOpenNotice("at") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("@我的 (${unread.at})") }
            )
        }
        item {
            Button(
                onClick = { onOpenNotice("like") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("收到的赞 (${unread.like})") }
            )
        }
        if (sessions.isNotEmpty()) {
            item { ListSubHeader { Text("私信会话") } }
            items(sessions, key = { it.talkerId }) { s ->
                TitleCard(
                    onClick = { onOpenPrivateChat(s.talkerId) },
                    title = { Text(if (s.unreadCount > 0) "${s.name} (${s.unreadCount})" else s.name) },
                    subtitle = { Text(s.lastMessage, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                )
            }
        }
    }
}

@Composable
fun NoticeListScreen(kind: String, viewModel: MessageViewModel = hiltViewModel()) {
    val list by viewModel.notices.collectAsStateWithLifecycle()
    LaunchedEffect(kind) { viewModel.loadNotices(kind) }

    BiliListScreen(title = when (kind) { "at" -> "@我的"; "like" -> "收到的赞"; else -> "回复我的" }) { spec ->
        items(list, key = { it.id }) { n ->
            TitleCard(
                onClick = {},
                title = { Text(n.userName) },
                time = { Text(n.timeText) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                Text(n.content.ifBlank { n.title }, style = MaterialTheme.typography.bodySmall, maxLines = 3)
            }
        }
    }
}

@Composable
fun PrivateChatScreen(talkerId: Long, viewModel: MessageViewModel = hiltViewModel()) {
    val msgs by viewModel.messages.collectAsStateWithLifecycle()
    LaunchedEffect(talkerId) { viewModel.loadChat(talkerId) }

    BiliListScreen(title = "私信 UID $talkerId") { spec ->
        item {
            WearRemoteInputButton(
                label = "发送私信",
                promptHint = "输入私信内容",
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                onResult = { viewModel.sendPm(talkerId, it) }
            )
        }
        items(msgs, key = { it.msgKey }) { m ->
            TitleCard(
                onClick = {},
                title = { Text("UID ${m.senderUid}") },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                Text(m.content, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
