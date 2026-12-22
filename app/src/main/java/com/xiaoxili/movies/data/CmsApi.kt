package com.xiaoxili.movies.data

import com.xiaoxili.movies.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/* --------------------------- TVBox 配置模型 --------------------------- */

@Serializable
data class TvBoxConfig(
    val sites: List<TvBoxSite> = emptyList(),
    val sources: List<TvBoxSite> = emptyList(),
    val urls: List<JsonElement> = emptyList()
)

@Serializable
data class TvBoxSite(
    val type: JsonElement? = null,
    val api: String = "",
    val name: String = ""
) {
    fun isCmsType(): Boolean {
        val element = type ?: return false
        if (element !is JsonPrimitive) return false
        if (element.intOrNull == 1) return true
        return element.contentOrNull?.trim() == "1"
    }
}

/* --------------------------- 匹配与过滤规则 --------------------------- */

private val NON_MAIN_MARKERS = listOf(
    "解说", "讲解", "影评", "吐槽", "速看", "混剪", "剪辑",
    "盘点", "预告", "花絮", "幕后", "片段", "特辑"
)

private val NON_MAIN_DESCRIPTION_MARKERS = listOf(
    "解说视频", "本期解说", "本视频解说", "本片解说", "原创解说",
    "影评解说", "解说电影", "解说影视", "电影讲解", "影视讲解",
    "剧情讲解", "影视混剪", "混剪视频", "影视剪辑", "剪辑视频",
    "精彩片段合集", "预告片", "幕后花絮视频"
)

private val SAFE_TITLE_TAGS = listOf(
    "国语", "普通话", "粤语", "英语", "日语", "韩语", "原声", "原版", "国粤", "双语",
    "中字", "中文字幕", "英文字幕", "中英", "中英双字", "中英字幕", "双字", "英字",
    "简体", "繁体", "简中", "繁中", "简体中文", "繁体中文", "简繁字幕", "字幕",
    "配音", "国配", "高清", "超清", "标清", "蓝光", "原盘", "蓝光原盘", "4k", "8k",
    "1080p", "720p", "480p", "hd", "bd", "bdrip", "bluray", "remux", "webdl",
    "webrip", "hdtv", "dvd", "hdrip", "tc", "ts", "cam", "hdr", "hdr10", "dv",
    "dovi", "10bit", "8bit", "hevc", "x265", "x264", "aac", "dts", "atmos", "imax",
    "3d", "2d", "枪版", "抢先版", "完整版", "未删减", "未删减版", "无删减", "未剪切",
    "导演剪辑版", "导演剪辑", "加长版", "加长", "特别版", "纪念版", "修复版", "修复",
    "重制版", "重映版", "重映", "完整", "版", "正片"
).sortedByDescending { it.length }

private val TV_TITLE_NOISE = listOf(
    "电视剧", "连续剧", "全集", "完结", "已完结", "更新中",
    "韩剧", "美剧", "日剧", "港剧", "台剧", "国产剧", "海外剧", "泰剧", "短剧",
    "国语", "普通话", "粤语", "中字", "中文字幕", "高清", "超清", "蓝光", "4k", "1080p", "720p"
).sortedByDescending { it.length }

