package cn.satinau.bilitanuki.model

import kotlinx.serialization.Serializable

@Serializable
data class VideoCard(
    val aid: Long = 0L,
    val bvid: String = "",
    val title: String = "",
    val upName: String = "",
    val ownerMid: Long = 0L,
    val viewText: String = "",
    val coverUrl: String = "",
    val durationText: String = "",
    val seasonId: Long = 0L,
    val isBangumi: Boolean = false
)

@Serializable
data class BangumiEpisode(
    val epId: Long,
    val aid: Long,
    val bvid: String,
    val cid: Long,
    val title: String,
    val longTitle: String = "",
    val badge: String = "",
    val coverUrl: String = ""
)

@Serializable
data class BangumiSeasonOption(
    val seasonId: Long,
    val title: String
)

@Serializable
data class BangumiDetail(
    val seasonId: Long,
    val title: String,
    val coverUrl: String = "",
    val evaluate: String = "",
    val score: String = "",
    val statusText: String = "",
    val isFollowed: Boolean = false,
    val episodes: List<BangumiEpisode> = emptyList(),
    val seasons: List<BangumiSeasonOption> = emptyList()
)

@Serializable
data class VideoPage(
    val cid: Long,
    val page: Int,
    val partTitle: String,
    val durationSec: Long = 0L
)

@Serializable
data class VideoStats(
    val view: Long = 0L,
    val like: Long = 0L,
    val coin: Long = 0L,
    val favorite: Long = 0L,
    val danmaku: Long = 0L,
    val reply: Long = 0L,
    val liked: Boolean = false,
    val coined: Int = 0,
    val favoured: Boolean = false,
    val coinLimit: Int = 2
)

@Serializable
data class UserSummary(
    val mid: Long = 0L,
    val name: String = "",
    val avatarUrl: String = "",
    val sign: String = "",
    val title: String = "", // 联合投稿角色
    val level: Int = 0,
    val isSeniorMember: Boolean = false,
    val isVip: Boolean = false,
    val vipNicknameColor: String = "",
    val followerCount: Long = 0L,
    val followingCount: Long = 0L,
    val isFollowed: Boolean = false
)

@Serializable
data class CollectionEpisode(
    val id: Long,
    val aid: Long,
    val bvid: String,
    val cid: Long,
    val title: String
)

@Serializable
data class UgcCollection(
    val id: Long,
    val title: String,
    val intro: String = "",
    val coverUrl: String = "",
    val episodes: List<CollectionEpisode> = emptyList()
)

@Serializable
data class VideoInfo(
    val aid: Long,
    val bvid: String,
    val title: String,
    val coverUrl: String,
    val description: String,
    val pubDateText: String,
    val durationText: String,
    val tags: List<String> = emptyList(),
    val stats: VideoStats = VideoStats(),
    val pages: List<VideoPage> = emptyList(),
    val staff: List<UserSummary> = emptyList(),
    val collection: UgcCollection? = null,
    val isInteraction: Boolean = false,
    val is360: Boolean = false,
    val upowerExclusive: Boolean = false
)

@Serializable
data class QualityOption(
    val qn: Int,
    val label: String
)

@Serializable
data class PlayStreamInfo(
    val aid: Long,
    val bvid: String,
    val cid: Long,
    val title: String,
    val videoUrl: String,
    val audioUrl: String = "",
    val danmakuUrl: String = "",
    val currentQn: Int = 64,
    val availableQualities: List<QualityOption> = emptyList(),
    val lastPlayTimeMs: Long = 0L,
    val isDash: Boolean = false,
    val isLive: Boolean = false,
    val isLocal: Boolean = false
)

@Serializable
data class DanmakuItem(
    val timeMs: Long,
    val text: String,
    val colorInt: Int = 0xFFFFFF,
    val mode: Int = 1 // 1=滚动, 4=底部, 5=顶部
)

@Serializable
data class SubtitleTrack(
    val id: Long,
    val lan: String,
    val lanDoc: String,
    val url: String
)

@Serializable
data class SubtitleCue(
    val fromSec: Double,
    val toSec: Double,
    val content: String
)

@Serializable
data class InteractionChoice(
    val id: Long,
    val cid: Long,
    val optionText: String
)

@Serializable
data class InteractionState(
    val title: String,
    val edgeId: Long,
    val choices: List<InteractionChoice> = emptyList(),
    val hiddenVars: Map<String, Int> = emptyMap()
)

@Serializable
data class TimelineItem(
    val seasonId: Long,
    val title: String,
    val pubIndex: String,
    val pubTime: String,
    val coverUrl: String
)

@Serializable
data class TimelineDay(
    val date: String,
    val dayOfWeek: String,
    val isToday: Boolean,
    val episodes: List<TimelineItem>
)

@Serializable
data class ReplyEmote(
    val key: String,
    val url: String,
    val size: Int = 1 // 1=小表情, 2=大表情
)

