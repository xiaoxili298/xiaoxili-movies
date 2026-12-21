package com.xiaoxili.movies.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* ============================ TMDB ============================ */

@Serializable
data class TmdbPagedResponse<T>(
    @SerialName("page") val page: Int = 1,
    @SerialName("results") val results: List<T> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("total_results") val totalResults: Int = 0
)

@Serializable
data class TmdbMovieSummary(
    @SerialName("id") val id: Int = 0,
    @SerialName("title") val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    @SerialName("overview") val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("popularity") val popularity: Double = 0.0,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("original_language") val originalLanguage: String = "",
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("video") val video: Boolean = false
) {
    val releaseYear: Int?
        get() = releaseDate.take(4).toIntOrNull()

    val isReleased: Boolean
        get() {
            val date = releaseDate.trim()
            if (date.length < 10) return false
            val parsed = parseIsoDate(date) ?: return false
            return !parsed.after(Date())
        }
}

@Serializable
data class TmdbTvSummary(
    @SerialName("id") val id: Int = 0,
    @SerialName("name") val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    @SerialName("overview") val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("popularity") val popularity: Double = 0.0,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("original_language") val originalLanguage: String = "",
    @SerialName("adult") val adult: Boolean = false
) {
    val releaseYear: Int?
        get() = firstAirDate.take(4).toIntOrNull()

    val isReleased: Boolean
        get() {
            val date = firstAirDate.trim()
            if (date.length < 10) return false
            val parsed = parseIsoDate(date) ?: return false
            return !parsed.after(Date())
        }
}

@Serializable
data class TmdbSeasonSummary(
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("name") val name: String = "",
    @SerialName("episode_count") val episodeCount: Int = 0,
    @SerialName("air_date") val airDate: String = "",
    @SerialName("poster_path") val posterPath: String? = null
)

@Serializable
data class TmdbEpisode(
    @SerialName("id") val id: Int = 0,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    @SerialName("name") val name: String = "",
    @SerialName("overview") val overview: String = "",
    @SerialName("air_date") val airDate: String = "",
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("runtime") val runtime: Int? = null
)

@Serializable
data class TmdbSeasonDetail(
    @SerialName("id") val id: Int = 0,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("name") val name: String = "",
    @SerialName("overview") val overview: String = "",
    @SerialName("air_date") val airDate: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("episodes") val episodes: List<TmdbEpisode> = emptyList()
)

@Serializable
data class TmdbTvDetail(
    @SerialName("id") val id: Int = 0,
    @SerialName("name") val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    @SerialName("overview") val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("genres") val genres: List<TmdbGenre> = emptyList(),
    @SerialName("number_of_seasons") val numberOfSeasons: Int = 0,
    @SerialName("number_of_episodes") val numberOfEpisodes: Int = 0,
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("seasons") val seasons: List<TmdbSeasonSummary> = emptyList(),
    @SerialName("created_by") val createdBy: List<TmdbCrewMember> = emptyList(),
    @SerialName("credits") val credits: TmdbCreditsResponse? = null,
    @SerialName("recommendations") val recommendations: TmdbPagedResponse<TmdbTvSummary>? = null
) {
    val releaseYear: Int?
        get() = firstAirDate.take(4).toIntOrNull()

    val seasonEpisodeText: String
        get() = buildList {
            val positiveSeasons = seasons.filter { it.seasonNumber > 0 }
            val seasonCount = positiveSeasons.size.takeIf { it > 0 } ?: numberOfSeasons
            val episodeCount = positiveSeasons.sumOf { it.episodeCount }
                .takeIf { it > 0 } ?: numberOfEpisodes
            if (seasonCount > 0) add("${seasonCount}季")
            if (episodeCount > 0) add("${episodeCount}集")
        }.joinToString(" · ")

    val runtimeText: String
        get() {
            val minutes = episodeRunTime.firstOrNull { it > 0 } ?: return ""
            val hour = minutes / 60
            val min = minutes % 60
            val duration = if (hour > 0) "${hour}小时${min}分" else "${min}分钟"
            return "单集$duration"
        }

    val genreNames: String
        get() = genres.joinToString(" / ") { it.name }
}

@Serializable
enum class MediaType {
    MOVIE,
    TV
}

@Serializable
data class FavoriteItem(
    val mediaType: MediaType = MediaType.MOVIE,
    val id: Int = 0,
    val title: String = "",
    val posterPath: String? = null,
    val year: Int? = null,
    val voteAverage: Double = 0.0,
    val favoritedAt: Long = 0L
)

