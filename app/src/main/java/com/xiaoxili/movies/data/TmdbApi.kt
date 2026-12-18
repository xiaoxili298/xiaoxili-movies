package com.xiaoxili.movies.data

import com.xiaoxili.movies.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * TMDB 数据源：只负责“已上映影片”的列表与筛选，不掺采集站推荐内容。
 * 鉴权同时兼容 v3 API Key（query 参数）和 v4 Bearer Token（JWT）。
 */
class TmdbApi(
    private val config: AppConfig,
    private val client: OkHttpClient = defaultClient()
) {

    /* --------------------------- 列表接口 --------------------------- */

    suspend fun nowPlayingMovies(page: Int = 1, region: String = "CN"): TmdbPagedResponse<TmdbMovieSummary> {
        val params = linkedMapOf(
            "page" to page.coerceAtLeast(1).toString(),
            "region" to region
        )
        return execute(request("movie/now_playing", params), TmdbPagedResponse.serializer(TmdbMovieSummary.serializer()))
    }

    suspend fun popularMovies(page: Int = 1): TmdbPagedResponse<TmdbMovieSummary> {
        val params = linkedMapOf("page" to page.coerceAtLeast(1).toString())
        return execute(request("movie/popular", params), TmdbPagedResponse.serializer(TmdbMovieSummary.serializer()))
    }

    suspend fun topRatedMovies(page: Int = 1): TmdbPagedResponse<TmdbMovieSummary> {
        val params = linkedMapOf("page" to page.coerceAtLeast(1).toString())
        return execute(request("movie/top_rated", params), TmdbPagedResponse.serializer(TmdbMovieSummary.serializer()))
    }

    /**
     * 分类筛选：类型 / 年份 / 地区，走 discover。
     * primary_release_date.lte=今天，确保不返回未上映影片。
     */
    suspend fun discoverMovies(filter: TmdbFilter, page: Int = 1): TmdbPagedResponse<TmdbMovieSummary> {
        val params = linkedMapOf(
            "page" to page.coerceAtLeast(1).toString(),
            "sort_by" to filter.sortBy,
            "include_adult" to "false",
            "include_video" to "false",
            "vote_count.gte" to filter.minVoteCount.coerceAtLeast(0).toString(),
            "primary_release_date.lte" to todayIsoDate()
        )

        filter.genreId?.let { params["with_genres"] = it.toString() }
        filter.year?.let { params["primary_release_year"] = it.toString() }
        filter.region?.takeIf { it.isNotBlank() }?.let {
            params["with_origin_country"] = it
            params["region"] = it
        }

        return execute(request("discover/movie", params), TmdbPagedResponse.serializer(TmdbMovieSummary.serializer()))
    }

    /* --------------------------- 详情接口 --------------------------- */

    suspend fun movieDetail(movieId: Int): TmdbMovieDetail {
        return execute(
            request("movie/$movieId", emptyMap()),
            TmdbMovieDetail.serializer()
        )
    }

    /** 演员与主创：GET movie/{movie_id}/credits。 */
    suspend fun movieCredits(movieId: Int): TmdbCreditsResponse {
        return execute(
            request("movie/$movieId/credits", emptyMap()),
            TmdbCreditsResponse.serializer()
        )
    }

    /** 相似电影：GET movie/{movie_id}/similar，复用现有分页模型。 */
    suspend fun similarMovies(movieId: Int, page: Int = 1): TmdbPagedResponse<TmdbMovieSummary> {
        val params = linkedMapOf(
            "page" to page.coerceAtLeast(1).toString()
        )
        return execute(
            request("movie/$movieId/similar", params),
            TmdbPagedResponse.serializer(TmdbMovieSummary.serializer())
        )
    }

    /* --------------------------- 工具方法 --------------------------- */

    val isConfigured: Boolean
        get() = config.tmdbApiKey.isNotBlank()

    /** 海报地址，默认 w500。 */
    fun posterUrl(posterPath: String?, size: String = POSTER_SIZE): String? {
        if (posterPath.isNullOrBlank()) return null
        return buildImageUrl(size, posterPath)
    }

    /** 背景图地址，默认 w780。 */
    fun backdropUrl(backdropPath: String?, size: String = BACKDROP_SIZE): String? {
        if (backdropPath.isNullOrBlank()) return null
        return buildImageUrl(size, backdropPath)
    }

    private fun buildImageUrl(size: String, path: String): String {
        val base = config.tmdbImageBaseUrl.trimEnd('/')
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        return "$base/$size$normalizedPath"
    }

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun request(path: String, extraParams: Map<String, String>): Request {
        val key = config.tmdbApiKey.trim()
        if (key.isEmpty()) {
            throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
        }

        // 保持原有判断规则：v4 Token 为 JWT（两段点号或 eyJ 开头）。
        val isBearerToken = key.count { it == '.' } == 2 || key.startsWith("eyJ")

        val builder: HttpUrl.Builder = config.tmdbBaseUrl.toHttpUrl().newBuilder()
            .addPathSegments(path.trimStart('/'))
            .addQueryParameter("language", config.tmdbLanguage)

        extraParams.forEach { (name, value) ->
            if (value.isNotEmpty()) {
                builder.addQueryParameter(name, value)
            }
        }

        // v3 API Key 才进入查询参数；v4 Token 绝不进入 URL。
        if (!isBearerToken) {
            builder.addQueryParameter("api_key", key)
        }

        val requestBuilder = Request.Builder()
            .url(builder.build())
            .header("Accept", "application/json")
            .header("User-Agent", "XiaoxiliMovies/${BuildConfig.VERSION_NAME} (Android)")

        // v4 Bearer Token 只走 Authorization 头。
        if (isBearerToken) {
            requestBuilder.header("Authorization", "Bearer $key")
        }

        return requestBuilder.build()
    }

    private suspend fun <T> execute(request: Request, deserializer: DeserializationStrategy<T>): T {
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
                            val serverMessage = runCatching {
                                json.decodeFromString(TmdbErrorBody.serializer(), bodyText).statusMessage
                            }.getOrNull()
                            if (continuation.isActive) {
                                continuation.resumeWithException(
                                    TmdbException(
                                        resp.code,
                                        serverMessage?.takeIf { it.isNotBlank() }
                                            ?: "TMDB 请求失败：HTTP ${resp.code}"
                                    )
                                )
                            }
                            return
                        }

                        val parsed = runCatching {
                            json.decodeFromString(deserializer, bodyText)
                        }

                        if (continuation.isActive) {
                            parsed.fold(
                                onSuccess = { continuation.resume(it) },
                                onFailure = {
                                    continuation.resumeWithException(
                                        TmdbException(0, "解析 TMDB 响应失败：${it.message}")
                                    )
                                }
                            )
                        }
                    }
                }
            })
        }
    }

    companion object {
        const val POSTER_SIZE = "w500"
        const val BACKDROP_SIZE = "w780"

        val json: Json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
            explicitNulls = false
        }

        fun defaultClient(): OkHttpClient {
            val logging = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }

            val timeout = BuildConfig.HTTP_TIMEOUT_SECONDS.coerceAtLeast(5).toLong()

            return OkHttpClient.Builder()
                .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
                .connectTimeout(timeout, TimeUnit.SECONDS)
                .readTimeout(timeout, TimeUnit.SECONDS)
                .writeTimeout(timeout, TimeUnit.SECONDS)
                .callTimeout(timeout * 2, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .addInterceptor(logging)
                .build()
        }
    }
}

/** 发现接口的筛选参数。 */
data class TmdbFilter(
    val genreId: Int? = null,
    val year: Int? = null,
    val region: String? = null,
    val sortBy: String = "popularity.desc",
    val minVoteCount: Int = 20
)

class TmdbException(val statusCode: Int, message: String) : Exception(message)

@Serializable
private data class TmdbErrorBody(
    @SerialName("status_code") val statusCode: Int = 0,
    @SerialName("status_message") val statusMessage: String = "",
    @SerialName("success") val success: Boolean = false
)
