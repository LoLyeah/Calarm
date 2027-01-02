package dev.calarm.app.data

import dev.calarm.app.data.local.InstanceOverrideEntity
import dev.calarm.app.data.local.toDomain
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.data.repository.FakeCalarmDao
import dev.calarm.app.data.repository.FakeEffectsPort
import dev.calarm.app.data.repository.FakePrefsPort
import dev.calarm.app.data.repository.FakeSchedulerPort
import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PrioritySettingsCodec
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.transfer.TemplateTransferCodec
import dev.calarm.app.domain.transfer.TemplateTransferFormat
import dev.calarm.app.domain.transfer.TemplateTransferMapper
import dev.calarm.app.service.garbageCollectCustomSoundsInDir
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class PersistenceRecoveryTest {

    @Test
    fun `corrupt priority_settings_json recovers valid tiers and fields without wiping all customizations`() {
        val defaults = PrioritySettings()
        val customized = defaults.copy(
            low = defaults.low.copy(snoozeDurationMin = 20),
            medium = defaults.medium.copy(vibrationPattern = VibrationPattern.HEARTBEAT, snoozeDurationMin = 15),
            high = defaults.high.copy(snoozeDurationMin = 25),
            veryHigh = defaults.veryHigh.copy(
                veryHighConfig = defaults.veryHigh.veryHighConfig.copy(holdDurationSeconds = 7)
            )
        )
        val validJson = PrioritySettingsCodec.encode(customized)
        val corruptedJson = validJson.replace("\"ESCALATING\"", "\"FUTURE_UNKNOWN_PATTERN\"")

        val result = PrioritySettingsCodec.decode(corruptedJson)
        assertTrue(result.recoveredPartially)
        assertEquals(20, result.settings.low.snoozeDurationMin)
        assertEquals(VibrationPattern.HEARTBEAT, result.settings.medium.vibrationPattern)
        assertEquals(15, result.settings.medium.snoozeDurationMin)
        assertEquals(25, result.settings.high.snoozeDurationMin)
        assertEquals(VibrationPattern.ESCALATING, result.settings.high.vibrationPattern)
        assertEquals(7, result.settings.veryHigh.veryHighConfig.holdDurationSeconds)

        val completelyBroken = PrioritySettingsCodec.decode("{not-json!!!")
        assertTrue(completelyBroken.recoveredPartially)
        assertEquals(PrioritySettings(), completelyBroken.settings)
    }

    @Test
    fun `malformed InstanceOverrideEntity targetDateIso returns null safely and does not crash rescheduleAll`() = runTest {
        val badEntity = InstanceOverrideEntity(
            id = "bad_row",
            templateItemId = "item_1",
            targetDateIso = "2027-99-99",
            overrideType = "DELAYED",
            adjustedTriggerEpochMs = null,
            delayMinutes = 10,
            snoozeCountUsed = 0
        )
        assertNull(badEntity.toDomain())

        val dao = FakeCalarmDao()
        val scheduler = FakeSchedulerPort()
        dao.overridesMap[badEntity.id] = badEntity

        val utc = ZoneId.of("UTC")
        val today = LocalDate.of(2027, 1, 2)
        val now = LocalDateTime.of(2027, 1, 2, 6, 0)
        val repo = CalarmRepository(
            dao = dao,
            prefsPort = FakePrefsPort(),
            schedulerPort = scheduler,
            effectsPort = FakeEffectsPort(),
            clockEpochMs = { now.atZone(utc).toInstant().toEpochMilli() },
            todayProvider = { today },
            nowProvider = { now },
            zoneProvider = { utc }
        )

        repo.saveTemplate(
            AlarmTemplate(
                id = "tpl_1",
                name = "Morning",
                scheduleType = ScheduleType.DAILY,
                items = listOf(TemplateItem(id = "item_1", templateId = "tpl_1", title = "Wake", hour = 7, minute = 0))
            )
        )

        assertTrue(repo.getAllOverrides().isEmpty())
        assertTrue(scheduler.lastUpcoming.any { it.item.id == "item_1" })
    }

    @Test
    fun `export strips device-local URIs preserves portable calarm tokens forces opaque hex alpha and resolves current settings`() {
        assertEquals(0xFFFF0000L, TemplateTransferMapper.hexToArgb("#22FF0000"))
        assertEquals(0xFF00AAFFL, TemplateTransferMapper.hexToArgb("#00AAFF"))

        val base = PrioritySettings()
        val currentSettings = base.copy(
            high = base.high.copy(
                snoozeDurationMin = 25,
                ringtoneUri = "file:///data/user_de/0/dev.calarm.app/files/alarm_sounds/sound_123.mp3",
                ringtoneTitle = "My Custom Song"
            ),
            veryHigh = base.veryHigh.copy(
                ringtoneUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                ringtoneTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
            )
        )
        val template = AlarmTemplate(
            id = "t1",
            name = "Portable",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(
                    id = "i_global",
                    templateId = "t1",
                    title = "Global High",
                    hour = 7,
                    minute = 0,
                    snoozeDurationMin = 10,
                    priorityTier = PriorityTier.HIGH,
                    useGlobalTierDefaults = true
                ),
                TemplateItem(
                    id = "i_content",
                    templateId = "t1",
                    title = "Device Ringtone",
                    hour = 8,
                    minute = 0,
                    priorityTier = PriorityTier.HIGH,
                    useGlobalTierDefaults = false,
                    ringtoneUri = "content://media/internal/audio/media/42",
                    ringtoneTitle = "Argon",
                    overrides = ItemPriorityOverrides(
                        ringtoneUri = "content://media/internal/audio/media/42",
                        ringtoneTitle = "Argon"
                    )
                ),
                TemplateItem(
                    id = "i_portable",
                    templateId = "t1",
                    title = "Built-in Classic",
                    hour = 9,
                    minute = 0,
                    priorityTier = PriorityTier.HIGH,
                    useGlobalTierDefaults = false,
                    ringtoneUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                    ringtoneTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE,
                    overrides = ItemPriorityOverrides(
                        ringtoneUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                        ringtoneTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
                    )
                )
            )
        )

        for (format in listOf(TemplateTransferFormat.JSON, TemplateTransferFormat.XML)) {
            val exported = TemplateTransferCodec.export(
                templates = listOf(template),
                format = format,
                priorityDefaults = currentSettings,
                resolvedPrioritySettings = currentSettings
            )
            assertFalse("Export ($format) must strip file:// URI", exported.contains("file://"))
            assertFalse("Export ($format) must strip content:// URI", exported.contains("content://"))
            assertTrue("Export ($format) must preserve portable calarm:// token", exported.contains(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI))
            assertTrue("Export ($format) must preserve ringtoneTitle", exported.contains("My Custom Song"))

            val parsed = TemplateTransferCodec.parse(exported)
            val parsedGlobal = parsed.templates.single().items.first { it.title == "Global High" }
            assertEquals(25, parsedGlobal.snoozeDurationMin)

            val parsedPortable = parsed.templates.single().items.first { it.title == "Built-in Classic" }
            assertEquals(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI, parsedPortable.overrides?.ringtoneUri)

            val parsedDefaults = parsed.priorityDefaults!!
            assertNull(parsedDefaults.high.ringtoneUri)
            assertEquals("My Custom Song", parsedDefaults.high.ringtoneTitle)
            assertEquals(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI, parsedDefaults.veryHigh.ringtoneUri)
        }
    }

    @Test
    fun `custom sound garbage collection deletes only unreferenced sound files`() {
        val tempDir = Files.createTempDirectory("calarm_gc_test").toFile()
        runCatching {
            val kept = File(tempDir, "sound_keep.mp3").apply { writeText("audio1") }
            val previewing = File(tempDir, "sound_preview.ogg").apply { writeText("audio2") }
            val orphaned = File(tempDir, "sound_orphan.wav").apply { writeText("audio3") }
            val unrelated = File(tempDir, "notes.txt").apply { writeText("keep") }

            val deletedCount = garbageCollectCustomSoundsInDir(
                soundsDir = tempDir,
                referencedUris = setOf(kept.toURI().toString()),
                activePreviewUri = previewing.toURI().toString()
            )

            assertEquals(1, deletedCount)
            assertTrue(kept.exists())
            assertTrue(previewing.exists())
            assertFalse(orphaned.exists())
            assertTrue(unrelated.exists())
        }.also {
            tempDir.deleteRecursively()
        }.getOrThrow()
    }
}
