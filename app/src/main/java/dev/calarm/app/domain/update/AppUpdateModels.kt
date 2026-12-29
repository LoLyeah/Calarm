package dev.calarm.app.domain.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkDownloadUrl: String?,
    val apkAssetName: String?,
    val apkSizeBytes: Long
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
        val message: String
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
            a == null -> 1 // stable > pre-release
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

    /**
     * Normalizes tags/version strings like "v0.2.0", "0.1.0-debug", "v1.0.0-rc.1".
     * Strips local build suffixes like "-debug" so debug builds compare cleanly
     * against GitHub release tags.
     */
    fun normalize(raw: String): String {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        return trimmed.removeSuffix("-debug").removeSuffix("-DEBUG")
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
    @SerialName("content_type") val contentType: String = ""
)

object GitHubReleaseParser {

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

    private fun GitHubReleaseDto.toDomain(preferDebugApk: Boolean): AppReleaseInfo {
        val apkAssets = assets.filter { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                asset.browserDownloadUrl.startsWith("https://", ignoreCase = true)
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
            apkSizeBytes = selectedAsset?.size ?: 0L
        )
    }
}
