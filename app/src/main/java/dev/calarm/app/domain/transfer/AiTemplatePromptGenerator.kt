package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.HapticPrecisionMode
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VibrationPattern

/**
 * Builds self-contained, copyable prompts that users can paste into any external AI chat
 * (ChatGPT, Gemini, Claude, etc.) to generate valid Calarm v2 JSON or XML templates.
 *
 * Calarm performs no on-device inference and makes zero network requests for template generation.
 */
object AiTemplatePromptGenerator {

    val supportedIcons: List<String> = listOf(
        "work",
        "weekend",
        "study",
        "fitness",
        "medication",
        "travel",
        "sun",
        "moon",
        "schedule"
    )

    private const val ROUTINE_PLACEHOLDER =
        "[Describe your routine, wake-up times, reminders, priority levels, days of the week, vibrate-only rules, etc. here]"

    fun buildPrompt(
        format: TemplateTransferFormat,
        userRoutineNote: String = ""
    ): String {
        val schemaVersion = TemplateExportBundle.CURRENT_SCHEMA_VERSION
        val formatLabel = format.name
        val scheduleTypes = ScheduleType.entries.joinToString(" | ") { it.name }
        val entryTypes = EntryType.entries.joinToString(" | ") { it.name }
        val priorityTiers = PriorityTier.entries.joinToString(" | ") { it.name }
        val alertModes = AlertMode.entries.joinToString(" | ") { it.name }
        val vibrationPatterns = VibrationPattern.entries.joinToString(" | ") { it.name }
        val hapticPrecisionModes = HapticPrecisionMode.entries.joinToString(" | ") { it.name }
        val dismissChallenges = DismissChallenge.entries.joinToString(" | ") { it.name }
        val veryHighDismissModes = VeryHighDismissalMode.entries.joinToString(" | ") { it.name }
        val iconList = supportedIcons.joinToString(", ")

        val routineSection = userRoutineNote.trim().ifBlank { ROUTINE_PLACEHOLDER }
        val formatRules = when (format) {
            TemplateTransferFormat.JSON -> """
                - Output ONLY raw valid JSON (in a single ```json code block or plain JSON) with NO explanation before or after.
                - Do not include comments or trailing commas.
                - Wrap templates in the top-level object with "schemaVersion": $schemaVersion, "app": "Calarm", and "templates": [ ... ].
            """.trimIndent()

            TemplateTransferFormat.XML -> """
                - Output ONLY raw valid XML (in a single ```xml code block or plain XML) with NO explanation before or after.
                - Escape XML special characters in attributes (&amp;, &lt;, &gt;, &quot;, &apos;).
                - Use root element <calarmExport schemaVersion="$schemaVersion" app="Calarm"> containing one or more <template> elements.
            """.trimIndent()
        }

        val exampleBlock = when (format) {
            TemplateTransferFormat.JSON -> "```json\n${sampleExample(format)}\n```"
            TemplateTransferFormat.XML -> "```xml\n${sampleExample(format)}\n```"
        }

        val preReminderFormatHint = when (format) {
            TemplateTransferFormat.JSON -> "integer array of minutes before trigger, e.g. [30, 5]"
            TemplateTransferFormat.XML -> "comma-separated minutes before trigger, e.g. \"30,5\""
        }

        val veryHighFormatHint = when (format) {
            TemplateTransferFormat.JSON -> "optional object \"veryHighConfig\" for VERY_HIGH items"
            TemplateTransferFormat.XML -> "optional child element <veryHigh ... /> inside <item> for VERY_HIGH items"
        }

        return buildString {
            appendLine("Create a Calarm Day Template import file in $formatLabel format based on my schedule below.")
            appendLine()
            appendLine("OUTPUT RULES:")
            appendLine(formatRules)
            appendLine("- Use 24-hour \"HH:mm\" format for every item's time (e.g., \"06:45\", \"21:30\") and sort items chronologically.")
            appendLine("- You may output multiple templates in the same export if my schedule has distinct days (e.g., Weekday + Weekend + an optional Overlay template).")
            appendLine("- Use sensible defaults for any detail I did not explicitly specify.")
            appendLine()
            appendLine("CALARM SCHEMA (v$schemaVersion):")
            appendLine("- Template fields:")
            appendLine("  - name (string, required)")
            appendLine("  - description (string, optional)")
            appendLine("  - icon: one of [$iconList] (default \"schedule\")")
            appendLine("  - accentColor: 6-digit hex \"#RRGGBB\" (e.g. \"#5B7FFF\", \"#8B6EFF\", \"#1FBF92\", \"#E8864A\", \"#E85D75\", \"#28A9D9\", \"#D9A62E\")")
            appendLine("  - enabled (boolean, default true)")
            appendLine("  - isOverlay (boolean, default false; set true if it stacks alongside other templates, e.g. hydration or medication)")
            appendLine("  - priority (integer, default 0; higher wins when multiple non-overlay templates match the same date)")
            appendLine("- Schedule fields:")
            appendLine("  - type: $scheduleTypes")
            appendLine("  - daysOfWeek: MON, TUE, WED, THU, FRI, SAT, SUN (used when type is WEEKLY)")
            appendLine("  - intervalDays: integer >= 1 (used when type is DAILY; 1 = every day)")
            appendLine("  - anchorDate: \"YYYY-MM-DD\" (optional, used with DAILY when intervalDays > 1)")
            appendLine("  - specificDates: \"YYYY-MM-DD\" dates (used when type is SPECIFIC_DATES)")
            appendLine("- Item fields:")
            appendLine("  - title (string, required)")
            appendLine("  - note (string, optional)")
            appendLine("  - entryType: $entryTypes (ALARM = full-screen wake-up, REMINDER = gentle alert)")
            appendLine("  - time: \"HH:mm\" (24-hour, required)")
            appendLine("  - enabled (boolean, default true)")
            appendLine("  - priorityTier: $priorityTiers")
            appendLine("    - LOW: subtle discreet reminder; MEDIUM: vibrate-only alert; HIGH: full-screen alarm; VERY_HIGH: critical escalating alarm with dismissal gate & safety net")
            appendLine("  - useGlobalTierDefaults (boolean, default true; set false only if customizing pre-reminders, vibration profile, challenge, or veryHighConfig on this item)")
            appendLine("  - alertMode: $alertModes")
            appendLine("  - vibrationPattern: $vibrationPatterns")
            appendLine("  - Optional variable vibration (when useGlobalTierDefaults is false): vibrationIntensity (0.25..1.0), vibrationTempo (0.60..1.60), vibrationSharpness (0.0..1.0 for linear motors), vibrationPrecisionMode ($hapticPrecisionModes)")
            appendLine("  - crescendo (boolean, default true)")
            appendLine("  - allowSnooze (boolean, optional override; defaults to false for VERY_HIGH and true for other tiers)")
            appendLine("  - snoozeMinutes (integer 1..60, default 10)")
            appendLine("  - maxSnoozes (integer 0..10, default 3)")
            appendLine("  - dismissChallenge (for HIGH): $dismissChallenges")
            appendLine("  - preReminderMinutes (optional): $preReminderFormatHint")
            appendLine("  - liveCountdown (optional boolean, HIGH/VERY_HIGH) & liveCountdownLeadMinutes (optional integer)")
            appendLine("  - Very High escalation ($veryHighFormatHint): dismissalMode ($veryHighDismissModes), escalationDelaySec, rampDurationSec, safetyNetEnabled, safetyNetIntervalMin, safetyNetMaxRetriggers")
            appendLine()
            appendLine("VALID $formatLabel EXAMPLE:")
            appendLine(exampleBlock)
            appendLine()
            appendLine("MY SCHEDULE / ROUTINE:")
            append(routineSection)
        }
    }

