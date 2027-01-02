package dev.calarm.app.data.local

import android.content.ContentResolver
import android.content.ContentValues
import android.database.CharArrayBuffer
import android.database.ContentObserver
import android.database.Cursor
import android.database.DataSetObserver
import android.database.sqlite.SQLiteTransactionListener
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteQuery
import androidx.sqlite.db.SupportSQLiteStatement
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.VibrationPattern
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.util.Locale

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
    fun `v1 full alarm row migrates to HIGH and preserves custom math dismiss challenge and ringtone`() {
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
                preNotifyMinutes = 15,
                ringtoneUri = "content://media/internal/audio/media/42",
                ringtoneTitle = "Argon"
            )
        )
        assertEquals(PriorityTier.HIGH, migrated.priorityTier)
        assertFalse(migrated.useGlobalTierDefaults)
        val decoded = json.decodeFromString(ItemPriorityOverrides.serializer(), migrated.overridesJson!!)
        assertEquals("MATH", decoded.highDismissChallenge?.name)
        assertEquals(listOf(15), decoded.preReminders?.leadMinutes)
        assertEquals("content://media/internal/audio/media/42", decoded.ringtoneUri)
        assertEquals("Argon", decoded.ringtoneTitle)
    }

    @Test
    fun `real sqlite migration v1 to v2 to v3 preserves all rows foreign keys schema and seeds built-in profiles`() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            val db = JdbcSupportSQLiteDatabase(conn)
            db.execSQL("PRAGMA foreign_keys = ON")

            createV1Schema(db)
            seedV1SampleData(db)

            CalarmMigrations.MIGRATION_1_2.migrate(db)
            assertNoForeignKeyViolations(db)

            CalarmMigrations.MIGRATION_2_3.migrate(db)
            assertNoForeignKeyViolations(db)

            val profileIds = mutableListOf<String>()
            db.query("SELECT id FROM priority_profiles ORDER BY sortOrder ASC").use { cursor ->
                while (cursor.moveToNext()) {
                    profileIds += cursor.getString(0)
                }
            }
            assertEquals(
                listOf(
                    PriorityProfile.BUILT_IN_LOW_ID,
                    PriorityProfile.BUILT_IN_MEDIUM_ID,
                    PriorityProfile.BUILT_IN_HIGH_ID,
                    PriorityProfile.BUILT_IN_VERY_HIGH_ID
                ),
                profileIds
            )

            assertMatchesExportedV3Schema(db)

            val itemRows = mutableMapOf<String, MigratedRowSnapshot>()
            db.query(
                """
                SELECT id, priorityTier, useGlobalTierDefaults, overridesJson, ringtoneUri, ringtoneTitle, priorityProfileId
                FROM template_items
                """.trimIndent()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    itemRows[cursor.getString(0)] = MigratedRowSnapshot(
                        tier = cursor.getString(1),
                        useGlobal = cursor.getInt(2) != 0,
                        overridesJson = if (cursor.isNull(3)) null else cursor.getString(3),
                        ringtoneUri = if (cursor.isNull(4)) null else cursor.getString(4),
                        ringtoneTitle = if (cursor.isNull(5)) null else cursor.getString(5),
                        priorityProfileId = if (cursor.isNull(6)) null else cursor.getString(6)
                    )
                }
            }

            assertEquals(4, itemRows.size)

            val reminder = itemRows.getValue("v1_rem")
            assertEquals("LOW", reminder.tier)
            assertFalse(reminder.useGlobal)
            assertNull(reminder.priorityProfileId)

            val vibrateOnly = itemRows.getValue("v1_vibe")
            assertEquals("MEDIUM", vibrateOnly.tier)
            assertTrue(vibrateOnly.useGlobal)
            assertNull(vibrateOnly.ringtoneUri)
            assertNull(vibrateOnly.priorityProfileId)

            val customRingtone = itemRows.getValue("v1_ring")
            assertEquals("HIGH", customRingtone.tier)
            assertFalse(customRingtone.useGlobal)
            assertEquals("content://media/internal/audio/media/99", customRingtone.ringtoneUri)
            assertEquals("Sunrise", customRingtone.ringtoneTitle)
            val customRingOverrides = json.decodeFromString(ItemPriorityOverrides.serializer(), customRingtone.overridesJson!!)
            assertEquals("content://media/internal/audio/media/99", customRingOverrides.ringtoneUri)

            val mathAlarm = itemRows.getValue("v1_math")
            assertEquals("HIGH", mathAlarm.tier)
            assertFalse(mathAlarm.useGlobal)
            val mathOverrides = json.decodeFromString(ItemPriorityOverrides.serializer(), mathAlarm.overridesJson!!)
            assertEquals("MATH", mathOverrides.highDismissChallenge?.name)

            var overrideCount = 0
            db.query("SELECT COUNT(*) FROM instance_overrides").use { cursor ->
                if (cursor.moveToNext()) overrideCount = cursor.getInt(0)
            }
            assertEquals(1, overrideCount)

            var dateCount = 0
            db.query("SELECT COUNT(*) FROM template_specific_dates").use { cursor ->
                if (cursor.moveToNext()) dateCount = cursor.getInt(0)
            }
            assertEquals(1, dateCount)
        }
    }

    private fun assertMatchesExportedV3Schema(db: SupportSQLiteDatabase) {
        val candidates = listOf(
            File("schemas/dev.calarm.app.data.local.CalarmDatabase/3.json"),
            File("app/schemas/dev.calarm.app.data.local.CalarmDatabase/3.json")
        )
        val schemaFile = candidates.firstOrNull { it.isFile }
        assertNotNull("Expected Room v3 exported schema file 3.json", schemaFile)

        val root = json.parseToJsonElement(schemaFile!!.readText()).jsonObject
        val entities = root["database"]!!.jsonObject["entities"]!!.jsonArray
        for (entityEl in entities) {
            val entityObj = entityEl as JsonObject
            val tableName = entityObj["tableName"]!!.jsonPrimitive.content
            val expectedColumns = entityObj["fields"]!!.jsonArray.map {
                it.jsonObject["columnName"]!!.jsonPrimitive.content
            }.toSet()
            val actualColumns = tableColumnNames(db, tableName)
            assertEquals("Columns mismatch for table $tableName", expectedColumns, actualColumns)

            val expectedIndices = (entityObj["indices"] as? JsonArray)?.map {
                it.jsonObject["name"]!!.jsonPrimitive.content
            }.orEmpty().toSet()
            val actualIndices = tableIndexNames(db, tableName)
            for (expectedIdx in expectedIndices) {
                assertTrue(
                    "Missing index $expectedIdx on table $tableName (actual: $actualIndices)",
                    expectedIdx in actualIndices
                )
            }
        }
    }

    private data class MigratedRowSnapshot(
        val tier: String,
        val useGlobal: Boolean,
        val overridesJson: String?,
        val ringtoneUri: String?,
        val ringtoneTitle: String?,
        val priorityProfileId: String?
    )

    private fun createV1Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE `alarm_templates` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `iconName` TEXT NOT NULL,
                `accentColorArgb` INTEGER NOT NULL,
                `isEnabled` INTEGER NOT NULL,
                `scheduleType` TEXT NOT NULL,
                `daysOfWeekBitmask` INTEGER NOT NULL,
                `intervalDays` INTEGER NOT NULL,
                `anchorDateIso` TEXT NOT NULL,
                `isOverlay` INTEGER NOT NULL,
                `priority` INTEGER NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE `template_items` (
                `id` TEXT NOT NULL,
                `templateId` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `entryType` TEXT NOT NULL,
                `hour` INTEGER NOT NULL,
                `minute` INTEGER NOT NULL,
                `isEnabled` INTEGER NOT NULL,
                `alertMode` TEXT NOT NULL,
                `vibrationPattern` TEXT NOT NULL,
                `ringtoneUri` TEXT,
                `ringtoneTitle` TEXT,
                `crescendoEnabled` INTEGER NOT NULL,
                `snoozeDurationMin` INTEGER NOT NULL,
                `maxSnoozeCount` INTEGER NOT NULL,
                `dismissChallenge` TEXT NOT NULL,
                `preNotifyMinutes` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`templateId`) REFERENCES `alarm_templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX `index_template_items_templateId` ON `template_items` (`templateId`)")
        db.execSQL(
            """
            CREATE TABLE `template_specific_dates` (
                `templateId` TEXT NOT NULL,
                `localDateIso` TEXT NOT NULL,
                PRIMARY KEY(`templateId`, `localDateIso`),
                FOREIGN KEY(`templateId`) REFERENCES `alarm_templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX `index_template_specific_dates_templateId` ON `template_specific_dates` (`templateId`)")
        db.execSQL(
            """
            CREATE TABLE `instance_overrides` (
                `id` TEXT NOT NULL,
                `templateItemId` TEXT NOT NULL,
                `targetDateIso` TEXT NOT NULL,
                `overrideType` TEXT NOT NULL,
                `adjustedTriggerEpochMs` INTEGER,
                `delayMinutes` INTEGER NOT NULL,
                `snoozeCountUsed` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`templateItemId`) REFERENCES `template_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX `index_instance_overrides_templateItemId` ON `instance_overrides` (`templateItemId`)")
        db.execSQL("CREATE INDEX `index_instance_overrides_targetDateIso` ON `instance_overrides` (`targetDateIso`)")
    }

    private fun seedV1SampleData(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO `alarm_templates` VALUES (
                'tpl_v1', 'Weekday', 'Legacy routine', 'work', 4285237999, 1,
                'WEEKLY', 31, 1, '2026-01-01', 0, 1, 1000, 1000
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `template_items` VALUES
                ('v1_rem', 'tpl_v1', 'Water', '', 'REMINDER', 10, 0, 1, 'VIBRATE_ONLY', 'DOUBLE_TAP', NULL, NULL, 0, 10, 3, 'NONE', 15),
                ('v1_vibe', 'tpl_v1', 'Standup', '', 'ALARM', 9, 0, 1, 'VIBRATE_ONLY', 'DOT_DASH', 'content://stale/ignored', 'Stale', 0, 10, 3, 'NONE', 10),
                ('v1_ring', 'tpl_v1', 'Wake', '', 'ALARM', 7, 0, 1, 'SOUND_AND_VIBRATE', 'ESCALATING', 'content://media/internal/audio/media/99', 'Sunrise', 1, 10, 3, 'SLIDE', 30),
                ('v1_math', 'tpl_v1', 'Exam', '', 'ALARM', 6, 30, 1, 'SOUND_AND_VIBRATE', 'ESCALATING', NULL, NULL, 1, 10, 3, 'MATH', 15)
            """.trimIndent()
        )
        db.execSQL("INSERT INTO `template_specific_dates` VALUES ('tpl_v1', '2027-01-02')")
        db.execSQL("INSERT INTO `instance_overrides` VALUES ('ov_1', 'v1_ring', '2027-01-02', 'DELAYED', 1798874100000, 15, 0)")
    }

    private fun assertNoForeignKeyViolations(db: SupportSQLiteDatabase) {
        val violations = mutableListOf<String>()
        db.query("PRAGMA foreign_key_check").use { cursor ->
            while (cursor.moveToNext()) {
                violations += "${cursor.getString(0)} -> ${cursor.getString(2)}"
            }
        }
        assertTrue("Foreign key violations: $violations", violations.isEmpty())
    }

    private fun tableColumnNames(db: SupportSQLiteDatabase, table: String): Set<String> {
        val names = linkedSetOf<String>()
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            while (cursor.moveToNext()) {
                names += cursor.getString(1)
            }
        }
        return names
    }

    private fun tableIndexNames(db: SupportSQLiteDatabase, table: String): Set<String> {
        val names = linkedSetOf<String>()
        db.query("PRAGMA index_list(`$table`)").use { cursor ->
            while (cursor.moveToNext()) {
                names += cursor.getString(1)
            }
        }
        return names
    }

    private class JdbcSupportSQLiteDatabase(
        private val connection: Connection
    ) : SupportSQLiteDatabase {
        override val isOpen: Boolean get() = !connection.isClosed
        override val path: String? get() = ":memory:"
        override var version: Int = 1
        override val maximumSize: Long get() = Long.MAX_VALUE
        override var pageSize: Long = 4096L
        override val isReadOnly: Boolean get() = false
        override val isDatabaseIntegrityOk: Boolean get() = true
        override val attachedDbs: List<android.util.Pair<String, String>>? get() = emptyList()
        override val isWriteAheadLoggingEnabled: Boolean get() = false
        override val isDbLockedByCurrentThread: Boolean get() = false

        override fun execSQL(sql: String) {
            connection.createStatement().use { stmt -> stmt.execute(sql) }
        }

        override fun execSQL(sql: String, bindArgs: Array<out Any?>) {
            connection.prepareStatement(sql).use { stmt ->
                bindArgs.forEachIndexed { idx, arg ->
                    if (arg == null) {
                        stmt.setNull(idx + 1, java.sql.Types.NULL)
                    } else {
                        stmt.setObject(idx + 1, arg)
                    }
                }
                stmt.executeUpdate()
            }
        }

        override fun query(query: String): Cursor {
            val rows = mutableListOf<Array<Any?>>()
            val columns: Array<String>
            connection.createStatement().use { stmt ->
                stmt.executeQuery(query).use { rs ->
                    val meta = rs.metaData
                    val count = meta.columnCount
                    columns = Array(count) { i -> meta.getColumnName(i + 1) }
                    while (rs.next()) {
                        rows += Array(count) { i -> rs.getObject(i + 1) }
                    }
                }
            }
            return InMemoryCursor(columns, rows)
        }

        override fun query(query: String, bindArgs: Array<out Any?>): Cursor =
            throw UnsupportedOperationException()

        override fun query(query: SupportSQLiteQuery): Cursor = query(query.sql)

        override fun query(query: SupportSQLiteQuery, cancellationSignal: CancellationSignal?): Cursor =
            query(query.sql)

        override fun compileStatement(sql: String): SupportSQLiteStatement = throw UnsupportedOperationException()
        override fun beginTransaction() = Unit
        override fun beginTransactionNonExclusive() = Unit
        override fun beginTransactionWithListener(transactionListener: SQLiteTransactionListener) = Unit
        override fun beginTransactionWithListenerNonExclusive(transactionListener: SQLiteTransactionListener) = Unit
        override fun endTransaction() = Unit
        override fun setTransactionSuccessful() = Unit
        override fun inTransaction(): Boolean = false
        override fun yieldIfContendedSafely(): Boolean = false
        override fun yieldIfContendedSafely(sleepAfterYieldDelayMillis: Long): Boolean = false
        override fun setMaximumSize(numBytes: Long): Long = numBytes
        override fun needUpgrade(newVersion: Int): Boolean = newVersion > version
        override fun setLocale(locale: Locale) = Unit
        override fun setMaxSqlCacheSize(cacheSize: Int) = Unit
        override fun setForeignKeyConstraintsEnabled(enabled: Boolean) {
            execSQL("PRAGMA foreign_keys = ${if (enabled) "ON" else "OFF"}")
        }
        override fun enableWriteAheadLogging(): Boolean = false
        override fun disableWriteAheadLogging() = Unit
        override fun insert(table: String, conflictAlgorithm: Int, values: ContentValues): Long = 0L
        override fun delete(table: String, whereClause: String?, whereArgs: Array<out Any?>?): Int = 0
        override fun update(table: String, conflictAlgorithm: Int, values: ContentValues, whereClause: String?, whereArgs: Array<out Any?>?): Int = 0
        override fun close() = connection.close()
    }

    private class InMemoryCursor(
        private val columns: Array<String>,
        private val rows: List<Array<Any?>>
    ) : Cursor {
        private var currentRow: Int = -1
        private var closed: Boolean = false

        override fun getCount(): Int = rows.size
        override fun getPosition(): Int = currentRow
        override fun move(offset: Int): Boolean = moveToPosition(currentRow + offset)
        override fun moveToPosition(position: Int): Boolean {
            if (position < 0 || position >= rows.size) {
                currentRow = position.coerceIn(-1, rows.size)
                return false
            }
            currentRow = position
            return true
        }
        override fun moveToFirst(): Boolean = moveToPosition(0)
        override fun moveToLast(): Boolean = moveToPosition(rows.size - 1)
        override fun moveToNext(): Boolean = moveToPosition(currentRow + 1)
        override fun moveToPrevious(): Boolean = moveToPosition(currentRow - 1)
        override fun isFirst(): Boolean = currentRow == 0 && rows.isNotEmpty()
        override fun isLast(): Boolean = currentRow == rows.lastIndex && rows.isNotEmpty()
        override fun isBeforeFirst(): Boolean = currentRow < 0
        override fun isAfterLast(): Boolean = currentRow >= rows.size
        override fun getColumnIndex(columnName: String?): Int = columns.indexOf(columnName)
        override fun getColumnIndexOrThrow(columnName: String?): Int {
            val idx = getColumnIndex(columnName)
            if (idx < 0) throw IllegalArgumentException("Column $columnName not found")
            return idx
        }
        override fun getColumnName(columnIndex: Int): String = columns[columnIndex]
        override fun getColumnNames(): Array<String> = columns
        override fun getColumnCount(): Int = columns.size
        override fun getBlob(columnIndex: Int): ByteArray = rows[currentRow][columnIndex] as ByteArray
        override fun getString(columnIndex: Int): String? = rows[currentRow][columnIndex]?.toString()
        override fun copyStringToBuffer(columnIndex: Int, buffer: CharArrayBuffer?) = Unit
        override fun getShort(columnIndex: Int): Short = (rows[currentRow][columnIndex] as Number).toShort()
        override fun getInt(columnIndex: Int): Int = (rows[currentRow][columnIndex] as Number).toInt()
        override fun getLong(columnIndex: Int): Long = (rows[currentRow][columnIndex] as Number).toLong()
        override fun getFloat(columnIndex: Int): Float = (rows[currentRow][columnIndex] as Number).toFloat()
        override fun getDouble(columnIndex: Int): Double = (rows[currentRow][columnIndex] as Number).toDouble()
        override fun getType(columnIndex: Int): Int = when (rows[currentRow][columnIndex]) {
            null -> Cursor.FIELD_TYPE_NULL
            is Number -> Cursor.FIELD_TYPE_INTEGER
            is String -> Cursor.FIELD_TYPE_STRING
            is ByteArray -> Cursor.FIELD_TYPE_BLOB
            else -> Cursor.FIELD_TYPE_STRING
        }
        override fun isNull(columnIndex: Int): Boolean = rows[currentRow][columnIndex] == null
        @Deprecated("Deprecated in Android SDK")
        override fun deactivate() = Unit
        @Deprecated("Deprecated in Android SDK")
        override fun requery(): Boolean = false
        override fun close() {
            closed = true
        }
        override fun isClosed(): Boolean = closed
        override fun registerContentObserver(observer: ContentObserver?) = Unit
        override fun unregisterContentObserver(observer: ContentObserver?) = Unit
        override fun registerDataSetObserver(observer: DataSetObserver?) = Unit
        override fun unregisterDataSetObserver(observer: DataSetObserver?) = Unit
        override fun setNotificationUri(cr: ContentResolver?, uri: Uri?) = Unit
        override fun getNotificationUri(): Uri? = null
        override fun getWantsAllOnMoveCalls(): Boolean = false
        override fun setExtras(extras: Bundle?) = Unit
        override fun getExtras(): Bundle = Bundle.EMPTY
        override fun respond(extras: Bundle?): Bundle = Bundle.EMPTY
    }
}
