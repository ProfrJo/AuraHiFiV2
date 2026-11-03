package com.aurahifi.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {
    @Test fun parsesAndSortsTimedLyrics() {
        val parsed = LrcParser.parse("[00:12.34] Segundo\n[00:01.5] Primero")
        assertEquals(2, parsed.size)
        assertEquals(1_500L, parsed[0].timeMs)
        assertEquals("Primero", parsed[0].text)
        assertEquals(12_340L, parsed[1].timeMs)
    }
    @Test fun supportsRepeatedTimestampsAndSkipsMetadata() {
        val parsed = LrcParser.parse("[ar:Autor]\n[01:00.00][02:00.00] Coro")
        assertEquals(2, parsed.size)
        assertEquals(120_000L, parsed[1].timeMs)
    }
}
