package com.pujakarya.tracker.metrics

import org.junit.Assert.assertEquals
import org.junit.Test

class MetricParserTest {
    private fun line(text: String, left: Int, top: Int, right: Int = left + 200, h: Int = 40) =
        TextLine(text, left, top, right, top + h)

    @Test fun numbers() {
        assertEquals(1234L, MetricParser.parseNumber("1,234"))
        assertEquals(1234L, MetricParser.parseNumber("1.234"))
        assertEquals(1234567L, MetricParser.parseNumber("1.234.567"))
        assertEquals(1200L, MetricParser.parseNumber("1.2K"))
        assertEquals(1200L, MetricParser.parseNumber("1,2 rb"))
        assertEquals(3400000L, MetricParser.parseNumber("3,4 jt"))
        assertEquals(2500000L, MetricParser.parseNumber("2.5M"))
        assertEquals(12L, MetricParser.parseNumber("12"))
        assertEquals(null, MetricParser.parseNumber("12%"))
        assertEquals(null, MetricParser.parseNumber("0:38"))
    }

    @Test fun sameLineEnglish() {
        val r = MetricParser.parse(listOf(
            line("Views 12,345", 0, 0), line("Likes 1.2K", 0, 60), line("Comments 87", 0, 120),
            line("Shares 40", 0, 180), line("Saves 15", 0, 240), line("Accounts reached 9,870", 0, 300),
            line("Watch time 12h 3m", 0, 360),
        ))
        assertEquals(mapOf("Views" to "12345", "Likes" to "1200", "Comments" to "87", "Shares" to "40",
            "Saves" to "15", "Reach" to "9870", "Watch Time" to "12h 3m"), r)
    }

    @Test fun labelLeftNumberRightIndonesian() {
        val r = MetricParser.parse(listOf(
            line("Tayangan", 0, 0), line("2,3 rb", 600, 2, 700),
            line("Akun yang dijangkau", 0, 60), line("1.874", 600, 62, 700),
            line("Suka", 0, 120), line("356", 600, 121, 700),
            line("Komentar", 0, 180), line("12", 600, 181, 700),
            line("Dibagikan", 0, 240), line("8", 600, 241, 700),
            line("Disimpan", 0, 300), line("31", 600, 301, 700),
            line("Kunjungan profil", 0, 360), line("44", 600, 361, 700),
        ))
        assertEquals("2300", r["Views"]); assertEquals("1874", r["Reach"]); assertEquals("356", r["Likes"])
        assertEquals("12", r["Comments"]); assertEquals("8", r["Shares"]); assertEquals("31", r["Saves"])
        assertEquals(6, r.size)
    }

    @Test fun numberAboveLabelGrid() {
        // TikTok-style tiles: big number over a small label, two tiles per row.
        val r = MetricParser.parse(listOf(
            line("15.6K", 0, 0, 200, 60), line("Video views", 0, 70, 200, 30),
            line("1,045", 400, 0, 600, 60), line("Likes", 400, 70, 600, 30),
            line("32", 0, 200, 200, 60), line("Comments", 0, 270, 200, 30),
            line("118", 400, 200, 600, 60), line("Shares", 400, 270, 600, 30),
            line("0:21", 0, 400, 200, 60), line("Average watch time", 0, 470, 260, 30),
        ))
        assertEquals("15600", r["Views"]); assertEquals("1045", r["Likes"]); assertEquals("32", r["Comments"])
        assertEquals("118", r["Shares"]); assertEquals("0:21", r["Watch Time"])
    }

    @Test fun labelAboveNumberYouTube() {
        val r = MetricParser.parse(listOf(
            line("Views", 0, 0), line("4.1K", 0, 45),
            line("Watch time (hours)", 300, 0), line("212.4", 300, 45),
            line("Subscribers", 600, 0), line("+18", 600, 45),
        ))
        assertEquals("4100", r["Views"]); assertEquals("212.4", r["Watch Time"]); assertEquals(2, r.size)
    }
}
