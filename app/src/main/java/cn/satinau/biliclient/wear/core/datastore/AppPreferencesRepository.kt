package cn.satinau.biliclient.wear.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.biliDataStore: DataStore<Preferences> by preferencesDataStore(name = "bili_wear_prefs")

data class UserPreferences(
    // Auth & Session
    val cookies: String = "",
    val mid: Long = 0L,
    val csrf: String = "",
    val accessKey: String = "",
    val refreshToken: String = "",
    val wbiMixinKey: String = "",
    val lastWbiDate: Int = 0,
    val cookieRefreshEnabled: Boolean = true,

    // Setup & App Lifecycle
    val setupCompleted: Boolean = false,
    val tutorialVersion: Int = 0,
    val lastVersionCode: Int = 0,

    // Menu & Sorting (1:1 保留原 MenuActivity 排序与开关)
    val menuSortOrder: List<String> = DEFAULT_MENU_ORDER,
    val showPopularMenu: Boolean = true,
    val showPreciousMenu: Boolean = false,
    val showRankingMenu: Boolean = false,
    val showLiveMenu: Boolean = false,
    val showTimelineMenu: Boolean = false,

    // Unread Checks & Badges
    val dynamicUpdateCheckEnable: Boolean = true,
    val dynamicUpdateNum: Int = 0,
    val dynamicUpdateBaseline: Long = 0L,
    val messageUpdateCheckEnable: Boolean = true,
    val messageUpdateNum: Int = 0,
    val privateMsgUnreadBadgeEnable: Boolean = true,
    val privateMsgAutoReadEnable: Boolean = true,

    // Player & Quality Settings
    val selectedPlayer: String = "terminalPlayer", // terminalPlayer / mtvPlayer / aliangPlayer / system
    val defaultQualityQn: Int = 64, // 16=360P, 32=480P, 64=720P, 80=1080P
    val playerMediaSessionEnable: Boolean = true,
    val danmakuEnabled: Boolean = true,
    val newDanmakuApi: Boolean = true,
    val danmakuOpacity: Float = 0.85f,
    val danmakuFontScale: Float = 1.0f,
    val coverPlayEnabled: Boolean = false,

    // UI & Reading Preferences
    val useDynamicColor: Boolean = true,
    val noVipColor: Boolean = false,
    val noMedal: Boolean = false,
    val replyMarqueeName: Boolean = false,
    val linkEnable: Boolean = true,
    val strictUrlMatch: Boolean = false,
    val followGroupMode: Boolean = false,
    val nightReminderEnable: Boolean = false,
    val searchDefaultContentEnable: Boolean = true,
    val recentUpDisplayEnable: Boolean = true,
    val rcmdApiNewParam: Boolean = true,
    val loadTransition: Boolean = true,
    val snackbarEnable: Boolean = true
) {
    val isLoggedIn: Boolean get() = mid != 0L && cookies.isNotBlank()

    companion object {
        val DEFAULT_MENU_ORDER = listOf(
            "recommend", "popular", "precious", "ranking",
            "live", "timeline", "search", "dynamic",
            "myspace", "message", "local", "settings"
        )
    }
}

