package com.xiaoxili.movies.data

import android.content.Context
import android.content.SharedPreferences
import com.xiaoxili.movies.BuildConfig
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * 本地配置中心：TMDB Key / TMDB 域名 / 纯苹果CMS 采集站基础域名列表 / 收藏 / 观看历史 / 免责声明同意状态。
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

    /* --------------------------- 工具方法 --------------------------- */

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
        "favoriteCount" to favorites.size.toString()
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
