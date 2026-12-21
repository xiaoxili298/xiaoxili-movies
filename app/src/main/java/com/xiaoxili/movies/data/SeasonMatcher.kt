package com.xiaoxili.movies.data

import java.util.Locale

enum class SeasonResolutionMode {
    SEASON_SPECIFIC,
    TITLE_GROUPED,
    OFFSET_SPLIT,
    UNRESOLVED_ALL,
    ALL
}

data class SeasonResolution(
    val originalIndexes: List<Int>,
    val mode: SeasonResolutionMode,
    val message: String? = null,
    val isReliable: Boolean,
    val relativeLabels: Boolean = false
)

data class IndexedEpisode(
    val originalIndex: Int,
    val episode: PlayEpisode
)

data class CmsSeasonInfo(
    val seasonNumber: Int? = null,
    val isSpecial: Boolean = false,
    val isRange: Boolean = false,
    val rangeStart: Int? = null,
    val rangeEnd: Int? = null
)

private val SPECIAL_PATTERN = Regex("(?i)特别篇|番外|(?:^|[^a-z])sp(?:[^a-z]|$)|ova|oad")

fun chineseToInt(raw: String): Int? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    if (text.all { it.isDigit() }) return text.toIntOrNull()

    val digits = mapOf(
        '零' to 0,
        '〇' to 0,
        '一' to 1,
        '二' to 2,
        '两' to 2,
        '三' to 3,
        '四' to 4,
        '五' to 5,
        '六' to 6,
        '七' to 7,
        '八' to 8,
        '九' to 9
    )

    var result = 0
    var current = 0
    for (ch in text) {
        if (ch == '十') {
            if (current == 0) current = 1
            result += current * 10
            current = 0
        } else {
            val value = digits[ch] ?: return null
            current = value
        }
    }
    return result + current
}

fun seasonNumberToChinese(number: Int): String {
    if (number <= 0) return ""
    val digits = listOf("零", "一", "二", "三", "四", "五", "六", "七", "八", "九")
    if (number < 10) return digits[number]
    if (number == 10) return "十"
    if (number < 20) return "十" + digits[number % 10]
    if (number < 100) {
        val tens = number / 10
        val ones = number % 10
        return digits[tens] + "十" + if (ones > 0) digits[ones] else ""
    }
    return number.toString()
}

fun parseSeasonInfo(text: String): CmsSeasonInfo {
    val raw = text.trim()
    if (raw.isEmpty()) return CmsSeasonInfo()
    val lower = raw.lowercase(Locale.US)

    val range = Regex("(\\d{1,2})\\s*[-~至到]\\s*(\\d{1,2})\\s*季").find(lower)
    if (range != null) {
        val start = range.groupValues[1].toIntOrNull()
        val end = range.groupValues[2].toIntOrNull()
        return CmsSeasonInfo(
            isRange = true,
            rangeStart = start,
            rangeEnd = end
        )
    }

    val all = Regex("全\\s*(\\d{1,2})\\s*季").find(lower)
    if (all != null) {
        val end = all.groupValues[1].toIntOrNull()
        return CmsSeasonInfo(
            isRange = true,
            rangeStart = 1,
            rangeEnd = end
        )
    }

    val cnSeason = Regex("第\\s*([零〇一二两三四五六七八九十百\\d]+)\\s*季").find(raw)
    if (cnSeason != null) {
        val number = chineseToInt(cnSeason.groupValues[1])
        if (number != null) {
            return CmsSeasonInfo(seasonNumber = number)
        }
    }

    val enSeason = Regex("(?i)season\\s*(\\d{1,2})").find(raw)
    if (enSeason != null) {
        val number = enSeason.groupValues[1].toIntOrNull()
        if (number != null) {
            return CmsSeasonInfo(seasonNumber = number)
        }
    }

    val sSeason = Regex("(?i)(?:^|[^a-z])s(\\d{1,2})(?:[^0-9]|$)").find(raw)
    if (sSeason != null) {
        val number = sSeason.groupValues[1].toIntOrNull()
        if (number != null) {
            return CmsSeasonInfo(seasonNumber = number)
        }
    }

    if (SPECIAL_PATTERN.containsMatchIn(lower)) {
        return CmsSeasonInfo(seasonNumber = 0, isSpecial = true)
    }

    return CmsSeasonInfo()
}

fun removeSeasonMarkers(text: String): String {
    var result = text
    result = result.replace(Regex("(?i)全\\s*\\d{1,2}\\s*季"), " ")
    result = result.replace(Regex("\\d{1,2}\\s*[-~至到]\\s*\\d{1,2}\\s*季"), " ")
    result = result.replace(Regex("第\\s*[零〇一二两三四五六七八九十百\\d]+\\s*季"), " ")
    result = result.replace(Regex("(?i)season\\s*\\d{1,2}"), " ")
    result = result.replace(Regex("(?i)(?:^|[^a-z])s\\d{1,2}(?:[^0-9]|$)"), " ")
    result = result.replace(SPECIAL_PATTERN, " ")
    return result
}

