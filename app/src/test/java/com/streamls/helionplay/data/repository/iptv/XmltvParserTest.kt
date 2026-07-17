package com.streamls.helionplay.data.repository.iptv

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class XmltvParserTest {
    @Test fun parsesChannelsProgramsLanguagesAndOffsets() {
        val xml = """<?xml version="1.0"?><tv>
          <channel id="news.mx"><display-name lang="es">Noticias</display-name><icon src="https://img/logo.png"/></channel>
          <programme channel="news.mx" start="20260714120000 -0600" stop="20260714123000 -0600">
            <title lang="es">Mediodía</title><desc lang="es">Resumen</desc><category>News</category><episode-num>1.2.</episode-num>
          </programme></tv>"""
        val result = XmltvParser.parse(xml.byteInputStream())
        assertEquals("Noticias", result.channels.single().displayNames["es"])
        assertEquals("Mediodía", result.programs.single().titles["es"])
        assertEquals(Instant.parse("2026-07-14T18:00:00Z"), result.programs.single().start)
        assertEquals(listOf("News"), result.programs.single().categories)
    }

    @Test fun appliesManualOffsetWhenSourceOmitsOne() {
        assertEquals(
            Instant.parse("2026-07-14T18:00:00Z"),
            XmltvParser.parseTime("20260714120000", -360),
        )
    }
}