private val TRAD_TO_SIMP = mapOf(
    '讀' to '读', '書' to '书', '會' to '会', '劇' to '剧', '學' to '学',
    '國' to '国', '愛' to '爱', '戀' to '恋', '時' to '时', '間' to '间',
    '電' to '电', '視' to '视', '與' to '与', '為' to '为', '這' to '这',
    '個' to '个', '們' to '们', '驚' to '惊', '異' to '异', '邊' to '边',
    '戰' to '战', '記' to '记', '傳' to '传', '說' to '说', '話' to '话',
    '歡' to '欢', '樂' to '乐', '陰' to '阴', '陽' to '阳', '謀' to '谋',
    '權' to '权', '風' to '风', '雲' to '云', '劍' to '剑', '龍' to '龙',
    '門' to '门', '島' to '岛', '灣' to '湾', '歲' to '岁', '節' to '节',
    '慶' to '庆', '靈' to '灵', '屍' to '尸', '殺' to '杀', '槍' to '枪',
    '彈' to '弹', '醫' to '医', '師' to '师', '術' to '术', '體' to '体',
    '驗' to '验', '從' to '从', '來' to '来', '裡' to '里', '裏' to '里',
    '麼' to '么', '無' to '无', '敵' to '敌', '對' to '对', '錯' to '错',
    '寶' to '宝', '貝' to '贝', '車' to '车', '馬' to '马', '鳥' to '鸟',
    '魚' to '鱼', '鳳' to '凤', '龜' to '龟', '鶴' to '鹤', '東' to '东',
    '復' to '复', '複' to '复', '臺' to '台', '颱' to '台', '於' to '于',
    '餘' to '余', '嘗' to '尝', '場' to '场', '廠' to '厂', '廣' to '广',
    '應' to '应', '當' to '当', '發' to '发', '髮' to '发', '隻' to '只',
    '雙' to '双', '開' to '开', '關' to '关', '問' to '问', '題' to '题',
    '頭' to '头', '臉' to '脸', '腦' to '脑', '親' to '亲', '見' to '见',
    '覺' to '觉', '觀' to '观', '聽' to '听', '寫' to '写', '畫' to '画',
    '圖' to '图', '團' to '团', '圓' to '圆', '園' to '园', '遠' to '远',
    '運' to '运', '達' to '达', '進' to '进', '連' to '连', '還' to '还',
    '過' to '过'
)

private fun normalizeTvTitle(raw: String): String {
    if (raw.isBlank()) return ""
    var text = raw.trim()
    text = text
        .replace('（', '(')
        .replace('）', ')')
        .replace('【', '[')
        .replace('】', ']')
    text = text.replace(Regex("\\([^)]*\\)"), " ")
    text = text.replace(Regex("\\[[^\\]]*\\]"), " ")
    text = text.replace(Regex("(?i)更新(?:至|到)?第?\\d+集?"), " ")
    text = text.replace(Regex("全\\s*\\d+\\s*集"), " ")
    text = text.replace(Regex("共\\s*\\d+\\s*集"), " ")
    text = text.replace(Regex("第\\s*\\d+\\s*集"), " ")
    text = text.replace(Regex("(?:19|20)\\d{2}"), " ")
    for (noise in TV_TITLE_NOISE) {
        text = text.replace(noise, " ", ignoreCase = true)
    }
    val simplified = buildString(text.length) {
        for (ch in text) append(TRAD_TO_SIMP[ch] ?: ch)
    }
    return CmsApi.normalizeForMatch(simplified)
}

private fun containsNonMainMarker(rawText: String, markers: List<String>): Boolean {
    if (rawText.isBlank()) return false
    val normalized = CmsApi.normalizeForMatch(rawText)
    return markers.any { normalized.contains(it) }
}

private fun String.withoutSafeTitleTags(): String {
    var text = this
    for (tag in SAFE_TITLE_TAGS) {
        text = text.replace(tag, "")
    }
    return text
}

private fun containsNonMainMarkerIgnoringSafeTags(rawText: String, markers: List<String>): Boolean {
    if (rawText.isBlank()) return false
    val normalized = CmsApi.normalizeForMatch(rawText).withoutSafeTitleTags()
    return markers.any { normalized.contains(it) }
}

private fun extractTitleExtra(candidate: String, keyword: String): String? {
    if (keyword.isEmpty()) return null
    val index = candidate.indexOf(keyword)
    if (index < 0) return null
    return candidate.removeRange(index, index + keyword.length)
}

private fun isSafeTitleVariant(candidate: String, keyword: String, year: Int): Boolean {
    val extra = extractTitleExtra(candidate, keyword) ?: return false
    if (extra.isEmpty()) return false
    val cleaned = extra
        .replaceFirst(year.toString(), "")
        .withoutSafeTitleTags()
    return cleaned.isEmpty()
}

private fun normalizeCmsBaseDomain(api: String): String? {
    val parsed = api.trim().toHttpUrlOrNull() ?: return null
    return parsed.newBuilder()
        .encodedPath("/")
        .query(null)
        .fragment(null)
        .build()
        .toString()
        .trimEnd('/')
}

