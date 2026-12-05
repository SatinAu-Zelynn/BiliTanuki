package cn.satinau.bilitanuki.player

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import cn.satinau.bilitanuki.MainActivity
import cn.satinau.bilitanuki.model.DanmakuItem
import cn.satinau.bilitanuki.model.PlayStreamInfo
import okhttp3.OkHttpClient
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

class BiliPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        ensureSession(sharedPlayer ?: createSharedPlayer(applicationContext))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        sharedPlayer?.let { ensureSession(it) }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    private fun ensureSession(player: ExoPlayer) {
        val current = mediaSession
        if (current != null && current.player === player) {
            addSession(current)
            return
        }
        current?.let {
            removeSession(it)
            it.release()
        }
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val created = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .build()
        mediaSession = created
        addSession(created)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        instance = null
        mediaSession?.let {
            removeSession(it)
            it.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: BiliPlaybackService? = null

        @Volatile
        var sharedPlayer: ExoPlayer? = null
            private set

        @Volatile
        private var controllerBound = false

        @OptIn(UnstableApi::class)
        fun getOrCreatePlayer(context: Context): ExoPlayer {
            val existing = sharedPlayer
            if (existing != null) return existing
            return createSharedPlayer(context.applicationContext)
        }

        @OptIn(UnstableApi::class)
        private fun createSharedPlayer(appContext: Context): ExoPlayer {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            return ExoPlayer.Builder(appContext)
                .setAudioAttributes(audioAttrs, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
                .also { sharedPlayer = it }
        }

        fun bindToSystemMediaSession(context: Context, player: ExoPlayer) {
            val appCtx = context.applicationContext
            sharedPlayer = player
            instance?.ensureSession(player)
            runCatching {
                appCtx.startService(Intent(appCtx, BiliPlaybackService::class.java))
            }
            if (!controllerBound) {
                controllerBound = true
                runCatching {
                    val token = SessionToken(appCtx, ComponentName(appCtx, BiliPlaybackService::class.java))
                    MediaController.Builder(appCtx, token).buildAsync()
                }.onFailure {
                    controllerBound = false
                }
            }
        }
    }
}

object BiliExoPlayerFactory {
    @OptIn(UnstableApi::class)
    fun buildAndPrepare(
        context: Context,
        okHttpClient: OkHttpClient,
        stream: PlayStreamInfo,
        audioOnly: Boolean = false
    ): ExoPlayer {
        val player = BiliPlaybackService.getOrCreatePlayer(context)
        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        val metadata = MediaMetadata.Builder()
            .setTitle(stream.title)
            .setDisplayTitle(stream.title)
            .setArtist("BiliTanuki")
            .build()

        fun buildItem(uri: Uri): MediaItem = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()

        when {
            stream.isLocal -> {
                player.setMediaItem(buildItem(Uri.parse(stream.videoUrl)))
            }
            stream.isLive -> {
                val hlsSource = HlsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(buildItem(Uri.parse(stream.videoUrl)))
                player.setMediaSource(hlsSource)
            }
            audioOnly && stream.audioUrl.isNotBlank() -> {
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(buildItem(Uri.parse(stream.audioUrl)))
                player.setMediaSource(audioSource)
            }
            stream.isDash && stream.audioUrl.isNotBlank() -> {
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(buildItem(Uri.parse(stream.videoUrl)))
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(buildItem(Uri.parse(stream.audioUrl)))
                player.setMediaSource(MergingMediaSource(videoSource, audioSource))
            }
            else -> {
                val progressive = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(buildItem(Uri.parse(stream.videoUrl)))
                player.setMediaSource(progressive)
            }
        }

        if (stream.lastPlayTimeMs > 0L && !stream.isLive) {
            player.seekTo(stream.lastPlayTimeMs)
        }
        player.prepare()
        player.playWhenReady = true
        BiliPlaybackService.bindToSystemMediaSession(context, player)
        return player
    }
}

/**
 * B 站原始 deflate 压缩 XML 弹幕解析器（替代体积庞大的 DanmakuFlameMaster NDK 模块）
 */
object DanmakuXmlParser {
    fun parseDeflatedXml(rawBytes: ByteArray): List<DanmakuItem> {
        val xmlBytes = runCatching { inflateRaw(rawBytes) }.getOrDefault(rawBytes)
        val result = mutableListOf<DanmakuItem>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "d") {
                val pAttr = parser.getAttributeValue(null, "p").orEmpty().split(",")
                val text = parser.nextText().orEmpty()
                if (pAttr.size >= 4 && text.isNotBlank()) {
                    val timeMs = ((pAttr[0].toDoubleOrNull() ?: 0.0) * 1000).toLong()
                    val mode = pAttr[1].toIntOrNull() ?: 1
                    val color = pAttr[3].toIntOrNull() ?: 0xFFFFFF
                    result.add(DanmakuItem(timeMs = timeMs, text = text, colorInt = color, mode = mode))
                }
            }
            event = parser.next()
        }
        return result.sortedBy { it.timeMs }
    }

    private fun inflateRaw(data: ByteArray): ByteArray {
        val inflater = Inflater(true)
        inflater.setInput(data)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished()) {
            val count = inflater.inflate(buf)
            if (count == 0) break
            out.write(buf, 0, count)
        }
        inflater.end()
        return out.toByteArray()
    }
}

