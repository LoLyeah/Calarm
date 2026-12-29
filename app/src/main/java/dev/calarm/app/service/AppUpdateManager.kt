package dev.calarm.app.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.update.AppReleaseInfo
import dev.calarm.app.domain.update.AppVersionComparator
import dev.calarm.app.domain.update.GitHubReleaseParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateCheckOutcome(
    val currentVersion: String,
    val latestRelease: AppReleaseInfo?,
    val isUpdateAvailable: Boolean,
    val checkedAtEpochMs: Long
)

sealed interface ApkDownloadEvent {
    data class Progress(
        val fraction: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadEvent

    data class Completed(val apkFile: File) : ApkDownloadEvent
}

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val REPO_OWNER = "LoLyeah"
        const val REPO_NAME = "Calarm"
        const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
        const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        const val ALL_RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=5"
        const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
    }

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME,
        isDebugBuild: Boolean = BuildConfig.DEBUG
    ): Result<UpdateCheckOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val latest = fetchLatestRelease(isDebugBuild)
            val isNewer = latest != null && AppVersionComparator.isNewer(
                candidateVersion = latest.tagName,
                currentVersion = currentVersion
            )
            UpdateCheckOutcome(
                currentVersion = currentVersion,
                latestRelease = latest,
                isUpdateAvailable = isNewer,
                checkedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun downloadApk(release: AppReleaseInfo): Flow<ApkDownloadEvent> = flow {
        val downloadUrl = release.apkDownloadUrl
            ?: throw IOException("This release does not attach an installable APK.")
        if (!downloadUrl.startsWith("https://", ignoreCase = true)) {
            throw IOException("Refused non-HTTPS APK download URL.")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean stale cached update files before downloading a fresh APK
        updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

        val safeName = (release.apkAssetName ?: "calarm-${release.versionName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
        val partFile = File(updatesDir, "$safeName.part")
        val finalFile = File(updatesDir, safeName)

        val conn = openHttpGet(downloadUrl, acceptHeader = "application/octet-stream")
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IOException("Download failed (HTTP $code)")
            }
            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            var lastEmittedPct = -1

            emit(ApkDownloadEvent.Progress(0f, 0L, totalBytes))

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val fraction = if (totalBytes > 0L) {
                            (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val pct = (fraction * 100f).toInt()
                        if (pct != lastEmittedPct) {
                            lastEmittedPct = pct
                            emit(ApkDownloadEvent.Progress(fraction, downloaded, totalBytes))
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded <= 0L) {
                runCatching { partFile.delete() }
                throw IOException("Downloaded APK was empty.")
            }
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            emit(ApkDownloadEvent.Completed(finalFile))
        } catch (t: Throwable) {
            runCatching { partFile.delete() }
            throw t
        } finally {
            conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    fun canRequestPackageInstalls(): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    fun createUnknownSourcesIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createInstallApkIntent(apkFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createOpenUrlIntent(url: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun fetchLatestRelease(preferDebugApk: Boolean): AppReleaseInfo? {
        val latestConn = openHttpGet(LATEST_RELEASE_API_URL, acceptHeader = "application/vnd.github+json")
        try {
            val code = latestConn.responseCode
            when (code) {
                in 200..299 -> {
                    val body = latestConn.inputStream.bufferedReader().use { it.readText() }
                    return GitHubReleaseParser.parseLatestRelease(body, preferDebugApk)
                }
                404 -> {
                    // Fallback to recent releases (e.g. if only pre-releases are published)
                }
                403 -> throw IOException("GitHub API rate limit reached. Try again later.")
                else -> throw IOException("Could not check releases (HTTP $code)")
            }
        } finally {
            latestConn.disconnect()
        }

        val listConn = openHttpGet(ALL_RELEASES_API_URL, acceptHeader = "application/vnd.github+json")
        try {
            val code = listConn.responseCode
            if (code !in 200..299) {
                throw IOException("Could not check releases (HTTP $code)")
            }
            val body = listConn.inputStream.bufferedReader().use { it.readText() }
            return GitHubReleaseParser.parseReleaseList(body, preferDebugApk)
        } finally {
            listConn.disconnect()
        }
    }

    private fun openHttpGet(urlString: String, acceptHeader: String): HttpURLConnection {
        var currentUrl = urlString
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "Calarm-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IOException("Redirect without Location header")
                currentUrl = location
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while contacting GitHub")
    }
}
