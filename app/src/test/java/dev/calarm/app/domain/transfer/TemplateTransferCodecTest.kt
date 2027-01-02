package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.HapticPrecisionMode
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VeryHighEscalationConfig
import dev.calarm.app.domain.model.VibrationPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TemplateTransferCodecTest {

    private fun sampleTemplates(): List<AlarmTemplate> = listOf(
        AlarmTemplate(
            id = "t1",
            name = "Exam & Study <Day>",
            description = "Focus blocks with vibrate-only nudges & breaks",
            iconName = "study",
            accentColorArgb = 0xFF9F7BFF,
            isEnabled = true,
            scheduleType = ScheduleType.SPECIFIC_DATES,
            specificDates = setOf(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 4)),
            isOverlay = false,
            priority = 2,
            items = listOf(
                TemplateItem(
                    id = "i1",
                    templateId = "t1",
                    title = "Wake Up",
                    note = "Review flashcards",
                    entryType = EntryType.ALARM,
                    hour = 6,
                    minute = 15,
                    alertMode = AlertMode.SOUND_AND_VIBRATE,
                    vibrationPattern = VibrationPattern.ESCALATING,
                    crescendoEnabled = true,
                    snoozeDurationMin = 10,
                    maxSnoozeCount = 2,
                    dismissChallenge = DismissChallenge.MATH,
                    preNotifyMinutes = 15,
                    priorityTier = PriorityTier.HIGH,
                    useGlobalTierDefaults = false,
                    overrides = ItemPriorityOverrides(
                        preReminders = PreReminderConfig(leadMinutes = listOf(30, 10)),
                        highDismissChallenge = DismissChallenge.MATH
                    )
                ),
                TemplateItem(
                    id = "i2",
                    templateId = "t1",
                    title = "Silent Library Check",
                    entryType = EntryType.REMINDER,
                    hour = 13,
                    minute = 45,
                    alertMode = AlertMode.VIBRATE_ONLY,
                    vibrationPattern = VibrationPattern.HEARTBEAT,
                    snoozeDurationMin = 5,
                    preNotifyMinutes = 10,
                    priorityTier = PriorityTier.MEDIUM,
                    useGlobalTierDefaults = false,
                    overrides = ItemPriorityOverrides(
                        vibrationPattern = VibrationPattern.HEARTBEAT,
                        snoozeDurationMin = 5
                    )
                )
            )
        ),
        AlarmTemplate(
            id = "t2",
            name = "Workweek",
            scheduleType = ScheduleType.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            isOverlay = true,
            items = listOf(
                TemplateItem(
                    id = "i3",
                    templateId = "t2",
                    title = "Standup",
                    entryType = EntryType.REMINDER,
                    hour = 9,
                    minute = 30,
                    alertMode = AlertMode.VIBRATE_ONLY,
                    priorityTier = PriorityTier.LOW,
                    useGlobalTierDefaults = true
                )
            )
        )
    )

    @Test
    fun `json round trip preserves templates, schedules, and vibrate only modes`() {
        val original = sampleTemplates()
        val exported = TemplateTransferCodec.export(original, TemplateTransferFormat.JSON)
        val parsed = TemplateTransferCodec.parse(exported)

        assertEquals(TemplateTransferFormat.JSON, parsed.format)
        assertEquals(2, parsed.schemaVersion)
        assertEquals(2, parsed.templates.size)

        val first = parsed.templates[0]
        assertEquals("Exam & Study <Day>", first.name)
        assertEquals(ScheduleType.SPECIFIC_DATES, first.scheduleType)
        assertEquals(setOf(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 4)), first.specificDates)
        assertEquals(0xFF9F7BFF, first.accentColorArgb)
        assertEquals(2, first.items.size)
        assertEquals(DismissChallenge.MATH, first.items[0].dismissChallenge)
        assertEquals(AlertMode.VIBRATE_ONLY, first.items[1].alertMode)
        assertEquals(VibrationPattern.HEARTBEAT, first.items[1].vibrationPattern)

        val second = parsed.templates[1]
        assertTrue(second.isOverlay)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), second.daysOfWeek)
    }

    @Test
    fun `xml round trip preserves escaped characters and all fields`() {
        val original = sampleTemplates()
        val exported = TemplateTransferCodec.export(original, TemplateTransferFormat.XML)
        assertTrue(exported.contains("&amp;"))
        assertTrue(exported.contains("&lt;Day&gt;"))

        val parsed = TemplateTransferCodec.parse(exported)
        assertEquals(TemplateTransferFormat.XML, parsed.format)
        assertEquals(2, parsed.schemaVersion)
        assertEquals(2, parsed.templates.size)

        val first = parsed.templates[0]
        assertEquals("Exam & Study <Day>", first.name)
        assertEquals("Focus blocks with vibrate-only nudges & breaks", first.description)
        assertEquals(ScheduleType.SPECIFIC_DATES, first.scheduleType)
        assertEquals(6, first.items[0].hour)
        assertEquals(15, first.items[0].minute)
        assertEquals(AlertMode.VIBRATE_ONLY, first.items[1].alertMode)

        val second = parsed.templates[1]
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), second.daysOfWeek)
        assertTrue(second.isOverlay)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty import fails cleanly`() {
        TemplateTransferCodec.parse("   ")
    }

    @Test
    fun `v2 json and xml round trip preserve all four priority tiers pre-reminders and veryHigh config`() {
        val vhItem = TemplateItem(
            id = "vh_item",
            templateId = "t_vh",
            title = "Heart Meds",
            hour = 8,
            minute = 0,
            priorityTier = PriorityTier.VERY_HIGH,
            useGlobalTierDefaults = false,
            overrides = ItemPriorityOverrides(
                allowSnooze = true,
                preReminders = PreReminderConfig(
                    leadMinutes = listOf(60, 20, 5),
                    enableLiveCountdown = true,
                    liveCountdownLeadMinutes = 45
                ),
                veryHighConfig = VeryHighEscalationConfig(
                    escalationDelaySeconds = 45,
                    rampDurationSeconds = 90,
                    dismissalMode = VeryHighDismissalMode.PATTERN_CHECK,
                    patternNodeCount = 5,
                    safetyNetEnabled = true,
                    safetyNetIntervalMinutes = 3,
                    safetyNetMaxRetriggers = 8
                )
            )
        )
        val tpl = AlarmTemplate(
            id = "t_vh",
            name = "Critical Care",
            scheduleType = ScheduleType.DAILY,
            items = listOf(vhItem)
        )

        for (format in listOf(TemplateTransferFormat.JSON, TemplateTransferFormat.XML)) {
            val encoded = TemplateTransferCodec.export(listOf(tpl), format)
            if (format == TemplateTransferFormat.XML) {
                assertTrue(encoded.contains("<veryHigh "))
                assertTrue(encoded.contains("""preReminderMinutes="60,20,5""""))
            }
            val parsed = TemplateTransferCodec.parse(encoded)
            val importedItem = parsed.templates.single().items.single()

            assertEquals(PriorityTier.VERY_HIGH, importedItem.priorityTier)
            assertFalse(importedItem.useGlobalTierDefaults)
            assertEquals(true, importedItem.overrides?.allowSnooze)
            assertEquals(listOf(60, 20, 5), importedItem.overrides?.preReminders?.leadMinutes)
            assertEquals(true, importedItem.overrides?.preReminders?.enableLiveCountdown)
            assertEquals(45, importedItem.overrides?.preReminders?.liveCountdownLeadMinutes)

            val vh = importedItem.overrides?.veryHighConfig
            assertNotNull(vh)
            assertEquals(45, vh!!.escalationDelaySeconds)
            assertEquals(90, vh.rampDurationSeconds)
            assertEquals(VeryHighDismissalMode.PATTERN_CHECK, vh.dismissalMode)
            assertEquals(5, vh.patternNodeCount)
            assertEquals(3, vh.safetyNetIntervalMinutes)
            assertEquals(8, vh.safetyNetMaxRetriggers)
        }
    }

    @Test
    fun `legacy schema v1 json migrates items deterministically to four-tier priorities`() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-01-01T00:00:00Z",
              "app": "Calarm",
              "templates": [
                {
                  "name": "Legacy Pack",
                  "schedule": { "type": "DAILY", "intervalDays": 1 },
                  "items": [
                    { "title": "Reminder", "entryType": "REMINDER", "time": "09:00", "alertMode": "VIBRATE_ONLY", "preNotifyMinutes": 10 },
                    { "title": "Vibe Alarm", "entryType": "ALARM", "time": "08:00", "alertMode": "VIBRATE_ONLY", "preNotifyMinutes": 15 },
                    { "title": "Full Alarm", "entryType": "ALARM", "time": "07:00", "alertMode": "SOUND_AND_VIBRATE", "preNotifyMinutes": 20 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = TemplateTransferCodec.parse(v1Json)
        assertEquals(1, parsed.schemaVersion)
        assertTrue(parsed.warnings.any { it.contains("legacy schema v1", ignoreCase = true) })

        val items = parsed.templates.single().items
        val reminder = items.first { it.title == "Reminder" }
        val vibeAlarm = items.first { it.title == "Vibe Alarm" }
        val fullAlarm = items.first { it.title == "Full Alarm" }

        assertEquals(PriorityTier.LOW, reminder.priorityTier)
        assertEquals(listOf(10), reminder.overrides?.preReminders?.leadMinutes)
        assertEquals(PriorityTier.MEDIUM, vibeAlarm.priorityTier)
        assertEquals(listOf(15), vibeAlarm.overrides?.preReminders?.leadMinutes)
        assertEquals(PriorityTier.HIGH, fullAlarm.priorityTier)
        assertEquals(listOf(20), fullAlarm.overrides?.preReminders?.leadMinutes)
    }

    @Test
    fun `legacy schema v1 xml migrates cleanly and future v3 emits warning`() {
        val v1Xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <calarmExport schemaVersion="1" exportedAt="2026-01-01T00:00:00Z" app="Calarm">
              <template name="Old XML">
                <schedule type="DAILY" intervalDays="1" />
                <item title="Water" entryType="REMINDER" time="10:00" alertMode="VIBRATE_ONLY" preNotifyMinutes="5" />
                <item title="Wake" entryType="ALARM" time="06:30" alertMode="SOUND_AND_VIBRATE" preNotifyMinutes="0" />
              </template>
            </calarmExport>
        """.trimIndent()

        val parsedV1 = TemplateTransferCodec.parse(v1Xml)
        assertEquals(PriorityTier.LOW, parsedV1.templates.single().items[0].priorityTier)
        val wakeV1 = parsedV1.templates.single().items[1]
        assertEquals(PriorityTier.HIGH, wakeV1.priorityTier)
        assertFalse("v1 HIGH preNotifyMinutes=0 must preserve disabled pre-reminders", wakeV1.useGlobalTierDefaults)
        assertEquals(emptyList<Int>(), wakeV1.overrides?.preReminders?.leadMinutes)
        assertTrue(parsedV1.warnings.any { it.contains("legacy schema v1", ignoreCase = true) })

        val v3Json = """
            {
              "schemaVersion": 3,
              "templates": [
                {
                  "name": "Future Pack",
                  "schedule": { "type": "DAILY" },
                  "items": [
                    { "title": "Future", "time": "07:00", "priorityTier": "VERY_HIGH", "unknownFutureField": 42 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsedV3 = TemplateTransferCodec.parse(v3Json)
        assertEquals(3, parsedV3.schemaVersion)
        assertTrue(parsedV3.warnings.any { it.contains("schema v3", ignoreCase = true) })
        assertEquals(PriorityTier.VERY_HIGH, parsedV3.templates.single().items.single().priorityTier)
    }

    @Test
    fun `json and xml export round trip preserves priorityDefaults including veryHigh config`() {
        val base = PrioritySettings()
        val customDefaults = base.copy(
            low = base.low.copy(preReminders = PreReminderConfig(leadMinutes = listOf(10))),
            medium = base.medium.copy(
                snoozeDurationMin = 15,
                maxSnoozeCount = 2,
                vibrationPattern = VibrationPattern.HEARTBEAT
            ),
            high = base.high.copy(
                alertMode = AlertMode.SOUND_ONLY,
                allowSnooze = false,
                snoozeDurationMin = 20,
                maxSnoozeCount = 5,
                highDismissChallenge = DismissChallenge.MATH,
                preReminders = PreReminderConfig(leadMinutes = emptyList(), enableLiveCountdown = true, liveCountdownLeadMinutes = 90)
            ),
            veryHigh = base.veryHigh.copy(
                allowSnooze = true,
                snoozeDurationMin = 5,
                veryHighConfig = VeryHighEscalationConfig(
                    escalationDelaySeconds = 45,
                    rampDurationSeconds = 90,
                    dismissalMode = VeryHighDismissalMode.PATTERN_CHECK,
                    patternNodeCount = 6,
                    confirmationPhrase = "AWAKE",
                    safetyNetEnabled = true,
                    safetyNetIntervalMinutes = 3,
                    safetyNetMaxRetriggers = 8
                )
            )
        )

        for (format in listOf(TemplateTransferFormat.JSON, TemplateTransferFormat.XML)) {
            val encoded = TemplateTransferCodec.export(sampleTemplates(), format, customDefaults)
            if (format == TemplateTransferFormat.XML) {
                assertTrue(encoded.contains("<priorityDefaults>"))
                assertTrue(encoded.contains("""tier="VERY_HIGH""""))
            }
            val parsed = TemplateTransferCodec.parse(encoded)
            val defaults = parsed.priorityDefaults
            assertNotNull("Expected priorityDefaults for $format", defaults)
            assertEquals(listOf(10), defaults!!.low.preReminders.leadMinutes)
            assertEquals(15, defaults.medium.snoozeDurationMin)
            assertEquals(2, defaults.medium.maxSnoozeCount)
            assertEquals(VibrationPattern.HEARTBEAT, defaults.medium.vibrationPattern)
            assertEquals(AlertMode.SOUND_ONLY, defaults.high.alertMode)
            assertFalse(defaults.high.allowSnooze)
            assertEquals(20, defaults.high.snoozeDurationMin)
            assertEquals(5, defaults.high.maxSnoozeCount)
            assertEquals(DismissChallenge.MATH, defaults.high.highDismissChallenge)
            assertEquals(emptyList<Int>(), defaults.high.preReminders.leadMinutes)
            assertTrue(defaults.high.preReminders.enableLiveCountdown)
            assertEquals(90, defaults.high.preReminders.liveCountdownLeadMinutes)
            assertTrue(defaults.veryHigh.allowSnooze)
            assertEquals(VeryHighDismissalMode.PATTERN_CHECK, defaults.veryHigh.veryHighConfig.dismissalMode)
            assertEquals(6, defaults.veryHigh.veryHighConfig.patternNodeCount)
            assertEquals("AWAKE", defaults.veryHigh.veryHighConfig.confirmationPhrase)
            assertEquals(3, defaults.veryHigh.veryHighConfig.safetyNetIntervalMinutes)
            assertEquals(8, defaults.veryHigh.veryHighConfig.safetyNetMaxRetriggers)
        }
    }

    @Test
    fun `json and xml round trip preserve variable vibration intensity tempo and custom tap rhythms`() {
        val customTap = VariableVibrationProfile.fromTapTimestamps(
            tapTimestampsMs = listOf(100L, 260L, 520L),
            pulseDurationMs = 65L,
            intensityScale = 0.55f,
            tempoScale = 1.25f,
            sharpness = 0.80f,
            precisionMode = HapticPrecisionMode.ENVELOPE
        )
        val item = TemplateItem(
            id = "vib_item",
            templateId = "t_vib",
            title = "Pocket Cue",
            hour = 14,
            minute = 30,
            priorityTier = PriorityTier.LOW,
            useGlobalTierDefaults = false,
            vibrationPattern = VibrationPattern.TRIPLE_TICK,
            overrides = ItemPriorityOverrides(
                vibrationPattern = VibrationPattern.TRIPLE_TICK,
                vibrationProfile = customTap
            )
        )
        val tpl = AlarmTemplate(
            id = "t_vib",
            name = "Tactile Cues",
            scheduleType = ScheduleType.DAILY,
            items = listOf(item)
        )
        val base = PrioritySettings()
        val defaultsWithProfile = base.copy(
            low = base.low.copy(
                vibrationPattern = VibrationPattern.BREATHING,
                vibrationProfile = VariableVibrationProfile(
                    intensityScale = 0.45f,
                    tempoScale = 0.85f,
                    sharpness = 0.25f,
                    precisionMode = HapticPrecisionMode.PRIMITIVES
                )
            )
        )

        for (format in listOf(TemplateTransferFormat.JSON, TemplateTransferFormat.XML)) {
            val encoded = TemplateTransferCodec.export(listOf(tpl), format, defaultsWithProfile)
            if (format == TemplateTransferFormat.XML) {
                assertTrue(encoded.contains("""vibrationIntensity="0.55""""))
                assertTrue(encoded.contains("""vibrationTempo="1.25""""))
                assertTrue(encoded.contains("""vibrationSharpness="0.8""""))
                assertTrue(encoded.contains("""vibrationPrecisionMode="ENVELOPE""""))
                assertTrue(encoded.contains("customVibrationTimings="))
            }
            val parsed = TemplateTransferCodec.parse(encoded)
            val importedItem = parsed.templates.single().items.single()
            assertFalse(importedItem.useGlobalTierDefaults)
            assertEquals(VibrationPattern.TRIPLE_TICK, importedItem.vibrationPattern)

            val importedProfile = importedItem.overrides?.vibrationProfile
            assertNotNull("Expected vibrationProfile for $format", importedProfile)
            assertEquals(0.55f, importedProfile!!.intensityScale, 0.001f)
            assertEquals(1.25f, importedProfile.tempoScale, 0.001f)
            assertEquals(0.80f, importedProfile.sharpness, 0.001f)
            assertEquals(HapticPrecisionMode.ENVELOPE, importedProfile.precisionMode)
            assertEquals(customTap.customTimingsMs, importedProfile.customTimingsMs)
            assertEquals(customTap.customAmplitudes, importedProfile.customAmplitudes)

            val importedLowDefault = parsed.priorityDefaults?.low
            assertNotNull(importedLowDefault)
            assertEquals(VibrationPattern.BREATHING, importedLowDefault!!.vibrationPattern)
            assertEquals(0.45f, importedLowDefault.vibrationProfile.intensityScale, 0.001f)
            assertEquals(0.85f, importedLowDefault.vibrationProfile.tempoScale, 0.001f)
            assertEquals(0.25f, importedLowDefault.vibrationProfile.sharpness, 0.001f)
            assertEquals(HapticPrecisionMode.PRIMITIVES, importedLowDefault.vibrationProfile.precisionMode)
        }
    }

    @Test
    fun `ai response with prose and markdown json code fence parses cleanly`() {
        val rawJson = TemplateTransferCodec.export(sampleTemplates(), TemplateTransferFormat.JSON)
        val aiOutput = """
            Sure! Here is your Calarm template pack:

            ```json
            $rawJson
            ```

            Let me know if you want to tweak any times!
        """.trimIndent()

        val parsed = TemplateTransferCodec.parse(aiOutput)
        assertEquals(TemplateTransferFormat.JSON, parsed.format)
        assertEquals(2, parsed.templates.size)
        assertEquals("Exam & Study <Day>", parsed.templates[0].name)
    }

    @Test
    fun `ai response with prose and markdown xml code fence parses cleanly`() {
        val rawXml = TemplateTransferCodec.export(sampleTemplates(), TemplateTransferFormat.XML)
        val aiOutput = """
            Here is the XML template you asked for:

            ```xml
            $rawXml
            ```

            Just paste this into Calarm!
        """.trimIndent()

        val parsed = TemplateTransferCodec.parse(aiOutput)
        assertEquals(TemplateTransferFormat.XML, parsed.format)
        assertEquals(2, parsed.templates.size)
        assertEquals("Workweek", parsed.templates[1].name)
    }

    @Test
    fun `ai response with single json template object or bare array parses cleanly`() {
        val singleTemplateJson = """
            {
              "name": "Morning Sprint",
              "icon": "fitness",
              "schedule": { "type": "DAILY", "intervalDays": 1 },
              "items": [
                {
                  "title": "Run",
                  "entryType": "ALARM",
                  "time": "06:00",
                  "priorityTier": "HIGH",
                  "alertMode": "SOUND_AND_VIBRATE"
                }
              ]
            }
        """.trimIndent()

        val parsedSingle = TemplateTransferCodec.parse(singleTemplateJson)
        assertEquals(TemplateTransferFormat.JSON, parsedSingle.format)
        assertEquals(1, parsedSingle.templates.size)
        assertEquals("Morning Sprint", parsedSingle.templates[0].name)
        assertEquals(PriorityTier.HIGH, parsedSingle.templates[0].items[0].priorityTier)

        val arrayJson = """
            [
              {
                "name": "Hydrate",
                "isOverlay": true,
                "schedule": { "type": "DAILY", "intervalDays": 1 },
                "items": [
                  {
                    "title": "Water",
                    "entryType": "REMINDER",
                    "time": "10:00",
                    "priorityTier": "LOW",
                    "alertMode": "VIBRATE_ONLY"
                  }
                ]
              }
            ]
        """.trimIndent()

        val parsedArray = TemplateTransferCodec.parse(arrayJson)
        assertEquals(1, parsedArray.templates.size)
        assertTrue(parsedArray.templates[0].isOverlay)
        assertEquals(PriorityTier.LOW, parsedArray.templates[0].items[0].priorityTier)
    }

    @Test
    fun `ai response with bare xml template element without calarmExport wrapper parses cleanly`() {
        val bareXml = """
            Here you go:
            <template name="Night Shift" icon="moon" accentColor="#8B6EFF">
              <schedule type="WEEKLY" daysOfWeek="MON,TUE,WED" />
              <item title="Prep" entryType="REMINDER" time="20:15" priorityTier="MEDIUM" alertMode="VIBRATE_ONLY" />
            </template>
            Hope that helps!
        """.trimIndent()

        val parsed = TemplateTransferCodec.parse(bareXml)
        assertEquals(TemplateTransferFormat.XML, parsed.format)
        assertEquals(1, parsed.templates.size)
        assertEquals("Night Shift", parsed.templates[0].name)
        assertEquals(20, parsed.templates[0].items[0].hour)
        assertEquals(15, parsed.templates[0].items[0].minute)
        assertEquals(PriorityTier.MEDIUM, parsed.templates[0].items[0].priorityTier)
    }

    @Test
    fun `export resolves current PrioritySettings instead of stale legacy item fields`() {
        val staleItem = TemplateItem(
            id = "stale_1",
            templateId = "t_stale",
            title = "Morning Alarm",
            hour = 7,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            useGlobalTierDefaults = true,
            vibrationPattern = VibrationPattern.BREATHING,
            snoozeDurationMin = 5,
            dismissChallenge = DismissChallenge.NONE
        )
        val template = AlarmTemplate(
            id = "t_stale",
            name = "Stale Legacy",
            scheduleType = ScheduleType.DAILY,
            items = listOf(staleItem)
        )
        val updatedSettings = PrioritySettings().let { base ->
            base.copy(
                high = base.high.copy(
                    vibrationPattern = VibrationPattern.HEARTBEAT,
                    snoozeDurationMin = 15,
                    highDismissChallenge = DismissChallenge.MATH
                )
            )
        }

        val exportedJson = TemplateTransferCodec.export(
            templates = listOf(template),
            format = TemplateTransferFormat.JSON,
            priorityDefaults = updatedSettings,
            resolvedPrioritySettings = updatedSettings
        )
        val parsed = TemplateTransferCodec.parse(exportedJson)
        val importedItem = parsed.templates.single().items.single()

        assertTrue(importedItem.useGlobalTierDefaults)
        assertEquals(VibrationPattern.HEARTBEAT, importedItem.vibrationPattern)
        assertEquals(15, importedItem.snoozeDurationMin)
        assertEquals(DismissChallenge.MATH, importedItem.dismissChallenge)
    }
}
