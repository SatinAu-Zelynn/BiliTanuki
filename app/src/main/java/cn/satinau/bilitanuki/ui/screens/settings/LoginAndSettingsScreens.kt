package cn.satinau.bilitanuki.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import cn.satinau.bilitanuki.BuildConfig
import cn.satinau.bilitanuki.R
import cn.satinau.bilitanuki.core.database.SavedAccountEntity
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.datastore.UserPreferences
import cn.satinau.bilitanuki.core.util.CrashHandler
import cn.satinau.bilitanuki.core.util.QrCodeGenerator
import cn.satinau.bilitanuki.data.repository.AuthRepository
import cn.satinau.bilitanuki.data.repository.UserRepository
import cn.satinau.bilitanuki.model.UserSummary
import cn.satinau.bilitanuki.ui.components.BiliIcons
import cn.satinau.bilitanuki.ui.components.BiliLevelBadge
import cn.satinau.bilitanuki.ui.components.BiliListScreen
import cn.satinau.bilitanuki.ui.components.BiliUserAvatar
import cn.satinau.bilitanuki.ui.components.Md3eExpressiveSlider
import cn.satinau.bilitanuki.ui.components.WearRemoteInputButton
import cn.satinau.bilitanuki.ui.navigation.WearRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// ==================== 二维码扫码登录 & Cookie 特殊登录 ====================
@HiltViewModel
class LoginViewModel @Inject constructor(private val authRepo: AuthRepository) : ViewModel() {
    val qrBitmap = MutableStateFlow<ImageBitmap?>(null)
    val statusText = MutableStateFlow("正在生成二维码...")
    val loginSuccess = MutableStateFlow(false)
    private var currentKey = ""

    init { generateQr() }

    fun generateQr() = viewModelScope.launch {
        statusText.value = "正在获取二维码..."
        authRepo.generateQrSession().onSuccess { session ->
            currentKey = session.qrcodeKey
            qrBitmap.value = withContext(Dispatchers.Default) { QrCodeGenerator.generate(session.qrUrl, 280) }
            statusText.value = "请用手机哔哩哔哩扫码"
            pollLoop()
        }.onFailure { statusText.value = "获取失败: ${it.message}" }
    }

    private suspend fun pollLoop() {
        while (currentKey.isNotBlank() && !loginSuccess.value) {
            delay(2500)
            when (val st = authRepo.pollQrLogin(currentKey)) {
                is AuthRepository.QrPollStatus.WaitingScan -> statusText.value = "等待扫码..."
                is AuthRepository.QrPollStatus.ScannedWaitingConfirm -> statusText.value = "已扫码，请在手机确认"
                is AuthRepository.QrPollStatus.Expired -> { statusText.value = "二维码已过期，点击刷新"; break }
                is AuthRepository.QrPollStatus.Success -> { statusText.value = "登录成功！"; loginSuccess.value = true; break }
                is AuthRepository.QrPollStatus.Error -> statusText.value = st.message
            }
        }
    }

    fun loginWithCookie(rawCookie: String, onDone: () -> Unit) = viewModelScope.launch {
        authRepo.loginWithRawCookie(rawCookie)
            .onSuccess { onDone() }
            .onFailure { statusText.value = "Cookie 无效: ${it.message}" }
    }
}

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onOpenSpecialLogin: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val qr by viewModel.qrBitmap.collectAsStateWithLifecycle()
    val status by viewModel.statusText.collectAsStateWithLifecycle()
    val success by viewModel.loginSuccess.collectAsStateWithLifecycle()

    LaunchedEffect(success) { if (success) onLoginSuccess() }

    BiliListScreen(
        title = "扫码登录",
        edgeButtonText = "刷新二维码",
        onEdgeButtonClick = { viewModel.generateQr() }
    ) { spec ->
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qr != null) {
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(8.dp)
                    ) {
                        Image(bitmap = qr!!, contentDescription = "登录二维码", modifier = Modifier.fillMaxSize())
                    }
                } else {
                    CircularProgressIndicator()
                }
            }
        }
        item {
            Text(status, style = MaterialTheme.typography.labelMedium)
        }
        item {
            Button(
                onClick = onOpenSpecialLogin,
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text("特殊登录 (Cookie)") }
            )
        }
    }
}

