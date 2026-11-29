package cn.satinau.biliclient.wear.ui.screens.feed

import android.app.Activity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.transformedHeight
import cn.satinau.biliclient.wear.core.datastore.AppPreferencesRepository
import cn.satinau.biliclient.wear.core.datastore.UserPreferences
import cn.satinau.biliclient.wear.data.repository.FeedRepository
import cn.satinau.biliclient.wear.model.TimelineDay
import cn.satinau.biliclient.wear.model.VideoCard
import cn.satinau.biliclient.wear.ui.components.*
import cn.satinau.biliclient.wear.ui.navigation.WearRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FeedType(val title: String) {
    RECOMMEND("推荐"),
    POPULAR("热门"),
    PRECIOUS("入站必刷"),
    RANKING("全站排行榜")
}

data class MenuEntry(
    val key: String,
    val label: String,
    val route: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

@HiltViewModel
class MainMenuViewModel @Inject constructor(
    prefsRepository: AppPreferencesRepository
) : ViewModel() {
    val prefs: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())
}

@Composable
fun MainMenuScreen(
    onNavigate: (String) -> Unit,
    viewModel: MainMenuViewModel = hiltViewModel()
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val menuItems = remember(prefs) {
        val base = prefs.menuSortOrder.toMutableList()
        if (!prefs.isLoggedIn) {
            base.add(0, "login")
            base.removeAll(listOf("dynamic", "message", "myspace"))
        }
        if (!prefs.showPopularMenu) base.remove("popular")
        if (!prefs.showPreciousMenu) base.remove("precious")
        if (!prefs.showRankingMenu) base.remove("ranking")
        if (!prefs.showLiveMenu) base.remove("live")
        if (!prefs.showTimelineMenu) base.remove("timeline")
        base.add("exit")
        base.mapNotNull { key -> mapMenuKey(key, prefs) }
    }

    BiliListScreen(
        title = "哔哩终端",
        edgeButtonText = "推荐首页",
        onEdgeButtonClick = { onNavigate(WearRoutes.RECOMMEND) }
    ) { spec ->
        items(menuItems, key = { it.key }) { entry ->
            Button(
                onClick = {
                    if (entry.key == "exit") {
                        (context as? Activity)?.finishAffinity()
                    } else {
                        onNavigate(entry.route)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .transformedHeight(this, spec),
                transformation = SurfaceTransformation(spec),
                colors = if (entry.key == "exit") {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                },
                icon = { Icon(entry.icon, contentDescription = null) },
                label = {
                    val text = if (entry.badgeCount > 0) "${entry.label} (${entry.badgeCount})" else entry.label
                    Text(text)
                }
            )
        }
    }
}

private fun mapMenuKey(key: String, prefs: UserPreferences): MenuEntry? = when (key) {
    "login" -> MenuEntry(key, "登录账号", WearRoutes.LOGIN, Icons.AutoMirrored.Rounded.Login)
    "recommend" -> MenuEntry(key, "推荐", WearRoutes.RECOMMEND, Icons.Rounded.Home)
    "popular" -> MenuEntry(key, "热门", WearRoutes.POPULAR, Icons.Rounded.LocalFireDepartment)
    "precious" -> MenuEntry(key, "入站必刷", WearRoutes.PRECIOUS, Icons.Rounded.AutoAwesome)
    "ranking" -> MenuEntry(key, "全站排行榜", WearRoutes.RANKING, Icons.Rounded.Leaderboard)
    "live" -> MenuEntry(key, "直播", WearRoutes.LIVE_HOME, Icons.Rounded.LiveTv)
    "timeline" -> MenuEntry(key, "番剧时间线", WearRoutes.TIMELINE, Icons.Rounded.CalendarMonth)
    "search" -> MenuEntry(key, "搜索", WearRoutes.SEARCH, Icons.Rounded.Search)
    "dynamic" -> MenuEntry(key, "动态", WearRoutes.DYNAMIC, Icons.Rounded.DynamicFeed, prefs.dynamicUpdateNum)
    "myspace" -> MenuEntry(key, "我的空间", WearRoutes.MY_SPACE, Icons.Rounded.Person)
    "message" -> MenuEntry(key, "消息", WearRoutes.MESSAGE, Icons.Rounded.Notifications, prefs.messageUpdateNum)
    "local" -> MenuEntry(key, "离线缓存", WearRoutes.LOCAL_CACHE, Icons.Rounded.DownloadDone)
    "settings" -> MenuEntry(key, "设置", WearRoutes.SETTINGS_MAIN, Icons.Rounded.Settings)
    "exit" -> MenuEntry(key, "退出应用", "", Icons.AutoMirrored.Rounded.ExitToApp)
    else -> null
}

@HiltViewModel
class VideoFeedViewModel @Inject constructor(
    private val feedRepository: FeedRepository
) : ViewModel() {
    data class UiState(
        val items: List<VideoCard> = emptyList(),
        val loading: Boolean = false,
        val error: String? = null,
        val page: Int = 1
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load(type: FeedType, refresh: Boolean = false) {
        if (_state.value.loading) return
        val nextPage = if (refresh) 1 else _state.value.page
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val result = when (type) {
                FeedType.RECOMMEND -> feedRepository.getRecommend(nextPage)
                FeedType.POPULAR -> feedRepository.getPopular(nextPage)
                FeedType.PRECIOUS -> feedRepository.getPrecious(nextPage)
                FeedType.RANKING -> feedRepository.getRanking()
            }
            result.onSuccess { list ->
                _state.update {
                    it.copy(
                        items = if (refresh) list else (it.items + list).distinctBy { v -> v.bvid.ifBlank { v.aid.toString() } },
                        loading = false,
                        page = nextPage + 1
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(loading = false, error = err.message ?: "加载失败") }
            }
        }
    }
}

@Composable
fun VideoFeedScreen(
    feedType: FeedType,
    onOpenVideo: (VideoCard) -> Unit,
    onOpenMenu: () -> Unit,
    viewModel: VideoFeedViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(feedType) {
        if (state.items.isEmpty()) viewModel.load(feedType, refresh = true)
    }

    when {
        state.loading && state.items.isEmpty() -> WearLoadingBox("正在加载${feedType.title}...")
        state.error != null && state.items.isEmpty() -> WearErrorBox(state.error!!) { viewModel.load(feedType, true) }
        else -> BiliListScreen(
            title = feedType.title,
            edgeButtonText = if (state.loading) "加载中..." else "加载更多",
            onEdgeButtonClick = { viewModel.load(feedType, refresh = false) }
        ) { spec ->
            item {
                CompactButton(
                    onClick = { viewModel.load(feedType, refresh = true) },
                    label = { Text("刷新") },
                    icon = { Icon(Icons.Rounded.Refresh, contentDescription = null) }
                )
            }
            items(state.items, key = { it.bvid.ifBlank { it.aid.toString() } }) { video ->
                VideoMd3eCard(video = video, transformationSpec = spec) {
                    onOpenVideo(video)
                }
            }
        }
    }
}

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val feedRepository: FeedRepository
) : ViewModel() {
    val days = MutableStateFlow<List<TimelineDay>>(emptyList())
    val loading = MutableStateFlow(true)
    val error = MutableStateFlow<String?>(null)

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            feedRepository.getTimeline()
                .onSuccess { days.value = it; error.value = null }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }
}

@Composable
fun TimelineScreen(
    onOpenSeason: (Long) -> Unit,
    viewModel: TimelineViewModel = hiltViewModel()
) {
    val days by viewModel.days.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    when {
        loading -> WearLoadingBox("加载新番时间表...")
        error != null -> WearErrorBox(error!!) { viewModel.refresh() }
        else -> BiliListScreen(title = "番剧时间线") { spec ->
            days.forEach { day ->
                item {
                    ListSubHeader(
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) {
                        Text(if (day.isToday) "${day.date} (今天)" else "${day.date} ${day.dayOfWeek}")
                    }
                }
                items(day.episodes) { ep ->
                    TitleCard(
                        onClick = { onOpenSeason(ep.seasonId) },
                        title = { Text(ep.title, maxLines = 2) },
                        subtitle = { Text("${ep.pubTime} · ${ep.pubIndex}") },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    )
                }
            }
        }
    }
}
