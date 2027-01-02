package dev.calarm.app.service

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.R
import dev.calarm.app.domain.model.AlarmSoundTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

private val GENERATED_CUSTOM_SOUND_REGEX = Regex(
    "^sound_[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
    RegexOption.IGNORE_CASE
)

internal fun resolveCustomFileFallbackTitle(filePath: String): String {
    val rawName = File(filePath).nameWithoutExtension.trim()
    if (rawName.isBlank() || GENERATED_CUSTOM_SOUND_REGEX.matches(rawName)) {
        return "Custom Sound"
    }
    val cleaned = rawName.removePrefix("custom_").trim()
    return cleaned.ifBlank { "Custom Sound" }
}

internal fun sanitizeSystemRingtonePickerUri(currentUri: String?): String? {
    val trimmed = currentUri?.trim()?.takeIf { it.isNotBlank() } ?: return null
    if (trimmed == AlarmSoundTokens.SYSTEM_DEFAULT_URI ||
        trimmed == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI
    ) {
        return null
    }
    return trimmed.takeIf { it.startsWith("content://", ignoreCase = true) }
}

internal fun garbageCollectCustomSoundsInDir(
    soundsDir: File,
    referencedUris: Set<String>,
    activePreviewUri: String? = null
): Int {
    if (!soundsDir.exists() || !soundsDir.isDirectory) return 0
    val normalizedPaths = buildSet {
        val allRefs = if (activePreviewUri.isNullOrBlank()) referencedUris else referencedUris + activePreviewUri
        for (raw in allRefs) {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) continue
            val pathCandidate = if (trimmed.startsWith("file://", ignoreCase = true)) {
                runCatching { java.net.URI(trimmed).path }.getOrNull()
                    ?: trimmed.removePrefix("file://")
            } else {
                trimmed
            }
            if (pathCandidate.isNotBlank()) {
                add(File(pathCandidate).absolutePath)
                runCatching { File(pathCandidate).canonicalPath }.getOrNull()?.let { add(it) }
                add(File(pathCandidate).name)
            }
        }
    }
    val files = soundsDir.listFiles { file ->
        file.isFile && file.name.startsWith("sound_", ignoreCase = true)
    } ?: return 0
    var deleted = 0
    for (file in files) {
        val canonical = runCatching { file.canonicalPath }.getOrNull()
        val isReferenced = file.absolutePath in normalizedPaths ||
            (canonical != null && canonical in normalizedPaths) ||
            file.name in normalizedPaths
        if (!isReferenced && runCatching { file.delete() }.getOrDefault(false)) {
            deleted++
        }
    }
    return deleted
}

enum class AlarmSoundCategory(val displayName: String) {
    FEATURED("Quick Picks"),
    ALARM("Alarms"),
    RINGTONE("Ringtones"),
    NOTIFICATION("Notifications"),
    CUSTOM("Custom File")
}

data class AlarmSoundOption(
    val uri: String,
    val title: String,
    val category: AlarmSoundCategory,
    val subtitle: String? = null
)

