package cn.satinau.bilitanuki.ui.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import coil3.compose.AsyncImage
import cn.satinau.bilitanuki.core.util.FormatUtil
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
            Card(
                onClick = { onOpenLive(room) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BiliUserAvatar(
                        avatarUrl = room.avatarUrl.ifBlank { room.coverUrl },
                        name = room.uname,
                        size = 32.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                append(room.uname)
                                if (room.areaName.isNotBlank()) append(" · ").append(room.areaName)
                            },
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

// ==================== 搜索页 ====================
@HiltViewModel
class SearchViewModel @Inject constructor(private val repo: SocialRepository) : ViewModel() {
    val history = repo.observeSearchHistory().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val results = MutableStateFlow<List<VideoCard>>(emptyList())
    val userResults = MutableStateFlow<List<UserSummary>>(emptyList())
    val searchType = MutableStateFlow("video")
    val currentQuery = MutableStateFlow("")
    val loading = MutableStateFlow(false)

    fun search(keyword: String) = viewModelScope.launch {
        currentQuery.value = keyword
        loading.value = true
        if (searchType.value == "bili_user") {
            repo.searchUsers(keyword).onSuccess { userResults.value = it }
        } else {
            repo.searchVideos(keyword, searchType.value).onSuccess { results.value = it }
        }
        loading.value = false
    }

    fun clearHistory() = viewModelScope.launch { repo.clearSearchHistory() }
}

@Composable
fun SearchScreen(
    onOpenVideo: (VideoCard) -> Unit,
    onOpenUser: (Long) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val userResults by viewModel.userResults.collectAsStateWithLifecycle()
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
                    listOf("video" to "视频", "media_bangumi" to "番剧", "bili_user" to "UP主").forEach { (k, label) ->
                        TextToggleButton(
                            checked = type == k,
                            onCheckedChange = {
                                viewModel.searchType.value = k
                                if (query.isNotBlank()) viewModel.search(query)
                            },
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
        if (loading) {
            item { CircularProgressIndicator() }
        } else if (type == "bili_user" && userResults.isNotEmpty()) {
            items(userResults, key = { it.mid }) { u ->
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
                            Text(
                                text = "${FormatUtil.toWan(u.followerCount)}粉丝" + if (u.sign.isNotBlank()) " · ${u.sign}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else if (type != "bili_user" && results.isNotEmpty()) {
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
                    icon = { Icon(BiliIcons.History, contentDescription = null) },
                    label = { Text(item.keyword) }
                )
            }
            item {
                CompactButton(
                    onClick = { viewModel.clearHistory() },
                    modifier = Modifier.transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    label = { Text("清空历史") }
                )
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
    onOpenDynamicDetail: (String) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenLive: () -> Unit,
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
            onLoadMore = { viewModel.load(false) }
        ) { spec ->
            item(key = "dynamic_toolbar") {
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
                        FilledTonalIconButton(
                            onClick = onOpenLive,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(BiliIcons.LiveTv, contentDescription = "关注直播", modifier = Modifier.size(20.dp))
                        }
                        WearRemoteInputButton(
                            label = "发布动态",
                            promptHint = "分享此刻想法...",
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            onResult = { viewModel.sendDynamic(it) }
                        )
                    }
                }
            }
            items(items, key = { it.id }) { dyn ->
                DynamicFeedCard(
                    dyn = dyn,
                    transformationSpec = spec,
                    onOpenDynamicDetail = onOpenDynamicDetail,
                    onOpenVideo = onOpenVideo,
                    onOpenUser = onOpenUser
                )
            }
        }
    }
}

@Composable
fun TransformingLazyColumnItemScope.DynamicFeedCard(
    dyn: DynamicItem,
    transformationSpec: TransformationSpec,
    onOpenDynamicDetail: (String) -> Unit,
    onOpenVideo: (VideoCard) -> Unit,
    onOpenUser: (Long) -> Unit
) {
    var viewingImages by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }

    Card(
        onClick = {
            if (dyn.id.isNotBlank()) {
                onOpenDynamicDetail(dyn.id)
            } else if (dyn.linkedVideo != null) {
                onOpenVideo(dyn.linkedVideo)
            } else {
                onOpenUser(dyn.author.mid)
            }
        },
        modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
        transformation = remember(transformationSpec) { SurfaceTransformation(transformationSpec) }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BiliUserAvatar(
                    avatarUrl = dyn.author.avatarUrl,
                    name = dyn.author.name,
                    size = 30.dp,
                    onClick = { if (dyn.author.mid > 0L) onOpenUser(dyn.author.mid) }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dyn.author.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (dyn.pubTimeText.isNotBlank()) {
                        Text(
                            text = dyn.pubTimeText,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (dyn.title.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = dyn.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (dyn.text.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = dyn.text,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 17.sp,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }
            dyn.linkedVideo?.let { v ->
                Spacer(Modifier.height(6.dp))
                DynamicVideoMiniCard(video = v, onClick = { onOpenVideo(v) })
            }
            if (dyn.images.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                DynamicImagePreview(images = dyn.images, onClick = { viewingImages = dyn.images to 0 })
            }
            dyn.forwarded?.let { orig ->
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (orig.author.name.isNotBlank()) {
                        Text(
                            text = "@${orig.author.name}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (orig.title.isNotBlank()) {
                        Text(
                            text = orig.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (orig.text.isNotBlank()) {
                        Text(
                            text = orig.text,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    orig.linkedVideo?.let { ov ->
                        DynamicVideoMiniCard(video = ov, onClick = { onOpenVideo(ov) })
                    }
                    if (orig.images.isNotEmpty()) {
                        DynamicImagePreview(images = orig.images, onClick = { viewingImages = orig.images to 0 })
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "赞 ${FormatUtil.toWan(dyn.likeCount.toLong())} · 评 ${FormatUtil.toWan(dyn.commentCount.toLong())}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    viewingImages?.let { (urls, idx) ->
        BiliImageViewerDialog(imageUrls = urls, initialIndex = idx, onDismiss = { viewingImages = null })
    }
}

@Composable
private fun DynamicVideoMiniCard(
    video: VideoCard,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (video.coverUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                AsyncImage(
                    model = toWearThumbUrl(video.coverUrl, 192, 126),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (video.durationText.isNotBlank()) {
                    Text(
                        text = video.durationText,
                        fontSize = 9.sp,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xAA000000))
                            .padding(horizontal = 3.dp, vertical = 0.5.dp)
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (video.viewText.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = video.viewText,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DynamicImagePreview(
    images: List<String>,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = toWearThumbUrl(images.first(), 320, 180),
            contentDescription = "动态图片",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (images.size > 1) {
            Text(
                text = "共${images.size}张图",
                fontSize = 10.sp,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xAA000000))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

// ==================== 动态详情页（参考哔哩终端 DynamicInfoActivity） ====================
@HiltViewModel
class DynamicDetailViewModel @Inject constructor(private val repo: SocialRepository) : ViewModel() {
    val detail = MutableStateFlow<DynamicItem?>(null)
    val loading = MutableStateFlow(true)
    val error = MutableStateFlow<String?>(null)

    fun load(dynamicId: String) = viewModelScope.launch {
        loading.value = true
        error.value = null
        repo.getDynamicDetail(dynamicId)
            .onSuccess { detail.value = it }
            .onFailure { error.value = it.message ?: "加载动态详情失败" }
        loading.value = false
    }
}

@Composable
fun DynamicDetailScreen(
    dynamicId: String,
    onOpenVideo: (VideoCard) -> Unit,
    onOpenReplies: (Long, Int, Long) -> Unit,
    onOpenUser: (Long) -> Unit,
    onOpenOpus: (Long) -> Unit,
    viewModel: DynamicDetailViewModel = hiltViewModel()
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(dynamicId) { viewModel.load(dynamicId) }

    when {
        loading -> WearLoadingBox("加载动态详情...")
        error != null || detail == null -> WearErrorBox(error ?: "动态不存在") { viewModel.load(dynamicId) }
        else -> {
            val dyn = detail!!
            var viewingImages by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
            BiliListScreen(
                title = "动态详情",
                edgeButtonText = if (dyn.commentId > 0L) "评论 (${FormatUtil.toWan(dyn.commentCount.toLong())})" else null,
                onEdgeButtonClick = if (dyn.commentId > 0L) {
                    { onOpenReplies(dyn.commentId, dyn.commentType, dyn.author.mid) }
                } else null
            ) { spec ->
                item {
                    Card(
                        onClick = { if (dyn.author.mid > 0L) onOpenUser(dyn.author.mid) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = remember(spec) { SurfaceTransformation(spec) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BiliUserAvatar(avatarUrl = dyn.author.avatarUrl, name = dyn.author.name, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dyn.author.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (dyn.pubTimeText.isNotBlank()) {
                                    Text(
                                        text = dyn.pubTimeText,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                if (dyn.title.isNotBlank() || dyn.text.isNotBlank()) {
                    item {
                        Card(
                            onClick = {},
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (dyn.title.isNotBlank()) {
                                    Text(
                                        text = dyn.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (dyn.text.isNotBlank()) {
                                    Text(
                                        text = dyn.text,
                                        fontSize = 13.sp,
                                        lineHeight = 18.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
                dyn.linkedVideo?.let { v ->
                    item {
                        DynamicVideoMiniCard(video = v, onClick = { onOpenVideo(v) })
                    }
                }
                if (dyn.images.isNotEmpty()) {
                    itemsIndexed(dyn.images) { idx, img ->
                        AsyncImage(
                            model = toWearThumbUrl(img, 360, 240),
                            contentDescription = "动态图片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewingImages = dyn.images to idx }
                        )
                    }
                }
                dyn.forwarded?.let { orig ->
                    item {
                        Card(
                            onClick = { orig.linkedVideo?.let(onOpenVideo) },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (orig.author.name.isNotBlank()) {
                                    Text(
                                        text = "转发自 @${orig.author.name}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (orig.title.isNotBlank()) {
                                    Text(orig.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (orig.text.isNotBlank()) {
                                    Text(orig.text, fontSize = 12.sp, lineHeight = 17.sp)
                                }
                                orig.linkedVideo?.let { ov ->
                                    DynamicVideoMiniCard(video = ov, onClick = { onOpenVideo(ov) })
                                }
                                if (orig.images.isNotEmpty()) {
                                    DynamicImagePreview(images = orig.images, onClick = { viewingImages = orig.images to 0 })
                                }
                            }
                        }
                    }
                }
                if (dyn.opusId > 0L) {
                    item {
                        Button(
                            onClick = { onOpenOpus(dyn.opusId) },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = remember(spec) { SurfaceTransformation(spec) },
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            label = { Text("查看专栏全文") }
                        )
                    }
                }
            }
            viewingImages?.let { (urls, idx) ->
                BiliImageViewerDialog(imageUrls = urls, initialIndex = idx, onDismiss = { viewingImages = null })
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
fun OpusDetailScreen(
    opusId: Long,
    onOpenUser: (Long) -> Unit = {},
    viewModel: OpusViewModel = hiltViewModel()
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    LaunchedEffect(opusId) { viewModel.load(opusId) }

    if (loading) {
        WearLoadingBox("加载专栏图文...")
        return
    }
    val d = detail ?: return WearErrorBox("未找到图文内容") { viewModel.load(opusId) }
    var viewingImages by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    BiliListScreen(title = d.title) { spec ->
        item {
            Card(
                onClick = { if (d.author.mid > 0L) onOpenUser(d.author.mid) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BiliUserAvatar(avatarUrl = d.author.avatarUrl, name = d.author.name, size = 30.dp)
                    Text(d.author.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        items(d.paragraphs) { para ->
            Text(para, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
        itemsIndexed(d.images) { idx, img ->
            AsyncImage(
                model = toWearThumbUrl(img, 360, 240),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { viewingImages = d.images to idx }
            )
        }
    }
    viewingImages?.let { (urls, idx) ->
        BiliImageViewerDialog(imageUrls = urls, initialIndex = idx, onDismiss = { viewingImages = null })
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
                Card(
                    onClick = { onOpenPrivateChat(s.talkerId) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BiliUserAvatar(avatarUrl = s.avatarUrl, name = s.name, size = 32.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (s.unreadCount > 0) "${s.name} (${s.unreadCount})" else s.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (s.lastMessage.isNotBlank()) {
                                Text(
                                    text = s.lastMessage,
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
}

@Composable
fun NoticeListScreen(
    kind: String,
    onOpenUser: (Long) -> Unit = {},
    onOpenVideo: (VideoCard) -> Unit = {},
    onOpenReplies: (Long, Int) -> Unit = { _, _ -> },
    onOpenReplyDetail: (Long, Int, Long) -> Unit = { _, _, _ -> },
    viewModel: MessageViewModel = hiltViewModel()
) {
    val list by viewModel.notices.collectAsStateWithLifecycle()
    LaunchedEffect(kind) { viewModel.loadNotices(kind) }

    BiliListScreen(title = when (kind) { "at" -> "@我的"; "like" -> "收到的赞"; else -> "回复我的" }) { spec ->
        if (list.isEmpty()) {
            item {
                Text(
                    text = "暂无消息",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
        items(list, key = { it.id }) { n ->
            Card(
                onClick = {
                    when {
                        n.subjectId > 0L && n.replyType > 0 && n.rootRpid > 0L ->
                            onOpenReplyDetail(n.subjectId, n.replyType, n.rootRpid)
                        n.subjectId > 0L && n.replyType > 0 ->
                            onOpenReplies(n.subjectId, n.replyType)
                        n.targetAid > 0L || n.targetBvid.isNotBlank() ->
                            onOpenVideo(VideoCard(aid = n.targetAid, bvid = n.targetBvid, title = n.title))
                        n.mid > 0L ->
                            onOpenUser(n.mid)
                    }
                },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BiliUserAvatar(
                            avatarUrl = n.avatarUrl,
                            name = n.userName,
                            size = 28.dp,
                            onClick = { if (n.mid > 0L) onOpenUser(n.mid) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.userName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (n.timeText.isNotBlank()) {
                                Text(n.timeText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(n.content.ifBlank { n.title }, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun PrivateChatScreen(
    talkerId: Long,
    onOpenUser: (Long) -> Unit = {},
    onOpenVideo: (VideoCard) -> Unit = {},
    viewModel: MessageViewModel = hiltViewModel()
) {
    val msgs by viewModel.messages.collectAsStateWithLifecycle()
    LaunchedEffect(talkerId) { viewModel.loadChat(talkerId) }

    val peerTitle = msgs.firstOrNull { it.senderUid == talkerId }?.senderName?.takeIf { it.isNotBlank() } ?: "私信 $talkerId"
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    var viewingImage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(msgs.size) {
        if (msgs.isNotEmpty()) {
            // 滚到最底部（最新消息与发送按钮所在位置），越往上越早
            listState.scrollToItem(msgs.size + 1)
        }
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = remember(transformationSpec) { SurfaceTransformation(transformationSpec) }
                ) {
                    Text(peerTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            items(msgs, key = { it.msgKey }) { m ->
                Card(
                    onClick = {
                        when {
                            m.linkedVideo != null -> onOpenVideo(m.linkedVideo)
                            m.imageUrl.isNotBlank() -> viewingImage = m.imageUrl
                            m.senderUid > 0L -> onOpenUser(m.senderUid)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = remember(transformationSpec) { SurfaceTransformation(transformationSpec) }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BiliUserAvatar(
                                avatarUrl = m.senderAvatarUrl,
                                name = m.senderName,
                                size = 26.dp,
                                onClick = { if (m.senderUid > 0L) onOpenUser(m.senderUid) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = m.senderName.ifBlank { "UID ${m.senderUid}" },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (m.timestamp > 0L) {
                                    Text(
                                        text = FormatUtil.formatReplyTime(m.timestamp),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (m.linkedVideo != null) {
                            Spacer(Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { onOpenVideo(m.linkedVideo) }
                                    .padding(6.dp)
                            ) {
                                if (m.linkedVideo.coverUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = toWearThumbUrl(m.linkedVideo.coverUrl, 320, 180),
                                        contentDescription = m.linkedVideo.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = m.linkedVideo.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (m.imageUrl.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            AsyncImage(
                                model = toWearThumbUrl(m.imageUrl, 320, 200),
                                contentDescription = "图片消息",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewingImage = m.imageUrl }
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Text(m.content, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                WearRemoteInputButton(
                    label = "发送私信",
                    promptHint = "输入私信内容",
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
                    transformation = remember(transformationSpec) { SurfaceTransformation(transformationSpec) },
                    onResult = { viewModel.sendPm(talkerId, it) }
                )
            }
        }
    }

    viewingImage?.let { url ->
        BiliImageViewerDialog(imageUrls = listOf(url), onDismiss = { viewingImage = null })
    }
}
