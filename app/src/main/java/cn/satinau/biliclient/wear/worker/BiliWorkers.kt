package cn.satinau.biliclient.wear.worker

import android.content.Context
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import cn.satinau.biliclient.wear.BiliWearApplication
import cn.satinau.biliclient.wear.core.database.DownloadTaskDao
import cn.satinau.biliclient.wear.core.datastore.AppPreferencesRepository
import cn.satinau.biliclient.wear.core.network.BiliApiService
import cn.satinau.biliclient.wear.data.repository.MessageRepository
import cn.satinau.biliclient.wear.data.repository.VideoRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

@HiltWorker
class MediaDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val videoRepository: VideoRepository,
    private val downloadDao: DownloadTaskDao,
    private val okHttpClient: OkHttpClient
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val aid = inputData.getLong("aid", 0L)
        val bvid = inputData.getString("bvid").orEmpty()
        val cid = inputData.getLong("cid", 0L)
        val title = inputData.getString("title").orEmpty()
        val qn = inputData.getInt("qn", 64)
        val audioOnly = inputData.getBoolean("audioOnly", false)

        if (cid == 0L) return Result.failure()
        setForeground(createForegroundInfo(title, 0))
        downloadDao.updateProgress(cid, "DOWNLOADING", 5)

        val stream = videoRepository.getPlayStream(aid, bvid, cid, title, qn).getOrElse {
            downloadDao.updateProgress(cid, "FAILED", 0)
            return Result.failure()
        }

        val targetUrl = if (audioOnly && stream.audioUrl.isNotBlank()) stream.audioUrl else stream.videoUrl
        if (targetUrl.isBlank()) {
            downloadDao.updateProgress(cid, "FAILED", 0)
            return Result.failure()
        }

        val cacheDir = File(applicationContext.filesDir, "offline_cache/$aid").apply { mkdirs() }
        val ext = if (audioOnly) "m4a" else "mp4"
        val mediaFile = File(cacheDir, "${cid}.$ext")
        val danmakuFile = File(cacheDir, "${cid}.xml")

        return runCatching {
            val req = Request.Builder().url(targetUrl).build()
            okHttpClient.newCall(req).execute().use { resp ->
                val body = resp.body ?: error("空媒体流")
                val total = body.contentLength().coerceAtLeast(1L)
                var copied = 0L
                body.byteStream().use { input ->
                    mediaFile.outputStream().use { output ->
                        val buf = ByteArray(8192)
                        var read: Int
                        var lastPct = 0
                        while (input.read(buf).also { read = it } != -1) {
                            output.write(buf, 0, read)
                            copied += read
                            val pct = ((copied * 100) / total).toInt().coerceIn(0, 99)
                            if (pct - lastPct >= 5) {
                                lastPct = pct
                                downloadDao.updateProgress(cid, "DOWNLOADING", pct)
                                setForeground(createForegroundInfo(title, pct))
                            }
                        }
                    }
                }
            }
            if (stream.danmakuUrl.isNotBlank()) {
                runCatching {
                    okHttpClient.newCall(Request.Builder().url(stream.danmakuUrl).build()).execute().use { resp ->
                        resp.body?.bytes()?.let { danmakuFile.writeBytes(it) }
                    }
                }
            }
            downloadDao.markCompleted(cid, mediaFile.absolutePath, danmakuFile.absolutePath)
            Result.success()
        }.getOrElse {
            downloadDao.updateProgress(cid, "FAILED", 0)
            Result.failure()
        }
    }

    private fun createForegroundInfo(title: String, progress: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, BiliWearApplication.CHANNEL_DOWNLOAD)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("正在缓存: $title")
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .build()
        return ForegroundInfo(
            2001,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }
}

@HiltWorker
class UnreadSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val prefs: AppPreferencesRepository,
    private val api: BiliApiService,
    private val messageRepository: MessageRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val current = prefs.current()
        if (!current.isLoggedIn) return Result.success()

        var dynUnread: Int? = null
        var msgUnread: Int? = null

        if (current.dynamicUpdateCheckEnable) {
            runCatching {
                val res = api.checkDynamicUpdate("all", current.dynamicUpdateBaseline)
                dynUnread = res.jsonObject["data"]?.jsonObject?.get("update_num")?.jsonPrimitive?.content?.toIntOrNull() ?: 0
            }
        }
        if (current.messageUpdateCheckEnable) {
            messageRepository.getUnread().onSuccess { msgUnread = it.total }
        }
        prefs.updateUnreadCounts(dynamicCount = dynUnread, messageCount = msgUnread)
        return Result.success()
    }
}
