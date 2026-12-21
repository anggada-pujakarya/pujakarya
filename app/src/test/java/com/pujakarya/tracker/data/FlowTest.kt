package com.pujakarya.tracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlowTest {
    private fun row(vararg pairs: Pair<String, String>) = SheetRow(mapOf(*pairs), 0)
    private val today = LocalDate.of(2027, 3, 10)

    @Test fun upcomingMomentsSkipPastPausedAndOtherBrands() {
        val rows = listOf(
            row("ID" to "1", "Date" to "2027-03-01", "Moment" to "Past"),
            row("ID" to "2", "Date" to "2027-03-08", "End Date" to "2027-03-12", "Moment" to "Ongoing"),
            row("ID" to "3", "Date" to "2027-03-25", "End Date" to "2027-03-31", "Moment" to "Payday"),
            row("ID" to "4", "Date" to "2027-03-15", "Moment" to "Hidden", "Active" to "FALSE"),
            row("ID" to "5", "Date" to "2027-03-20", "Moment" to "Kopi launch", "Client" to "Kopi Senja"),
            row("ID" to "6", "Date" to "2027-03-21", "Moment" to "Other launch", "Client" to "Other"),
            row("ID" to "7", "Date" to "not a date", "Moment" to "Typo"),
        )
        assertEquals(listOf("Ongoing", "Kopi launch", "Other launch", "Payday"), Moments.upcoming(rows, today).map { it.title })
        val kopi = Moments.upcoming(rows, today, "kopi senja")
        assertEquals(listOf("Ongoing", "Kopi launch", "Payday"), kopi.map { it.title })
        assertTrue(kopi[0].isOn(today))
        assertEquals(0L, kopi[0].daysUntil(today))
        assertEquals(10L, kopi[1].daysUntil(today))
        assertEquals(kopi[1].start, kopi[1].end)
    }

    @Test fun resultsUseLatestMetricsPerPost() {
        val content = listOf(
            row("ID" to "C1", "Title" to "Reel", "Client" to "Kopi Senja"),
            row("ID" to "C2", "Title" to "Carousel", "Client" to "kopi senja"),
            row("ID" to "C3", "Title" to "Not measured", "Client" to "Kopi Senja"),
            row("ID" to "C4", "Title" to "Other brand", "Client" to "Other"),
        )
        val perf = listOf(
            row("Content ID" to "C1", "Metric Date" to "2027-01-01", "Views" to "100", "Reach" to "80", "Likes" to "5"),
            row("Content ID" to "C1", "Metric Date" to "2027-01-08", "Views" to "1,000", "Reach" to "800", "Likes" to "40", "Comments" to "10", "Shares" to "5", "Saves" to "5"),
            row("Content ID" to "C2", "Metric Date" to "2027-01-05", "Views" to "500", "Reach" to "200", "Likes" to "20"),
            row("Content ID" to "C4", "Views" to "99999", "Reach" to "99999"),
        )
        val r = Results.forClient("Kopi Senja", content, perf)
        assertEquals(3, r.posts)
        assertEquals(2, r.measured)
        assertEquals(1500L, r.views)
        assertEquals(1000L, r.reach)
        assertEquals(80L, r.engagements)
        assertEquals(8.0, r.engagementRate!!, 0.001)
        assertEquals(listOf("Reel", "Carousel"), r.top.map { it.first["Title"] })
        assertNull(Results.forClient("Nobody", content, perf).engagementRate)
    }

    @Test fun researchLinksAreEncodedAndSetToIndonesia() {
        assertTrue(ResearchTools.metaAds("Kopi Kenangan").endsWith("country=ID&media_type=all&q=Kopi+Kenangan&search_type=keyword_unordered"))
        assertEquals("https://trends.google.com/trends/explore?geo=ID&q=A+%26+B,C", ResearchTools.compareTrends(listOf("A & B", "", "C")))
        assertEquals(listOf("A", "B", "C"), ResearchTools.names("A, B;\nC ,"))
        assertTrue(ResearchTools.shelf.all { it.url.startsWith("https://") })
    }

    @Test fun alatRisetPutsTechFirstAndPicksChecksByCategory() {
        assertEquals(listOf("Cek TKDN", "Cek Sertifikat Postel"), ResearchTools.shelf.take(2).map { it.name })
        assertEquals("Cek Sertifikat Halal", ResearchTools.shelf.last().name)
        assertTrue(ResearchTools.isTech("Smartphone & Wearables"))
        assertTrue(ResearchTools.isTech("Telco, Internet"))
        assertTrue(ResearchTools.isTech("E-commerce"))
        assertFalse(ResearchTools.isTech("Coffee shop"))
        assertTrue(ResearchTools.isFmcg("F&B"))
        assertTrue(ResearchTools.isFmcg("Skincare"))
        assertFalse(ResearchTools.isFmcg("Laptop"))
    }

    @Test fun oldCalendarTypesReadTheNewWay() {
        assertEquals("Shopping Promo", Choices.calendarType("Twin date"))
        assertEquals("National Holiday", Choices.calendarType(" Holiday "))
        assertEquals("National Day", Choices.calendarType("Retail moment"))
        assertEquals("Joint Leave", Choices.calendarType("Joint Leave"))
        assertTrue(Choices.calendarTypes.all { type -> type.split(' ').all { it.first().isUpperCase() } })
        assertTrue(Choices.defaultTopics.all { (en, id) -> (en.split(' ') + id.split(' ')).all { it == "&" || it.first().isUpperCase() } })
    }

    @Test fun linkPreviewsOnlyForYouTubeAndTikTok() {
        assertEquals("https://www.youtube.com/oembed?format=json&url=https%3A%2F%2Fyoutu.be%2Fabc", LinkPreviews.endpoint("https://youtu.be/abc"))
        assertTrue(LinkPreviews.endpoint("https://m.youtube.com/watch?v=1")!!.startsWith("https://www.youtube.com/oembed"))
        assertTrue(LinkPreviews.endpoint("https://vt.tiktok.com/ZS123/")!!.startsWith("https://www.tiktok.com/oembed?url="))
        assertNull(LinkPreviews.endpoint("https://www.instagram.com/p/x"))
        assertNull(LinkPreviews.endpoint("not a link"))
        val p = LinkPreviews.parse("""{"title":" Cara seduh V60 ","author_name":"Kopi","thumbnail_url":"https://i.ytimg.com/vi/abc/hqdefault.jpg"}""")!!
        assertEquals("Cara seduh V60", p.title)
        assertNull(LinkPreviews.parse("""{"title":""}"""))
        assertNull(LinkPreviews.parse("<html>"))
    }

    @Test fun claudePackHoldsOnlyThatClientAndNoContacts() {
        val tabs = mapOf(
            RecordTab.CLIENTS to listOf(row("Name" to "Kopi Senja", "Category" to "Coffee", "Competitors" to "Rival", "Contact Emails" to "owner@kopi.id")),
            RecordTab.INSIGHTS to listOf(
                row("ID" to "IN1", "Title" to "Matcha is rising", "Client" to "Kopi Senja", "What We Saw" to "Many posts", "Confidence" to "High", "Submitted By" to "E1", "Submitter Name" to "Emp One"),
                row("ID" to "IN2", "Title" to "Other brand insight", "Client" to "Other"),
                row("ID" to "IN3", "Title" to "General market insight"),
            ),
            RecordTab.TRENDS to listOf(row("Topic" to "Matcha latte", "Client" to "Kopi Senja", "Link" to "https://tiktok.com/x")),
            RecordTab.IDEAS to listOf(row("Title" to "Matcha series", "Client" to "Kopi Senja", "Status" to "Approved")),
            RecordTab.CONTENT to listOf(row("ID" to "C1", "Title" to "Reel", "Client" to "Kopi Senja")),
            RecordTab.PERFORMANCE to listOf(row("Content ID" to "C1", "Views" to "100", "Reach" to "50", "Likes" to "5")),
            RecordTab.CALENDAR to listOf(row("Date" to "2027-03-25", "Moment" to "Payday sale", "Type" to "Payday")),
        )
        val news = listOf(
            InspirationItem("Google News", "Indonesia", "Rival opens store", "Competitors", "https://news/1", "", "", "Kopi Senja"),
            InspirationItem("Google News", "Indonesia", "Unrelated", "", "https://news/2", "", "", ""),
        )
        val pack = ClaudePack.build("Kopi Senja", tabs, news, today)
        listOf("Kopi Senja", "Coffee", "Rival", "Matcha is rising", "High confidence", "Matcha latte", "[Approved] Matcha series",
            "Rival opens store", "Payday sale", "engagement rate 10.0%").forEach { assertTrue("missing $it", pack.contains(it)) }
        listOf("owner@kopi.id", "Other brand insight", "General market insight", "Unrelated", "Emp One").forEach { assertFalse("leaked $it", pack.contains(it)) }
        val market = ClaudePack.build(null, tabs, news, today)
        assertTrue(market.contains("General market insight") && market.contains("Unrelated"))
        assertFalse(market.contains("Matcha is rising"))
    }
}