@Serializable
data class WatchHistoryItem(
    val mediaType: MediaType = MediaType.MOVIE,
    val movieId: Int = 0,
    val title: String = "",
    val posterPath: String? = null,
    val year: Int? = null,
    val voteAverage: Double = 0.0,
    val watchedAt: Long = 0L
)

@Serializable
data class TmdbMovieDetail(
    @SerialName("id") val id: Int = 0,
    @SerialName("title") val title: String = "",
    @SerialName("original_title") val originalTitle: String = "",
    @SerialName("overview") val overview: String = "",
    @SerialName("tagline") val tagline: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("runtime") val runtime: Int? = null,
    @SerialName("status") val status: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("popularity") val popularity: Double = 0.0,
    @SerialName("genres") val genres: List<TmdbGenre> = emptyList(),
    @SerialName("production_companies") val productionCompanies: List<TmdbProductionCompany> = emptyList(),
    @SerialName("production_countries") val productionCountries: List<TmdbProductionCountry> = emptyList(),
    @SerialName("spoken_languages") val spokenLanguages: List<TmdbSpokenLanguage> = emptyList(),
    @SerialName("original_language") val originalLanguage: String = "",
    @SerialName("homepage") val homepage: String = "",
    @SerialName("imdb_id") val imdbId: String? = null,
    @SerialName("budget") val budget: Long = 0L,
    @SerialName("revenue") val revenue: Long = 0L,
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("video") val video: Boolean = false
) {
    val releaseYear: Int?
        get() = releaseDate.take(4).toIntOrNull()

    val genreNames: String
        get() = genres.joinToString(" / ") { it.name }

    val runtimeText: String
        get() {
            val minutes = runtime ?: return ""
            if (minutes <= 0) return ""
            val hour = minutes / 60
            val min = minutes % 60
            return if (hour > 0) "${hour}小时${min}分" else "${min}分钟"
        }
}

@Serializable
data class TmdbGenre(
    @SerialName("id") val id: Int = 0,
    @SerialName("name") val name: String = ""
)

@Serializable
data class TmdbProductionCompany(
    @SerialName("id") val id: Int = 0,
    @SerialName("name") val name: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("origin_country") val originCountry: String = ""
)

@Serializable
data class TmdbProductionCountry(
    @SerialName("iso_3166_1") val isoCode: String = "",
    @SerialName("name") val name: String = ""
)

@Serializable
data class TmdbSpokenLanguage(
    @SerialName("iso_639_1") val isoCode: String = "",
    @SerialName("name") val name: String = ""
)

/* ===================== TMDB 演职员（credits） ===================== */

@Serializable
data class TmdbCreditsResponse(
    @SerialName("id") val id: Int = 0,
    @SerialName("cast") val cast: List<TmdbCastMember> = emptyList(),
    @SerialName("crew") val crew: List<TmdbCrewMember> = emptyList()
)

@Serializable
data class TmdbCastMember(
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("gender") val gender: Int = 0,
    @SerialName("id") val id: Int = 0,
    @SerialName("known_for_department") val knownForDepartment: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    @SerialName("popularity") val popularity: Double = 0.0,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("cast_id") val castId: Int = 0,
    @SerialName("character") val character: String = "",
    @SerialName("credit_id") val creditId: String = "",
    @SerialName("order") val order: Int = 0
)

@Serializable
data class TmdbCrewMember(
    @SerialName("adult") val adult: Boolean = false,
    @SerialName("gender") val gender: Int = 0,
    @SerialName("id") val id: Int = 0,
    @SerialName("known_for_department") val knownForDepartment: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("original_name") val originalName: String = "",
    @SerialName("popularity") val popularity: Double = 0.0,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("credit_id") val creditId: String = "",
    @SerialName("department") val department: String = "",
    @SerialName("job") val job: String = ""
)

/* ========================= Apple CMS v10 ========================= */

@Serializable
data class CmsSearchResponse(
    @SerialName("code") val code: Int = 0,
    @SerialName("msg") val msg: String = "",
    @SerialName("page") val page: Int = 0,
    @SerialName("pagecount") val pageCount: Int = 0,
    @SerialName("limit") val limit: String = "",
    @SerialName("total") val total: Int = 0,
    @SerialName("list") val list: List<CmsSearchItem> = emptyList()
)

