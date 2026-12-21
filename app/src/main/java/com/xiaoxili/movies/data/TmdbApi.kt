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

class TmdbApi(
    private val config: AppConfig,
    private val client: OkHttpClient = defaultClient()
) {

    /* --------------------------- 电影列表接口 --------------------------- */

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

    suspend fun searchMovies(query: String, page: Int = 1): TmdbPagedResponse<TmdbMovieSummary> {
        val params = linkedMapOf(
            "query" to query.trim(),
            "page" to page.coerceAtLeast(1).toString(),
            "include_adult" to "false"
        )
        return execute(request("search/movie", params), TmdbPagedResponse.serializer(TmdbMovieSummary.serializer()))
    }

    /* --------------------------- 电视剧列表接口 --------------------------- */

    suspend fun popularTv(page: Int = 1): TmdbPagedResponse<TmdbTvSummary> {
        val params = linkedMapOf("page" to page.coerceAtLeast(1).toString())
        return execute(request("tv/popular", params), TmdbPagedResponse.serializer(TmdbTvSummary.serializer()))
    }

    suspend fun onTheAirTv(page: Int = 1): TmdbPagedResponse<TmdbTvSummary> {
        val params = linkedMapOf("page" to page.coerceAtLeast(1).toString())
        return execute(request("tv/on_the_air", params), TmdbPagedResponse.serializer(TmdbTvSummary.serializer()))
    }

    suspend fun topRatedTv(page: Int = 1): TmdbPagedResponse<TmdbTvSummary> {
        val params = linkedMapOf("page" to page.coerceAtLeast(1).toString())
        return execute(request("tv/top_rated", params), TmdbPagedResponse.serializer(TmdbTvSummary.serializer()))
    }

    suspend fun discoverTv(filter: TmdbFilter, page: Int = 1): TmdbPagedResponse<TmdbTvSummary> {
        val params = linkedMapOf(
            "page" to page.coerceAtLeast(1).toString(),
            "sort_by" to filter.sortBy,
            "include_adult" to "false",
            "vote_count.gte" to filter.minVoteCount.coerceAtLeast(0).toString(),
            "first_air_date.lte" to todayIsoDate()
        )

        filter.genreId?.let { params["with_genres"] = it.toString() }
        filter.year?.let { params["first_air_date_year"] = it.toString() }
        filter.region?.takeIf { it.isNotBlank() }?.let {
            params["with_origin_country"] = it
        }

        return execute(request("discover/tv", params), TmdbPagedResponse.serializer(TmdbTvSummary.serializer()))
    }

    suspend fun searchTv(query: String, page: Int = 1): TmdbPagedResponse<TmdbTvSummary> {
        val params = linkedMapOf(
            "query" to query.trim(),
            "page" to page.coerceAtLeast(1).toString(),
            "include_adult" to "false"
        )
        return execute(request("search/tv", params), TmdbPagedResponse.serializer(TmdbTvSummary.serializer()))
    }

    /* --------------------------- 电影详情接口 --------------------------- */

    suspend fun movieDetail(movieId: Int): TmdbMovieDetail {
        return execute(
            request("movie/$movieId", emptyMap()),
            TmdbMovieDetail.serializer()
        )
    }

    suspend fun movieCredits(movieId: Int): TmdbCreditsResponse {
        return execute(
            request("movie/$movieId/credits", emptyMap()),
            TmdbCreditsResponse.serializer()
        )
    }

    suspend fun similarMovies(movieId: Int, page: Int = 1): TmdbPagedResponse<TmdbMovieSummary> {
        val params = linkedMapOf(
            "page" to page.coerceAtLeast(1).toString()
        )
        return execute(
            request("movie/$movieId/similar", params),
            TmdbPagedResponse.serializer(TmdbMovieSummary.serializer())
        )
    }

    /* --------------------------- 电视剧详情接口 --------------------------- */

    suspend fun tvDetail(tvId: Int): TmdbTvDetail {
        val params = linkedMapOf(
            "append_to_response" to "credits,recommendations"
        )
        return execute(
            request("tv/$tvId", params),
            TmdbTvDetail.serializer()
        )
    }

    /** 单季剧集信息 */
    suspend fun tvSeasonDetail(tvId: Int, seasonNumber: Int): TmdbSeasonDetail {
        return execute(
            request("tv/$tvId/season/$seasonNumber", emptyMap()),
            TmdbSeasonDetail.serializer()
        )
    }

    /* --------------------------- 工具方法 --------------------------- */

    val isConfigured: Boolean
        get() = config.tmdbApiKey.isNotBlank()

    fun posterUrl(posterPath: String?, size: String = POSTER_SIZE): String? {
        if (posterPath.isNullOrBlank()) return null
        return buildImageUrl(size, posterPath)
    }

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

        val isBearerToken = key.count { it == '.' } == 2 || key.startsWith("eyJ")

        val builder: HttpUrl.Builder = config.tmdbBaseUrl.toHttpUrl().newBuilder()
            .addPathSegments(path.trimStart('/'))
            .addQueryParameter("language", config.tmdbLanguage)

        extraParams.forEach { (name, value) ->
            if (value.isNotEmpty()) {
                builder.addQueryParameter(name, value)
            }
        }

        if (!isBearerToken) {
            builder.addQueryParameter("api_key", key)
        }

        val requestBuilder = Request.Builder()
            .url(builder.build())
            .header("Accept", "application/json")
            .header("User-Agent", "XiaoxiliMovies/${BuildConfig.VERSION_NAME} (Android)")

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
