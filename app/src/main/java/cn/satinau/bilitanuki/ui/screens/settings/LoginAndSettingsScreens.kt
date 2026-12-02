package cn.satinau.bilitanuki.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.transformedHeight
import cn.satinau.bilitanuki.BuildConfig
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.datastore.UserPreferences
import cn.satinau.bilitanuki.core.util.CrashHandler
import cn.satinau.bilitanuki.core.util.QrCodeGenerator
import cn.satinau.bilitanuki.data.repository.AuthRepository
import cn.satinau.bilitanuki.ui.components.BiliListScreen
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
    val crashHandler: CrashHandler
) : ViewModel() {
    val prefs = prefsRepo.preferencesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun setBool(key: String, value: Boolean) = viewModelScope.launch { prefsRepo.updateBoolean(key, value) }
    fun setInt(key: String, value: Int) = viewModelScope.launch { prefsRepo.updateInt(key, value) }
    fun setStr(key: String, value: String) = viewModelScope.launch { prefsRepo.updateString(key, value) }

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
            Triple("菜单与排序设置", WearRoutes.SETTINGS_MENU_SORT, Icons.Rounded.Reorder),
            Triple("播放器与弹幕设置", WearRoutes.SETTINGS_PLAYER, Icons.Rounded.PlayCircle),
            Triple("默认清晰度设置", WearRoutes.SETTINGS_QUALITY, Icons.Rounded.HighQuality),
            Triple("界面与偏好设置", WearRoutes.SETTINGS_PREF, Icons.Rounded.Palette),
            Triple("关于与诊断", WearRoutes.SETTINGS_ABOUT, Icons.Rounded.Info)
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
            Button(
                onClick = { viewModel.moveMenuItem(idx, -1) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text("${idx + 1}. $key") }
            )
        }
    }
}

@Composable
fun SettingsPlayerScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    BiliListScreen(title = "播放器与弹幕") { spec ->
        val players = listOf("terminalPlayer" to "内置 Media3 播放器", "mtvPlayer" to "小电视播放器", "aliangPlayer" to "凉腕播放器")
        items(players) { (k, label) ->
            RadioButton(
                selected = prefs.selectedPlayer == k,
                onSelect = { viewModel.setStr("player", k) },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text(label) }
            )
        }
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

@Composable
fun SettingsAboutScreen(
    onOpenCrashLog: () -> Unit,
    onOpenTutorial: () -> Unit
) {
    BiliListScreen(title = "关于 BiliTanuki") { spec ->
        item {
            TitleCard(
                onClick = {},
                title = { Text("BiliTanuki") },
                subtitle = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("比狸比狸会一直热爱货币和战争！")
                        Text(
                            text = "版本 ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) }
            )
        }
        item {
            Button(
                onClick = onOpenTutorial,
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = remember(spec) { SurfaceTransformation(spec) },
                label = { Text("使用教程与手势说明") }
            )
        }
        item {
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
