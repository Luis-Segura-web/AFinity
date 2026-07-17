package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.iptv.XmltvChannel
import com.streamls.helionplay.data.models.iptv.XmltvDocument
import com.streamls.helionplay.data.models.iptv.XmltvProgram
import java.io.InputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import org.xmlpull.v1.XmlPullParser
import org.kxml2.io.KXmlParser

object XmltvParser {
    private val timestamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss Z")
    private val localTimestamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")

    fun parse(input: InputStream, fallbackOffsetMinutes: Int = 0): XmltvDocument {
        val parser = KXmlParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(input, null)
        }
        val channels = mutableListOf<XmltvChannel>()
        val programs = mutableListOf<XmltvProgram>()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG) when (parser.name) {
                "channel" -> parseChannel(parser)?.let(channels::add)
                "programme" -> parseProgram(parser, fallbackOffsetMinutes)?.let(programs::add)
            }
            parser.next()
        }
        return XmltvDocument(channels, programs)
    }

    suspend fun parsePrograms(
        input: InputStream,
        fallbackOffsetMinutes: Int = 0,
        minimumEpochSeconds: Long? = null,
        maximumEpochSeconds: Long? = null,
        onProgram: suspend (XmltvProgram) -> Unit,
    ) {
        val parser = KXmlParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(input, null)
        }
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "programme") {
                val channel = parser.getAttributeValue(null, "channel")?.trim().orEmpty()
                val start = parseTime(parser.getAttributeValue(null, "start"), fallbackOffsetMinutes)
                val stop = parseTime(parser.getAttributeValue(null, "stop"), fallbackOffsetMinutes)
                val invalid = channel.isEmpty() || start == null || stop == null || !stop.isAfter(start)
                val outsideWindow = !invalid && (
                    minimumEpochSeconds != null && stop!!.epochSecond < minimumEpochSeconds ||
                        maximumEpochSeconds != null && start!!.epochSecond > maximumEpochSeconds
                    )
                if (invalid || outsideWindow) {
                    skip(parser)
                } else {
                    parseProgramBody(parser, channel, start!!, stop!!).let { onProgram(it) }
                }
            }
            parser.next()
        }
    }

    private fun parseChannel(parser: XmlPullParser): XmltvChannel? {
        val id = parser.getAttributeValue(null, "id")?.trim().orEmpty()
        if (id.isEmpty()) { skip(parser); return null }
        val names = linkedMapOf<String, String>()
        var icon: String? = null
        val depth = parser.depth
        while (parser.next() != XmlPullParser.END_DOCUMENT && !(parser.eventType == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType == XmlPullParser.START_TAG) when (parser.name) {
                "display-name" -> names[parser.getAttributeValue(null, "lang").orEmpty()] = parser.nextText().trim()
                "icon" -> icon = parser.getAttributeValue(null, "src")?.trim()
            }
        }
        return XmltvChannel(id, names.filterValues(String::isNotBlank), icon)
    }

    private fun parseProgram(parser: XmlPullParser, fallbackOffsetMinutes: Int): XmltvProgram? {
        val channel = parser.getAttributeValue(null, "channel")?.trim().orEmpty()
        val start = parseTime(parser.getAttributeValue(null, "start"), fallbackOffsetMinutes)
        val stop = parseTime(parser.getAttributeValue(null, "stop"), fallbackOffsetMinutes)
        if (channel.isEmpty() || start == null || stop == null || !stop.isAfter(start)) { skip(parser); return null }
        return parseProgramBody(parser, channel, start, stop)
    }

    private fun parseProgramBody(
        parser: XmlPullParser,
        channel: String,
        start: Instant,
        stop: Instant,
    ): XmltvProgram {
        val titles = linkedMapOf<String, String>()
        val descriptions = linkedMapOf<String, String>()
        val categories = mutableListOf<String>()
        var icon: String? = null
        var episode: String? = null
        val depth = parser.depth
        while (parser.next() != XmlPullParser.END_DOCUMENT && !(parser.eventType == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType == XmlPullParser.START_TAG) when (parser.name) {
                "title" -> titles[parser.getAttributeValue(null, "lang").orEmpty()] = parser.nextText().trim()
                "desc" -> descriptions[parser.getAttributeValue(null, "lang").orEmpty()] = parser.nextText().trim()
                "category" -> parser.nextText().trim().takeIf(String::isNotBlank)?.let(categories::add)
                "icon" -> icon = parser.getAttributeValue(null, "src")?.trim()
                "episode-num" -> episode = parser.nextText().trim().takeIf(String::isNotBlank)
            }
        }
        return XmltvProgram(channel, start, stop, titles.filterValues(String::isNotBlank), descriptions.filterValues(String::isNotBlank), categories, icon, episode)
    }

    fun parseTime(raw: String?, fallbackOffsetMinutes: Int = 0): Instant? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        return runCatching { OffsetDateTime.parse(value, timestamp).toInstant() }.getOrElse {
            val compact = value.substringBefore(' ').take(14)
            runCatching {
                LocalDateTime.parse(compact, localTimestamp)
                    .toInstant(ZoneOffset.ofTotalSeconds(fallbackOffsetMinutes * 60))
            }.getOrNull()
        }
    }

    private fun skip(parser: XmlPullParser) {
        if (parser.eventType != XmlPullParser.START_TAG) return
        var depth = 1
        while (depth > 0) when (parser.next()) {
            XmlPullParser.START_TAG -> depth++
            XmlPullParser.END_TAG -> depth--
            XmlPullParser.END_DOCUMENT -> return
        }
    }
}
