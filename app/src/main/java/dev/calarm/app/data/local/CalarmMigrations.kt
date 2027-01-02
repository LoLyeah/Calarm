package dev.calarm.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PrioritySettingsCodec
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import kotlinx.serialization.json.Json

data class LegacyV1ItemRow(
    val id: String,
    val entryType: String,
    val alertMode: String,
    val vibrationPattern: String,
    val crescendoEnabled: Boolean,
    val snoozeDurationMin: Int,
    val maxSnoozeCount: Int,
    val dismissChallenge: String,
    val preNotifyMinutes: Int,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null
)

data class MigratedV2ItemFields(
    val priorityTier: PriorityTier,
    val useGlobalTierDefaults: Boolean,
    val overridesJson: String?,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null
)

object LegacyItemMigrationMapper {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun mapV1Row(
        row: LegacyV1ItemRow,
        defaults: PrioritySettings = PrioritySettings()
    ): MigratedV2ItemFields {
        val entryType = runCatching { EntryType.valueOf(row.entryType) }.getOrDefault(EntryType.ALARM)
        val alertMode = runCatching { AlertMode.valueOf(row.alertMode) }.getOrDefault(AlertMode.SOUND_AND_VIBRATE)
        val vibrationPattern = runCatching { VibrationPattern.valueOf(row.vibrationPattern) }
            .getOrDefault(VibrationPattern.ESCALATING)
        val dismissChallenge = runCatching { DismissChallenge.valueOf(row.dismissChallenge) }
            .getOrDefault(DismissChallenge.SLIDE)

        val tier = EffectiveAlertPolicyResolver.inferTierFromLegacy(entryType, alertMode)
        val profile = defaults.profileFor(tier)

        val legacyLeadMinutes = if (row.preNotifyMinutes > 0) {
            listOf(row.preNotifyMinutes.coerceIn(1, 1440))
        } else {
            emptyList()
        }

        val customPreReminders = if (legacyLeadMinutes != profile.preReminders.leadMinutes) {
            PreReminderConfig(
                leadMinutes = legacyLeadMinutes,
                enableLiveCountdown = false
            )
        } else {
            null
        }

        val customAlertMode = if (tier == PriorityTier.HIGH && alertMode != profile.alertMode) alertMode else null
        val customVibration = if (vibrationPattern != profile.vibrationPattern) vibrationPattern else null
        val customCrescendo = if (tier == PriorityTier.HIGH && row.crescendoEnabled != profile.crescendoEnabled) {
            row.crescendoEnabled
        } else {
            null
        }
        val customSnooze = if (row.snoozeDurationMin != profile.snoozeDurationMin) {
            row.snoozeDurationMin.coerceIn(1, 60)
        } else {
            null
        }
        val customMaxSnooze = if (row.maxSnoozeCount != profile.maxSnoozeCount) {
            row.maxSnoozeCount.coerceIn(0, 10)
        } else {
            null
        }
        val customChallenge = if (tier == PriorityTier.HIGH && dismissChallenge != profile.highDismissChallenge) {
            dismissChallenge
        } else {
            null
        }
        val playsAudio = tier == PriorityTier.HIGH && alertMode != AlertMode.VIBRATE_ONLY
        val rawRingtoneUri = row.ringtoneUri?.trim()?.takeIf { it.isNotBlank() }
        val customRingtoneUri = if (playsAudio && rawRingtoneUri != null && rawRingtoneUri != profile.ringtoneUri) {
            rawRingtoneUri
        } else {
            null
        }
        val customRingtoneTitle = if (customRingtoneUri != null) {
            row.ringtoneTitle?.trim()?.takeIf { it.isNotBlank() }
        } else {
            null
        }

        val hasAnyOverride = customPreReminders != null ||
            customAlertMode != null ||
            customVibration != null ||
            customRingtoneUri != null ||
            customCrescendo != null ||
            customSnooze != null ||
            customMaxSnooze != null ||
            customChallenge != null

        val overridesJson = if (hasAnyOverride) {
            val overrides = ItemPriorityOverrides(
                preReminders = customPreReminders,
                alertMode = customAlertMode,
                vibrationPattern = customVibration,
                ringtoneUri = customRingtoneUri,
                ringtoneTitle = customRingtoneTitle,
                crescendoEnabled = customCrescendo,
                snoozeDurationMin = customSnooze,
                maxSnoozeCount = customMaxSnooze,
                highDismissChallenge = customChallenge
            )
            json.encodeToString(ItemPriorityOverrides.serializer(), overrides)
        } else {
            null
        }

        return MigratedV2ItemFields(
            priorityTier = tier,
            useGlobalTierDefaults = !hasAnyOverride,
            overridesJson = overridesJson,
            ringtoneUri = if (hasAnyOverride) customRingtoneUri else null,
            ringtoneTitle = if (hasAnyOverride) customRingtoneTitle else null
        )
    }
}