private data class ScheduledDanmaku(
    val item: DanmakuItem,
    val lane: Int
)

/**
 * 纯 Compose Canvas 高帧率（60fps）手表弹幕层：
 * - 使用 withFrameNanos 独立驱动帧时钟，仅在 Canvas 绘制阶段读取时间，避免父级重组导致掉帧
 * - 预先分配固定轨道并用二分查找定位活跃弹幕，彻底消除轨道跳变与全量遍历卡顿
 */
@Composable
fun DanmakuOverlayCanvas(
    danmakuList: List<DanmakuItem>,
    exoPlayer: ExoPlayer,
    isDraggingSeek: Boolean = false,
    dragTargetMs: Long = 0L,
    opacity: Float = 0.88f,
    fontScale: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val windowMs = 6500L
    val laneCount = 4

    // 预分配固定轨道并过滤拥挤重叠弹幕，确保每条弹幕均从右边缘完整进入并滚出左边缘，不会中途从左半屏突然跳出
    val scheduled = remember(danmakuList) {
        val laneFreeAt = LongArray(laneCount) { Long.MIN_VALUE }
        val minGapMs = 1600L
        val accepted = ArrayList<ScheduledDanmaku>(danmakuList.size.coerceAtMost(512))
        for (item in danmakuList) {
            var freeLane = -1
            for (l in 0 until laneCount) {
                if (laneFreeAt[l] <= item.timeMs) {
                    freeLane = l
                    break
                }
            }
            if (freeLane >= 0) {
                laneFreeAt[freeLane] = item.timeMs + minGapMs + (item.text.length.coerceAtMost(24) * 65L)
                accepted.add(ScheduledDanmaku(item = item, lane = freeLane))
            }
        }
        accepted
    }

    val framePosMs = remember(exoPlayer) { mutableLongStateOf(exoPlayer.currentPosition.coerceAtLeast(0L)) }

    LaunchedEffect(exoPlayer, isDraggingSeek, dragTargetMs) {
        if (isDraggingSeek) {
            framePosMs.longValue = dragTargetMs
            return@LaunchedEffect
        }
        var anchorPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        var anchorNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val playerPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.isPlaying) {
                    val speed = exoPlayer.playbackParameters.speed
                    if (anchorNanos == 0L) {
                        anchorNanos = frameNanos
                        anchorPosMs = playerPos
                    }
                    val predicted = anchorPosMs + (((frameNanos - anchorNanos) / 1_000_000.0) * speed).toLong()
                    if (kotlin.math.abs(predicted - playerPos) > 140L) {
                        anchorPosMs = playerPos
                        anchorNanos = frameNanos
                        framePosMs.longValue = playerPos
                    } else {
                        framePosMs.longValue = predicted
                    }
                } else {
                    anchorPosMs = playerPos
                    anchorNanos = frameNanos
                    framePosMs.longValue = playerPos
                }
            }
        }
    }

    val baseShadow = remember(opacity) {
        Shadow(
            color = Color.Black.copy(alpha = 0.45f * opacity),
            offset = Offset(1.2f, 1.2f),
            blurRadius = 3f
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (scheduled.isEmpty()) return@Canvas
        val nowMs = framePosMs.longValue
        val minTimeMs = nowMs - windowMs

        // 二分查找首个可能仍在窗口内的弹幕索引
        var lo = 0
        var hi = scheduled.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (scheduled[mid].item.timeMs < minTimeMs) lo = mid + 1 else hi = mid
        }

        val topSafeMargin = size.height * 0.16f
        val laneHeight = (size.height * 0.52f) / laneCount
        var drawn = 0
        var i = lo
        while (i < scheduled.size && drawn < 12) {
            val entry = scheduled[i]
            val delta = nowMs - entry.item.timeMs
            if (delta < 0L) break
            if (delta <= windowMs) {
                val style = TextStyle(
                    color = Color(0xFF000000.toInt() or entry.item.colorInt).copy(alpha = opacity),
                    fontSize = (11.5f * fontScale).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = baseShadow
                )
                val layoutResult = textMeasurer.measure(
                    text = entry.item.text,
                    style = style,
                    maxLines = 1,
                    softWrap = false
                )
                val progress = delta.toFloat() / windowMs.toFloat()
                val totalDistance = size.width + layoutResult.size.width.toFloat()
                val x = size.width - progress * totalDistance
                val y = topSafeMargin + entry.lane * laneHeight
                drawText(
                    textLayoutResult = layoutResult,
                    topLeft = Offset(x, y)
                )
                drawn++
            }
            i++
        }
    }
}
