package com.xiaoxili.movies.data

import android.content.Context
import android.content.SharedPreferences
import com.xiaoxili.movies.BuildConfig
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * 外观主题模式：跟随系统 / 固定浅色 / 固定深色。
 * 由设置页写入、MainActivity 读取并驱动 XiaoxiliTheme。
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStored(value: String?): ThemeMode = when (value?.lowercase()) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

/**
 * 本地配置中心：TMDB Key / TMDB 域名 / 纯苹果CMS 采集站基础域名列表 / 收藏 / 观看历史 /
 * 免责声明同意状态 / 播放进度、倍速与播放设置 / 外观主题模式。
 */
class AppConfig private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val historySerializer = ListSerializer(WatchHistoryItem.serializer())
    private val favoritesSerializer = ListSerializer(FavoriteItem.serializer())
    private val progressSerializer = MapSerializer(String.serializer(), Long.serializer())

    /* ---------------------------- TMDB ---------------------------- */

    var tmdbApiKey: String
        get() = prefs.getString(KEY_TMDB_API_KEY, null)
            ?.takeIf { it.isNotBlank() }
            ?: BuildConfig.TMDB_API_KEY
        set(value) {
            prefs.edit().putString(KEY_TMDB_API_KEY, value.trim()).apply()
        }

    var tmdbBaseUrl: String
        get() = prefs.getString(KEY_TMDB_BASE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_TMDB_BASE_URL
        set(value) {
            prefs.edit().putString(KEY_TMDB_BASE_URL, normalizeBaseUrl(value)).apply()
        }

    var tmdbImageBaseUrl: String
        get() = prefs.getString(KEY_TMDB_IMAGE_BASE_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_TMDB_IMAGE_BASE_URL
        set(value) {
            prefs.edit().putString(KEY_TMDB_IMAGE_BASE_URL, normalizeBaseUrl(value)).apply()
        }

    var tmdbLanguage: String
        get() = prefs.getString(KEY_TMDB_LANGUAGE, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_TMDB_LANGUAGE
        set(value) {
            prefs.edit().putString(KEY_TMDB_LANGUAGE, value.trim().ifBlank { DEFAULT_TMDB_LANGUAGE }).apply()
        }

    val isTmdbConfigured: Boolean
        get() = tmdbApiKey.isNotBlank()

    /* -------------------------- 采集站域名 -------------------------- */

    var cmsDomains: List<String>
        get() {
            val stored = prefs.getString(KEY_CMS_DOMAINS, null)
            val raw = stored ?: BuildConfig.CMS_DOMAINS
            return parseDomains(raw)
        }
        set(value) {
            prefs.edit().putString(KEY_CMS_DOMAINS, normalizeDomains(value).joinToString("\n")).apply()
        }

    val isCmsConfigured: Boolean
        get() = cmsDomains.isNotEmpty()

    fun addCmsDomain(domain: String) {
        cmsDomains = cmsDomains + domain
    }

    fun removeCmsDomain(domain: String) {
        cmsDomains = cmsDomains.filterNot { it.equals(domain.trim(), ignoreCase = true) }
    }

    /* --------------------------- 免责声明 --------------------------- */

    var disclaimerAccepted: Boolean
        get() = prefs.getBoolean(KEY_DISCLAIMER_ACCEPTED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_DISCLAIMER_ACCEPTED, value).apply()
        }

    /* --------------------------- 外观主题 --------------------------- */

    var themeMode: ThemeMode
        get() = ThemeMode.fromStored(prefs.getString(KEY_THEME_MODE, null))
        set(value) {
            prefs.edit().putString(KEY_THEME_MODE, value.name.lowercase()).apply()
        }

    /* --------------------------- 收藏 --------------------------- */

    var favorites: List<FavoriteItem>
        get() {
            val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
            return runCatching {
                json.decodeFromString(favoritesSerializer, raw)
            }.getOrDefault(emptyList())
        }
        set(value) {
            prefs.edit().putString(
                KEY_FAVORITES,
                json.encodeToString(favoritesSerializer, value)
            ).apply()
        }

    fun isFavorite(mediaType: MediaType, id: Int): Boolean {
        if (id <= 0) return false
        return favorites.any { it.mediaType == mediaType && it.id == id }
    }

    /** 返回 true 表示当前已收藏。 */
    fun toggleFavorite(item: FavoriteItem): Boolean {
        if (item.id <= 0) return false
        val current = favorites
        val exists = current.any { it.mediaType == item.mediaType && it.id == item.id }
        val next = if (exists) {
            current.filterNot { it.mediaType == item.mediaType && it.id == item.id }
        } else {
            val cleaned = current.filterNot { it.mediaType == item.mediaType && it.id == item.id }
            listOf(item) + cleaned
        }
        favorites = next
        return !exists
    }

    fun removeFavorite(mediaType: MediaType, id: Int) {
        if (id <= 0) return
        favorites = favorites.filterNot { it.mediaType == mediaType && it.id == id }
    }

    /* --------------------------- 观看历史 --------------------------- */

    var watchHistory: List<WatchHistoryItem>
        get() {
            val raw = prefs.getString(KEY_WATCH_HISTORY, null) ?: return emptyList()
            return runCatching {
                json.decodeFromString(historySerializer, raw)
            }.getOrDefault(emptyList())
        }
        set(value) {
            prefs.edit().putString(
                KEY_WATCH_HISTORY,
                json.encodeToString(historySerializer, value)
            ).apply()
        }

    fun addWatchHistory(item: WatchHistoryItem) {
        if (item.movieId <= 0) return
        val current = watchHistory.filterNot {
            it.mediaType == item.mediaType && it.movieId == item.movieId
        }
        watchHistory = (listOf(item) + current).take(50)
    }

    fun removeWatchHistory(mediaType: MediaType, movieId: Int) {
        if (movieId <= 0) return
        watchHistory = watchHistory.filterNot {
            it.mediaType == mediaType && it.movieId == movieId
        }
    }

    fun clearWatchHistory() {
        prefs.edit().remove(KEY_WATCH_HISTORY).apply()
    }

    /* --------------------------- 播放进度与倍速 --------------------------- */

    var playbackProgress: Map<String, Long>
        get() {
            val raw = prefs.getString(KEY_PLAYBACK_PROGRESS, null) ?: return emptyMap()
            return runCatching {
                json.decodeFromString(progressSerializer, raw)
            }.getOrDefault(emptyMap())
        }
        set(value) {
            prefs.edit().putString(
                KEY_PLAYBACK_PROGRESS,
                json.encodeToString(progressSerializer, value)
            ).apply()
        }

    fun getPlaybackProgress(key: String): Long? {
        if (key.isBlank()) return null
        return playbackProgress[key]?.takeIf { it > 0L }
    }

    fun savePlaybackProgress(key: String, positionMs: Long) {
        if (key.isBlank() || positionMs <= 0L) return
        val current = playbackProgress
        val next = LinkedHashMap<String, Long>(current.size + 1)
        current.forEach { (k, v) -> if (k != key) next[k] = v }
        next[key] = positionMs
        val trimmed = if (next.size > MAX_PROGRESS_ENTRIES) {
            val entries = next.entries.toList()
            val start = entries.size - MAX_PROGRESS_ENTRIES
            LinkedHashMap<String, Long>(MAX_PROGRESS_ENTRIES).apply {
                for (i in start until entries.size) {
                    put(entries[i].key, entries[i].value)
                }
            }
        } else {
            next
        }
        playbackProgress = trimmed
    }

    fun clearPlaybackProgress(key: String) {
        if (key.isBlank()) return
        val current = playbackProgress
        if (!current.containsKey(key)) return
        playbackProgress = current.filterKeys { it != key }
    }

    fun clearAllPlaybackProgress() {
        prefs.edit().remove(KEY_PLAYBACK_PROGRESS).apply()
    }

    var playbackSpeed: Float
        get() = prefs.getFloat(KEY_PLAYBACK_SPEED, 1f).coerceIn(0.5f, 3f)
        set(value) {
            prefs.edit().putFloat(KEY_PLAYBACK_SPEED, value.coerceIn(0.5f, 3f)).apply()
        }

    /* --------------------------- 播放设置开关 --------------------------- */

    var autoNextEpisode: Boolean
        get() = prefs.getBoolean(KEY_AUTO_NEXT_EPISODE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_NEXT_EPISODE, value).apply()
        }

    var longPressSpeed2x: Boolean
        get() = prefs.getBoolean(KEY_LONG_PRESS_SPEED_2X, true)
        set(value) {
            prefs.edit().putBoolean(KEY_LONG_PRESS_SPEED_2X, value).apply()
        }

    var rememberProgress: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_PROGRESS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_REMEMBER_PROGRESS, value).apply()
        }

    /* --------------------------- 工具方法 --------------------------- */

    /**
     * 仅重置配置与列表类数据：TMDB Key / 域名 / 采集站 / 收藏 / 历史 / 免责声明 / 外观。
     * 不清播放进度、倍速与播放设置——它们属于观看数据与运行时偏好，与「重置设置」语义分离。
     */
    fun resetToDefaults() {
        prefs.edit()
            .remove(KEY_TMDB_API_KEY)
            .remove(KEY_TMDB_BASE_URL)
            .remove(KEY_TMDB_IMAGE_BASE_URL)
            .remove(KEY_TMDB_LANGUAGE)
            .remove(KEY_CMS_DOMAINS)
            .remove(KEY_WATCH_HISTORY)
            .remove(KEY_FAVORITES)
            .remove(KEY_DISCLAIMER_ACCEPTED)
            .remove(KEY_THEME_MODE)
            .apply()
    }

    fun exportSnapshot(): Map<String, String> = linkedMapOf(
        "tmdbApiKey" to maskKey(tmdbApiKey),
        "tmdbBaseUrl" to tmdbBaseUrl,
        "tmdbImageBaseUrl" to tmdbImageBaseUrl,
        "tmdbLanguage" to tmdbLanguage,
        "cmsDomains" to cmsDomains.joinToString(","),
        "disclaimerAccepted" to disclaimerAccepted.toString(),
        "historyCount" to watchHistory.size.toString(),
        "favoriteCount" to favorites.size.toString(),
        "playbackSpeed" to playbackSpeed.toString(),
        "playbackProgressCount" to playbackProgress.size.toString(),
        "autoNextEpisode" to autoNextEpisode.toString(),
        "longPressSpeed2x" to longPressSpeed2x.toString(),
        "rememberProgress" to rememberProgress.toString(),
        "themeMode" to themeMode.name.lowercase()
    )

    private fun maskKey(key: String): String {
        if (key.isBlank()) return ""
        if (key.length <= 6) return "***"
        return key.take(3) + "***" + key.takeLast(3)
    }

    companion object {
        private const val PREFS_NAME = "xiaoxili_movies_config"
        private const val KEY_TMDB_API_KEY = "tmdb_api_key"
        private const val KEY_TMDB_BASE_URL = "tmdb_base_url"
        private const val KEY_TMDB_IMAGE_BASE_URL = "tmdb_image_base_url"
        private const val KEY_TMDB_LANGUAGE = "tmdb_language"
        private const val KEY_CMS_DOMAINS = "cms_domains"
        private const val KEY_WATCH_HISTORY = "watch_history"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_DISCLAIMER_ACCEPTED = "disclaimer_accepted"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PLAYBACK_PROGRESS = "playback_progress"
        private const val KEY_PLAYBACK_SPEED = "playback_speed"
        private const val KEY_AUTO_NEXT_EPISODE = "auto_next_episode"
        private const val KEY_LONG_PRESS_SPEED_2X = "long_press_speed_2x"
        private const val KEY_REMEMBER_PROGRESS = "remember_progress"
        private const val MAX_PROGRESS_ENTRIES = 200

        private val DEFAULT_TMDB_BASE_URL: String =
            BuildConfig.TMDB_BASE_URL.ifBlank { "https://api.themoviedb.org/3/" }

        private val DEFAULT_TMDB_IMAGE_BASE_URL: String =
            BuildConfig.TMDB_IMAGE_BASE_URL.ifBlank { "https://image.tmdb.org/t/p/" }

        private val DEFAULT_TMDB_LANGUAGE: String =
            BuildConfig.TMDB_LANGUAGE.ifBlank { "zh-CN" }

        @Volatile
        private var instance: AppConfig? = null

        fun get(context: Context): AppConfig {
            return instance ?: synchronized(this) {
                instance ?: AppConfig(context.applicationContext).also { instance = it }
            }
        }

        fun normalizeDomains(domains: List<String>): List<String> {
            return domains
                .mapNotNull { raw ->
                    var value = raw.trim()
                    if (value.isEmpty()) return@mapNotNull null
                    if (!value.startsWith("http://") && !value.startsWith("https://")) {
                        value = "https://$value"
                    }
                    value.trimEnd('/')
                }
                .distinctBy { it.lowercase() }
        }

        private fun parseDomains(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            val parts = raw
                .replace("\r", "\n")
                .split('\n', ',', ';')
                .map { it.trim() }
            return normalizeDomains(parts)
        }

        private fun normalizeBaseUrl(raw: String): String {
            var value = raw.trim()
            if (value.isEmpty()) return value
            if (!value.startsWith("http://") && !value.startsWith("https://")) {
                value = "https://$value"
            }
            return if (value.endsWith("/")) value else "$value/"
        }
    }
}