class CmsApi(
    private val config: AppConfig,
    private val client: OkHttpClient = defaultClient()
) {

    /* --------------------------- TVBox 导入 --------------------------- */

    suspend fun fetchTvBoxApis(url: String): List<String> {
        return fetchTvBoxApisInternal(url.trim(), depth = 0)
    }

    private suspend fun fetchTvBoxApisInternal(url: String, depth: Int): List<String> {
        if (url.isBlank() || depth > 2) return emptyList()

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "XiaoxiliMovies/${BuildConfig.VERSION_NAME} (Android)")
            .get()
            .build()

        val body = executeText(request)
        val tvBoxConfig = try {
            json.decodeFromString(TvBoxConfig.serializer(), body)
        } catch (e: Exception) {
            throw CmsException("TVBox JSON 解析失败：${e.message}")
        }

        val direct = (tvBoxConfig.sites + tvBoxConfig.sources)
            .filter { it.isCmsType() && it.api.isNotBlank() }
            .map { it.api.trim() }
            .filter {
                it.startsWith("http://", ignoreCase = true) ||
                    it.startsWith("https://", ignoreCase = true)
            }
            .mapNotNull { normalizeCmsBaseDomain(it) }
            .distinct()

        if (direct.isNotEmpty()) return direct

        val subUrls = tvBoxConfig.urls
            .mapNotNull { element ->
                when {
                    element is JsonPrimitive && element.isString -> element.content
                    element is JsonObject -> element["url"]?.jsonPrimitive?.contentOrNull
                    else -> null
                }
            }
            .map { it.trim() }
            .filter {
                it.startsWith("http://", ignoreCase = true) ||
                    it.startsWith("https://", ignoreCase = true)
            }
            .distinct()
            .take(10)

        if (subUrls.isEmpty()) return emptyList()

        val nested = supervisorScope {
            subUrls.map { subUrl ->
                async {
                    try {
                        fetchTvBoxApisInternal(subUrl, depth + 1)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll()
        }

        return nested.flatten().distinct()
    }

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
            .distinctBy {
                it.siteHost + "|" + it.vodId + "|" +
                    it.playSources.joinToString { s -> s.episodes.joinToString { e -> e.url } }
            }
            .sortedWith(
                compareByDescending<CmsMatch> { it.yearValue != null && it.yearValue == year }
                    .thenByDescending { it.normalizedName == normalizedKeyword }
                    .thenByDescending { it.sourceCount }
            )

        return CmsSearchResult(matches, failedSites)
    }

    suspend fun searchTv(
        title: String,
        originalTitle: String?,
        year: Int?,
        seasonNumber: Int
    ): CmsSearchResult {
        val keyword = title.trim()
        val domains = config.cmsDomains
        if (domains.isEmpty()) {
            throw CmsException("未配置采集站域名，请先在设置中添加")
        }
        if (keyword.isEmpty()) {
            return CmsSearchResult(emptyList(), emptyList(), false)
        }

        val baseTitles = listOfNotNull(
            keyword,
            originalTitle?.trim()?.takeIf { it.isNotBlank() && it != keyword }
        )
            .map { normalizeTvTitle(removeSeasonMarkers(it)) }
            .filter { it.isNotEmpty() }
            .distinct()

        if (baseTitles.isEmpty()) {
            return CmsSearchResult(emptyList(), emptyList(), false)
        }

        val failedSites = mutableListOf<String>()

        val mainOutcomes: List<Pair<String, List<CmsMatch>?>> = supervisorScope {
            domains.map { domain ->
                async {
                    try {
                        domain to searchOnSite(domain, keyword)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        domain to null
                    }
                }
            }.awaitAll()
        }

        val mainFailed = mainOutcomes.filter { it.second == null }.map { it.first }
        failedSites += mainFailed
        val mainCandidates = mainOutcomes.mapNotNull { it.second }.flatten()
        val mainMatches = filterTvCandidates(mainCandidates, baseTitles, year, seasonNumber)

        if (mainMatches.isNotEmpty()) {
            val explicit = mainMatches.filter { it.isExplicitCurrentSeason(seasonNumber) }
            if (explicit.isNotEmpty()) {
                return CmsSearchResult(
                    matches = sortTvMatches(explicit, year, seasonNumber),
                    failedSites = failedSites.distinct(),
                    usedWholeSeriesFallback = false
                )
            }
            if (seasonNumber <= 1) {
                return CmsSearchResult(
                    matches = sortTvMatches(mainMatches, year, seasonNumber),
                    failedSites = failedSites.distinct(),
                    usedWholeSeriesFallback = false
                )
            }
        }

        val seasonKeywords = buildTvSeasonKeywords(title, originalTitle, seasonNumber).take(4)
        if (seasonKeywords.isNotEmpty()) {
            val seasonOutcomes: List<Pair<String, List<CmsMatch>?>> = supervisorScope {
                domains.map { domain ->
                    async {
                        try {
                            domain to searchTvKeywordsOnSite(
                                domain = domain,
                                keywords = seasonKeywords,
                                baseTitles = baseTitles,
                                year = year,
                                seasonNumber = seasonNumber
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            domain to null
                        }
                    }
                }.awaitAll()
            }

            val seasonFailed = seasonOutcomes.filter { it.second == null }.map { it.first }
            failedSites += seasonFailed
            val seasonCandidates = seasonOutcomes.mapNotNull { it.second }.flatten()
            val seasonMatches = filterTvCandidates(seasonCandidates, baseTitles, year, seasonNumber)
            val combined = (mainMatches + seasonMatches)
                .distinctBy { it.siteHost + "|" + it.vodId }

            if (combined.isNotEmpty()) {
                val explicit = combined.filter { it.isExplicitCurrentSeason(seasonNumber) }
                return CmsSearchResult(
                    matches = sortTvMatches(
                        if (explicit.isNotEmpty()) explicit else combined,
                        year,
                        seasonNumber
                    ),
                    failedSites = failedSites.distinct(),
                    usedWholeSeriesFallback = explicit.isEmpty()
                )
            }
        }

        val altTitle = originalTitle?.trim()
        if (!altTitle.isNullOrBlank() && altTitle != keyword) {
            val altOutcomes: List<Pair<String, List<CmsMatch>?>> = supervisorScope {
                domains.map { domain ->
                    async {
                        try {
                            domain to searchOnSite(domain, altTitle)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            domain to null
                        }
                    }
                }.awaitAll()
            }

            val altFailed = altOutcomes.filter { it.second == null }.map { it.first }
            failedSites += altFailed
            val altCandidates = altOutcomes.mapNotNull { it.second }.flatten()
            val altMatches = filterTvCandidates(altCandidates, baseTitles, year, seasonNumber)
            val combined = (mainMatches + altMatches)
                .distinctBy { it.siteHost + "|" + it.vodId }

            if (combined.isNotEmpty()) {
                val explicit = combined.filter { it.isExplicitCurrentSeason(seasonNumber) }
                return CmsSearchResult(
                    matches = sortTvMatches(
                        if (explicit.isNotEmpty()) explicit else combined,
                        year,
                        seasonNumber
                    ),
                    failedSites = failedSites.distinct(),
                    usedWholeSeriesFallback = explicit.isEmpty()
                )
            }
        }

        if (mainMatches.isNotEmpty()) {
            return CmsSearchResult(
                matches = sortTvMatches(mainMatches, year, seasonNumber),
                failedSites = failedSites.distinct(),
                usedWholeSeriesFallback = seasonNumber > 1
            )
        }

        return CmsSearchResult(
            matches = emptyList(),
            failedSites = failedSites.distinct(),
            usedWholeSeriesFallback = false
        )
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

    private suspend fun searchTvKeywordsOnSite(
        domain: String,
        keywords: List<String>,
        baseTitles: List<String>,
        year: Int?,
        seasonNumber: Int
    ): List<CmsMatch>? {
        var anySuccess = false
        val result = mutableListOf<CmsMatch>()

        for (keyword in keywords) {
            val list = try {
                anySuccess = true
                searchOnSite(domain, keyword)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                continue
            }

            result += list
            if (list.any {
                    it.tvMainTitleMatches(baseTitles, year) &&
                        it.isExplicitCurrentSeason(seasonNumber)
                }
            ) {
                break
            }
        }

        return if (anySuccess) {
            result.distinctBy { it.siteHost + "|" + it.vodId }
        } else {
            null
        }
    }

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

        val needDetail = response.list.all { it.vodPlayUrl.isBlank() }
        val items = if (needDetail) {
            val ids = response.list.take(10).joinToString(",") { it.vodId.toString() }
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
                    episodes = source.episodes.distinctBy { it.url }
                )
            }
            .filter { it.isPlayable }

        if (playableSources.isEmpty()) return null

        return CmsMatch(
            site = site,
            siteHost = siteHostOf(site),
            vodId = vodId,
            vodName = vodName,
            vodSub = vodSub,
            vodEn = vodEn,
            vodYear = vodYear,
            vodPic = vodPic,
            vodRemarks = vodRemarks,
            playSources = playableSources,
            typeName = typeName,
            vodBlurb = vodBlurb,
            vodContent = vodContent
        )
    }

    private fun CmsMatch.matches(normalizedKeyword: String, year: Int?): Boolean {
        if (normalizedKeyword.isEmpty()) return false
        if (isNonMainContent(normalizedKeyword)) return false

        val itemYear = yearValue
        if (year != null && itemYear != null && itemYear != year) return false

        if (normalizedName == normalizedKeyword) return true

        if (year == null || itemYear == null) return false

        return isSafeTitleVariant(normalizedName, normalizedKeyword, year)
    }

    private fun filterTvCandidates(
        candidates: List<CmsMatch>,
        baseTitles: List<String>,
        year: Int?,
        seasonNumber: Int
    ): List<CmsMatch> {
        return candidates
            .filter {
                it.tvMainTitleMatches(baseTitles, year) &&
                    it.isCurrentSeasonOrWhole(seasonNumber)
            }
            .distinctBy {
                it.siteHost + "|" + it.vodId + "|" +
                    it.playSources.joinToString { s -> s.episodes.joinToString { e -> e.url } }
            }
    }

    private fun sortTvMatches(
        matches: List<CmsMatch>,
        year: Int?,
        seasonNumber: Int
    ): List<CmsMatch> {
        return matches.sortedWith(
            compareByDescending<CmsMatch> { it.isExplicitCurrentSeason(seasonNumber) }
                .thenByDescending { it.yearValue != null && it.yearValue == year }
                .thenByDescending { it.sourceCount }
        )
    }

    private fun CmsMatch.tvMainTitleMatches(
        baseTitles: List<String>,
        year: Int?
    ): Boolean {
        if (baseTitles.isEmpty()) return false

        val itemYear = yearValue
        if (year != null && itemYear != null && (itemYear > year + 1 || itemYear < year - 1)) {
            return false
        }

        if (baseTitles.any { isNonMainForTv(it) }) return false

        val nameWithoutSeason = normalizeTvTitle(removeSeasonMarkers(vodName))
        val subWithoutSeason = normalizeTvTitle(removeSeasonMarkers(vodSub))
        val enWithoutSeason = normalizeTvTitle(removeSeasonMarkers(vodEn))

        val candidates = listOf(nameWithoutSeason, subWithoutSeason)
            .filter { it.isNotEmpty() }
            .distinct()

        if (candidates.isEmpty() && enWithoutSeason.isEmpty()) return false

        if (enWithoutSeason.isNotEmpty() && enWithoutSeason in baseTitles) return true

        return candidates.any { candidate ->
            baseTitles.any { base ->
                if (base.isEmpty()) return@any false

                if (candidate == base) return@any true

                if (candidate.startsWith(base)) {
                    val extra = candidate.removePrefix(base)
                    if (extra.isEmpty()) return@any true
                    if (extra.all { it in 'a'..'z' } && extra.length <= 30) return@any true
                }

                if (candidate.endsWith(base)) {
                    val extra = candidate.removeSuffix(base)
                    if (extra.isEmpty()) return@any true
                    if (extra.all { it in 'a'..'z' } && extra.length <= 30) return@any true
                }

                false
            }
        }
    }

    private fun CmsMatch.isCurrentSeasonOrWhole(seasonNumber: Int): Boolean {
        val info = parseSeasonInfo("$vodName $vodSub $vodRemarks")
        return when {
            info.isRange -> {
                val start = info.rangeStart ?: 1
                val end = info.rangeEnd ?: Int.MAX_VALUE
                seasonNumber in start..end
            }

            info.isSpecial -> seasonNumber == 0

            info.seasonNumber != null && info.seasonNumber > 0 -> {
                info.seasonNumber == seasonNumber
            }

            else -> true
        }
    }

    private fun CmsMatch.isExplicitCurrentSeason(seasonNumber: Int): Boolean {
        val info = parseSeasonInfo("$vodName $vodSub $vodRemarks")
        return !info.isRange && (
            (seasonNumber == 0 && info.isSpecial) ||
                (
                    info.seasonNumber != null &&
                        info.seasonNumber > 0 &&
                        info.seasonNumber == seasonNumber
                    )
            )
    }

    private fun CmsMatch.isNonMainForTv(baseNormalized: String): Boolean {
        if (containsNonMainMarker(typeName, NON_MAIN_MARKERS)) return true
        if (containsNonMainMarkerIgnoringSafeTags(vodRemarks, NON_MAIN_MARKERS)) return true

        val nameWithoutSeason = normalizeTvTitle(removeSeasonMarkers(vodName))
        val extra = when {
            baseNormalized.isEmpty() -> nameWithoutSeason
            nameWithoutSeason.startsWith(baseNormalized) -> {
                nameWithoutSeason.removePrefix(baseNormalized)
            }

            nameWithoutSeason.contains(baseNormalized) -> {
                nameWithoutSeason.replaceFirst(baseNormalized, "")
            }

            else -> nameWithoutSeason
        }

        if (extra.isNotEmpty() &&
            containsNonMainMarkerIgnoringSafeTags(extra, NON_MAIN_MARKERS)
        ) {
            return true
        }

        if (containsNonMainMarker(vodBlurb, NON_MAIN_DESCRIPTION_MARKERS)) return true
        if (containsNonMainMarker(vodContent, NON_MAIN_DESCRIPTION_MARKERS)) return true
        return false
    }

    private fun CmsMatch.isNonMainContent(normalizedKeyword: String): Boolean {
        if (containsNonMainMarker(typeName, NON_MAIN_MARKERS)) return true
        if (containsNonMainMarkerIgnoringSafeTags(vodRemarks, NON_MAIN_MARKERS)) return true

        val titleExtra = extractTitleExtra(normalizedName, normalizedKeyword)
        if (titleExtra != null &&
            containsNonMainMarkerIgnoringSafeTags(titleExtra, NON_MAIN_MARKERS)
        ) {
            return true
        }

        if (containsNonMainMarker(vodBlurb, NON_MAIN_DESCRIPTION_MARKERS)) return true
        if (containsNonMainMarker(vodContent, NON_MAIN_DESCRIPTION_MARKERS)) return true
        return false
    }

    private fun buildTvSeasonKeywords(
        title: String,
        originalTitle: String?,
        seasonNumber: Int
    ): List<String> {
        val list = linkedSetOf<String>()

        if (seasonNumber == 0) {
            list += "$title 特别篇"
            val original = originalTitle?.trim()
            if (!original.isNullOrBlank() && original != title) {
                list += "$original Special"
                list += "$original SP"
            }
            return list.toList()
        }

        val cn = seasonNumberToChinese(seasonNumber)
        val padded = seasonNumber.toString().padStart(2, '0')

        list += "$title 第${seasonNumber}季"
        if (cn.isNotBlank() && cn != seasonNumber.toString()) {
            list += "$title 第${cn}季"
        }
        list += "$title S$padded"

        val original = originalTitle?.trim()
        if (!original.isNullOrBlank() && original != title) {
            list += "$original S$padded"
            list += "$original Season $seasonNumber"
        }
        return list.toList()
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
    val vodSub: String = "",
    val vodEn: String = "",
    val vodYear: String,
    val vodPic: String,
    val vodRemarks: String,
    val playSources: List<PlaySource>,
    val typeName: String = "",
    val vodBlurb: String = "",
    val vodContent: String = ""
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
    val failedSites: List<String>,
    val usedWholeSeriesFallback: Boolean = false
) {
    val isEmpty: Boolean
        get() = matches.isEmpty()
}

class CmsException(message: String) : Exception(message)
