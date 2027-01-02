package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighEscalationConfig
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

object TemplateTransferCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun export(
        templates: List<AlarmTemplate>,
        format: TemplateTransferFormat,
        priorityDefaults: PrioritySettings? = null,
        resolvedPrioritySettings: PrioritySettings = priorityDefaults ?: PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): String {
        val bundle = TemplateTransferMapper.toExportBundle(
            templates = templates,
            priorityDefaults = priorityDefaults,
            resolvedPrioritySettings = resolvedPrioritySettings,
            priorityProfilesById = priorityProfilesById
        )
        return when (format) {
            TemplateTransferFormat.JSON -> json.encodeToString(TemplateExportBundle.serializer(), bundle)
            TemplateTransferFormat.XML -> encodeXml(bundle)
        }
    }

    private val fencedBlockRegex = Regex(
        pattern = """```([a-zA-Z0-9_-]*)\s*\r?\n([\s\S]*?)```""",
        options = setOf(RegexOption.MULTILINE)
    )

    fun parse(rawContent: String, hintFormat: TemplateTransferFormat? = null): ImportPreview {
        val cleaned = extractPayload(rawContent, hintFormat)
        if (cleaned.isEmpty()) {
            throw IllegalArgumentException("Import content is empty.")
        }
        val detectedFormat = hintFormat ?: when {
            cleaned.startsWith("<") -> TemplateTransferFormat.XML
            cleaned.startsWith("{") || cleaned.startsWith("[") -> TemplateTransferFormat.JSON
            else -> throw IllegalArgumentException("Unrecognized template format. Expected JSON or XML.")
        }

        val bundle = when (detectedFormat) {
            TemplateTransferFormat.JSON -> decodeJson(cleaned)
            TemplateTransferFormat.XML -> decodeXml(cleaned)
        }
        return TemplateTransferMapper.fromExportBundle(bundle, detectedFormat)
    }

    internal fun extractPayload(rawContent: String, hintFormat: TemplateTransferFormat? = null): String {
        val trimmed = rawContent.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) return ""

        if (trimmed.startsWith("{") || trimmed.startsWith("[") || trimmed.startsWith("<")) {
            return stripTrailingProseIfNeeded(trimmed)
        }

        val blocks = fencedBlockRegex.findAll(trimmed).toList()
        if (blocks.isNotEmpty()) {
            val preferredTag = when (hintFormat) {
                TemplateTransferFormat.JSON -> "json"
                TemplateTransferFormat.XML -> "xml"
                null -> null
            }
            val chosen = blocks.firstOrNull { match ->
                val lang = match.groupValues[1].trim().lowercase()
                preferredTag != null && lang == preferredTag
            } ?: blocks.firstOrNull { match ->
                val lang = match.groupValues[1].trim().lowercase()
                val body = match.groupValues[2].trim()
                lang == "json" || lang == "xml" ||
                    body.startsWith("{") || body.startsWith("[") || body.startsWith("<")
            } ?: blocks.first()

            val body = chosen.groupValues[2].removePrefix("\uFEFF").trim()
            if (body.isNotEmpty()) return body
        }

        val xmlStart = listOf("<?xml", "<calarmExport", "<template")
            .map { trimmed.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()
        val jsonStart = listOf('{', '[')
            .map { trimmed.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()

        val preferXml = when {
            hintFormat == TemplateTransferFormat.XML && xmlStart != null -> true
            hintFormat == TemplateTransferFormat.JSON && jsonStart != null -> false
            xmlStart != null && jsonStart != null -> xmlStart < jsonStart
            xmlStart != null -> true
            else -> false
        }

        if (preferXml && xmlStart != null) {
            return extractXmlSlice(trimmed, xmlStart)
        }
        if (jsonStart != null) {
            return extractJsonSlice(trimmed, jsonStart)
        }
        return trimmed
    }

    private fun stripTrailingProseIfNeeded(content: String): String = when {
        content.startsWith("<") -> extractXmlSlice(content, 0)
        content.startsWith("{") || content.startsWith("[") -> extractJsonSlice(content, 0)
        else -> content
    }

    private fun extractXmlSlice(text: String, startIndex: Int): String {
        val closeExport = text.lastIndexOf("</calarmExport>")
        if (closeExport >= startIndex) {
            return text.substring(startIndex, closeExport + "</calarmExport>".length).trim()
        }
        val closeTemplate = text.lastIndexOf("</template>")
        if (closeTemplate >= startIndex) {
            return text.substring(startIndex, closeTemplate + "</template>".length).trim()
        }
        return text.substring(startIndex).trim()
    }

    private fun extractJsonSlice(text: String, startIndex: Int): String {
        val openChar = text[startIndex]
        val closeChar = if (openChar == '{') '}' else ']'
        val endIndex = text.lastIndexOf(closeChar)
        return if (endIndex > startIndex) {
            text.substring(startIndex, endIndex + 1).trim()
        } else {
            text.substring(startIndex).trim()
        }
    }

    private fun decodeJson(content: String): TemplateExportBundle {
        val element = json.parseToJsonElement(content)
        return when (element) {
            is JsonArray -> {
                val templates = json.decodeFromJsonElement(
                    ListSerializer(ExportedTemplate.serializer()),
                    element
                )
                TemplateExportBundle(templates = templates)
            }
            is JsonObject -> {
                if ("templates" in element) {
                    json.decodeFromJsonElement(TemplateExportBundle.serializer(), element)
                } else {
                    val single = json.decodeFromJsonElement(ExportedTemplate.serializer(), element)
                    TemplateExportBundle(templates = listOf(single))
                }
            }
            else -> throw IllegalArgumentException(
                "Invalid JSON root. Expected a Calarm export object or template list."
            )
        }
    }

    private fun encodeXml(bundle: TemplateExportBundle): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        append("""<calarmExport schemaVersion="${bundle.schemaVersion}" exportedAt="${xmlEsc(bundle.exportedAt)}" app="${xmlEsc(bundle.app)}">""")
        appendLine()
        bundle.priorityDefaults?.let { defaults ->
            appendLine("  <priorityDefaults>")
            val profiles = listOf(defaults.low, defaults.medium, defaults.high, defaults.veryHigh)
            for (profile in profiles) {
                val vp = profile.vibrationProfile.sanitized()
                append("""    <tierProfile tier="${xmlEsc(profile.tier.name)}" """)
                append("""alertMode="${xmlEsc(profile.alertMode.name)}" """)
                append("""vibrationPattern="${xmlEsc(profile.vibrationPattern.name)}" """)
                append("""vibrationIntensity="${vp.intensityScale}" """)
                append("""vibrationTempo="${vp.tempoScale}" """)
                append("""vibrationSharpness="${vp.sharpness}" """)
                append("""vibrationPrecisionMode="${xmlEsc(vp.precisionMode.name)}" """)
                if (vp.hasCustomRhythm) {
                    append("""customVibrationTimings="${xmlEsc(vp.customTimingsMs.joinToString(","))}" """)
                    if (vp.customAmplitudes.isNotEmpty()) {
                        append("""customVibrationAmplitudes="${xmlEsc(vp.customAmplitudes.joinToString(","))}" """)
                    }
                }
                append("""crescendo="${profile.crescendoEnabled}" """)
                append("""allowSnooze="${profile.allowSnooze}" """)
                TemplateTransferMapper.sanitizePortableRingtoneUri(profile.ringtoneUri)?.let { uri ->
                    append("""ringtoneUri="${xmlEsc(uri)}" """)
                }
                profile.ringtoneTitle?.takeIf { it.isNotBlank() }?.let { title ->
                    append("""ringtoneTitle="${xmlEsc(title)}" """)
                }
                append("""snoozeMinutes="${profile.snoozeDurationMin}" """)
                append("""maxSnoozes="${profile.maxSnoozeCount}" """)
                append("""highDismissChallenge="${xmlEsc(profile.highDismissChallenge.name)}" """)
                append("""preReminderMinutes="${xmlEsc(profile.preReminders.leadMinutes.joinToString(","))}" """)
                append("""liveCountdown="${profile.preReminders.enableLiveCountdown}" """)
                append("""liveCountdownLeadMinutes="${profile.preReminders.liveCountdownLeadMinutes}" """)
                append("""subtleVibrate="${profile.preReminders.subtleVibrate}" """)
                if (profile.tier == PriorityTier.VERY_HIGH) {
                    appendLine(">")
                    appendVeryHighElement(this, "      ", profile.veryHighConfig)
                    appendLine("    </tierProfile>")
                } else {
                    appendLine("/>")
                }
            }
            appendLine("  </priorityDefaults>")
        }
        for (template in bundle.templates) {
            append("""  <template name="${xmlEsc(template.name)}" """)
            append("""description="${xmlEsc(template.description)}" """)
            append("""icon="${xmlEsc(template.icon)}" """)
            append("""accentColor="${xmlEsc(template.accentColor)}" """)
            append("""enabled="${template.enabled}" """)
            append("""isOverlay="${template.isOverlay}" """)
            appendLine("""priority="${template.priority}">""")

            val sched = template.schedule
            append("""    <schedule type="${xmlEsc(sched.type)}" """)
            if (sched.daysOfWeek.isNotEmpty()) {
                append("""daysOfWeek="${xmlEsc(sched.daysOfWeek.joinToString(","))}" """)
            }
            append("""intervalDays="${sched.intervalDays}" """)
            sched.anchorDate?.let { append("""anchorDate="${xmlEsc(it)}" """) }
            if (sched.specificDates.isNotEmpty()) {
                append("""specificDates="${xmlEsc(sched.specificDates.joinToString(","))}" """)
            }
            appendLine("/>")

            for (item in template.items) {
                append("""    <item title="${xmlEsc(item.title)}" """)
                if (item.note.isNotEmpty()) {
                    append("""note="${xmlEsc(item.note)}" """)
                }
                append("""entryType="${xmlEsc(item.entryType)}" """)
                append("""time="${xmlEsc(item.time)}" """)
                append("""enabled="${item.enabled}" """)
                append("""alertMode="${xmlEsc(item.alertMode)}" """)
                append("""vibrationPattern="${xmlEsc(item.vibrationPattern)}" """)
                item.vibrationIntensity?.let { append("""vibrationIntensity="$it" """) }
                item.vibrationTempo?.let { append("""vibrationTempo="$it" """) }
                item.vibrationSharpness?.let { append("""vibrationSharpness="$it" """) }
                item.vibrationPrecisionMode?.let { append("""vibrationPrecisionMode="${xmlEsc(it)}" """) }
                item.customVibrationTimings?.takeIf { it.isNotEmpty() }?.let { timings ->
                    append("""customVibrationTimings="${xmlEsc(timings.joinToString(","))}" """)
                }
                item.customVibrationAmplitudes?.takeIf { it.isNotEmpty() }?.let { amps ->
                    append("""customVibrationAmplitudes="${xmlEsc(amps.joinToString(","))}" """)
                }
                TemplateTransferMapper.sanitizePortableRingtoneUri(item.ringtoneUri)?.let { uri ->
                    append("""ringtoneUri="${xmlEsc(uri)}" """)
                }
                item.ringtoneTitle?.let { append("""ringtoneTitle="${xmlEsc(it)}" """) }
                append("""crescendo="${item.crescendo}" """)
                item.allowSnooze?.let { append("""allowSnooze="$it" """) }
                append("""snoozeMinutes="${item.snoozeMinutes}" """)
                append("""maxSnoozes="${item.maxSnoozes}" """)
                append("""dismissChallenge="${xmlEsc(item.dismissChallenge)}" """)
                append("""preNotifyMinutes="${item.preNotifyMinutes}" """)
                item.priorityTier?.let { append("""priorityTier="${xmlEsc(it)}" """) }
                append("""useGlobalTierDefaults="${item.useGlobalTierDefaults}" """)
                item.preReminderMinutes?.let { mins ->
                    append("""preReminderMinutes="${xmlEsc(mins.joinToString(","))}" """)
                }
                item.liveCountdown?.let { append("""liveCountdown="$it" """) }
                item.liveCountdownLeadMinutes?.let { append("""liveCountdownLeadMinutes="$it" """) }

                val vh = item.veryHighConfig
                if (vh == null) {
                    appendLine("/>")
                } else {
                    appendLine(">")
                    append("""      <veryHigh escalationDelaySec="${vh.escalationDelaySec}" """)
                    append("""rampDurationSec="${vh.rampDurationSec}" """)
                    append("""initialVolumeFraction="${vh.initialVolumeFraction}" """)
                    append("""maxVolumeFraction="${vh.maxVolumeFraction}" """)
                    append("""boostAlarmStream="${vh.boostAlarmStream}" """)
                    append("""minStreamPct="${vh.minStreamPct}" """)
                    append("""bypassDnd="${vh.bypassDnd}" """)
                    append("""escalateVibration="${vh.escalateVibration}" """)
                    append("""dismissalMode="${xmlEsc(vh.dismissalMode)}" """)
                    append("""holdSec="${vh.holdSec}" """)
                    append("""confirmationPhrase="${xmlEsc(vh.confirmationPhrase)}" """)
                    append("""mathProblemCount="${vh.mathProblemCount}" """)
                    append("""patternNodeCount="${vh.patternNodeCount}" """)
                    append("""safetyNetEnabled="${vh.safetyNetEnabled}" """)
                    append("""safetyNetIntervalMin="${vh.safetyNetIntervalMin}" """)
                    append("""safetyNetMaxRetriggers="${vh.safetyNetMaxRetriggers}" """)
                    appendLine("""ringCycleTimeoutMin="${vh.ringCycleTimeoutMin}" />""")
                    appendLine("    </item>")
                }
            }
            appendLine("  </template>")
        }
        appendLine("</calarmExport>")
    }

    private fun decodeXml(content: String): TemplateExportBundle {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(content)))
        val root = doc.documentElement
        val schemaVersion: Int
        val exportedAt: String
        val app: String
        val priorityDefaults: PrioritySettings?
        val templateNodes: List<Element>
        when (root.tagName) {
            "calarmExport" -> {
                schemaVersion = root.attrInt("schemaVersion", 1)
                exportedAt = root.attrString("exportedAt", "")
                app = root.attrString("app", "Calarm")
                priorityDefaults = root.childElements("priorityDefaults").firstOrNull()?.let { pdEl ->
                    parsePriorityDefaultsXml(pdEl)
                }
                templateNodes = root.childElements("template")
            }
            "template" -> {
                schemaVersion = TemplateExportBundle.CURRENT_SCHEMA_VERSION
                exportedAt = ""
                app = "Calarm"
                priorityDefaults = null
                templateNodes = listOf(root)
            }
            else -> throw IllegalArgumentException(
                "Invalid XML root element '<${root.tagName}>'. Expected '<calarmExport>' or '<template>'."
            )
        }
        val templates = templateNodes.map { tEl ->
            val schedEl = tEl.childElements("schedule").firstOrNull()
            val schedule = if (schedEl != null) {
                ExportedSchedule(
                    type = schedEl.attrString("type", "WEEKLY"),
                    daysOfWeek = schedEl.attrString("daysOfWeek", "")
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                    intervalDays = schedEl.attrInt("intervalDays", 1),
                    anchorDate = schedEl.attrStringOrNull("anchorDate"),
                    specificDates = schedEl.attrString("specificDates", "")
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                )
            } else {
                ExportedSchedule()
            }

            val items = tEl.childElements("item").map { iEl ->
                val preReminderMinutes = if (iEl.hasAttribute("preReminderMinutes")) {
                    iEl.getAttribute("preReminderMinutes")
                        .split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                } else {
                    null
                }
                val customVibrationTimings = if (iEl.hasAttribute("customVibrationTimings")) {
                    iEl.getAttribute("customVibrationTimings")
                        .split(",")
                        .mapNotNull { it.trim().toLongOrNull() }
                        .takeIf { it.isNotEmpty() }
                } else {
                    null
                }
                val customVibrationAmplitudes = if (iEl.hasAttribute("customVibrationAmplitudes")) {
                    iEl.getAttribute("customVibrationAmplitudes")
                        .split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .takeIf { it.isNotEmpty() }
                } else {
                    null
                }
                val vhEl = iEl.childElements("veryHigh").firstOrNull()
                val vhConfig = vhEl?.let { el ->
                    ExportedVeryHighConfig(
                        escalationDelaySec = el.attrInt("escalationDelaySec", 30),
                        rampDurationSec = el.attrInt("rampDurationSec", 60),
                        initialVolumeFraction = el.attrFloat("initialVolumeFraction", 0.30f),
                        maxVolumeFraction = el.attrFloat("maxVolumeFraction", 1.0f),
                        boostAlarmStream = el.attrBool("boostAlarmStream", true),
                        minStreamPct = el.attrInt("minStreamPct", 85),
                        bypassDnd = el.attrBool("bypassDnd", true),
                        escalateVibration = el.attrBool("escalateVibration", true),
                        dismissalMode = el.attrString("dismissalMode", "PRESS_AND_HOLD"),
                        holdSec = el.attrInt("holdSec", 3),
                        confirmationPhrase = el.attrString("confirmationPhrase", "ON IT"),
                        mathProblemCount = el.attrInt("mathProblemCount", 1),
                        patternNodeCount = el.attrInt("patternNodeCount", 4),
                        safetyNetEnabled = el.attrBool("safetyNetEnabled", true),
                        safetyNetIntervalMin = el.attrInt("safetyNetIntervalMin", 4),
                        safetyNetMaxRetriggers = el.attrInt("safetyNetMaxRetriggers", 6),
                        ringCycleTimeoutMin = el.attrInt("ringCycleTimeoutMin", 5)
                    )
                }

                ExportedItem(
                    title = iEl.attrString("title", "Alarm"),
                    note = iEl.attrString("note", ""),
                    entryType = iEl.attrString("entryType", "ALARM"),
                    time = iEl.attrString("time", "07:00"),
                    enabled = iEl.attrBool("enabled", true),
                    alertMode = iEl.attrString("alertMode", "SOUND_AND_VIBRATE"),
                    vibrationPattern = iEl.attrString("vibrationPattern", "ESCALATING"),
                    vibrationIntensity = iEl.attrFloatOrNull("vibrationIntensity"),
                    vibrationTempo = iEl.attrFloatOrNull("vibrationTempo"),
                    vibrationSharpness = iEl.attrFloatOrNull("vibrationSharpness"),
                    vibrationPrecisionMode = iEl.attrStringOrNull("vibrationPrecisionMode"),
                    customVibrationTimings = customVibrationTimings,
                    customVibrationAmplitudes = customVibrationAmplitudes,
                    ringtoneUri = iEl.attrStringOrNull("ringtoneUri"),
                    ringtoneTitle = iEl.attrStringOrNull("ringtoneTitle"),
                    crescendo = iEl.attrBool("crescendo", true),
                    allowSnooze = iEl.attrBoolOrNull("allowSnooze"),
                    snoozeMinutes = iEl.attrInt("snoozeMinutes", 10),
                    maxSnoozes = iEl.attrInt("maxSnoozes", 3),
                    dismissChallenge = iEl.attrString("dismissChallenge", "SLIDE"),
                    preNotifyMinutes = iEl.attrInt("preNotifyMinutes", 15),
                    priorityTier = iEl.attrStringOrNull("priorityTier"),
                    useGlobalTierDefaults = iEl.attrBool("useGlobalTierDefaults", true),
                    preReminderMinutes = preReminderMinutes,
                    liveCountdown = iEl.attrBoolOrNull("liveCountdown"),
                    liveCountdownLeadMinutes = iEl.attrIntOrNull("liveCountdownLeadMinutes"),
                    veryHighConfig = vhConfig
                )
            }

            ExportedTemplate(
                name = tEl.attrString("name", "Imported Template"),
                description = tEl.attrString("description", ""),
                icon = tEl.attrString("icon", "schedule"),
                accentColor = tEl.attrString("accentColor", "#6B8AFF"),
                enabled = tEl.attrBool("enabled", true),
                isOverlay = tEl.attrBool("isOverlay", false),
                priority = tEl.attrInt("priority", 0),
                schedule = schedule,
                items = items
            )
        }

        return TemplateExportBundle(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            app = app,
            priorityDefaults = priorityDefaults,
            templates = templates
        )
    }

    private fun appendVeryHighElement(
        builder: StringBuilder,
        indent: String,
        vh: VeryHighEscalationConfig
    ) {
        builder.append("""$indent<veryHigh escalationDelaySec="${vh.escalationDelaySeconds}" """)
        builder.append("""rampDurationSec="${vh.rampDurationSeconds}" """)
        builder.append("""initialVolumeFraction="${vh.initialVolumeFraction}" """)
        builder.append("""maxVolumeFraction="${vh.maxVolumeFraction}" """)
        builder.append("""boostAlarmStream="${vh.boostSystemAlarmStream}" """)
        builder.append("""minStreamPct="${vh.minSystemAlarmVolumePercent}" """)
        builder.append("""bypassDnd="${vh.bypassDndWhenPermitted}" """)
        builder.append("""escalateVibration="${vh.escalateVibrationCadence}" """)
        builder.append("""dismissalMode="${xmlEsc(vh.dismissalMode.name)}" """)
        builder.append("""holdSec="${vh.holdDurationSeconds}" """)
        builder.append("""confirmationPhrase="${xmlEsc(vh.confirmationPhrase)}" """)
        builder.append("""mathProblemCount="${vh.mathProblemCount}" """)
        builder.append("""patternNodeCount="${vh.patternNodeCount}" """)
        builder.append("""safetyNetEnabled="${vh.safetyNetEnabled}" """)
        builder.append("""safetyNetIntervalMin="${vh.safetyNetIntervalMinutes}" """)
        builder.append("""safetyNetMaxRetriggers="${vh.safetyNetMaxRetriggers}" """)
        builder.appendLine("""ringCycleTimeoutMin="${vh.ringCycleTimeoutMinutes}" />""")
    }

    private fun parsePriorityDefaultsXml(pdEl: Element): PrioritySettings {
        val base = PrioritySettings()
        var resolved = base
        for (tpEl in pdEl.childElements("tierProfile")) {
            val tierRaw = tpEl.attrStringOrNull("tier") ?: continue
            val tier = PriorityTier.entries.firstOrNull {
                it.name.equals(tierRaw.trim(), ignoreCase = true)
            } ?: continue
            val fallback = base.profileFor(tier)
            val leadMinutes = if (tpEl.hasAttribute("preReminderMinutes")) {
                tpEl.getAttribute("preReminderMinutes")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
            } else {
                fallback.preReminders.leadMinutes
            }
            val preReminders = EffectiveAlertPolicyResolver.sanitizePreReminders(
                PreReminderConfig(
                    leadMinutes = leadMinutes,
                    enableLiveCountdown = tpEl.attrBool("liveCountdown", fallback.preReminders.enableLiveCountdown),
                    liveCountdownLeadMinutes = tpEl.attrInt(
                        "liveCountdownLeadMinutes",
                        fallback.preReminders.liveCountdownLeadMinutes
                    ),
                    subtleVibrate = tpEl.attrBool("subtleVibrate", fallback.preReminders.subtleVibrate)
                ),
                allowLiveCountdown = tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH
            )
            val vhConfig = tpEl.childElements("veryHigh").firstOrNull()?.let { vhEl ->
                EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(
                    VeryHighEscalationConfig(
                        escalationDelaySeconds = vhEl.attrInt("escalationDelaySec", fallback.veryHighConfig.escalationDelaySeconds),
                        rampDurationSeconds = vhEl.attrInt("rampDurationSec", fallback.veryHighConfig.rampDurationSeconds),
                        initialVolumeFraction = vhEl.attrFloat("initialVolumeFraction", fallback.veryHighConfig.initialVolumeFraction),
                        maxVolumeFraction = vhEl.attrFloat("maxVolumeFraction", fallback.veryHighConfig.maxVolumeFraction),
                        boostSystemAlarmStream = vhEl.attrBool("boostAlarmStream", fallback.veryHighConfig.boostSystemAlarmStream),
                        minSystemAlarmVolumePercent = vhEl.attrInt("minStreamPct", fallback.veryHighConfig.minSystemAlarmVolumePercent),
                        bypassDndWhenPermitted = vhEl.attrBool("bypassDnd", fallback.veryHighConfig.bypassDndWhenPermitted),
                        escalateVibrationCadence = vhEl.attrBool("escalateVibration", fallback.veryHighConfig.escalateVibrationCadence),
                        dismissalMode = parseEnumOrDefault(
                            vhEl.attrString("dismissalMode", fallback.veryHighConfig.dismissalMode.name),
                            fallback.veryHighConfig.dismissalMode
                        ),
                        holdDurationSeconds = vhEl.attrInt("holdSec", fallback.veryHighConfig.holdDurationSeconds),
                        confirmationPhrase = vhEl.attrString("confirmationPhrase", fallback.veryHighConfig.confirmationPhrase),
                        mathProblemCount = vhEl.attrInt("mathProblemCount", fallback.veryHighConfig.mathProblemCount),
                        patternNodeCount = vhEl.attrInt("patternNodeCount", fallback.veryHighConfig.patternNodeCount),
                        safetyNetEnabled = vhEl.attrBool("safetyNetEnabled", fallback.veryHighConfig.safetyNetEnabled),
                        safetyNetIntervalMinutes = vhEl.attrInt("safetyNetIntervalMin", fallback.veryHighConfig.safetyNetIntervalMinutes),
                        safetyNetMaxRetriggers = vhEl.attrInt("safetyNetMaxRetriggers", fallback.veryHighConfig.safetyNetMaxRetriggers),
                        ringCycleTimeoutMinutes = vhEl.attrInt("ringCycleTimeoutMin", fallback.veryHighConfig.ringCycleTimeoutMinutes)
                    )
                )
            } ?: fallback.veryHighConfig
            val tierVibTimings = if (tpEl.hasAttribute("customVibrationTimings")) {
                tpEl.getAttribute("customVibrationTimings")
                    .split(",")
                    .mapNotNull { it.trim().toLongOrNull() }
            } else {
                fallback.vibrationProfile.customTimingsMs
            }
            val tierVibAmps = if (tpEl.hasAttribute("customVibrationAmplitudes")) {
                tpEl.getAttribute("customVibrationAmplitudes")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
            } else {
                fallback.vibrationProfile.customAmplitudes
            }
            val tierVibProfile = VariableVibrationProfile(
                intensityScale = tpEl.attrFloat("vibrationIntensity", fallback.vibrationProfile.intensityScale),
                tempoScale = tpEl.attrFloat("vibrationTempo", fallback.vibrationProfile.tempoScale),
                customTimingsMs = tierVibTimings,
                customAmplitudes = tierVibAmps,
                sharpness = tpEl.attrFloat("vibrationSharpness", fallback.vibrationProfile.sharpness),
                precisionMode = parseEnumOrDefault(
                    tpEl.attrString("vibrationPrecisionMode", fallback.vibrationProfile.precisionMode.name),
                    fallback.vibrationProfile.precisionMode
                )
            ).sanitized()
            val profile = TierDefaultProfile(
                tier = tier,
                preReminders = preReminders,
                alertMode = parseEnumOrDefault(tpEl.attrString("alertMode", fallback.alertMode.name), fallback.alertMode),
                vibrationPattern = parseEnumOrDefault(
                    tpEl.attrString("vibrationPattern", fallback.vibrationPattern.name),
                    fallback.vibrationPattern
                ),
                vibrationProfile = tierVibProfile,
                ringtoneUri = TemplateTransferMapper.sanitizePortableRingtoneUri(
                    tpEl.attrStringOrNull("ringtoneUri")
                ),
                ringtoneTitle = tpEl.attrStringOrNull("ringtoneTitle"),
                crescendoEnabled = tpEl.attrBool("crescendo", fallback.crescendoEnabled),
                allowSnooze = tpEl.attrBool("allowSnooze", fallback.allowSnooze),
                snoozeDurationMin = tpEl.attrInt("snoozeMinutes", fallback.snoozeDurationMin).coerceIn(1, 60),
                maxSnoozeCount = tpEl.attrInt("maxSnoozes", fallback.maxSnoozeCount).coerceIn(0, 10),
                highDismissChallenge = parseEnumOrDefault(
                    tpEl.attrString("highDismissChallenge", fallback.highDismissChallenge.name),
                    fallback.highDismissChallenge
                ),
                veryHighConfig = vhConfig
            )
            resolved = resolved.withProfile(profile)
        }
        return resolved
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(raw: String, default: T): T =
        enumValues<T>().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: default

    private fun xmlEsc(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun Element.childElements(tagName: String): List<Element> {
        val list = mutableListOf<Element>()
        val children = childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node is Element && node.tagName == tagName) {
                list += node
            }
        }
        return list
    }

    private fun Element.attrString(name: String, default: String): String =
        if (hasAttribute(name)) getAttribute(name) else default

    private fun Element.attrStringOrNull(name: String): String? =
        if (hasAttribute(name)) getAttribute(name).takeIf { it.isNotBlank() } else null

    private fun Element.attrInt(name: String, default: Int): Int =
        if (hasAttribute(name)) getAttribute(name).toIntOrNull() ?: default else default

    private fun Element.attrIntOrNull(name: String): Int? =
        if (hasAttribute(name)) getAttribute(name).toIntOrNull() else null

    private fun Element.attrFloat(name: String, default: Float): Float =
        if (hasAttribute(name)) getAttribute(name).toFloatOrNull() ?: default else default

    private fun Element.attrFloatOrNull(name: String): Float? =
        if (hasAttribute(name)) getAttribute(name).toFloatOrNull() else null

    private fun Element.attrBool(name: String, default: Boolean): Boolean =
        if (hasAttribute(name)) getAttribute(name).toBooleanStrictOrNull() ?: default else default

    private fun Element.attrBoolOrNull(name: String): Boolean? =
        if (hasAttribute(name)) getAttribute(name).toBooleanStrictOrNull() else null
}