@Composable
fun SpecialLoginScreen(onSuccess: () -> Unit, viewModel: LoginViewModel = hiltViewModel()) {
    val status by viewModel.statusText.collectAsStateWithLifecycle()
    BiliListScreen(title = "Cookie 登录") { spec ->
        item {
            WearRemoteInputButton(
                label = "输入完整 Cookie",
                promptHint = "包含 SESSDATA 与 DedeUserID",
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                onResult = { viewModel.loginWithCookie(it, onSuccess) }
            )
        }
        item { Text(status, style = MaterialTheme.typography.bodySmall) }
    }
}

// ==================== 全量设置中心 ====================
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefsRepo: AppPreferencesRepository,
    private val userRepo: UserRepository,
    val crashHandler: CrashHandler
) : ViewModel() {
    val prefs = prefsRepo.preferencesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())
    val authorProfile = MutableStateFlow<UserSummary?>(null)

    fun loadAuthor(mid: Long = 1502522588L) = viewModelScope.launch {
        if (authorProfile.value != null) return@launch
        userRepo.getUserInfo(mid).onSuccess { authorProfile.value = it }
    }

    fun setBool(key: String, value: Boolean) = viewModelScope.launch { prefsRepo.updateBoolean(key, value) }
    fun setInt(key: String, value: Int) = viewModelScope.launch { prefsRepo.updateInt(key, value) }
    fun setStr(key: String, value: String) = viewModelScope.launch { prefsRepo.updateString(key, value) }
    fun setFloat(key: String, value: Float) = viewModelScope.launch { prefsRepo.updateFloat(key, value) }

    fun moveMenuItem(index: Int, delta: Int) = viewModelScope.launch {
        val list = prefs.value.menuSortOrder.toMutableList()
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target != index) {
            val item = list.removeAt(index)
            list.add(target, item)
            prefsRepo.updateMenuOrder(list)
        }
    }
}

@Composable
fun SettingsMainScreen(onNavigate: (String) -> Unit) {
    BiliListScreen(title = "设置中心") { spec ->
        val itemsList = listOf(
            Triple("账号管理", WearRoutes.ACCOUNTS, BiliIcons.Person),
            Triple("菜单与排序设置", WearRoutes.SETTINGS_MENU_SORT, BiliIcons.Reorder),
            Triple("播放器与弹幕设置", WearRoutes.SETTINGS_PLAYER, BiliIcons.PlayCircle),
            Triple("默认清晰度设置", WearRoutes.SETTINGS_QUALITY, BiliIcons.HighQuality),
            Triple("界面与偏好设置", WearRoutes.SETTINGS_PREF, BiliIcons.Palette),
            Triple("关于与诊断", WearRoutes.SETTINGS_ABOUT, BiliIcons.Info)
        )
        items(itemsList) { (label, route, icon) ->
            Button(
                onClick = { onNavigate(route) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                colors = ButtonDefaults.filledTonalButtonColors(),
                icon = { Icon(icon, contentDescription = null) },
                label = { Text(label) }
            )
        }
    }
}

@HiltViewModel
class AccountManagementViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    prefsRepo: AppPreferencesRepository
) : ViewModel() {
    val accounts: StateFlow<List<SavedAccountEntity>> = authRepo.observeSavedAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val currentMid: StateFlow<Long> = prefsRepo.preferencesFlow.map { it.mid }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    fun switchAccount(mid: Long) = viewModelScope.launch {
        authRepo.switchAccount(mid)
    }

    fun removeAccount(mid: Long) = viewModelScope.launch {
        authRepo.removeSavedAccount(mid)
    }
}