    fun sampleExample(format: TemplateTransferFormat): String = when (format) {
        TemplateTransferFormat.JSON -> """
            {
              "schemaVersion": ${TemplateExportBundle.CURRENT_SCHEMA_VERSION},
              "app": "Calarm",
              "templates": [
                {
                  "name": "Weekday Flow",
                  "description": "Morning wake-up and quiet workday nudges",
                  "icon": "work",
                  "accentColor": "#5B7FFF",
                  "enabled": true,
                  "isOverlay": false,
                  "priority": 0,
                  "schedule": {
                    "type": "WEEKLY",
                    "daysOfWeek": ["MON", "TUE", "WED", "THU", "FRI"],
                    "intervalDays": 1,
                    "specificDates": []
                  },
                  "items": [
                    {
                      "title": "Wake Up",
                      "note": "Drink water and stretch",
                      "entryType": "ALARM",
                      "time": "06:45",
                      "enabled": true,
                      "priorityTier": "HIGH",
                      "useGlobalTierDefaults": false,
                      "alertMode": "SOUND_AND_VIBRATE",
                      "vibrationPattern": "ESCALATING",
                      "crescendo": true,
                      "snoozeMinutes": 10,
                      "maxSnoozes": 3,
                      "dismissChallenge": "MATH",
                      "preReminderMinutes": [15]
                    },
                    {
                      "title": "Team Standup",
                      "note": "Vibrate-only desk nudge",
                      "entryType": "REMINDER",
                      "time": "09:30",
                      "enabled": true,
                      "priorityTier": "MEDIUM",
                      "useGlobalTierDefaults": true,
                      "alertMode": "VIBRATE_ONLY",
                      "vibrationPattern": "DOT_DASH",
                      "crescendo": false,
                      "snoozeMinutes": 5,
                      "maxSnoozes": 2,
                      "dismissChallenge": "NONE"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        TemplateTransferFormat.XML -> """
            <?xml version="1.0" encoding="UTF-8"?>
            <calarmExport schemaVersion="${TemplateExportBundle.CURRENT_SCHEMA_VERSION}" app="Calarm">
              <template name="Weekday Flow" description="Morning wake-up and quiet workday nudges" icon="work" accentColor="#5B7FFF" enabled="true" isOverlay="false" priority="0">
                <schedule type="WEEKLY" daysOfWeek="MON,TUE,WED,THU,FRI" intervalDays="1" />
                <item title="Wake Up" note="Drink water and stretch" entryType="ALARM" time="06:45" enabled="true" priorityTier="HIGH" useGlobalTierDefaults="false" alertMode="SOUND_AND_VIBRATE" vibrationPattern="ESCALATING" crescendo="true" snoozeMinutes="10" maxSnoozes="3" dismissChallenge="MATH" preReminderMinutes="15" />
                <item title="Team Standup" note="Vibrate-only desk nudge" entryType="REMINDER" time="09:30" enabled="true" priorityTier="MEDIUM" useGlobalTierDefaults="true" alertMode="VIBRATE_ONLY" vibrationPattern="DOT_DASH" crescendo="false" snoozeMinutes="5" maxSnoozes="2" dismissChallenge="NONE" />
              </template>
            </calarmExport>
        """.trimIndent()
    }
}