@Singleton
class AlarmSoundManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val audioManager: AudioManager
        get() = context.getSystemService(AudioManager::class.java)

    private val previewScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val resolvedTitleCache = ConcurrentHashMap<String, String>()
    private var previewPlayer: MediaPlayer? = null
    private var previewJob: Job? = null
    private var previewRequestId: Long = 0L

    private val _previewingUri = MutableStateFlow<String?>(null)
    val previewingUri: StateFlow<String?> = _previewingUri.asStateFlow()

    fun getAlarmVolumeState(): Pair<Int, Int> {
        val current = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(0)
        val max = runCatching { audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) }.getOrDefault(7).coerceAtLeast(1)
        return current to max
    }

    fun setAlarmVolume(level: Int): Pair<Int, Int> {
        val (_, max) = getAlarmVolumeState()
        val bounded = level.coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, bounded, 0)
        }
        return getAlarmVolumeState()
    }

    fun resolveSystemDefaultAlarmTitle(): String {
        val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val title = defaultUri?.let { uri ->
            runCatching {
                RingtoneManager.getRingtone(context, uri)?.getTitle(context)?.trim()
            }.getOrNull()
        }?.takeIf { it.isNotBlank() }
        return title ?: AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
    }

    fun resolveDisplayTitle(uri: String?, storedTitle: String?): String {
        if (uri.isNullOrBlank() || uri == AlarmSoundTokens.SYSTEM_DEFAULT_URI) {
            return AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
        }
        if (uri == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI) {
            return AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
        }
        storedTitle?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        resolvedTitleCache[uri]?.let { return it }

        val parsed = runCatching { uri.toUri() }.getOrNull()
        if (parsed != null && parsed.scheme != "file") {
            val sysTitle = runCatching {
                RingtoneManager.getRingtone(context, parsed)?.getTitle(context)?.trim()
            }.getOrNull()
            if (!sysTitle.isNullOrBlank()) {
                resolvedTitleCache[uri] = sysTitle
                return sysTitle
            }
        }

        if (parsed?.scheme == "file") {
            return resolveCustomFileFallbackTitle(parsed.path.orEmpty())
        }

        return "Custom Sound"
    }

    suspend fun loadAvailableSounds(): List<AlarmSoundOption> = withContext(Dispatchers.IO) {
        val systemDefaultTitle = resolveSystemDefaultAlarmTitle()
        val results = mutableListOf(
            AlarmSoundOption(
                uri = AlarmSoundTokens.SYSTEM_DEFAULT_URI,
                title = AlarmSoundTokens.SYSTEM_DEFAULT_TITLE,
                category = AlarmSoundCategory.FEATURED,
                subtitle = systemDefaultTitle.takeIf { it != AlarmSoundTokens.SYSTEM_DEFAULT_TITLE }
            ),
            AlarmSoundOption(
                uri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                title = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE,
                category = AlarmSoundCategory.FEATURED,
                subtitle = "Built-in · Direct Boot guaranteed"
            )
        )

        val seenUris = mutableSetOf<String>()
        results += queryRingtoneCategory(RingtoneManager.TYPE_ALARM, AlarmSoundCategory.ALARM, seenUris)
        results += queryRingtoneCategory(RingtoneManager.TYPE_RINGTONE, AlarmSoundCategory.RINGTONE, seenUris)
        results += queryRingtoneCategory(RingtoneManager.TYPE_NOTIFICATION, AlarmSoundCategory.NOTIFICATION, seenUris)
        results
    }

    private fun queryRingtoneCategory(
        ringtoneType: Int,
        category: AlarmSoundCategory,
        seenUris: MutableSet<String>
    ): List<AlarmSoundOption> {
        val items = mutableListOf<AlarmSoundOption>()
        runCatching {
            val manager = RingtoneManager(context).apply { setType(ringtoneType) }
            val cursor = manager.cursor ?: return@runCatching
            cursor.use { c ->
                while (c.moveToNext()) {
                    val position = c.position
                    val uri = runCatching { manager.getRingtoneUri(position) }.getOrNull() ?: continue
                    val uriStr = uri.toString()
                    if (!seenUris.add(uriStr)) continue
                    val title = runCatching {
                        c.getString(RingtoneManager.TITLE_COLUMN_INDEX)?.trim()
                    }.getOrNull().orEmpty()
                    if (title.isBlank()) continue
                    items += AlarmSoundOption(
                        uri = uriStr,
                        title = title,
                        category = category
                    )
                }
            }
        }
        return items.sortedBy { it.title.lowercase() }
    }

    suspend fun importCustomAudioFile(sourceUri: Uri): Result<AlarmSoundOption> = withContext(Dispatchers.IO) {
        runCatching {
            val rawDisplayName = queryDisplayName(sourceUri) ?: "Custom Audio"
            val cleanTitle = rawDisplayName.substringBeforeLast('.').trim().ifBlank { rawDisplayName }
            val ext = rawDisplayName.substringAfterLast('.', missingDelimiterValue = "audio")
                .lowercase()
                .replace(Regex("[^a-z0-9]"), "")
                .take(8)
                .ifBlank { "audio" }

            val soundsDir = File(
                context.createDeviceProtectedStorageContext().filesDir,
                CUSTOM_SOUNDS_DIR
            ).apply { mkdirs() }
            val destFile = File(soundsDir, "sound_${UUID.randomUUID()}.$ext")

            val copiedBytes = copyStreamWithLimit(sourceUri, destFile, MAX_CUSTOM_AUDIO_BYTES)
            if (copiedBytes <= 0L) {
                destFile.delete()
                error("Selected audio file is empty")
            }

            if (!validateAudioFilePlayable(destFile)) {
                destFile.delete()
                error("Unsupported or unreadable audio format")
            }

            AlarmSoundOption(
                uri = Uri.fromFile(destFile).toString(),
                title = cleanTitle,
                category = AlarmSoundCategory.CUSTOM,
                subtitle = "Saved locally · Direct Boot safe"
            )
        }
    }

    fun createSystemRingtonePickerIntent(currentUri: String?): Intent {
        val existingUri = when {
            currentUri.isNullOrBlank() || currentUri == AlarmSoundTokens.SYSTEM_DEFAULT_URI ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            else -> sanitizeSystemRingtonePickerUri(currentUri)?.let { safeUri ->
                runCatching { safeUri.toUri() }.getOrNull()
            }
        }
        return Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Sound")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(
                RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI,
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            )
            if (existingUri != null) {
                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
            }
        }
    }

    fun parseSystemRingtonePickerResult(data: Intent?): AlarmSoundOption? {
        if (data == null) return null
        val pickedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        } ?: return null

        val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (pickedUri == defaultAlarmUri) {
            return AlarmSoundOption(
                uri = AlarmSoundTokens.SYSTEM_DEFAULT_URI,
                title = AlarmSoundTokens.SYSTEM_DEFAULT_TITLE,
                category = AlarmSoundCategory.FEATURED
            )
        }

        val title = runCatching {
            RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)?.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Custom Alarm Sound"

        return AlarmSoundOption(
            uri = pickedUri.toString(),
            title = title,
            category = AlarmSoundCategory.ALARM
        )
    }

    fun startPreview(uri: String?) {
        val normalizedKey = uri?.takeIf { it.isNotBlank() } ?: AlarmSoundTokens.SYSTEM_DEFAULT_URI
        if (_previewingUri.value == normalizedKey) {
            stopPreview()
            return
        }
        stopPreview()
        if (AlarmRingingService.isRunning()) return

        val requestId = ++previewRequestId
        _previewingUri.value = normalizedKey

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        previewJob = previewScope.launch {
            val prepared = withContext(Dispatchers.IO) {
                preparePreviewPlayer(normalizedKey, attrs)
            }
            if (previewRequestId != requestId || AlarmRingingService.isRunning()) {
                releaseQuietly(prepared)
                return@launch
            }
            if (prepared == null) {
                _previewingUri.value = null
                return@launch
            }
            val started = runCatching {
                prepared.setOnCompletionListener {
                    if (previewRequestId == requestId) {
                        stopPreview()
                    }
                }
                prepared.setVolume(0.85f, 0.85f)
                prepared.start()
                previewPlayer = prepared
                true
            }.getOrElse {
                releaseQuietly(prepared)
                false
            }
            if (!started) {
                if (previewRequestId == requestId) {
                    _previewingUri.value = null
                }
                return@launch
            }
            delay(PREVIEW_MAX_DURATION_MS)
            if (previewRequestId == requestId) {
                stopPreview()
            }
        }
    }

    fun stopPreview() {
        previewRequestId++
        previewJob?.cancel()
        previewJob = null
        _previewingUri.value = null
        val player = previewPlayer
        previewPlayer = null
        releaseQuietly(player)
    }

    suspend fun garbageCollectUnusedCustomSounds(referencedUris: Set<String>): Int =
        withContext(Dispatchers.IO) {
            val soundsDir = File(
                context.createDeviceProtectedStorageContext().filesDir,
                CUSTOM_SOUNDS_DIR
            )
            garbageCollectCustomSoundsInDir(
                soundsDir = soundsDir,
                referencedUris = referencedUris,
                activePreviewUri = _previewingUri.value
            )
        }

    private fun releaseQuietly(player: MediaPlayer?) {
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
        }
    }

    private fun preparePreviewPlayer(normalizedKey: String, attrs: AudioAttributes): MediaPlayer? {
        if (normalizedKey == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI) {
            return preparePreviewBundled(attrs)
        }
        val candidates = buildList {
            if (normalizedKey != AlarmSoundTokens.SYSTEM_DEFAULT_URI) {
                runCatching { normalizedKey.toUri() }.getOrNull()?.let { add(it) }
            }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { add(it) }
        }.distinct()

        for (candidate in candidates) {
            preparePreviewUri(candidate, attrs)?.let { return it }
        }
        return preparePreviewBundled(attrs)
    }

    private fun preparePreviewUri(uri: Uri, attrs: AudioAttributes): MediaPlayer? {
        var player: MediaPlayer? = null
        return runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    setDataSource(uri.path)
                } else {
                    setDataSource(context, uri)
                }
                isLooping = false
                prepare()
            }
            player
        }.getOrElse {
            releaseQuietly(player)
            null
        }
    }

    private fun preparePreviewBundled(attrs: AudioAttributes): MediaPlayer? {
        var player: MediaPlayer? = null
        return runCatching {
            context.resources.openRawResourceFd(R.raw.calarm_fallback_alarm).use { afd ->
                player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    isLooping = false
                    prepare()
                }
            }
            player
        }.getOrElse {
            releaseQuietly(player)
            null
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun copyStreamWithLimit(sourceUri: Uri, dest: File, maxBytes: Long): Long {
        var total = 0L
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(dest).use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        error("Audio file exceeds ${maxBytes / (1024 * 1024)} MB limit")
                    }
                    output.write(buffer, 0, read)
                }
            }
        } ?: error("Could not read selected audio file")
        return total
    }

    private fun validateAudioFilePlayable(file: File): Boolean {
        var player: MediaPlayer? = null
        return runCatching {
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
            }
            true
        }.getOrDefault(false).also {
            runCatching { player?.release() }
        }
    }

    companion object {
        private const val CUSTOM_SOUNDS_DIR = "alarm_sounds"
        private const val MAX_CUSTOM_AUDIO_BYTES = 25L * 1024L * 1024L
        private const val PREVIEW_MAX_DURATION_MS = 12_000L
    }
}