@Singleton
class AppPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val COOKIES = stringPreferencesKey("cookies")
        val MID = longPreferencesKey("mid")
        val CSRF = stringPreferencesKey("csrf")
        val ACCESS_KEY = stringPreferencesKey("access_key")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val WBI_MIXIN_KEY = stringPreferencesKey("wbi_mixin_key")
        val LAST_WBI_DATE = intPreferencesKey("last_wbi")
        val COOKIE_REFRESH = booleanPreferencesKey("cookie_refresh")

        val SETUP = booleanPreferencesKey("setup")
        val TUTORIAL_VERSION = intPreferencesKey("tutorial_version")
        val LAST_VERSION = intPreferencesKey("last_version")

        val MENU_SORT = stringPreferencesKey("menu_sort")
        val MENU_POPULAR = booleanPreferencesKey("menu_popular")
        val MENU_PRECIOUS = booleanPreferencesKey("menu_precious")
        val MENU_RANKING = booleanPreferencesKey("menu_ranking")
        val MENU_LIVE = booleanPreferencesKey("menu_live")
        val MENU_TIMELINE = booleanPreferencesKey("menu_timeline")

        val DYNAMIC_UPDATE_CHECK = booleanPreferencesKey("dynamic_update_check_enable")
        val DYNAMIC_UPDATE_NUM = intPreferencesKey("dynamic_update_num")
        val DYNAMIC_BASELINE = longPreferencesKey("dynamic_update_baseline")
        val MESSAGE_UPDATE_CHECK = booleanPreferencesKey("message_update_check_enable")
        val MESSAGE_UPDATE_NUM = intPreferencesKey("message_update_num")
        val PRIVATE_MSG_BADGE = booleanPreferencesKey("private_msg_unread_badge_enable")
        val PRIVATE_MSG_AUTO_READ = booleanPreferencesKey("private_msg_auto_read_enable")

        val PLAYER = stringPreferencesKey("player")
        val DEFAULT_QN = intPreferencesKey("default_qn")
        val MEDIA_SESSION = booleanPreferencesKey("player_media_session_enable")
        val DANMAKU_ENABLED = booleanPreferencesKey("danmaku_enabled")
        val NEW_DANMAKU_API = booleanPreferencesKey("new_danmaku_api")
        val DANMAKU_OPACITY = floatPreferencesKey("danmaku_opacity")
        val DANMAKU_FONT_SCALE = floatPreferencesKey("danmaku_font_scale")
        val COVER_PLAY = booleanPreferencesKey("cover_play_enabled")

        val DYNAMIC_COLOR = booleanPreferencesKey("md3e_dynamic_color")
        val NO_VIP_COLOR = booleanPreferencesKey("no_vip_color")
        val NO_MEDAL = booleanPreferencesKey("no_medal")
        val REPLY_MARQUEE = booleanPreferencesKey("reply_marquee_name")
        val LINK_ENABLE = booleanPreferencesKey("link_enable")
        val STRICT_URL_MATCH = booleanPreferencesKey("strict_url_match")
        val FOLLOW_GROUP_MODE = booleanPreferencesKey("follow_group_mode")
        val NIGHT_REMINDER = booleanPreferencesKey("night_reminder_enable")
        val SEARCH_DEFAULT_CONTENT = booleanPreferencesKey("search_default_content_enable")
        val RECENT_UP_DISPLAY = booleanPreferencesKey("recent_up_display_enable")
        val RCMD_NEW_PARAM = booleanPreferencesKey("rcmd_api_new_param")
        val LOAD_TRANSITION = booleanPreferencesKey("load_transition")
        val SNACKBAR_ENABLE = booleanPreferencesKey("snackbar_enable")
    }

    val preferencesFlow: Flow<UserPreferences> = context.biliDataStore.data.map { p ->
        val rawOrder = p[Keys.MENU_SORT]?.split(";")?.filter { it.isNotBlank() }
        val order = if (rawOrder != null && rawOrder.size == UserPreferences.DEFAULT_MENU_ORDER.size) {
            rawOrder
        } else {
            UserPreferences.DEFAULT_MENU_ORDER
        }
        UserPreferences(
            cookies = p[Keys.COOKIES] ?: "",
            mid = p[Keys.MID] ?: 0L,
            csrf = p[Keys.CSRF] ?: "",
            accessKey = p[Keys.ACCESS_KEY] ?: "",
            refreshToken = p[Keys.REFRESH_TOKEN] ?: "",
            wbiMixinKey = p[Keys.WBI_MIXIN_KEY] ?: "",
            lastWbiDate = p[Keys.LAST_WBI_DATE] ?: 0,
            cookieRefreshEnabled = p[Keys.COOKIE_REFRESH] ?: true,
            setupCompleted = p[Keys.SETUP] ?: false,
            tutorialVersion = p[Keys.TUTORIAL_VERSION] ?: 0,
            lastVersionCode = p[Keys.LAST_VERSION] ?: 0,
            menuSortOrder = order,
            showPopularMenu = p[Keys.MENU_POPULAR] ?: true,
            showPreciousMenu = p[Keys.MENU_PRECIOUS] ?: false,
            showRankingMenu = p[Keys.MENU_RANKING] ?: false,
            showLiveMenu = p[Keys.MENU_LIVE] ?: false,
            showTimelineMenu = p[Keys.MENU_TIMELINE] ?: false,
            dynamicUpdateCheckEnable = p[Keys.DYNAMIC_UPDATE_CHECK] ?: true,
            dynamicUpdateNum = p[Keys.DYNAMIC_UPDATE_NUM] ?: 0,
            dynamicUpdateBaseline = p[Keys.DYNAMIC_BASELINE] ?: 0L,
            messageUpdateCheckEnable = p[Keys.MESSAGE_UPDATE_CHECK] ?: true,
            messageUpdateNum = p[Keys.MESSAGE_UPDATE_NUM] ?: 0,
            privateMsgUnreadBadgeEnable = p[Keys.PRIVATE_MSG_BADGE] ?: true,
            privateMsgAutoReadEnable = p[Keys.PRIVATE_MSG_AUTO_READ] ?: true,
            selectedPlayer = p[Keys.PLAYER] ?: "terminalPlayer",
            defaultQualityQn = p[Keys.DEFAULT_QN] ?: 64,
            playerMediaSessionEnable = p[Keys.MEDIA_SESSION] ?: true,
            danmakuEnabled = p[Keys.DANMAKU_ENABLED] ?: true,
            newDanmakuApi = p[Keys.NEW_DANMAKU_API] ?: true,
            danmakuOpacity = p[Keys.DANMAKU_OPACITY] ?: 0.85f,
            danmakuFontScale = p[Keys.DANMAKU_FONT_SCALE] ?: 1.0f,
            coverPlayEnabled = p[Keys.COVER_PLAY] ?: false,
            useDynamicColor = p[Keys.DYNAMIC_COLOR] ?: true,
            noVipColor = p[Keys.NO_VIP_COLOR] ?: false,
            noMedal = p[Keys.NO_MEDAL] ?: false,
            replyMarqueeName = p[Keys.REPLY_MARQUEE] ?: false,
            linkEnable = p[Keys.LINK_ENABLE] ?: true,
            strictUrlMatch = p[Keys.STRICT_URL_MATCH] ?: false,
            followGroupMode = p[Keys.FOLLOW_GROUP_MODE] ?: false,
            nightReminderEnable = p[Keys.NIGHT_REMINDER] ?: false,
            searchDefaultContentEnable = p[Keys.SEARCH_DEFAULT_CONTENT] ?: true,
            recentUpDisplayEnable = p[Keys.RECENT_UP_DISPLAY] ?: true,
            rcmdApiNewParam = p[Keys.RCMD_NEW_PARAM] ?: true,
            loadTransition = p[Keys.LOAD_TRANSITION] ?: true,
            snackbarEnable = p[Keys.SNACKBAR_ENABLE] ?: true
        )
    }

    suspend fun current(): UserPreferences = preferencesFlow.first()

    suspend fun saveAuthSession(cookies: String, mid: Long, csrf: String, refreshToken: String = "") {
        context.biliDataStore.edit {
            it[Keys.COOKIES] = cookies
            it[Keys.MID] = mid
            it[Keys.CSRF] = csrf
            if (refreshToken.isNotBlank()) it[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun clearAuthSession() {
        context.biliDataStore.edit {
            it.remove(Keys.COOKIES)
            it.remove(Keys.MID)
            it.remove(Keys.CSRF)
            it.remove(Keys.ACCESS_KEY)
            it.remove(Keys.REFRESH_TOKEN)
            it[Keys.DYNAMIC_UPDATE_NUM] = 0
            it[Keys.MESSAGE_UPDATE_NUM] = 0
        }
    }

    suspend fun saveWbiKey(mixinKey: String, dateStamp: Int) {
        context.biliDataStore.edit {
            it[Keys.WBI_MIXIN_KEY] = mixinKey
            it[Keys.LAST_WBI_DATE] = dateStamp
        }
    }

    suspend fun updateUnreadCounts(dynamicCount: Int? = null, messageCount: Int? = null) {
        context.biliDataStore.edit {
            dynamicCount?.let { count -> it[Keys.DYNAMIC_UPDATE_NUM] = count }
            messageCount?.let { count -> it[Keys.MESSAGE_UPDATE_NUM] = count }
        }
    }

    suspend fun updateMenuOrder(order: List<String>) {
        context.biliDataStore.edit { it[Keys.MENU_SORT] = order.joinToString(";") }
    }

    suspend fun updateBoolean(keyName: String, value: Boolean) {
        context.biliDataStore.edit { it[booleanPreferencesKey(keyName)] = value }
    }

    suspend fun updateInt(keyName: String, value: Int) {
        context.biliDataStore.edit { it[intPreferencesKey(keyName)] = value }
    }

    suspend fun updateString(keyName: String, value: String) {
        context.biliDataStore.edit { it[stringPreferencesKey(keyName)] = value }
    }

    suspend fun updateFloat(keyName: String, value: Float) {
        context.biliDataStore.edit { it[floatPreferencesKey(keyName)] = value }
    }
}
