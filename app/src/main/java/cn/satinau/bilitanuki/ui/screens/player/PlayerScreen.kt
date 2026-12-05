package cn.satinau.bilitanuki.ui.screens.player

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.media.AudioManager
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.TextureView
import android.view.ViewConfiguration
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.rotary.onPreRotaryScrollEvent
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewConfigurationCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.transformedHeight
import cn.satinau.bilitanuki.core.database.PlaybackProgressDao
import cn.satinau.bilitanuki.core.database.PlaybackProgressEntity
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.network.BiliApiService
import cn.satinau.bilitanuki.core.util.FormatUtil
import cn.satinau.bilitanuki.data.repository.SocialRepository
import cn.satinau.bilitanuki.data.repository.VideoRepository
import cn.satinau.bilitanuki.model.DanmakuItem
import cn.satinau.bilitanuki.model.PlayStreamInfo
import cn.satinau.bilitanuki.model.SubtitleCue
import cn.satinau.bilitanuki.model.SubtitleTrack
import cn.satinau.bilitanuki.player.BiliExoPlayerFactory
import cn.satinau.bilitanuki.player.BiliPlaybackService
import cn.satinau.bilitanuki.player.DanmakuOverlayCanvas
import cn.satinau.bilitanuki.player.DanmakuXmlParser
import cn.satinau.bilitanuki.ui.components.BiliIcons
import cn.satinau.bilitanuki.ui.components.BiliListScreen
import cn.satinau.bilitanuki.ui.components.Md3eExpressiveSlider
import cn.satinau.bilitanuki.ui.components.WearErrorBox
import cn.satinau.bilitanuki.ui.components.WearLoadingBox
import cn.satinau.bilitanuki.ui.components.WearRemoteInputButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.sqrt

