package com.xiaoxili.movies.data

import com.xiaoxili.movies.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 纯苹果CMS v10 JSON 采集站聚合搜索。
 * 只按「片名 + 年份」查询，不做站内推荐；多站点并发，单个站点超时/报错直接跳过。
 */
class CmsApi(
    private val config: AppConfig,
    private val client: OkHttpClient = defaultClient()
) {

    /* --------------------------- 聚合搜索 --------------------------- */

    suspend fun search(title: String, year: Int? = null): CmsSearchResult {
        val keyword = title.trim()
        val domains = config.cmsDomains
        if (domains.isEmpty()) {
            throw CmsException("未配置采集站域名，请先在设置中添加")
        }
        if (keyword.isEmpty()) {
            return CmsSearchResult(emptyList(), emptyList())
        }

        val outcomes: List<Pair<String, List<CmsMatch>?>> = supervisorScope {
            domains.map { domain ->
                async {
                    try {
                        domain to searchOnSite(domain, keyword)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // 失效站/超时站：跳过，不影响其它站点
                        domain to null
                    }
                }
            }.awaitAll()
        }

        val failedSites = outcomes.filter { it.second == null }.map { it.first }
        val candidates = outcomes.mapNotNull { it.second }.flatten()

        val normalizedKeyword = normalizeForMatch(keyword)
        val matches = candidates
            .filter { it.matches(normalizedKeyword, year) }
            .distinctBy { it.siteHost + "|" + it.vodId + "|" + it.playSources.joinToString { s -> s.episodes.joinToString { e -> e.url } } }
            .sortedWith(
                compareByDescending<CmsMatch> { it.yearValue != null && it.yearValue == year }
                    .thenByDescending { it.normalizedName == normalizedKeyword }
                    .thenByDescending { it.sourceCount }
            )

        return CmsSearchResult(matches, failedSites)
    }

    /* --------------------------- 站内详情 --------------------------- */

    suspend fun fetchDetail(site: String, vodId: Int): CmsVodDetail? {
        if (vodId <= 0) return null
        return try {
            val response = fetch(
                site,
                linkedMapOf(
                    "ac" to "detail",
                    "ids" to vodId.toString()
                )
            )
            response.list.firstOrNull { it.vodId == vodId } ?: response.list.firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /* --------------------------- 内部实现 --------------------------- */

    private suspend fun searchOnSite(site: String, keyword: String): List<CmsMatch> {
        val response = fetch(
            site,
            linkedMapOf(
                "ac" to "videolist",
                "wd" to keyword,
                "page" to "1"
            )
        )

        if (response.list.isEmpty()) return emptyList()

        // 有的站点 ac=videolist 只回简表，缺少 vod_play_url，需要用 ac=detail 补一把。
        val needDetail = response.list.all { it.vodPlayUrl.isBlank() }
        val items = if (needDetail) {
            val ids = response.list.take(5).joinToString(",") { it.vodId.toString() }
            val detailedById = try {
                fetch(
                    site,
                    linkedMapOf(
                        "ac" to "detail",
                        "ids" to ids
                    )
                ).list.associateBy { it.vodId }
            } catch (_: Exception) {
                emptyMap()
            }
            response.list.map { detailedById[it.vodId] ?: it }
        } else {
            response.list
        }

        return items.mapNotNull { it.toMatch(site) }
    }

    private suspend fun fetch(site: String, params: Map<String, String>): CmsDetailResponse {
        val builder = site.toHttpUrl().newBuilder()
            .addPathSegments("api.php/provide/vod/")

        params.forEach { (name, value) -> builder.addQueryParameter(name, value) }

        val request = Request.Builder()
            .url(builder.build())
            .header("Accept", "application/json")
            .header("User-Agent", "XiaoxiliMovies/${BuildConfig.VERSION_NAME} (Android)")
            .get()
            .build()

        val body = executeText(request)
        val response = try {
            json.decodeFromString(CmsDetailResponse.serializer(), body)
        } catch (e: Exception) {
            throw CmsException("采集站返回格式无法解析：${e.message}")
        }

        if (response.code != 1 && response.list.isEmpty()) {
            throw CmsException(response.msg.ifBlank { "采集站返回 code=${response.code}" })
        }
        return response
    }

    private suspend fun executeText(request: Request): String {
        return suspendCancellableCoroutine { continuation ->
            val call: Call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }

            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        val bodyText = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(
                                    CmsException("HTTP ${resp.code}：${bodyText.take(120)}")
                                )
                            }
                            return
                        }
                        if (continuation.isActive) {
                            continuation.resume(bodyText)
                        }
                    }
                }
            })
        }
    }

    private fun CmsVodDetail.toMatch(site: String): CmsMatch? {
        val playableSources = toPlaySources()
            .map { source ->
                source.copy(
                    episodes = source.episodes
                        .distinctBy { it.url }
                )
            }
            .filter { it.isPlayable }

        if (playableSources.isEmpty()) return null

        return CmsMatch(
            site = site,
            siteHost = siteHostOf(site),
            vodId = vodId,
            vodName = vodName,
            vodYear = vodYear,
            vodPic = vodPic,
            vodRemarks = vodRemarks,
            playSources = playableSources
        )
    }

    private fun CmsMatch.matches(normalizedKeyword: String, year: Int?): Boolean {
        if (normalizedKeyword.isEmpty()) return false
        val nameHit = normalizedName == normalizedKeyword ||
            (normalizedKeyword.length >= 2 && normalizedName.contains(normalizedKeyword))
        if (!nameHit) return false

        val itemYear = yearValue
        if (year != null) {
            if (itemYear != null && itemYear != year) return false
            if (itemYear == null && normalizedName != normalizedKeyword) return false
        }
        return true
    }

    companion object {
        val json: Json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
        }

        fun defaultClient(): OkHttpClient {
            val logging = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
            return OkHttpClient.Builder()
                .connectionPool(ConnectionPool(12, 2, TimeUnit.MINUTES))
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .writeTimeout(8, TimeUnit.SECONDS)
                .callTimeout(10, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false)
                .addInterceptor(logging)
                .build()
        }

        fun normalizeForMatch(raw: String): String =
            raw.lowercase().filter { it.isLetterOrDigit() }

        fun siteHostOf(site: String): String =
            runCatching { site.toHttpUrl().host }.getOrDefault(site)
    }
}

/* --------------------------- 对外结果模型 --------------------------- */

data class CmsMatch(
    val site: String,
    val siteHost: String,
    val vodId: Int,
    val vodName: String,
    val vodYear: String,
    val vodPic: String,
    val vodRemarks: String,
    val playSources: List<PlaySource>
) {
    val normalizedName: String
        get() = CmsApi.normalizeForMatch(vodName)

    val yearValue: Int?
        get() = vodYear.trim().take(4).toIntOrNull()

    val sourceCount: Int
        get() = playSources.size

    val episodeTotal: Int
        get() = playSources.sumOf { it.episodeCount }
}

data class CmsSearchResult(
    val matches: List<CmsMatch>,
    val failedSites: List<String>
) {
    val isEmpty: Boolean
        get() = matches.isEmpty()
}

class CmsException(message: String) : Exception(message)
