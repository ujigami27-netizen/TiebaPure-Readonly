package dev.infinityf4p.tiebapure.peace

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

data class PeaceReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
)

sealed interface PeaceUpdateResult {
    data class UpToDate(val currentVersion: String, val latestTag: String) : PeaceUpdateResult
    data class UpdateAvailable(val currentVersion: String, val release: PeaceReleaseInfo) : PeaceUpdateResult
    data class Unavailable(val message: String, val releasesUrl: String = PeaceConfig.RELEASES_URL) : PeaceUpdateResult
}

class PeaceUpdateChecker(
    private val client: OkHttpClient,
    private val apiUrl: String = PeaceConfig.RELEASES_API_URL,
    private val releasesUrl: String = PeaceConfig.RELEASES_URL,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(currentVersion: String): PeaceUpdateResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "TiebaPeace/$currentVersion")
            .get()
            .build()
        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> {
                        val body = response.body.string()
                        parseReleaseResponse(body, currentVersion)
                    }
                    404 -> PeaceUpdateResult.Unavailable(
                        message = "当前仓库尚未发布公开 Release，可前往发布页查看。",
                        releasesUrl = releasesUrl,
                    )
                    403 -> PeaceUpdateResult.Unavailable(
                        message = "GitHub API 访问受限，请直接前往发布页检查。",
                        releasesUrl = releasesUrl,
                    )
                    else -> PeaceUpdateResult.Unavailable(
                        message = "检查更新失败（HTTP ${response.code}），可前往发布页查看。",
                        releasesUrl = releasesUrl,
                    )
                }
            }
        } catch (error: IOException) {
            PeaceUpdateResult.Unavailable(
                message = "无法连接 GitHub Releases，请检查网络后重试。",
                releasesUrl = releasesUrl,
            )
        } catch (error: Throwable) {
            PeaceUpdateResult.Unavailable(
                message = "解析版本信息失败，可前往发布页查看。",
                releasesUrl = releasesUrl,
            )
        }
    }

    internal fun parseReleaseResponse(body: String, currentVersion: String): PeaceUpdateResult {
        val root = json.parseToJsonElement(body).jsonObject
        val tagName = root.stringField("tag_name")
        if (tagName.isEmpty()) {
            return PeaceUpdateResult.Unavailable("未获取到有效版本标签。", releasesUrl)
        }
        val htmlUrl = root.stringField("html_url").ifEmpty { releasesUrl }
        val title = root.stringField("name").ifEmpty { tagName }
        val notes = root.stringField("body")
        val apkUrl = root["assets"]
            ?.let { runCatching { it.jsonArray }.getOrNull() }
            ?.asSequence()
            ?.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
            ?.mapNotNull { asset ->
                val name = asset.stringField("name")
                val url = asset.stringField("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) url else null
            }
            ?.firstOrNull()
        val release = PeaceReleaseInfo(
            tagName = tagName,
            title = title,
            notes = notes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
        )
        return if (isNewerVersion(candidate = tagName, current = currentVersion)) {
            PeaceUpdateResult.UpdateAvailable(currentVersion = currentVersion, release = release)
        } else {
            PeaceUpdateResult.UpToDate(currentVersion = currentVersion, latestTag = tagName)
        }
    }

    private fun JsonObject.stringField(key: String): String =
        this[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.trim().orEmpty()

    companion object {
        internal fun isNewerVersion(candidate: String, current: String): Boolean {
            val cand = parseVersionTuple(candidate) ?: return false
            val curr = parseVersionTuple(current) ?: return candidate.trim() != current.trim()
            val maxLen = maxOf(cand.size, curr.size)
            for (i in 0 until maxLen) {
                val a = cand.getOrElse(i) { 0 }
                val b = curr.getOrElse(i) { 0 }
                if (a != b) return a > b
            }
            return false
        }

        private fun parseVersionTuple(raw: String): List<Int>? {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V").removePrefix("peace-")
            val nums = Regex("""\d+""").findAll(cleaned).mapNotNull { it.value.toIntOrNull() }.toList()
            return nums.takeIf { it.isNotEmpty() }
        }
    }
}