private enum class PlayerPickerMenu { NONE, SPEED, QUALITY, SUBTITLE, SEND_DANMAKU }

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val videoRepo: VideoRepository,
    private val socialRepo: SocialRepository,
    private val prefsRepo: AppPreferencesRepository,
    private val playbackProgressDao: PlaybackProgressDao,
    private val api: BiliApiService,
    val okHttpClient: OkHttpClient
) : ViewModel() {
    val stream = MutableStateFlow<PlayStreamInfo?>(null)
    val danmaku = MutableStateFlow<List<DanmakuItem>>(emptyList())
    val subtitleTracks = MutableStateFlow<List<SubtitleTrack>>(emptyList())
    val selectedSubtitleId = MutableStateFlow<Long?>(null)
    val subtitleCues = MutableStateFlow<List<SubtitleCue>>(emptyList())
    val loading = MutableStateFlow(true)
    val error = MutableStateFlow<String?>(null)
    val danmakuEnabled = MutableStateFlow(true)
    val danmakuOpacity = MutableStateFlow(0.8f)
    val audioOnly = MutableStateFlow(false)
    val repeatOne = MutableStateFlow(false)
    val playbackSpeed = MutableStateFlow(1.0f)

    fun load(
        aid: Long,
        bvid: String,
        cid: Long,
        title: String,
        isLive: Boolean,
        localPath: String,
        overrideQn: Int? = null,
        resumePositionMs: Long = 0L
    ) {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            val prefs = prefsRepo.current()
            danmakuEnabled.value = prefs.danmakuEnabled
            danmakuOpacity.value = prefs.danmakuOpacity

            val localSavedMs = if (!isLive && resumePositionMs <= 0L && cid > 0L) {
                runCatching {
                    val saved = playbackProgressDao.getByCid(cid)
                    if (saved != null && saved.positionMs > 3000L && (saved.durationMs <= 0L || saved.positionMs < saved.durationMs - 5000L)) {
                        saved.positionMs
                    } else 0L
                }.getOrDefault(0L)
            } else 0L

            if (localPath.isNotBlank()) {
                stream.value = PlayStreamInfo(
                    aid = aid, bvid = bvid, cid = cid, title = title,
                    videoUrl = "file://$localPath", isLocal = true,
                    lastPlayTimeMs = if (resumePositionMs > 0L) resumePositionMs else localSavedMs
                )
                loading.value = false
                return@launch
            }

            val res = if (isLive) {
                socialRepo.getLivePlayStream(aid)
            } else {
                videoRepo.getPlayStream(aid, bvid, cid, title, overrideQn ?: prefs.defaultQualityQn)
            }

            res.onSuccess { info ->
                val resolvedResume = when {
                    resumePositionMs > 0L -> resumePositionMs
                    info.lastPlayTimeMs > 0L -> info.lastPlayTimeMs
                    else -> localSavedMs
                }
                stream.value = if (resolvedResume > 0L) info.copy(lastPlayTimeMs = resolvedResume) else info
                if (!isLive && info.danmakuUrl.isNotBlank() && danmaku.value.isEmpty()) {
                    launch {
                        runCatching {
                            val bytes = api.downloadRawBytes(info.danmakuUrl).bytes()
                            danmaku.value = DanmakuXmlParser.parseDeflatedXml(bytes)
                        }
                    }
                }
                if (!isLive && aid > 0L && cid > 0L && subtitleTracks.value.isEmpty()) {
                    launch {
                        videoRepo.getSubtitleTracks(aid, cid).onSuccess { tracks ->
                            subtitleTracks.value = tracks
                        }
                    }
                }
            }.onFailure { error.value = it.message ?: "无法解析播放地址" }
            loading.value = false
        }
    }

    fun setDanmakuEnabled(enabled: Boolean) {
        danmakuEnabled.value = enabled
        viewModelScope.launch {
            if (prefsRepo.current().rememberDanmakuState) {
                prefsRepo.updateBoolean("danmaku_enabled", enabled)
            }
        }
    }

    fun selectSubtitleTrack(track: SubtitleTrack?) {
        selectedSubtitleId.value = track?.id
        if (track == null) {
            subtitleCues.value = emptyList()
            return
        }
        viewModelScope.launch {
            videoRepo.loadSubtitleCues(track.url).onSuccess { cues ->
                subtitleCues.value = cues
            }
        }
    }

    fun sendDanmaku(cid: Long, text: String, progressMs: Long) {
        val msg = text.trim()
        if (cid <= 0L || msg.isBlank()) return
        viewModelScope.launch {
            videoRepo.sendDanmaku(cid, msg, progressMs).onSuccess {
                danmaku.value = danmaku.value + DanmakuItem(timeMs = progressMs, text = msg)
            }
        }
    }

    private val historyReportScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun reportProgress(aid: Long, bvid: String, cid: Long, title: String, posMs: Long, durMs: Long, isLocal: Boolean) {
        if (cid <= 0L) return
        historyReportScope.launch {
            if (posMs > 0L) {
                runCatching {
                    playbackProgressDao.upsert(
                        PlaybackProgressEntity(
                            cid = cid,
                            aid = aid,
                            bvid = bvid,
                            title = title,
                            positionMs = posMs,
                            durationMs = durMs,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            if (!isLocal && aid > 0L) {
                videoRepo.reportProgress(aid, cid, (posMs / 1000L).coerceAtLeast(0L))
            }
        }
    }

    fun toggleAudioOnly(enabled: Boolean, currentPosMs: Long) {
        if (currentPosMs > 0L) {
            stream.value = stream.value?.copy(lastPlayTimeMs = currentPosMs)
        }
        audioOnly.value = enabled
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    aid: Long,
    bvid: String,
    cid: Long,
    title: String,
    isLive: Boolean,
    localPath: String,
    onClose: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val stream by viewModel.stream.collectAsStateWithLifecycle()
    val danmakuList by viewModel.danmaku.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val danmakuOn by viewModel.danmakuEnabled.collectAsStateWithLifecycle()
    val danmakuOpacity by viewModel.danmakuOpacity.collectAsStateWithLifecycle()
    val audioOnly by viewModel.audioOnly.collectAsStateWithLifecycle()
    val repeatOne by viewModel.repeatOne.collectAsStateWithLifecycle()
    val subtitleTracks by viewModel.subtitleTracks.collectAsStateWithLifecycle()
    val selectedSubtitleId by viewModel.selectedSubtitleId.collectAsStateWithLifecycle()
    val subtitleCues by viewModel.subtitleCues.collectAsStateWithLifecycle()
    val speed by viewModel.playbackSpeed.collectAsStateWithLifecycle()

    var showControls by remember { mutableStateOf(true) }
    var activePickerMenu by remember { mutableStateOf(PlayerPickerMenu.NONE) }
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1L) }

    // 真实视频宽高比（通过 Player.Listener.onVideoSizeChanged 精确更新，彻底避免比例异常）
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }

    // 双指捏合缩放与平移状态
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val isZoomed = zoomScale > 1.02f || panOffset != Offset.Zero

    // 左右滑动调节进度状态
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragTargetMs by remember { mutableLongStateOf(0L) }
    var isLongPressSpeed by remember { mutableStateOf(false) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    val coroutineScope = rememberCoroutineScope()

    // 表冠音量调节状态与视觉反馈（静默调节不弹出系统全屏音量页，采用右侧弧形贴边条）
    var volumePercent by remember { mutableIntStateOf(-1) }
    var volumeIndicatorTick by remember { mutableIntStateOf(0) }
    var rotaryAccumPx by remember { mutableFloatStateOf(0f) }
    var lastRotaryTimeMs by remember { mutableLongStateOf(0L) }

    val focusRequester = remember { FocusRequester() }
    val hostView = LocalView.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val scrollFactor = remember(context) {
        ViewConfigurationCompat.getScaledVerticalScrollFactor(ViewConfiguration.get(context), context)
            .coerceAtLeast(24f)
    }

    val handleRotaryVolume: (Float) -> Boolean = { scrollPixels ->
        if (scrollPixels == 0f) {
            false
        } else {
            val now = SystemClock.uptimeMillis()
            if (now - lastRotaryTimeMs > 350L) {
                rotaryAccumPx = 0f
            }
            lastRotaryTimeMs = now
            rotaryAccumPx += scrollPixels
            val stepPx = (scrollFactor * 0.35f).coerceIn(12f, 28f)
            val steps = (rotaryAccumPx / stepPx).toInt()
            if (steps != 0) {
                rotaryAccumPx -= steps * stepPx
                val deltaVol = steps
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                val targetVol = (curVol + deltaVol).coerceIn(0, maxVol)
                // flags = 0 避免触发 Wear OS 系统全屏「媒体音量」弹窗抢占焦点
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                volumePercent = ((targetVol.toFloat() / maxVol.toFloat()) * 100f).toInt()
                volumeIndicatorTick++
            }
            true
        }
    }
    val latestHandleRotaryVolume by rememberUpdatedState(handleRotaryVolume)

    LaunchedEffect(volumeIndicatorTick) {
        if (volumeIndicatorTick > 0) {
            delay(1500)
            volumePercent = -1
        }
    }

    LaunchedEffect(aid, cid, localPath) {
        viewModel.load(aid, bvid, cid, title, isLive, localPath)
    }

    when {
        loading -> WearLoadingBox("正在解析流媒体...")
        error != null || stream == null -> WearErrorBox(error ?: "播放失败") {
            viewModel.load(aid, bvid, cid, title, isLive, localPath)
        }
        else -> {
            val activeStream = stream!!
            val exoPlayer: ExoPlayer = remember(activeStream, audioOnly) {
                BiliExoPlayerFactory.buildAndPrepare(context, viewModel.okHttpClient, activeStream, audioOnly).also {
                    it.setPlaybackSpeed(speed)
                    it.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                }
            }
            LaunchedEffect(exoPlayer, repeatOne) {
                exoPlayer.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            }

            // 默认不后台播放（切后台/息屏自动暂停），仅在开启「听视频」模式时允许后台继续播放
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, exoPlayer) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP && !viewModel.audioOnly.value) {
                        exoPlayer.pause()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            // 监听真实视频尺寸，实时更新圆屏内接矩形比例
            DisposableEffect(exoPlayer) {
                val listener = object : Player.Listener {
                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        if (videoSize.width > 0 && videoSize.height > 0) {
                            val ratio = (videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                            if (ratio in 0.25f..4.0f) {
                                videoAspectRatio = ratio
                            }
                        }
                    }
                }
                exoPlayer.addListener(listener)
                onDispose {
                    exoPlayer.removeListener(listener)
                    if (!isLive) {
                        viewModel.reportProgress(
                            aid, bvid, cid, activeStream.title,
                            exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L),
                            activeStream.isLocal
                        )
                    }
                    exoPlayer.clearVideoSurface()
                    // 仅音频模式支持退出页面后在 Wear OS 系统媒体控制中继续后台播放；普通模式退出即清除系统媒体卡片
                    if (!viewModel.audioOnly.value) {
                        exoPlayer.pause()
                        exoPlayer.stop()
                        exoPlayer.clearMediaItems()
                        context.stopService(Intent(context, BiliPlaybackService::class.java))
                    }
                }
            }

            // 视图层兜底监听表冠事件 + 屏蔽左边缘系统返回手势区域
            DisposableEffect(hostView, activePickerMenu) {
                if (activePickerMenu == PlayerPickerMenu.NONE) {
                    hostView.isFocusable = true
                    hostView.isFocusableInTouchMode = true
                    hostView.requestFocus()
                    val updateExclusion = {
                        if (hostView.width > 0 && hostView.height > 0) {
                            // Android 单侧边缘排除手势总高限制为 200dp，居中计算以保护播放器中央常用右滑区域
                            val maxH = (200f * hostView.resources.displayMetrics.density).toInt().coerceAtMost(hostView.height)
                            val top = ((hostView.height - maxH) / 2).coerceAtLeast(0)
                            val bottom = (top + maxH).coerceAtMost(hostView.height)
                            hostView.systemGestureExclusionRects = listOf(Rect(0, top, hostView.width, bottom))
                        }
                    }
                    updateExclusion()
                    val layoutListener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                        updateExclusion()
                    }
                    hostView.addOnLayoutChangeListener(layoutListener)
                    val listener = android.view.View.OnGenericMotionListener { _, ev ->
                        if (ev.action == MotionEvent.ACTION_SCROLL &&
                            ev.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)
                        ) {
                            val px = -ev.getAxisValue(MotionEvent.AXIS_SCROLL) * scrollFactor
                            latestHandleRotaryVolume(px)
                        } else {
                            false
                        }
                    }
                    hostView.setOnGenericMotionListener(listener)
                    onDispose {
                        hostView.setOnGenericMotionListener(null)
                        hostView.removeOnLayoutChangeListener(layoutListener)
                        hostView.systemGestureExclusionRects = emptyList()
                    }
                } else {
                    onDispose {}
                }
            }

            LaunchedEffect(exoPlayer, activePickerMenu, showControls) {
                if (activePickerMenu == PlayerPickerMenu.NONE) {
                    runCatching { focusRequester.requestFocus() }
                    delay(260)
                    runCatching { focusRequester.requestFocus() }
                }
            }

            LaunchedEffect(exoPlayer) {
                var ticksSinceReport = 0
                if (!isLive) {
                    viewModel.reportProgress(
                        aid, bvid, cid, activeStream.title,
                        activeStream.lastPlayTimeMs, exoPlayer.duration.coerceAtLeast(0L),
                        activeStream.isLocal
                    )
                }
                while (true) {
                    isPlaying = exoPlayer.isPlaying
                    if (!isDraggingSeek) {
                        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    }
                    durationMs = exoPlayer.duration.coerceAtLeast(1L)
                    if (!isLive && isPlaying) {
                        ticksSinceReport++
                        if (ticksSinceReport >= 28) { // 约每 10 秒同步一次播放进度
                            ticksSinceReport = 0
                            viewModel.reportProgress(
                                aid, bvid, cid, activeStream.title,
                                positionMs, durationMs, activeStream.isLocal
                            )
                        }
                    }
                    delay(350)
                }
            }

            val displayPosMs = if (isDraggingSeek) dragTargetMs else positionMs
            val progressFraction = (displayPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

            ScreenScaffold(timeText = {}) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        // 注意：onPreRotaryScrollEvent / onRotaryScrollEvent 必须位于 focusRequester + focusable 之前才能接收到表冠事件
                        .onPreRotaryScrollEvent { event -> handleRotaryVolume(event.verticalScrollPixels) }
                        .onRotaryScrollEvent { event -> handleRotaryVolume(event.verticalScrollPixels) }
                        .focusRequester(focusRequester)
                        .focusable()
                    // 单击立即切换控制层；280ms 内双击立即暂停/播放（不注册 onDoubleTap，避免单击延时）；长按 2.0x 倍速播放
                    .pointerInput(exoPlayer, isLive, speed) {
                        detectTapGestures(
                            onTap = {
                                val now = SystemClock.uptimeMillis()
                                if (now - lastTapTimeMs <= 280L) {
                                    lastTapTimeMs = 0L
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                } else {
                                    lastTapTimeMs = now
                                    showControls = !showControls
                                }
                            },
                            onPress = {
                                val speedJob = if (!isLive) {
                                    coroutineScope.launch {
                                        delay(380)
                                        if (!isDraggingSeek && exoPlayer.isPlaying) {
                                            isLongPressSpeed = true
                                            exoPlayer.setPlaybackSpeed(2.0f)
                                        }
                                    }
                                } else null
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    speedJob?.cancel()
                                    if (isLongPressSpeed) {
                                        isLongPressSpeed = false
                                        exoPlayer.setPlaybackSpeed(speed)
                                    }
                                }
                            }
                        )
                    }
                    // 统一手势处理：双指捏合缩放 + 放大后单指平移 + 未放大时单指左右滑动调进度
                    .pointerInput(exoPlayer, isLive, durationMs, hostView) {
                        fun disallowParentsIntercept(disallow: Boolean) {
                            var p = hostView.parent
                            while (p != null) {
                                p.requestDisallowInterceptTouchEvent(disallow)
                                p = p.parent
                            }
                        }
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            disallowParentsIntercept(true)
                            var horizontalScrubbing = false
                            var multiTouchDetected = false
                            var totalDragX = 0f
                            var totalDragY = 0f

                            try {
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount == 0) break
                                    disallowParentsIntercept(true)

                                if (pressedCount >= 2) {
                                    multiTouchDetected = true
                                    if (horizontalScrubbing) {
                                        isDraggingSeek = false
                                        horizontalScrubbing = false
                                    }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    if (zoomChange != 1f || panChange != Offset.Zero) {
                                        val nextScale = (zoomScale * zoomChange).coerceIn(1f, 3.0f)
                                        zoomScale = nextScale
                                        if (nextScale <= 1.02f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            val maxPanX = size.width * (nextScale - 1f) * 0.5f
                                            val maxPanY = size.height * (nextScale - 1f) * 0.5f
                                            panOffset = Offset(
                                                x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                                y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                            )
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                } else if (!multiTouchDetected) {
                                    val change = event.changes.first()
                                    val delta = change.position - change.previousPosition
                                    if (zoomScale > 1.02f) {
                                        // 放大状态下支持单指拖动画面查看细节
                                        if (delta != Offset.Zero) {
                                            val maxPanX = size.width * (zoomScale - 1f) * 0.5f
                                            val maxPanY = size.height * (zoomScale - 1f) * 0.5f
                                            panOffset = Offset(
                                                x = (panOffset.x + delta.x).coerceIn(-maxPanX, maxPanX),
                                                y = (panOffset.y + delta.y).coerceIn(-maxPanY, maxPanY)
                                            )
                                            change.consume()
                                        }
                                    } else if (!isLive) {
                                        totalDragX += delta.x
                                        totalDragY += delta.y
                                        if (!horizontalScrubbing && abs(totalDragX) > 6f && abs(totalDragX) > abs(totalDragY)) {
                                            horizontalScrubbing = true
                                            isDraggingSeek = true
                                            dragTargetMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                            change.consume()
                                        }
                                        if (horizontalScrubbing && delta.x != 0f) {
                                            change.consume()
                                            val screenWidth = size.width.coerceAtLeast(1)
                                            val scrubSpanMs = minOf(durationMs, 90_000L).coerceAtLeast(15_000L)
                                            val deltaMs = ((delta.x / screenWidth) * scrubSpanMs).toLong()
                                            dragTargetMs = (dragTargetMs + deltaMs).coerceIn(0L, durationMs)
                                        }
                                    }
                                }
                            }
                            } finally {
                                disallowParentsIntercept(false)
                            }

                            if (horizontalScrubbing && isDraggingSeek) {
                                exoPlayer.seekTo(dragTargetMs)
                                positionMs = dragTargetMs
                                isDraggingSeek = false
                                if (!isLive) {
                                    viewModel.reportProgress(
                                        aid, bvid, cid, activeStream.title,
                                        dragTargetMs, durationMs, activeStream.isLocal
                                    )
                                }
                            }
                        }
                    }
            ) {
                // 1. 圆屏精确内接矩形尺寸计算（参考哔哩终端，不额外裁切圆角，保证任意比例视频四角完整显示）
                val diameter = minOf(maxWidth, maxHeight)
                val r = videoAspectRatio
                val norm = sqrt(r * r + 1f)
                val safeVideoWidth = (diameter * r) / norm
                val safeVideoHeight = diameter / norm

                if (!audioOnly) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).also { tv ->
                                    exoPlayer.setVideoTextureView(tv)
                                }
                            },
                            update = { tv ->
                                exoPlayer.setVideoTextureView(tv)
                            },
                            modifier = Modifier
                                .size(width = safeVideoWidth, height = safeVideoHeight)
                        )
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(BiliIcons.Headphones, contentDescription = null, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("仅音频模式", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                // 2. 高帧率弹幕层（独立 60fps 帧时钟，不触发父级重组）
                if (danmakuOn && !isLive) {
                    DanmakuOverlayCanvas(
                        danmakuList = danmakuList,
                        exoPlayer = exoPlayer,
                        isDraggingSeek = isDraggingSeek,
                        dragTargetMs = dragTargetMs,
                        opacity = danmakuOpacity
                    )
                }

                // 3.5 CC 字幕渲染条
                if (!isLive && selectedSubtitleId != null && subtitleCues.isNotEmpty() && !showControls) {
                    val sec = positionMs / 1000.0
                    val activeCue = subtitleCues.firstOrNull { sec >= it.fromSec && sec <= it.toSec }
                    if (activeCue != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 24.dp, vertical = 22.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = activeCue.content,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }

                // 4. 播放控制浮层（暂停时点击空白处同样可隐藏）
                if (showControls) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.48f))
                            .padding(top = 20.dp, bottom = 22.dp)
                    ) {
                        // 顶部：可点击返回视频详情页的跑马灯标题栏
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onClose() }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = BiliIcons.ArrowBack,
                                contentDescription = "返回视频详情",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = activeStream.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(iterations = Int.MAX_VALUE)
                            )
                        }

                        // 中部上方对称位：CC 字幕文字按钮（关闭显示"字幕"，开启显示当前语言）
                        if (!isLive && subtitleTracks.isNotEmpty()) {
                            val selectedTrack = subtitleTracks.firstOrNull { it.id == selectedSubtitleId }
                            val ccActive = selectedTrack != null
                            CompactButton(
                                onClick = { activePickerMenu = PlayerPickerMenu.SUBTITLE },
                                colors = if (ccActive) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = (-44).dp),
                                icon = {
                                    Icon(
                                        if (ccActive) BiliIcons.Subtitles else BiliIcons.SubtitlesOff,
                                        contentDescription = "CC字幕",
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = selectedTrack?.lanDoc ?: "字幕",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }

                        // 中部：核心播放控制键（位置完全固定，快退/快进无背景圆形，播放/暂停 MD3E 点击变形）
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(BiliIcons.Replay10, contentDescription = "快退10秒", modifier = Modifier.size(20.dp))
                            }
                            FilledIconButton(
                                onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                                shapes = IconButtonDefaults.animatedShapes(
                                    shape = CircleShape,
                                    pressedShape = RoundedCornerShape(12.dp)
                                ),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    if (isPlaying) BiliIcons.Pause else BiliIcons.PlayArrow,
                                    contentDescription = "播放/暂停"
                                )
                            }
                            IconButton(
                                onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(BiliIcons.Forward10, contentDescription = "快进10秒", modifier = Modifier.size(20.dp))
                            }
                        }

                        // 中部下方对称位：缩放后显示的「恢复」按钮（不推动中间播放键）
                        if (isZoomed) {
                            CompactButton(
                                onClick = {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                },
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = 44.dp),
                                icon = { Icon(BiliIcons.RestartAlt, contentDescription = "恢复画面") },
                                label = { Text("恢复") }
                            )
                        }

                        // 左右对称弧形功能组：平分剩余可用按钮，左右边距统一为 22.dp
                        val allSideActions = buildList<@Composable (Modifier) -> Unit> {
                            if (!isLive) {
                                add { mod ->
                                    FilledTonalIconButton(
                                        onClick = { viewModel.setDanmakuEnabled(!danmakuOn) },
                                        colors = if (danmakuOn) IconButtonDefaults.filledIconButtonColors() else IconButtonDefaults.filledTonalIconButtonColors(),
                                        modifier = mod.size(30.dp)
                                    ) {
                                        Icon(
                                            if (danmakuOn) BiliIcons.Comment else BiliIcons.ChatBubbleOutline,
                                            contentDescription = "弹幕开关",
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                add { mod ->
                                    FilledTonalIconButton(
                                        onClick = { activePickerMenu = PlayerPickerMenu.SEND_DANMAKU },
                                        modifier = mod.size(30.dp)
                                    ) {
                                        Icon(BiliIcons.Edit, contentDescription = "发弹幕", modifier = Modifier.size(15.dp))
                                    }
                                }
                                add { mod ->
                                    FilledTonalIconButton(
                                        onClick = { activePickerMenu = PlayerPickerMenu.SPEED },
                                        colors = if (speed != 1.0f) IconButtonDefaults.filledIconButtonColors() else IconButtonDefaults.filledTonalIconButtonColors(),
                                        modifier = mod.size(30.dp)
                                    ) {
                                        Icon(BiliIcons.Speed, contentDescription = "播放倍速", modifier = Modifier.size(15.dp))
                                    }
                                }
                                add { mod ->
                                    FilledTonalIconButton(
                                        onClick = { viewModel.repeatOne.value = !repeatOne },
                                        colors = if (repeatOne) IconButtonDefaults.filledIconButtonColors() else IconButtonDefaults.filledTonalIconButtonColors(),
                                        modifier = mod.size(30.dp)
                                    ) {
                                        Icon(BiliIcons.RestartAlt, contentDescription = "单集循环", modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                            if (activeStream.availableQualities.size > 1) {
                                add { mod ->
                                    FilledTonalIconButton(
                                        onClick = { activePickerMenu = PlayerPickerMenu.QUALITY },
                                        modifier = mod.size(30.dp)
                                    ) {
                                        Icon(BiliIcons.HighQuality, contentDescription = "清晰度", modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                            add { mod ->
                                FilledTonalIconButton(
                                    onClick = { viewModel.toggleAudioOnly(!audioOnly, exoPlayer.currentPosition.coerceAtLeast(0L)) },
                                    colors = if (audioOnly) IconButtonDefaults.filledIconButtonColors() else IconButtonDefaults.filledTonalIconButtonColors(),
                                    modifier = mod.size(30.dp)
                                ) {
                                    Icon(BiliIcons.Headphones, contentDescription = "仅音频模式", modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        val splitIndex = (allSideActions.size + 1) / 2
                        val leftActions = allSideActions.take(splitIndex)
                        val rightActions = allSideActions.drop(splitIndex)

                        if (leftActions.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                leftActions.forEachIndexed { idx, render ->
                                    val arcOffset = if (leftActions.size >= 3 && (idx == 0 || idx == leftActions.lastIndex)) 8.dp else 0.dp
                                    render(Modifier.offset(x = arcOffset))
                                }
                            }
                        }

                        if (rightActions.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                rightActions.forEachIndexed { idx, render ->
                                    val arcOffset = if (rightActions.size >= 3 && (idx == 0 || idx == rightActions.lastIndex)) (-8).dp else 0.dp
                                    render(Modifier.offset(x = arcOffset))
                                }
                            }
                        }

                        // 底部：时间显示
                        if (!isLive) {
                            Text(
                                text = "${FormatUtil.toDuration(displayPosMs / 1000)} / ${FormatUtil.toDuration(durationMs / 1000)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp)
                            )
                        }
                    }
                }

                // 4.3 底部弧形播放进度条（层级高于暂停遮罩，样式与右侧表冠音量条 LevelIndicator 统一）
                if (!isLive && (showControls || isDraggingSeek)) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    val activeColor = MaterialTheme.colorScheme.primary
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 6.dp.toPx()
                        val inset = 6.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = 135f,
                            sweepAngle = -90f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeColor,
                            startAngle = 135f,
                            sweepAngle = -90f * progressFraction.coerceAtLeast(0.01f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                // 4.4 顶部浮层提示（层级高于暂停遮罩）：长按 2.0x 倍速 或 左右拖动进度条时间
                if (isLongPressSpeed && !isLive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 46.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "2.0x 倍速播放中",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else if (isDraggingSeek && !isLive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 46.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${FormatUtil.toDuration(dragTargetMs / 1000)} / ${FormatUtil.toDuration(durationMs / 1000)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                }

                // 4.5 表冠调节音量：置于暂停/控制遮罩上层，MD3E 原生右侧弧形滚筒条 LevelIndicator
                if (volumePercent >= 0) {
                    val animatedVol by animateFloatAsState(
                        targetValue = (volumePercent / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 80),
                        label = "crown_volume_arc"
                    )
                    LevelIndicator(
                        value = { animatedVol },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .graphicsLayer { rotationZ = 180f },
                        reverseDirection = true,
                        colors = LevelIndicatorDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )
                }
            }

            // 5. 独立窗口层级菜单（Dialog），右滑返回仅关闭菜单而不退出视频播放页
            if (activePickerMenu != PlayerPickerMenu.NONE) {
                Dialog(
                    onDismissRequest = { activePickerMenu = PlayerPickerMenu.NONE },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        when (activePickerMenu) {
                            PlayerPickerMenu.SPEED -> {
                                BiliListScreen(
                                    title = "播放倍速",
                                    edgeButtonText = "完成",
                                    onEdgeButtonClick = { activePickerMenu = PlayerPickerMenu.NONE }
                                ) { spec ->
                                    item {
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
                                                        text = "播放倍速",
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                    Text(
                                                        text = "${String.format(java.util.Locale.US, "%.2f", speed)}x",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Md3eExpressiveSlider(
                                                    value = speed.coerceIn(0.5f, 2.0f),
                                                    onValueChange = { next ->
                                                        val snapped = (kotlin.math.round(next * 4f) / 4f).coerceIn(0.5f, 2.0f)
                                                        viewModel.playbackSpeed.value = snapped
                                                        exoPlayer.setPlaybackSpeed(snapped)
                                                    },
                                                    valueRange = 0.5f..2.0f,
                                                    steps = 5
                                                )
                                            }
                                        }
                                    }
                                    item {
                                        CompactButton(
                                            onClick = {
                                                viewModel.playbackSpeed.value = 1.0f
                                                exoPlayer.setPlaybackSpeed(1.0f)
                                            },
                                            label = { Text("恢复 1.0x") }
                                        )
                                    }
                                }
                            }
                            PlayerPickerMenu.QUALITY -> {
                                BiliListScreen(
                                    title = "清晰度",
                                    edgeButtonText = "返回播放",
                                    onEdgeButtonClick = { activePickerMenu = PlayerPickerMenu.NONE }
                                ) { spec ->
                                    items(activeStream.availableQualities, key = { it.qn }) { q ->
                                        RadioButton(
                                            selected = activeStream.currentQn == q.qn,
                                            onSelect = {
                                                activePickerMenu = PlayerPickerMenu.NONE
                                                val pos = exoPlayer.currentPosition
                                                viewModel.load(
                                                    aid, bvid, cid, title, isLive, localPath,
                                                    overrideQn = q.qn, resumePositionMs = pos
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                                            transformation = remember(spec) { SurfaceTransformation(spec) },
                                            label = { Text(q.label) }
                                        )
                                    }
                                }
                            }
                            PlayerPickerMenu.SUBTITLE -> {
                                BiliListScreen(
                                    title = "CC 字幕",
                                    edgeButtonText = "返回播放",
                                    onEdgeButtonClick = { activePickerMenu = PlayerPickerMenu.NONE }
                                ) { spec ->
                                    item {
                                        RadioButton(
                                            selected = selectedSubtitleId == null,
                                            onSelect = {
                                                viewModel.selectSubtitleTrack(null)
                                                activePickerMenu = PlayerPickerMenu.NONE
                                            },
                                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                                            transformation = remember(spec) { SurfaceTransformation(spec) },
                                            label = { Text("关闭字幕") }
                                        )
                                    }
                                    items(subtitleTracks, key = { it.id }) { track ->
                                        RadioButton(
                                            selected = selectedSubtitleId == track.id,
                                            onSelect = {
                                                viewModel.selectSubtitleTrack(track)
                                                activePickerMenu = PlayerPickerMenu.NONE
                                            },
                                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                                            transformation = remember(spec) { SurfaceTransformation(spec) },
                                            label = { Text(track.lanDoc) }
                                        )
                                    }
                                }
                            }
                            PlayerPickerMenu.SEND_DANMAKU -> {
                                val quickDanmakus = listOf("awsl", "前方高能", "哈哈哈哈哈", "太强了", "下次一定")
                                BiliListScreen(
                                    title = "发送弹幕",
                                    edgeButtonText = "返回播放",
                                    onEdgeButtonClick = { activePickerMenu = PlayerPickerMenu.NONE }
                                ) { spec ->
                                    item {
                                        WearRemoteInputButton(
                                            label = "输入弹幕内容",
                                            promptHint = "发一条友善的弹幕",
                                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                                            transformation = remember(spec) { SurfaceTransformation(spec) },
                                            onResult = { text ->
                                                viewModel.sendDanmaku(cid, text, exoPlayer.currentPosition.coerceAtLeast(0L))
                                                activePickerMenu = PlayerPickerMenu.NONE
                                            }
                                        )
                                    }
                                    items(quickDanmakus) { preset ->
                                        Button(
                                            onClick = {
                                                viewModel.sendDanmaku(cid, preset, exoPlayer.currentPosition.coerceAtLeast(0L))
                                                activePickerMenu = PlayerPickerMenu.NONE
                                            },
                                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                                            transformation = remember(spec) { SurfaceTransformation(spec) },
                                            colors = ButtonDefaults.filledTonalButtonColors(),
                                            label = { Text(preset) }
                                        )
                                    }
                                }
                            }
                            PlayerPickerMenu.NONE -> Unit
                        }
                    }
                }
            }
        }
    }
}