object CalarmMigrations {

    const val SQL_CREATE_ACTIVE_SAFETY_NETS = """
        CREATE TABLE IF NOT EXISTS `active_safety_nets` (
            `instanceKey` TEXT NOT NULL,
            `templateItemId` TEXT NOT NULL,
            `scheduledDateIso` TEXT NOT NULL,
            `phase` TEXT NOT NULL,
            `attemptCount` INTEGER NOT NULL,
            `nextRetriggerEpochMs` INTEGER,
            `lastTriggeredEpochMs` INTEGER NOT NULL,
            `acknowledgedAtEpochMs` INTEGER,
            `confirmationAction` TEXT,
            `payloadSnapshotJson` TEXT NOT NULL,
            PRIMARY KEY(`instanceKey`),
            FOREIGN KEY(`templateItemId`) REFERENCES `template_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
    """

    const val SQL_CREATE_SAFETY_NET_INDEX_ITEM =
        "CREATE INDEX IF NOT EXISTS `index_active_safety_nets_templateItemId` ON `active_safety_nets` (`templateItemId`)"

    const val SQL_CREATE_SAFETY_NET_INDEX_NEXT =
        "CREATE INDEX IF NOT EXISTS `index_active_safety_nets_nextRetriggerEpochMs` ON `active_safety_nets` (`nextRetriggerEpochMs`)"

    const val SQL_CREATE_SCHEDULED_TRIGGERS = """
        CREATE TABLE IF NOT EXISTS `scheduled_triggers` (
            `triggerId` TEXT NOT NULL,
            `requestCode` INTEGER NOT NULL,
            `instanceKey` TEXT NOT NULL,
            `triggerKind` TEXT NOT NULL,
            `slotIndex` INTEGER NOT NULL,
            `triggerEpochMs` INTEGER NOT NULL,
            `priorityTier` TEXT NOT NULL,
            `action` TEXT NOT NULL,
            PRIMARY KEY(`triggerId`)
        )
    """