@Composable
fun AccountManagementScreen(
    onAddAccount: () -> Unit,
    onSwitched: () -> Unit,
    viewModel: AccountManagementViewModel = hiltViewModel()
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val currentMid by viewModel.currentMid.collectAsStateWithLifecycle()

    BiliListScreen(
        title = "账号管理",
        edgeButtonText = "添加账号",
        onEdgeButtonClick = onAddAccount
    ) { spec ->
        if (accounts.isEmpty()) {
            item {
                Text(
                    text = "暂无已保存账号\n点击下方按钮登录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
        } else {
            items(accounts, key = { it.mid }) { acc ->
                val isCurrent = acc.mid == currentMid
                Card(
                    onClick = {
                        if (!isCurrent) {
                            viewModel.switchAccount(acc.mid)
                            onSwitched()
                        }
                    },
                    onLongClick = { viewModel.removeAccount(acc.mid) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    colors = if (isCurrent) {
                        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    } else {
                        CardDefaults.cardColors()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BiliUserAvatar(avatarUrl = acc.avatar, name = acc.name, size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = acc.name.ifBlank { "用户${acc.mid}" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isCurrent) "当前使用中 · 长按移除" else "UID: ${acc.mid} · 点击切换",
                                style = MaterialTheme.typography.labelSmall,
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
fun SettingsMenuSortScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    BiliListScreen(title = "菜单显示与排序") { spec ->
        item {
            SwitchButton(
                checked = prefs.showPopularMenu,
                onCheckedChange = { viewModel.setBool("menu_popular", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("显示热门") }
            )
        }
        item {
            SwitchButton(
                checked = prefs.showPreciousMenu,
                onCheckedChange = { viewModel.setBool("menu_precious", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("显示入站必刷") }
            )
        }
        item {
            SwitchButton(
                checked = prefs.showRankingMenu,
                onCheckedChange = { viewModel.setBool("menu_ranking", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("显示全站排行榜") }
            )
        }
        item {
            SwitchButton(
                checked = prefs.showLiveMenu,
                onCheckedChange = { viewModel.setBool("menu_live", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("显示直播") }
            )
        }
        item {
            SwitchButton(
                checked = prefs.showTimelineMenu,
                onCheckedChange = { viewModel.setBool("menu_timeline", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("显示番剧时间线") }
            )
        }
        item { ListSubHeader { Text("点击上移菜单顺序") } }
        itemsIndexed(prefs.menuSortOrder) { idx, key ->
            val label = when (key) {
                "recommend" -> "推荐"
                "popular" -> "热门"
                "precious" -> "入站必刷"
                "ranking" -> "全站排行榜"
                "live" -> "直播"
                "timeline" -> "番剧时间线"
                "search" -> "搜索"
                "dynamic" -> "动态"
                "myspace" -> "我的空间"
                "message" -> "消息中心"
                "local" -> "离线缓存"
                else -> key
            }
            Button(
                onClick = { viewModel.moveMenuItem(idx, -1) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text("${idx + 1}. $label") }
            )
        }
    }
}

@Composable
fun SettingsPlayerScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    BiliListScreen(title = "播放器与弹幕") { spec ->
        item {
            SwitchButton(
                checked = prefs.danmakuEnabled,
                onCheckedChange = { viewModel.setBool("danmaku_enabled", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("默认开启弹幕") }
            )
        }
        item {
            SwitchButton(
                checked = prefs.rememberDanmakuState,
                onCheckedChange = { viewModel.setBool("remember_danmaku_state", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("记忆弹幕开关状态") }
            )
        }
        item {
            val opacityPct = (prefs.danmakuOpacity * 100).toInt()
            Card(
                onClick = {},
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "弹幕不透明度",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "$opacityPct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Md3eExpressiveSlider(
                        value = prefs.danmakuOpacity.coerceIn(0.2f, 1.0f),
                        onValueChange = { viewModel.setFloat("danmaku_opacity", it) },
                        valueRange = 0.2f..1.0f,
                        steps = 7
                    )
                }
            }
        }
        item {
            SwitchButton(
                checked = prefs.playerMediaSessionEnable,
                onCheckedChange = { viewModel.setBool("player_media_session_enable", it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("启用 MediaSession") }
            )
        }
    }
}

@Composable
fun SettingsQualityScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val options = listOf(16 to "360P 流畅", 32 to "480P 清晰", 64 to "720P 高清", 80 to "1080P 高清")
    BiliListScreen(title = "默认清晰度") { spec ->
        items(options) { (qn, label) ->
            RadioButton(
                selected = prefs.defaultQualityQn == qn,
                onSelect = { viewModel.setInt("default_qn", qn) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
fun SettingsPrefScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    BiliListScreen(title = "界面与偏好") { spec ->
        val toggles = listOf(
            Triple("md3e_dynamic_color", "MD3E 系统动态取色", prefs.useDynamicColor),
            Triple("dynamic_update_check_enable", "后台检查动态更新", prefs.dynamicUpdateCheckEnable),
            Triple("message_update_check_enable", "后台检查未读消息", prefs.messageUpdateCheckEnable),
            Triple("no_vip_color", "隐藏大会员粉名", prefs.noVipColor),
            Triple("no_medal", "隐藏粉丝勋章", prefs.noMedal),
            Triple("link_enable", "启用正文链接解析", prefs.linkEnable),
            Triple("night_reminder_enable", "夜间护眼提醒", prefs.nightReminderEnable)
        )
        items(toggles) { (key, label, value) ->
            SwitchButton(
                checked = value,
                onCheckedChange = { viewModel.setBool(key, it) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text(label) }
            )
        }
    }
}

private const val APP_AUTHOR_UID = 1502522588L

@Composable
fun SettingsAboutScreen(
    onOpenCrashLog: () -> Unit,
    onOpenUser: (Long) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val appIconBitmap = remember(context) {
        runCatching {
            context.packageManager.getApplicationIcon(context.applicationInfo)
                .toBitmap(width = 144, height = 144)
                .asImageBitmap()
        }.getOrNull()
    }
    val author by viewModel.authorProfile.collectAsStateWithLifecycle()
    val columnState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    LaunchedEffect(Unit) { viewModel.loadAuthor(APP_AUTHOR_UID) }

    val layoutDirection = LocalLayoutDirection.current
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding() + 36.dp
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "about_app_header") {
                Card(
                    onClick = {},
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 8.dp),
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (appIconBitmap != null) {
                            Image(
                                bitmap = appIconBitmap,
                                contentDescription = "BiliTanuki",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Text(
                            text = "BiliTanuki",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "比狸比狸会一直热爱货币和战争！",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "版本 ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            item(key = "about_author") {
                val authorName = author?.name?.takeIf { it.isNotBlank() } ?: "UID $APP_AUTHOR_UID"
                Card(
                    onClick = { onOpenUser(APP_AUTHOR_UID) },
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BiliUserAvatar(
                            avatarUrl = author?.avatarUrl.orEmpty(),
                            name = authorName,
                            size = 34.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = authorName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                author?.let {
                                    BiliLevelBadge(level = it.level, isSeniorMember = it.isSeniorMember, height = 14.dp)
                                }
                            }
                            Text(
                                text = "软件作者 · 点击查看主页",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            item(key = "about_crash_log") {
                Button(
                    onClick = onOpenCrashLog,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = remember(spec) { SurfaceTransformation(spec) },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    label = { Text("查看崩溃诊断日志") }
                )
            }
        }
    }
}

@Composable
fun CrashLogScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    var log by remember { mutableStateOf("正在读取崩溃记录...") }
    LaunchedEffect(Unit) {
        log = withContext(Dispatchers.IO) { viewModel.crashHandler.readLastCrashLog() ?: "暂无崩溃记录" }
    }
    BiliListScreen(
        title = "崩溃日志",
        edgeButtonText = "清除日志",
        onEdgeButtonClick = {
            viewModel.crashHandler.clearCrashLog()
            log = "已清除"
        }
    ) { _ ->
        item { Text(log, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun TutorialScreen() {
    BiliListScreen(title = "手势与操作指南") { spec ->
        val tips = listOf(
            "左向右滑" to "Wear OS 原生右滑返回上一页",
            "旋转表冠" to "列表快速滚动；播放视频时直接调节音量",
            "底部贴边按钮" to "MD3E EdgeButton 随列表滚动平滑形变，执行主操作",
            "语音/键盘输入" to "搜索、评论、动态、私信均调用系统原生 RemoteInput"
        )
        items(tips) { (t, d) ->
            TitleCard(
                onClick = {},
                title = { Text(t) },
                subtitle = { Text(d) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
    }
}
