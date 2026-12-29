package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlarmTemplate
import kotlinx.serialization.json.Json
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
        format: TemplateTransferFormat
    ): String {
        val bundle = TemplateTransferMapper.toExportBundle(templates)
        return when (format) {
            TemplateTransferFormat.JSON -> json.encodeToString(TemplateExportBundle.serializer(), bundle)
            TemplateTransferFormat.XML -> encodeXml(bundle)
        }
    }

    fun parse(rawContent: String, hintFormat: TemplateTransferFormat? = null): ImportPreview {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Import content is empty.")
        }
        val detectedFormat = hintFormat ?: when {
            trimmed.startsWith("<") -> TemplateTransferFormat.XML
            trimmed.startsWith("{") || trimmed.startsWith("[") -> TemplateTransferFormat.JSON
            else -> throw IllegalArgumentException("Unrecognized template format. Expected JSON or XML.")
        }

        val bundle = when (detectedFormat) {
            TemplateTransferFormat.JSON -> decodeJson(trimmed)
            TemplateTransferFormat.XML -> decodeXml(trimmed)
        }
        return TemplateTransferMapper.fromExportBundle(bundle, detectedFormat)
    }

    private fun decodeJson(content: String): TemplateExportBundle =
        json.decodeFromString(TemplateExportBundle.serializer(), content)

    private fun encodeXml(bundle: TemplateExportBundle): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        append("""<calarmExport schemaVersion="${bundle.schemaVersion}" exportedAt="${xmlEsc(bundle.exportedAt)}" app="${xmlEsc(bundle.app)}">""")
        appendLine()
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
                item.ringtoneTitle?.let { append("""ringtoneTitle="${xmlEsc(it)}" """) }
                append("""crescendo="${item.crescendo}" """)
                append("""snoozeMinutes="${item.snoozeMinutes}" """)
                append("""maxSnoozes="${item.maxSnoozes}" """)
                append("""dismissChallenge="${xmlEsc(item.dismissChallenge)}" """)
                appendLine("""preNotifyMinutes="${item.preNotifyMinutes}" />""")
            }
            appendLine("  </template>")
        }
        appendLine("</calarmExport>")
    }

    private fun decodeXml(content: String): TemplateExportBundle {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            // Disable external entities for safe XML parsing
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(content)))
        val root = doc.documentElement
        if (root.tagName != "calarmExport") {
            throw IllegalArgumentException("Invalid XML root element '<${root.tagName}>'. Expected '<calarmExport>'.")
        }

        val schemaVersion = root.attrInt("schemaVersion", TemplateExportBundle.CURRENT_SCHEMA_VERSION)
        val exportedAt = root.attrString("exportedAt", "")
        val app = root.attrString("app", "Calarm")

        val templateNodes = root.childElements("template")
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
                ExportedItem(
                    title = iEl.attrString("title", "Alarm"),
                    note = iEl.attrString("note", ""),
                    entryType = iEl.attrString("entryType", "ALARM"),
                    time = iEl.attrString("time", "07:00"),
                    enabled = iEl.attrBool("enabled", true),
                    alertMode = iEl.attrString("alertMode", "SOUND_AND_VIBRATE"),
                    vibrationPattern = iEl.attrString("vibrationPattern", "ESCALATING"),
                    ringtoneTitle = iEl.attrStringOrNull("ringtoneTitle"),
                    crescendo = iEl.attrBool("crescendo", true),
                    snoozeMinutes = iEl.attrInt("snoozeMinutes", 10),
                    maxSnoozes = iEl.attrInt("maxSnoozes", 3),
                    dismissChallenge = iEl.attrString("dismissChallenge", "SLIDE"),
                    preNotifyMinutes = iEl.attrInt("preNotifyMinutes", 15)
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
            templates = templates
        )
    }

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

    private fun Element.attrBool(name: String, default: Boolean): Boolean =
        if (hasAttribute(name)) getAttribute(name).toBooleanStrictOrNull() ?: default else default
}
