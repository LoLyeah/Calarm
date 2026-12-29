package dev.calarm.app.data.local

import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.VibrationPattern
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalarmMigrationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `v1 reminder row migrates to LOW and preserves non-zero preNotifyMinutes`() {
        val migrated = LegacyItemMigrationMapper.mapV1Row(
            LegacyV1ItemRow(
                id = "r1",
                entryType = "REMINDER",
                alertMode = "VIBRATE_ONLY",
                vibrationPattern = "PULSE",
                crescendoEnabled = false,
                snoozeDurationMin = 10,
                maxSnoozeCount = 3,
                dismissChallenge = "NONE",
                preNotifyMinutes = 15
            )
        )
        assertEquals(PriorityTier.LOW, migrated.priorityTier)
        assertFalse(migrated.useGlobalTierDefaults)
        assertNotNull(migrated.overridesJson)
        val decoded = json.decodeFromString(ItemPriorityOverrides.serializer(), migrated.overridesJson!!)
        assertEquals(listOf(15), decoded.preReminders?.leadMinutes)
    }

    @Test
    fun `v1 vibrate-only alarm row migrates to MEDIUM without surprise Very High lockout`() {
        val migrated = LegacyItemMigrationMapper.mapV1Row(
            LegacyV1ItemRow(
                id = "m1",
                entryType = "ALARM",
                alertMode = "VIBRATE_ONLY",
                vibrationPattern = "STEADY",
                crescendoEnabled = false,
                snoozeDurationMin = 10,
                maxSnoozeCount = 3,
                dismissChallenge = "NONE",
                preNotifyMinutes = 10
            )
        )
        assertEquals(PriorityTier.MEDIUM, migrated.priorityTier)
        assertFalse(migrated.useGlobalTierDefaults)
        assertNotNull(migrated.overridesJson)
        val decoded = json.decodeFromString(ItemPriorityOverrides.serializer(), migrated.overridesJson!!)
        assertEquals(VibrationPattern.STEADY, decoded.vibrationPattern)
        assertNull(decoded.veryHighConfig)

        val defaultMatching = LegacyItemMigrationMapper.mapV1Row(
            LegacyV1ItemRow(
                id = "m2",
                entryType = "ALARM",
                alertMode = "VIBRATE_ONLY",
                vibrationPattern = "DOT_DASH",
                crescendoEnabled = false,
                snoozeDurationMin = 10,
                maxSnoozeCount = 3,
                dismissChallenge = "NONE",
                preNotifyMinutes = 10
            )
        )
        assertEquals(PriorityTier.MEDIUM, defaultMatching.priorityTier)
        assertTrue(defaultMatching.useGlobalTierDefaults)
        assertNull(defaultMatching.overridesJson)
    }

    @Test
    fun `v1 full alarm row migrates to HIGH and preserves custom math dismiss challenge`() {
        val migrated = LegacyItemMigrationMapper.mapV1Row(
            LegacyV1ItemRow(
                id = "h1",
                entryType = "ALARM",
                alertMode = "SOUND_AND_VIBRATE",
                vibrationPattern = "ESCALATING",
                crescendoEnabled = true,
                snoozeDurationMin = 10,
                maxSnoozeCount = 3,
                dismissChallenge = "MATH",
                preNotifyMinutes = 15
            )
        )
        assertEquals(PriorityTier.HIGH, migrated.priorityTier)
        assertFalse(migrated.useGlobalTierDefaults)
        val decoded = json.decodeFromString(ItemPriorityOverrides.serializer(), migrated.overridesJson!!)
        assertEquals("MATH", decoded.highDismissChallenge?.name)
        assertEquals(listOf(15), decoded.preReminders?.leadMinutes)
    }

    @Test
    fun `migration SQL defines required tables foreign keys and unique indices`() {
        assertTrue(CalarmMigrations.SQL_CREATE_ACTIVE_SAFETY_NETS.contains("FOREIGN KEY(`templateItemId`)"))
        assertTrue(CalarmMigrations.SQL_CREATE_ACTIVE_SAFETY_NETS.contains("ON DELETE CASCADE"))
        assertTrue(CalarmMigrations.SQL_CREATE_SCHEDULED_TRIGGERS.contains("PRIMARY KEY(`triggerId`)"))
        assertTrue(CalarmMigrations.SQL_CREATE_SCHEDULED_TRIGGER_INDEX_CODE.contains("UNIQUE INDEX"))
    }
}
