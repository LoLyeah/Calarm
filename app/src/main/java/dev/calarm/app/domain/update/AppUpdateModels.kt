package dev.calarm.app.domain.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URL

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkDownloadUrl: String?,
    val apkAssetName: String?,
    val apkSizeBytes: Long,
    val apkSha256: String? = null
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(
        val currentVersion: String,
        val latestRelease: AppReleaseInfo?,
        val checkedAtEpochMs: Long
    ) : AppUpdateState

    data class UpdateAvailable(
        val currentVersion: String,
        val release: AppReleaseInfo
    ) : AppUpdateState

    data class Downloading(
        val release: AppReleaseInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState

    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkPath: String
    ) : AppUpdateState

    data class Error(
        val message: String,
        val release: AppReleaseInfo? = null
    ) : AppUpdateState
}

data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String? = null
) : Comparable<SemanticVersion> {

    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)

        val a = preRelease
        val b = other.preRelease
        return when {
            a == null && b == null -> 0
            a == null -> 1
            b == null -> -1
            else -> comparePreRelease(a, b)
        }
    }

    private fun comparePreRelease(a: String, b: String): Int {
        val partsA = a.split('.', '-')
        val partsB = b.split('.', '-')
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val pa = partsA.getOrNull(i) ?: return -1
            val pb = partsB.getOrNull(i) ?: return 1
            val na = pa.toIntOrNull()
            val nb = pb.toIntOrNull()
            val cmp = when {
                na != null && nb != null -> na.compareTo(nb)
                na != null -> -1
                nb != null -> 1
                else -> pa.compareTo(pb, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }
}

object AppVersionComparator {

    private val VERSION_REGEX = Regex("""^(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:-([0-9A-Za-z.\-]+))?(?:\+.*)?$""")

    fun normalize(raw: String): String {
        val withoutPrefix = raw.trim().removePrefix("v").removePrefix("V")
        val withoutBuild = withoutPrefix.substringBefore('+')
        return when {
            withoutBuild.endsWith("-debug", ignoreCase = true) -> withoutBuild.dropLast(6)
            else -> withoutBuild
        }
    }

    fun parse(raw: String): SemanticVersion? {
        val clean = normalize(raw)
        val match = VERSION_REGEX.matchEntire(clean) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        val pre = match.groupValues[4].takeIf { it.isNotBlank() }
        return SemanticVersion(major = major, minor = minor, patch = patch, preRelease = pre)
    }

    fun isNewer(candidateVersion: String, currentVersion: String): Boolean {
        val candidate = parse(candidateVersion) ?: return false
        val current = parse(currentVersion) ?: return false
        return candidate > current
    }
}

object UpdateUrlPolicy {

    fun isTrustedGitHubHost(host: String): Boolean {
        val clean = host.trim().lowercase().trimEnd('.')
        if (clean.isEmpty()) return false
        return clean == "github.com" ||
            clean == "api.github.com" ||
            clean.endsWith(".github.com") ||
            clean.endsWith(".githubusercontent.com")
    }

    fun isTrustedHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host ?: return false
        return isTrustedGitHubHost(host)
    }

    fun resolveRedirectUrl(baseUrl: String, location: String): String? {
        val trimmedLocation = location.trim()
        if (trimmedLocation.isEmpty()) return null
        val resolved = runCatching {
            URL(URL(baseUrl), trimmedLocation).toString()
        }.getOrNull() ?: return null
        return resolved.takeIf { isTrustedHttpsUrl(it) }
    }
}

sealed interface ReleaseNoteLine {
    data class Heading(val text: String) : ReleaseNoteLine
    data class Bullet(val text: String) : ReleaseNoteLine
    data class Paragraph(val text: String) : ReleaseNoteLine
}

object ReleaseNotesFormatter {

    private val HEADING_PREFIX = Regex("""^#{1,6}\s+""")
    private val BULLET_PREFIX = Regex("""^[-*•]\s+""")
    private val HORIZONTAL_RULE = Regex("""^[-*_]{3,}$""")
    private val MARKDOWN_LINK = Regex("""\[([^\]]+)]\(([^)]+)\)""")
    private val INLINE_BOLD = Regex("""\*\*([^*]+)\*\*|__([^_]+)__""")
    private val INLINE_CODE = Regex("""`([^`]+)`""")