    const val SQL_CREATE_SCHEDULED_TRIGGER_INDEX_CODE =
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_scheduled_triggers_requestCode` ON `scheduled_triggers` (`requestCode`)"

    const val SQL_CREATE_SCHEDULED_TRIGGER_INDEX_INSTANCE =
        "CREATE INDEX IF NOT EXISTS `index_scheduled_triggers_instanceKey` ON `scheduled_triggers` (`instanceKey`)"

    const val SQL_CREATE_PRIORITY_PROFILES = """
        CREATE TABLE IF NOT EXISTS `priority_profiles` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `baseTier` TEXT NOT NULL,
            `isBuiltIn` INTEGER NOT NULL,
            `sortOrder` INTEGER NOT NULL,
            `accentColorArgb` INTEGER NOT NULL,
            `configJson` TEXT NOT NULL,
            `createdAtEpochMs` INTEGER NOT NULL,
            `updatedAtEpochMs` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
        )
    """

    const val SQL_CREATE_PRIORITY_PROFILES_INDEX_SORT =
        "CREATE INDEX IF NOT EXISTS `index_priority_profiles_sortOrder` ON `priority_profiles` (`sortOrder`)"

    const val SQL_CREATE_PRIORITY_PROFILES_INDEX_TIER =
        "CREATE INDEX IF NOT EXISTS `index_priority_profiles_baseTier` ON `priority_profiles` (`baseTier`)"

    const val SQL_ALTER_TEMPLATE_ITEMS_ADD_PROFILE_ID =
        "ALTER TABLE `template_items` ADD COLUMN `priorityProfileId` TEXT"

    const val SQL_CREATE_TEMPLATE_ITEMS_INDEX_PROFILE_ID =
        "CREATE INDEX IF NOT EXISTS `index_template_items_priorityProfileId` ON `template_items` (`priorityProfileId`)"

    fun seedBuiltInPriorityProfiles(
        db: SupportSQLiteDatabase,
        settings: PrioritySettings = PrioritySettings(),
        timestampEpochMs: Long = 0L
    ) {
        for (profile in PriorityProfile.builtInDefaults(settings, timestampEpochMs)) {
            db.execSQL(
                """
                INSERT OR IGNORE INTO `priority_profiles` (
                    `id`, `name`, `baseTier`, `isBuiltIn`, `sortOrder`,
                    `accentColorArgb`, `configJson`, `createdAtEpochMs`, `updatedAtEpochMs`
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf<Any?>(
                    profile.id,
                    profile.name,
                    profile.baseTier.name,
                    if (profile.isBuiltIn) 1 else 0,
                    profile.sortOrder,
                    profile.accentColorArgb,
                    PrioritySettingsCodec.encodeTierProfile(profile.config),
                    profile.createdAtEpochMs,
                    profile.updatedAtEpochMs
                )
            )
        }
    }

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `template_items` ADD COLUMN `priorityTier` TEXT NOT NULL DEFAULT 'HIGH'")
            db.execSQL("ALTER TABLE `template_items` ADD COLUMN `useGlobalTierDefaults` INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE `template_items` ADD COLUMN `overridesJson` TEXT")

            val rowsToUpdate = mutableListOf<Pair<String, MigratedV2ItemFields>>()
            db.query(
                """
                SELECT id, entryType, alertMode, vibrationPattern, crescendoEnabled,
                       snoozeDurationMin, maxSnoozeCount, dismissChallenge, preNotifyMinutes,
                       ringtoneUri, ringtoneTitle
                FROM template_items
                """.trimIndent()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val row = LegacyV1ItemRow(
                        id = cursor.getString(0),
                        entryType = cursor.getString(1),
                        alertMode = cursor.getString(2),
                        vibrationPattern = cursor.getString(3),
                        crescendoEnabled = cursor.getInt(4) != 0,
                        snoozeDurationMin = cursor.getInt(5),
                        maxSnoozeCount = cursor.getInt(6),
                        dismissChallenge = cursor.getString(7),
                        preNotifyMinutes = cursor.getInt(8),
                        ringtoneUri = if (cursor.isNull(9)) null else cursor.getString(9),
                        ringtoneTitle = if (cursor.isNull(10)) null else cursor.getString(10)
                    )
                    rowsToUpdate += row.id to LegacyItemMigrationMapper.mapV1Row(row)
                }
            }

            for ((id, migrated) in rowsToUpdate) {
                db.execSQL(
                    """
                    UPDATE `template_items`
                    SET `priorityTier` = ?, `useGlobalTierDefaults` = ?, `overridesJson` = ?,
                        `ringtoneUri` = ?, `ringtoneTitle` = ?
                    WHERE `id` = ?
                    """.trimIndent(),
                    arrayOf<Any?>(
                        migrated.priorityTier.name,
                        if (migrated.useGlobalTierDefaults) 1 else 0,
                        migrated.overridesJson,
                        migrated.ringtoneUri,
                        migrated.ringtoneTitle,
                        id
                    )
                )
            }

            db.execSQL(SQL_CREATE_ACTIVE_SAFETY_NETS)
            db.execSQL(SQL_CREATE_SAFETY_NET_INDEX_ITEM)
            db.execSQL(SQL_CREATE_SAFETY_NET_INDEX_NEXT)
            db.execSQL(SQL_CREATE_SCHEDULED_TRIGGERS)
            db.execSQL(SQL_CREATE_SCHEDULED_TRIGGER_INDEX_CODE)
            db.execSQL(SQL_CREATE_SCHEDULED_TRIGGER_INDEX_INSTANCE)
        }
    }

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(SQL_CREATE_PRIORITY_PROFILES)
            db.execSQL(SQL_CREATE_PRIORITY_PROFILES_INDEX_SORT)
            db.execSQL(SQL_CREATE_PRIORITY_PROFILES_INDEX_TIER)
            db.execSQL(SQL_ALTER_TEMPLATE_ITEMS_ADD_PROFILE_ID)
            db.execSQL(SQL_CREATE_TEMPLATE_ITEMS_INDEX_PROFILE_ID)
            seedBuiltInPriorityProfiles(db)
        }
    }
}
