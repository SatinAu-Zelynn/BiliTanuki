package cn.satinau.bilitanuki.ui.screens.player

import android.content.Context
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.rotary.onPreRotaryScrollEvent
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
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
import cn.satinau.bilitanuki.core.datastore.AppPreferencesRepository
import cn.satinau.bilitanuki.core.network.BiliApiService
import cn.satinau.bilitanuki.core.util.FormatUtil
import cn.satinau.bilitanuki.data.repository.SocialRepository
import cn.satinau.bilitanuki.data.repository.VideoRepository
import cn.satinau.bilitanuki.model.DanmakuItem
import cn.satinau.bilitanuki.model.PlayStreamInfo
import cn.satinau.bilitanuki.player.BiliExoPlayerFactory
import cn.satinau.bilitanuki.player.DanmakuOverlayCanvas
import cn.satinau.bilitanuki.player.DanmakuXmlParser
import cn.satinau.bilitanuki.ui.components.BiliIcons
import cn.satinau.bilitanuki.ui.components.BiliListScreen
import cn.satinau.bilitanuki.ui.components.WearErrorBox
import cn.satinau.bilitanuki.ui.components.WearLoadingBox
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

private enum class PlayerPickerMenu { NONE, SPEED, QUALITY }

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val videoRepo: VideoRepository,
    private val socialRepo: SocialRepository,
    private val prefsRepo: AppPreferencesRepository,
    private val api: BiliApiService,
    val okHttpClient: OkHttpClient
) : ViewModel() {
    val stream = MutableStateFlow<PlayStreamInfo?>(null)
    val danmaku = MutableStateFlow<List<DanmakuItem>>(emptyList())
    val loading = MutableStateFlow(true)
    val error = MutableStateFlow<String?>(null)
    val danmakuEnabled = MutableStateFlow(true)
    val audioOnly = MutableStateFlow(false)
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

            if (localPath.isNotBlank()) {
                stream.value = PlayStreamInfo(
                    aid = aid, bvid = bvid, cid = cid, title = title,
                    videoUrl = "file://$localPath", isLocal = true,
                    lastPlayTimeMs = resumePositionMs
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
                stream.value = if (resumePositionMs > 0L) info.copy(lastPlayTimeMs = resumePositionMs) else info
                if (!isLive && info.danmakuUrl.isNotBlank() && danmaku.value.isEmpty()) {
                    launch {
                        runCatching {
                            val bytes = api.downloadRawBytes(info.danmakuUrl).bytes()
                            danmaku.value = DanmakuXmlParser.parseDeflatedXml(bytes)
                        }
                    }
                }
            }.onFailure { error.value = it.message ?: "无法解析播放地址" }
            loading.value = false
        }
    }

    private val historyReportScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun reportProgress(aid: Long, cid: Long, posMs: Long) {
        if (aid <= 0L || cid <= 0L) return
        historyReportScope.launch {
            videoRepo.reportProgress(aid, cid, (posMs / 1000L).coerceAtLeast(0L))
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
    val audioOnly by viewModel.audioOnly.collectAsStateWithLifecycle()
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
                }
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
                    if (!isLive && !activeStream.isLocal) {
                        viewModel.reportProgress(aid, cid, exoPlayer.currentPosition)
                    }
                    exoPlayer.clearVideoSurface()
                    // 仅音频模式支持退出页面后在 Wear OS 系统媒体控制中继续后台播放
                    if (!viewModel.audioOnly.value) {
                        exoPlayer.pause()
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
                            hostView.systemGestureExclusionRects = listOf(Rect(0, 0, hostView.width, hostView.height))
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
                if (!isLive && !activeStream.isLocal) {
                    viewModel.reportProgress(aid, cid, activeStream.lastPlayTimeMs)
                }
                while (true) {
                    isPlaying = exoPlayer.isPlaying
                    if (!isDraggingSeek) {
                        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    }
                    durationMs = exoPlayer.duration.coerceAtLeast(1L)
                    if (!isLive && !activeStream.isLocal && isPlaying) {
                        ticksSinceReport++
                        if (ticksSinceReport >= 28) { // 约每 10 秒同步一次播放进度
                            ticksSinceReport = 0
                            viewModel.reportProgress(aid, cid, positionMs)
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
                    // 单击切换控制层；双击暂停/播放；长按 2.0x 倍速播放
                    .pointerInput(exoPlayer, isLive, speed) {
                        detectTapGestures(
                            onTap = { showControls = !showControls },
                            onDoubleTap = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                            onPress = {
                                val speedJob = if (!isLive) {
                                    coroutineScope.launch {
                                        delay(380)
                                        if (!isDraggingSeek && zoomScale <= 1.02f && exoPlayer.isPlaying) {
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
                    .pointerInput(exoPlayer, isLive, durationMs) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var horizontalScrubbing = false
                            var multiTouchDetected = false
                            var totalDragX = 0f
                            var totalDragY = 0f

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount == 0) break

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
                                        if (!horizontalScrubbing && abs(totalDragX) > 8f && abs(totalDragX) > abs(totalDragY)) {
                                            horizontalScrubbing = true
                                            isDraggingSeek = true
                                            dragTargetMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                            showControls = true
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

                            if (horizontalScrubbing && isDraggingSeek) {
                                exoPlayer.seekTo(dragTargetMs)
                                positionMs = dragTargetMs
                                isDraggingSeek = false
                                if (!isLive && !activeStream.isLocal) {
                                    viewModel.reportProgress(aid, cid, dragTargetMs)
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
                        dragTargetMs = dragTargetMs
                    )
                }

                // 3. 左右滑动调节进度悬浮提示胶囊 / 长按倍速提示胶囊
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

                // 4. 播放控制浮层 + 底部弧形贴边进度条（暂停时点击空白处同样可隐藏）
                if (showControls) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                    val activeColor = MaterialTheme.colorScheme.primary

                    // 底部弧形贴边进度条（贴合圆形表盘下缘 135° -> 45°）
                    if (!isLive) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 4.5.dp.toPx()
                            val inset = 7.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            val topLeft = Offset(inset, inset)
                            // 背景弧（左下方 135° 逆时针扫 90° 至右下方 45°）
                            drawArc(
                                color = trackColor,
                                startAngle = 135f,
                                sweepAngle = -90f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            // 当前进度弧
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

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.48f))
                            .padding(top = 22.dp, bottom = 22.dp, start = 16.dp, end = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 顶部：可点击返回视频详情页的跑马灯标题栏
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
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

                        // 中部：核心播放控制键 + 缩放后暂停页面显示的「恢复」按钮
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ButtonGroup {
                                IconButton(onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                                    Icon(BiliIcons.Replay10, contentDescription = "快退10秒")
                                }
                                FilledIconButton(onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }) {
                                    Icon(
                                        if (isPlaying) BiliIcons.Pause else BiliIcons.PlayArrow,
                                        contentDescription = "播放/暂停"
                                    )
                                }
                                IconButton(onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }) {
                                    Icon(BiliIcons.Forward10, contentDescription = "快进10秒")
                                }
                            }
                            if (isZoomed) {
                                Spacer(Modifier.height(4.dp))
                                CompactButton(
                                    onClick = {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    },
                                    icon = { Icon(BiliIcons.RestartAlt, contentDescription = "恢复画面") },
                                    label = { Text("恢复") }
                                )
                            }
                        }

                        // 中下部（已上移至表盘较宽区域，不再被圆屏遮挡）：操作图标 + 时间显示
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isLive) {
                                    IconToggleButton(
                                        checked = danmakuOn,
                                        onCheckedChange = { viewModel.danmakuEnabled.value = it },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            if (danmakuOn) BiliIcons.Subtitles else BiliIcons.SubtitlesOff,
                                            contentDescription = "弹幕开关",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { activePickerMenu = PlayerPickerMenu.SPEED },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(BiliIcons.Speed, contentDescription = "播放倍速", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (activeStream.availableQualities.size > 1) {
                                    IconButton(
                                        onClick = { activePickerMenu = PlayerPickerMenu.QUALITY },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(BiliIcons.HighQuality, contentDescription = "清晰度", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconToggleButton(
                                    checked = audioOnly,
                                    onCheckedChange = { enabled ->
                                        viewModel.toggleAudioOnly(enabled, exoPlayer.currentPosition.coerceAtLeast(0L))
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(BiliIcons.Headphones, contentDescription = "仅音频模式", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (!isLive) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${FormatUtil.toDuration(displayPosMs / 1000)} / ${FormatUtil.toDuration(durationMs / 1000)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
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
                                val speedOptions = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                BiliListScreen(
                                    title = "播放倍速",
                                    edgeButtonText = "返回播放",
                                    onEdgeButtonClick = { activePickerMenu = PlayerPickerMenu.NONE }
                                ) { spec ->
                                    items(speedOptions) { spd ->
                                        RadioButton(
                                            selected = speed == spd,
                                            onSelect = {
                                                viewModel.playbackSpeed.value = spd
                                                exoPlayer.setPlaybackSpeed(spd)
                                                activePickerMenu = PlayerPickerMenu.NONE
                                            },
                                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                                            transformation = remember(spec) { SurfaceTransformation(spec) },
                                            label = { Text("${spd}x") }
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
                            PlayerPickerMenu.NONE -> Unit
                        }
                    }
                }
            }
        }
    }
}
