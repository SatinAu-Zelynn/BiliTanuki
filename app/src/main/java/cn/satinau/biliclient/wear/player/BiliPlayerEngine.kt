package cn.satinau.biliclient.wear.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import cn.satinau.biliclient.wear.model.DanmakuItem
import cn.satinau.biliclient.wear.model.PlayStreamInfo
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
        val player = ExoPlayer.Builder(this).build()
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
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
        val player = ExoPlayer.Builder(context).build()
        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)

        when {
            stream.isLocal -> {
                player.setMediaItem(MediaItem.fromUri(Uri.parse(stream.videoUrl)))
            }
            stream.isLive -> {
                val hlsSource = HlsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(stream.videoUrl))
                player.setMediaSource(hlsSource)
            }
            audioOnly && stream.audioUrl.isNotBlank() -> {
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(stream.audioUrl))
                player.setMediaSource(audioSource)
            }
            stream.isDash && stream.audioUrl.isNotBlank() -> {
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(stream.videoUrl))
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(stream.audioUrl))
                player.setMediaSource(MergingMediaSource(videoSource, audioSource))
            }
            else -> {
                val progressive = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(stream.videoUrl))
                player.setMediaSource(progressive)
            }
        }

        if (stream.lastPlayTimeMs > 0L && !stream.isLive) {
            player.seekTo(stream.lastPlayTimeMs)
        }
        player.prepare()
        player.playWhenReady = true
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

/**
 * 纯 Compose Canvas 轻量级手表弹幕层，适配圆形表盘安全显示区域
 */
@Composable
fun DanmakuOverlayCanvas(
    danmakuList: List<DanmakuItem>,
    currentPositionMs: Long,
    opacity: Float = 0.85f,
    fontScale: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val windowMs = 6000L
    val activeItems = danmakuList.filter {
        val delta = currentPositionMs - it.timeMs
        delta in 0L..windowMs
    }.take(8)

    Canvas(modifier = modifier.fillMaxSize()) {
        val laneCount = 4
        val topSafeMargin = size.height * 0.18f
        val laneHeight = (size.height * 0.50f) / laneCount

        activeItems.forEachIndexed { idx, item ->
            val progress = (currentPositionMs - item.timeMs).toFloat() / windowMs.toFloat()
            val lane = idx % laneCount
            val x = size.width * (1f - progress * 1.55f)
            val y = topSafeMargin + lane * laneHeight
            val style = TextStyle(
                color = Color(0xFF000000.toInt() or item.colorInt).copy(alpha = opacity),
                fontSize = (11f * fontScale).sp
            )
            drawText(
                textMeasurer = textMeasurer,
                text = item.text,
                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                style = style,
                maxLines = 1
            )
        }
    }
}