    fun parse(rawNotes: String): List<ReleaseNoteLine> {
        if (rawNotes.isBlank()) return emptyList()
        val lines = mutableListOf<ReleaseNoteLine>()
        rawNotes.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || HORIZONTAL_RULE.matches(trimmed)) {
                return@forEach
            }
            when {
                HEADING_PREFIX.containsMatchIn(trimmed) -> {
                    val cleaned = stripInlineMarkdown(trimmed.replaceFirst(HEADING_PREFIX, ""))
                    if (cleaned.isNotEmpty()) lines += ReleaseNoteLine.Heading(cleaned)
                }
                BULLET_PREFIX.containsMatchIn(trimmed) -> {
                    val cleaned = stripInlineMarkdown(trimmed.replaceFirst(BULLET_PREFIX, ""))
                    if (cleaned.isNotEmpty()) lines += ReleaseNoteLine.Bullet(cleaned)
                }
                else -> {
                    val cleaned = stripInlineMarkdown(trimmed)
                    if (cleaned.isNotEmpty()) lines += ReleaseNoteLine.Paragraph(cleaned)
                }
            }
        }
        return lines
    }

    fun stripInlineMarkdown(input: String): String {
        val noLinks = MARKDOWN_LINK.replace(input) { it.groupValues[1] }
        val noBold = INLINE_BOLD.replace(noLinks) { match ->
            match.groupValues[1].ifEmpty { match.groupValues[2] }
        }
        return INLINE_CODE.replace(noBold) { it.groupValues[1] }.trim()
    }
}

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
internal data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = "",
    val digest: String? = null
)

object GitHubReleaseParser {

    private val SHA256_HEX = Regex("""^[0-9a-fA-F]{64}$""")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseLatestRelease(rawJson: String, preferDebugApk: Boolean): AppReleaseInfo? {
        val dto = json.decodeFromString(GitHubReleaseDto.serializer(), rawJson)
        if (dto.draft || dto.tagName.isBlank()) return null
        return dto.toDomain(preferDebugApk)
    }

    fun parseReleaseList(rawJson: String, preferDebugApk: Boolean): AppReleaseInfo? {
        val list = json.decodeFromString(ListSerializer(GitHubReleaseDto.serializer()), rawJson)
        val nonDrafts = list.filter { !it.draft && it.tagName.isNotBlank() }
        val chosen = nonDrafts.firstOrNull { !it.prerelease } ?: nonDrafts.firstOrNull() ?: return null
        return chosen.toDomain(preferDebugApk)
    }

    internal fun parseSha256Digest(rawDigest: String?): String? {
        val trimmed = rawDigest?.trim() ?: return null
        if (!trimmed.startsWith("sha256:", ignoreCase = true)) return null
        val hex = trimmed.substring(7).trim()
        return hex.lowercase().takeIf { SHA256_HEX.matches(it) }
    }

    private fun GitHubReleaseDto.toDomain(preferDebugApk: Boolean): AppReleaseInfo {
        val apkAssets = assets.filter { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                UpdateUrlPolicy.isTrustedHttpsUrl(asset.browserDownloadUrl)
        }
        val selectedAsset = if (preferDebugApk) {
            apkAssets.firstOrNull { it.name.contains("debug", ignoreCase = true) }
                ?: apkAssets.firstOrNull()
        } else {
            apkAssets.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
                ?: apkAssets.firstOrNull()
        }

        val cleanVersion = AppVersionComparator.normalize(tagName)
        return AppReleaseInfo(
            tagName = tagName.trim(),
            versionName = cleanVersion.ifBlank { tagName.trim() },
            releaseName = name.trim().ifBlank { tagName.trim() },
            releaseNotes = body.trim(),
            htmlUrl = htmlUrl.trim(),
            publishedAt = publishedAt.trim(),
            apkDownloadUrl = selectedAsset?.browserDownloadUrl,
            apkAssetName = selectedAsset?.name,
            apkSizeBytes = selectedAsset?.size ?: 0L,
            apkSha256 = parseSha256Digest(selectedAsset?.digest)
        )
    }
}