@Serializable
data class ReplyItem(
    val rpid: Long,
    val oid: Long,
    val type: Int,
    val root: Long = 0L,
    val parent: Long = 0L,
    val author: UserSummary,
    val content: String,
    val pubTimeText: String,
    val locationText: String = "",
    val likeCount: Int,
    val liked: Boolean = false,
    val replyCount: Int = 0,
    val upLiked: Boolean = false,
    val upReplied: Boolean = false,
    val isTop: Boolean = false,
    val medalName: String = "",
    val medalLevel: Int = 0,
    val emotes: List<ReplyEmote> = emptyList(),
    val pictures: List<String> = emptyList(),
    val atNameToMid: Map<String, Long> = emptyMap(),
    val childReplies: List<ReplyItem> = emptyList()
)

@Serializable
data class ReplyPageResult(
    val replies: List<ReplyItem> = emptyList(),
    val totalCount: Int = 0,
    val upMid: Long = 0L,
    val nextOffset: String = "",
    val isEnd: Boolean = true
)

@Serializable
data class SubReplyPageResult(
    val rootReply: ReplyItem? = null,
    val replies: List<ReplyItem> = emptyList(),
    val totalCount: Int = 0,
    val upMid: Long = 0L,
    val isEnd: Boolean = true
)

@Serializable
data class EmoteItem(
    val text: String,
    val url: String
)

@Serializable
data class EmotePackage(
    val id: Long,
    val name: String,
    val emotes: List<EmoteItem>
)

@Serializable
data class DynamicItem(
    val id: String,
    val type: String,
    val author: UserSummary,
    val pubTimeText: String,
    val title: String = "",
    val text: String,
    val images: List<String> = emptyList(),
    val linkedVideo: VideoCard? = null,
    val forwarded: DynamicItem? = null,
    val opusId: Long = 0L,
    val commentId: Long = 0L,
    val commentType: Int = 17,
    val likeCount: Int = 0,
    val commentCount: Int = 0
)

@Serializable
data class OpusDetail(
    val id: Long,
    val title: String,
    val author: UserSummary,
    val pubTimeText: String,
    val paragraphs: List<String>,
    val images: List<String> = emptyList(),
    val likeCount: Int = 0,
    val commentCount: Int = 0
)

@Serializable
data class ArticleCard(
    val id: Long,
    val title: String,
    val authorName: String = "",
    val viewText: String = "",
    val coverUrl: String = ""
)

@Serializable
data class LiveRoom(
    val roomId: Long,
    val title: String,
    val uname: String,
    val coverUrl: String,
    val avatarUrl: String = "",
    val areaName: String = "",
    val onlineCount: Long = 0L,
    val isLiving: Boolean = true
)

@Serializable
data class MessageUnread(
    val reply: Int = 0,
    val at: Int = 0,
    val like: Int = 0,
    val sysMsg: Int = 0,
    val privateMsg: Int = 0
) {
    val total: Int get() = reply + at + like + sysMsg + privateMsg
}

@Serializable
data class NoticeItem(
    val id: Long,
    val mid: Long = 0L,
    val userName: String,
    val avatarUrl: String,
    val title: String,
    val content: String,
    val timeText: String,
    val subjectId: Long = 0L,
    val rootRpid: Long = 0L,
    val replyType: Int = 0,
    val targetAid: Long = 0L,
    val targetBvid: String = "",
    val itemType: String = ""
)

@Serializable
data class PrivateSession(
    val talkerId: Long,
    val name: String,
    val avatarUrl: String,
    val lastMessage: String,
    val unreadCount: Int,
    val timestamp: Long
)

@Serializable
data class PrivateMessage(
    val msgKey: Long,
    val senderUid: Long,
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val content: String,
    val timestamp: Long,
    val linkedVideo: VideoCard? = null,
    val imageUrl: String = ""
)

@Serializable
data class FavoriteFolder(
    val id: Long,
    val title: String,
    val intro: String = "",
    val mediaCount: Int = 0,
    val isPrivate: Boolean = false,
    val containsCurrentVideo: Boolean = false
)

@Serializable
data class MedalInfo(
    val name: String,
    val level: Int,
    val targetName: String,
    val isLighted: Boolean
)

@Serializable
data class VipInfo(
    val isVip: Boolean,
    val labelText: String,
    val dueDateText: String,
    val vipPayType: String
)

@Serializable
data class CreativeStat(
    val totalView: Long,
    val totalFans: Long,
    val totalLike: Long,
    val totalCoin: Long,
    val totalReply: Long,
    val totalDanmaku: Long
)

@Serializable
data class AccountLogEntry(
    val time: String,
    val title: String,
    val detail: String
)

@Serializable
data class AnnouncementItem(
    val id: String,
    val title: String,
    val content: String,
    val date: String
)

@Serializable
data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val changelog: String,
    val downloadUrl: String
)