fun resolveSeasonEpisodes(
    source: PlaySource,
    seasonNumber: Int,
    tmdbSeasons: List<TmdbSeasonSummary>,
    sourceIsSeasonSpecific: Boolean
): SeasonResolution {
    val episodes = source.episodes
    val allIndexes = episodes.indices.toList()

    if (episodes.isEmpty()) {
        return SeasonResolution(
            originalIndexes = emptyList(),
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "暂无剧集",
            isReliable = false
        )
    }

    if (sourceIsSeasonSpecific) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.SEASON_SPECIFIC,
            message = null,
            isReliable = true
        )
    }

    val grouped = linkedMapOf<Int, MutableList<Int>>()
    var hasExplicitSeasonMarker = false

    episodes.forEachIndexed { index, episode ->
        val info = parseSeasonInfo(episode.name)
        if (info.isSpecial) {
            hasExplicitSeasonMarker = true
            grouped.getOrPut(0) { mutableListOf() }.add(index)
        } else if (!info.isRange && info.seasonNumber != null && info.seasonNumber > 0) {
            hasExplicitSeasonMarker = true
            grouped.getOrPut(info.seasonNumber) { mutableListOf() }.add(index)
        }
    }

    if (hasExplicitSeasonMarker) {
        val target = if (seasonNumber == 0) grouped[0] else grouped[seasonNumber]
        if (!target.isNullOrEmpty()) {
            return SeasonResolution(
                originalIndexes = target,
                mode = SeasonResolutionMode.TITLE_GROUPED,
                message = null,
                isReliable = true
            )
        }
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "集名中未找到第${seasonNumber}季标记，已显示全部剧集",
            isReliable = false
        )
    }

    if (seasonNumber == 0) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "未能识别特别篇，已显示全部剧集",
            isReliable = false
        )
    }

    val positiveSeasons = tmdbSeasons
        .filter { it.seasonNumber > 0 }
        .sortedBy { it.seasonNumber }

    if (positiveSeasons.isEmpty()) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "缺少 TMDB 季集数，已显示全部剧集",
            isReliable = false
        )
    }

    if (positiveSeasons.any { it.episodeCount <= 0 }) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "TMDB 季集数不完整，已显示全部剧集",
            isReliable = false
        )
    }

    val targetSeason = positiveSeasons.firstOrNull { it.seasonNumber == seasonNumber }
    if (targetSeason == null) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "未找到第${seasonNumber}季信息，已显示全部剧集",
            isReliable = false
        )
    }

    val totalEpisodes = positiveSeasons.sumOf { it.episodeCount }
    if (totalEpisodes != episodes.size) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "整剧集数(${episodes.size})与 TMDB 各季集数总和($totalEpisodes)不一致，已显示全部剧集",
            isReliable = false
        )
    }

    val nonMainMarkers = listOf(
        "合集", "特别篇", "花絮", "预告", "番外", "解说", "剪辑", "混剪", "片段", "特辑"
    )
    if (episodes.any { episode ->
            nonMainMarkers.any { marker ->
                episode.name.contains(marker, ignoreCase = true)
            }
        }
    ) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "剧集列表中包含合集/特别篇/花絮等非正片内容，已显示全部剧集",
            isReliable = false
        )
    }

    val episodeNumbers = episodes.map { extractEpisodeNumber(it.name) }
    val parsedNumbers = episodeNumbers.filterNotNull()
    if (parsedNumbers.isNotEmpty()) {
        val continuous = parsedNumbers.size == episodes.size &&
            parsedNumbers.distinct().size == parsedNumbers.size &&
            parsedNumbers.minOrNull() == 1 &&
            parsedNumbers.maxOrNull() == episodes.size
        if (!continuous) {
            return SeasonResolution(
                originalIndexes = allIndexes,
                mode = SeasonResolutionMode.UNRESOLVED_ALL,
                message = "剧集编号不连续，未进行按季切分，已显示全部剧集",
                isReliable = false
            )
        }
    }

    val offset = positiveSeasons
        .filter { it.seasonNumber < seasonNumber }
        .sumOf { it.episodeCount }

    val indexes = (offset until offset + targetSeason.episodeCount)
        .filter { it in episodes.indices }

    if (indexes.size != targetSeason.episodeCount) {
        return SeasonResolution(
            originalIndexes = allIndexes,
            mode = SeasonResolutionMode.UNRESOLVED_ALL,
            message = "第${seasonNumber}季切分失败，已显示全部剧集",
            isReliable = false
        )
    }

    return SeasonResolution(
        originalIndexes = indexes,
        mode = SeasonResolutionMode.OFFSET_SPLIT,
        message = "已按 TMDB 各季集数切分第${seasonNumber}季",
        isReliable = true,
        relativeLabels = true
    )
}

private fun extractEpisodeNumber(name: String): Int? {
    val cn = Regex("第\\s*([零〇一二两三四五六七八九十百\\d]+)\\s*集").find(name)
    if (cn != null) return chineseToInt(cn.groupValues[1])

    val ep = Regex("(?i)(?:ep|e)\\s*(\\d{1,4})").find(name)
    if (ep != null) return ep.groupValues[1].toIntOrNull()

    val pure = Regex("^\\s*(\\d{1,4})\\s*$").find(name)
    return pure?.groupValues?.get(1)?.toIntOrNull()
}
