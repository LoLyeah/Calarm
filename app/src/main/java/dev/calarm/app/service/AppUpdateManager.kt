package dev.calarm.app.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.update.AppReleaseInfo
import dev.calarm.app.domain.update.AppVersionComparator
import dev.calarm.app.domain.update.GitHubReleaseParser
import dev.calarm.app.domain.update.UpdateUrlPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLException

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
    private val downloadMutex = Mutex()

    companion object {
        const val REPO_OWNER = "LoLyeah"
        const val REPO_NAME = "Calarm"
        const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
        const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        const val ALL_RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=5"
        const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val UNKNOWN_LENGTH_EMIT_STEP_BYTES = 131_072L
    }

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME,
        isDebugBuild: Boolean = BuildConfig.DEBUG
    ): Result<UpdateCheckOutcome> = withContext(Dispatchers.IO) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) {
            return@withContext Result.failure(
                UnsupportedOperationException("In-app updates are managed by Google Play.")
            )
        }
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
        }.recoverCatching { err ->
            if (err is CancellationException) throw err
            throw IOException(friendlyErrorMessage(err), err)
        }
    }

    fun downloadApk(release: AppReleaseInfo): Flow<ApkDownloadEvent> = flow {
        if (!BuildConfig.ENABLE_SELF_UPDATE) {
            throw UnsupportedOperationException("In-app APK downloads are disabled in Play builds.")
        }
        val downloadUrl = release.apkDownloadUrl
            ?: throw IOException("This release does not attach an installable APK.")
        if (!UpdateUrlPolicy.isTrustedHttpsUrl(downloadUrl)) {
            throw IOException("Refused untrusted or non-HTTPS APK download URL.")
        }

        downloadMutex.withLock {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val safeName = (release.apkAssetName ?: "calarm-${release.versionName}.apk")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
            val partFile = File(updatesDir, "$safeName.part")
            val finalFile = File(updatesDir, safeName)

            val activeConnection = AtomicReference<HttpURLConnection?>(null)
            val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
                activeConnection.getAndSet(null)?.disconnect()
            }

            var downloadCompleted = false
            try {
                val conn = openHttpGet(
                    urlString = downloadUrl,
                    acceptHeader = "application/octet-stream",
                    activeConnection = activeConnection,
                    disableCompression = true
                )
                val code = conn.responseCode
                if (code == 403 || code == 429) {
                    throw IOException("GitHub download limit reached. Please try again in a few minutes.")
                }
                if (code !in 200..299) {
                    throw IOException("Download failed (HTTP $code).")
                }

                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                var downloaded = 0L
                var lastEmittedPct = -1
                var lastEmittedBytes = 0L
                val sha256 = MessageDigest.getInstance("SHA-256")
                val magicHeader = ByteArray(4)
                var magicCaptured = 0

                emit(ApkDownloadEvent.Progress(0f, 0L, totalBytes))

                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (magicCaptured < 4) {
                                val toCopy = minOf(read, 4 - magicCaptured)
                                System.arraycopy(buffer, 0, magicHeader, magicCaptured, toCopy)
                                magicCaptured += toCopy
                            }
                            sha256.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                            downloaded += read

                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val pct = (fraction * 100f).toInt()
                            val shouldEmit = if (totalBytes > 0L) {
                                pct != lastEmittedPct
                            } else {
                                (downloaded - lastEmittedBytes) >= UNKNOWN_LENGTH_EMIT_STEP_BYTES
                            }
                            if (shouldEmit) {
                                lastEmittedPct = pct
                                lastEmittedBytes = downloaded
                                emit(ApkDownloadEvent.Progress(fraction, downloaded, totalBytes))
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) {
                    throw IOException("Downloaded APK was empty.")
                }
                if (totalBytes > 0L && downloaded != totalBytes) {
                    throw IOException("Download ended early before completing. Please retry.")
                }
                if (!hasZipMagicHeader(magicHeader, magicCaptured)) {
                    throw IOException("Downloaded file is not a valid Android APK package.")
                }

                val expectedSha256 = release.apkSha256
                if (expectedSha256 != null) {
                    val actualSha256 = sha256.digest().joinToString("") { "%02x".format(it) }
                    if (!actualSha256.equals(expectedSha256, ignoreCase = true)) {
                        throw IOException("APK integrity checksum did not match the GitHub release.")
                    }
                }

                verifyArchiveMatchesInstalledPackage(partFile)

                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                downloadCompleted = true
                emit(ApkDownloadEvent.Completed(finalFile))
            } finally {
                cancelHandle?.dispose()
                activeConnection.getAndSet(null)?.disconnect()
                if (!downloadCompleted) {
                    runCatching { partFile.delete() }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    fun canRequestPackageInstalls(): Boolean =
        if (!BuildConfig.ENABLE_SELF_UPDATE) {
            false
        } else {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        }

    fun createUnknownSourcesIntent(addNewTaskFlag: Boolean = false): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            if (addNewTaskFlag) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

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

    fun friendlyErrorMessage(throwable: Throwable): String = when (throwable) {
        is UnknownHostException -> "You appear to be offline. Check your connection and try again."
        is SocketTimeoutException -> "Connection to GitHub timed out. Please try again."
        is ConnectException -> "Could not reach GitHub right now. Try again shortly."
        is SSLException -> "Secure connection to GitHub could not be verified."
        else -> throwable.message?.takeIf { it.isNotBlank() } ?: "Could not check for updates right now."
    }

    private fun hasZipMagicHeader(header: ByteArray, captured: Int): Boolean =
        captured >= 4 &&
            header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()

    private fun verifyArchiveMatchesInstalledPackage(apkFile: File) {
        val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                context.packageManager.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }.getOrNull()
        } ?: throw IOException("Downloaded APK could not be parsed by Android.")

        if (archiveInfo.packageName != context.packageName) {
            throw IOException(
                "Release package (${archiveInfo.packageName}) does not match this install (${context.packageName})."
            )
        }
    }

    private suspend fun fetchLatestRelease(preferDebugApk: Boolean): AppReleaseInfo? {
        val activeConnection = AtomicReference<HttpURLConnection?>(null)
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
            activeConnection.getAndSet(null)?.disconnect()
        }
        try {
            val latestConn = openHttpGet(
                urlString = LATEST_RELEASE_API_URL,
                acceptHeader = "application/vnd.github+json",
                activeConnection = activeConnection
            )
            try {
                val code = latestConn.responseCode
                when (code) {
                    in 200..299 -> {
                        val body = latestConn.inputStream.bufferedReader().use { it.readText() }
                        return GitHubReleaseParser.parseLatestRelease(body, preferDebugApk)
                    }
                    404 -> Unit
                    403, 429 -> throw IOException("GitHub API rate limit reached. Try again in a few minutes.")
                    else -> throw IOException("Could not check GitHub releases (HTTP $code).")
                }
            } finally {
                activeConnection.getAndSet(null)?.disconnect()
                latestConn.disconnect()
            }

            currentCoroutineContext().ensureActive()

            val listConn = openHttpGet(
                urlString = ALL_RELEASES_API_URL,
                acceptHeader = "application/vnd.github+json",
                activeConnection = activeConnection
            )
            try {
                val code = listConn.responseCode
                if (code == 403 || code == 429) {
                    throw IOException("GitHub API rate limit reached. Try again in a few minutes.")
                }
                if (code !in 200..299) {
                    throw IOException("Could not check GitHub releases (HTTP $code).")
                }
                val body = listConn.inputStream.bufferedReader().use { it.readText() }
                return GitHubReleaseParser.parseReleaseList(body, preferDebugApk)
            } finally {
                activeConnection.getAndSet(null)?.disconnect()
                listConn.disconnect()
            }
        } finally {
            cancelHandle?.dispose()
            activeConnection.getAndSet(null)?.disconnect()
        }
    }

    private suspend fun openHttpGet(
        urlString: String,
        acceptHeader: String,
        activeConnection: AtomicReference<HttpURLConnection?>,
        disableCompression: Boolean = false
    ): HttpURLConnection {
        var currentUrl = urlString
        repeat(6) {
            currentCoroutineContext().ensureActive()
            if (!UpdateUrlPolicy.isTrustedHttpsUrl(currentUrl)) {
                throw IOException("Blocked untrusted or non-HTTPS URL.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", acceptHeader)
                if (disableCompression) {
                    setRequestProperty("Accept-Encoding", "identity")
                }
                setRequestProperty("User-Agent", "Calarm-Android/${BuildConfig.VERSION_NAME}")
            }
            activeConnection.set(conn)
            if (!currentCoroutineContext().isActive) {
                activeConnection.compareAndSet(conn, null)
                conn.disconnect()
                currentCoroutineContext().ensureActive()
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                activeConnection.compareAndSet(conn, null)
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect response was missing a destination URL.")
                }
                currentUrl = UpdateUrlPolicy.resolveRedirectUrl(currentUrl, location)
                    ?: throw IOException("Blocked insecure or untrusted redirect.")
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while contacting GitHub.")
    }
}