@Serializable
data class CmsSearchItem(
    @SerialName("vod_id") val vodId: Int = 0,
    @SerialName("vod_name") val vodName: String = "",
    @SerialName("vod_en") val vodEn: String = "",
    @SerialName("vod_sub") val vodSub: String = "",
    @SerialName("type_id") val typeId: Int = 0,
    @SerialName("type_name") val typeName: String = "",
    @SerialName("vod_time") val vodTime: String = "",
    @SerialName("vod_remarks") val vodRemarks: String = "",
    @SerialName("vod_year") val vodYear: String = "",
    @SerialName("vod_area") val vodArea: String = "",
    @SerialName("vod_pic") val vodPic: String = "",
    @SerialName("vod_play_from") val vodPlayFrom: String = ""
)

@Serializable
data class CmsDetailResponse(
    @SerialName("code") val code: Int = 0,
    @SerialName("msg") val msg: String = "",
    @SerialName("page") val page: Int = 0,
    @SerialName("pagecount") val pageCount: Int = 0,
    @SerialName("limit") val limit: String = "",
    @SerialName("total") val total: Int = 0,
    @SerialName("list") val list: List<CmsVodDetail> = emptyList()
)

@Serializable
data class CmsVodDetail(
    @SerialName("vod_id") val vodId: Int = 0,
    @SerialName("vod_name") val vodName: String = "",
    @SerialName("vod_sub") val vodSub: String = "",
    @SerialName("vod_en") val vodEn: String = "",
    @SerialName("vod_time") val vodTime: String = "",
    @SerialName("vod_remarks") val vodRemarks: String = "",
    @SerialName("vod_year") val vodYear: String = "",
    @SerialName("vod_area") val vodArea: String = "",
    @SerialName("vod_lang") val vodLang: String = "",
    @SerialName("vod_actor") val vodActor: String = "",
    @SerialName("vod_director") val vodDirector: String = "",
    @SerialName("vod_score") val vodScore: String = "",
    @SerialName("vod_total") val vodTotal: Int = 0,
    @SerialName("vod_serial") val vodSerial: Int = 0,
    @SerialName("vod_isend") val vodIsEnd: Int = 0,
    @SerialName("vod_pic") val vodPic: String = "",
    @SerialName("vod_blurb") val vodBlurb: String = "",
    @SerialName("vod_content") val vodContent: String = "",
    @SerialName("type_id") val typeId: Int = 0,
    @SerialName("type_name") val typeName: String = "",
    @SerialName("vod_play_from") val vodPlayFrom: String = "",
    @SerialName("vod_play_url") val vodPlayUrl: String = ""
)

/* ====================== 播放结构（模型派生） ====================== */

data class PlayEpisode(
    val name: String,
    val url: String
)

data class PlaySource(
    val name: String,
    val episodes: List<PlayEpisode>
) {
    val episodeCount: Int
        get() = episodes.size

    val isPlayable: Boolean
        get() = episodes.any { it.url.startsWith("http://") || it.url.startsWith("https://") }
}

fun CmsVodDetail.toPlaySources(): List<PlaySource> {
    val froms = vodPlayFrom.split("$$$").map { it.trim() }
    val urlGroups = vodPlayUrl.split("$$$")

    return urlGroups.mapIndexed { index, group ->
        val sourceName = froms.getOrNull(index)?.takeIf { it.isNotBlank() } ?: "线路${index + 1}"
        val episodes = group.split("#")
            .mapIndexedNotNull { episodeIndex, item ->
                val text = item.trim()
                if (text.isEmpty()) return@mapIndexedNotNull null
                val splitIndex = text.indexOf('$')
                if (splitIndex < 0) return@mapIndexedNotNull null
                val name = text.substring(0, splitIndex).trim()
                val url = text.substring(splitIndex + 1).trim()
                if (url.isEmpty()) return@mapIndexedNotNull null
                PlayEpisode(
                    name = name.ifBlank { "第${episodeIndex + 1}集" },
                    url = url
                )
            }
            .filter { it.url.startsWith("http://") || it.url.startsWith("https://") }

        PlaySource(name = sourceName, episodes = episodes)
    }.filter { it.episodes.isNotEmpty() }
}

private fun parseIsoDate(raw: String): Date? {
    return try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(raw)
    } catch (_: Exception) {
        null
    }
}
