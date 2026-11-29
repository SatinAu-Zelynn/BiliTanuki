package cn.satinau.biliclient.wear.ui.screens.player

import android.content.Context
import android.media.AudioManager
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.transformedHeight
import cn.satinau.biliclient.wear.core.datastore.AppPreferencesRepository
import cn.satinau.biliclient.wear.core.network.BiliApiService
import cn.satinau.biliclient.wear.core.util.FormatUtil
import cn.satinau.biliclient.wear.data.repository.SocialRepository
import cn.satinau.biliclient.wear.data.repository.VideoRepository
import cn.satinau.biliclient.wear.model.DanmakuItem
import cn.satinau.biliclient.wear.model.PlayStreamInfo
import cn.satinau.biliclient.wear.player.BiliExoPlayerFactory
import cn.satinau.biliclient.wear.player.DanmakuOverlayCanvas
import cn.satinau.biliclient.wear.player.DanmakuXmlParser
import cn.satinau.biliclient.wear.ui.components.BiliListScreen
import cn.satinau.biliclient.wear.ui.components.WearErrorBox
import cn.satinau.biliclient.wear.ui.components.WearLoadingBox
import dagger.hilt.android.lifecycle.HiltViewModel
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

    fun reportProgress(aid: Long, cid: Long, posMs: Long) {
        viewModelScope.launch { videoRepo.reportProgress(aid, cid, posMs / 1000L) }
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

    val focusRequester = remember { FocusRequester() }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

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
                    exoPlayer.release()
                }
            }

            LaunchedEffect(exoPlayer) {
                focusRequester.requestFocus()
                while (true) {
                    isPlaying = exoPlayer.isPlaying
                    if (!isDraggingSeek) {
                        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    }
                    durationMs = exoPlayer.duration.coerceAtLeast(1L)
                    delay(350)
                }
            }

            val displayPosMs = if (isDraggingSeek) dragTargetMs else positionMs
            val progressFraction = (displayPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .focusRequester(focusRequester)
                    .focusable()
                    .onRotaryScrollEvent { event ->
                        val dir = if (event.verticalScrollPixels > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
                        true
                    }
                    // 单击切换控制层；双击暂停/播放
                    .pointerInput(exoPlayer) {
                        detectTapGestures(
                            onTap = { showControls = !showControls },
                            onDoubleTap = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }
                        )
                    }
                    // 统一手势处理：双指捏合缩放 + 放大后单指平移 + 未放大时单指左右滑动调进度
                    .pointerInput(exoPlayer, isLive, durationMs) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val edgeGuardPx = 24.dp.toPx()
                            val allowScrubStart = firstDown.position.x > edgeGuardPx
                            var horizontalScrubbing = false
                            var multiTouchDetected = false
                            var totalDragX = 0f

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
                                    } else if (!isLive && allowScrubStart) {
                                        totalDragX += delta.x
                                        if (!horizontalScrubbing && abs(totalDragX) > 10f && abs(delta.x) > abs(delta.y)) {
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
                            }
                        }
                    }
            ) {
                // 1. 圆屏精确内接矩形尺寸计算（保证任意比例视频四角 100% 不被圆形表盘遮挡）
                val diameter = minOf(maxWidth, maxHeight) - 10.dp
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
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("仅音频模式", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                // 2. 弹幕层
                if (danmakuOn && !isLive) {
                    DanmakuOverlayCanvas(danmakuList = danmakuList, currentPositionMs = displayPosMs)
                }

                // 3. 左右滑动调节进度悬浮提示胶囊
                if (isDraggingSeek && !isLive) {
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

                // 4. 播放控制浮层 + 底部弧形贴边进度条
                if (showControls || !isPlaying) {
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
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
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
                                    Icon(Icons.Rounded.Replay10, contentDescription = "快退10秒")
                                }
                                FilledIconButton(onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }) {
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "播放/暂停"
                                    )
                                }
                                IconButton(onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }) {
                                    Icon(Icons.Rounded.Forward10, contentDescription = "快进10秒")
                                }
                            }
                            if (isZoomed) {
                                Spacer(Modifier.height(4.dp))
                                CompactButton(
                                    onClick = {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    },
                                    icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = "恢复画面") },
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
                                            if (danmakuOn) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                                            contentDescription = "弹幕开关",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { activePickerMenu = PlayerPickerMenu.SPEED },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Speed, contentDescription = "播放倍速", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (activeStream.availableQualities.size > 1) {
                                    IconButton(
                                        onClick = { activePickerMenu = PlayerPickerMenu.QUALITY },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.HighQuality, contentDescription = "清晰度", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconToggleButton(
                                    checked = audioOnly,
                                    onCheckedChange = { viewModel.audioOnly.value = it },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Headphones, contentDescription = "仅音频模式", modifier = Modifier.size(18.dp))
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
                                            transformation = SurfaceTransformation(spec),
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
                                            transformation = SurfaceTransformation(spec),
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
