package com.pujakarya.tracker.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** One tab per record type in the company Google Sheet (column names are defined in backend/Code.gs). */
enum class RecordTab(val title: String) {
    CONTENT("Content"),
    PERFORMANCE("Performance"),
    REFERENCES("References"),
    IDEAS("Ideas"),
    TRENDS("Trends"),
    /** The brands we work for; records name one in their Client column. Managed by Super Admins. */
    CLIENTS("Clients"),
    /** Understand: what we saw, what it means, the test to run. Ideas point to one by Insight ID. */
    INSIGHTS("Insights"),
    /** Indonesian promo moments (holidays, paydays, twin dates) plus a brand's own dates. Admins add to it. */
    CALENDAR("Calendar"),
}

/** A sheet row read by header name, so admins can add extra columns without breaking the app. */
/** Older rows used these spellings; show them the current way so filters and icons match. */
private val LEGACY_VALUES = mapOf("Long form" to "Long-form", "Short form" to "Short-form")

data class SheetRow(val values: Map<String, String>, val index: Int) {
    operator fun get(key: String): String = values[key].orEmpty().trim().let { LEGACY_VALUES[it] ?: it }
    val id get() = this["ID"]
    val by get() = this["Submitter Name"].ifBlank { this["Submitted By"].substringBefore('@') }
    fun number(key: String): Long? = this[key].replace(",", "").replace(".", "").trim().toLongOrNull()
}

object Records {
    val dateFmt: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val stampFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun now(): String = LocalDateTime.now().format(stampFmt)
    fun today(): String = LocalDate.now().format(dateFmt)

    /** Parses yyyy-MM-dd (and the yyyy-MM-dd HH:mm stamps) leniently; null when a person typed something else. */
    fun parseDate(s: String): LocalDate? = runCatching { LocalDate.parse(s.take(10), dateFmt) }.getOrNull()
}

/** Who may do what. Mirrors canEdit_ in backend/Code.gs, which has the final say. */
object Access {
    private val jakarta: ZoneId = ZoneId.of("Asia/Jakarta")
    private val stampFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun isAdmin(user: User) = user.role == "Super Admin" || user.role == "Admin"
    fun isClient(user: User) = user.role == "Client"

    /**
     * Super Admins and Admins edit any record (clients: Super Admins only). Employees edit their own records for
     * [User.editWindowHours] after adding them, and ideas only while they are still New.
     */
    fun canEdit(user: User, tab: RecordTab, row: SheetRow): Boolean = when {
        isClient(user) -> false
        tab == RecordTab.CLIENTS -> user.role == "Super Admin"
        tab == RecordTab.CALENDAR -> isAdmin(user)
        isAdmin(user) -> true
        !row["Submitted By"].equals(user.key, ignoreCase = true) -> false
        tab == RecordTab.IDEAS && row["Status"].isNotBlank() && row["Status"] != "New" -> false
        else -> within(row["Submitted At"], user.editWindowHours)
    }

    private fun within(stamp: String, hours: Int): Boolean {
        val at = runCatching { LocalDateTime.parse(stamp.take(16), stampFmt).atZone(jakarta) }.getOrNull() ?: return false
        return at.plusHours(hours.toLong()).isAfter(ZonedDateTime.now(jakarta))
    }

    /** Active client names from the Clients tab, for the pickers on forms. */
    fun clientNames(rows: List<SheetRow>): List<String> =
        rows.filter { !Regex("^(false|no|n|0)$", RegexOption.IGNORE_CASE).matches(it["Active"]) }
            .map { it["Name"] }.filter { it.isNotBlank() }.distinct().sortedBy { it.lowercase() }
}

object Choices {
    val platforms = listOf("Instagram", "TikTok", "YouTube", "Facebook", "X", "LinkedIn", "Threads", "Website", "Podcast", "Other")
    val contentFormats = listOf("Long-form", "Short-form", "Carousel / Post", "Story", "Live", "Article")
    val ideaCategories = listOf("Long-form", "Short-form", "Program", "Offline event")
    val ideaStatuses = listOf("New", "Approved", "In production", "Published", "Rejected")
    /**
     * Built-in topic tags (English, Indonesian), tech and lifestyle first, then FMCG; the Sheet's Topics tab overrides
     * these once loaded. Every word starts with a capital, in both languages.
     */
    val defaultTopics = listOf(
        "Tech" to "Teknologi", "Gadgets & Devices" to "Gadget & Perangkat", "Apps & Digital Services" to "Aplikasi & Layanan Digital",
        "Gaming" to "Gaming", "Lifestyle" to "Gaya Hidup", "Fashion & Beauty" to "Fashion & Kecantikan",
        "Entertainment & Pop Culture" to "Hiburan & Budaya Pop", "Music" to "Musik", "Movies & TV" to "Film & TV",
        "Travel" to "Travel", "Sports" to "Olahraga", "Health & Fitness" to "Kesehatan & Kebugaran", "Automotive" to "Otomotif",
        "Business & Finance" to "Bisnis & Keuangan", "Education" to "Edukasi", "Food" to "Kuliner",
        "Parenting & Family" to "Parenting & Keluarga", "Pets & Animals" to "Hewan Peliharaan & Satwa", "Comedy" to "Komedi",
        "Arts" to "Seni", "Culture & Heritage" to "Budaya & Warisan", "Religion & Spirituality" to "Religi & Spiritualitas",
        "News & Current Affairs" to "Berita & Isu Terkini", "Environment" to "Lingkungan", "DIY & Crafts" to "DIY & Kerajinan",
        "Others" to "Lainnya",
    )
    val referenceTypes = listOf("Link", "Image", "Video")
    val referenceCategories = listOf("Visual", "Copywriting", "Format", "Editing", "Music / Audio", "Campaign", "Event", "Other")
    val momentum = listOf("Rising", "Peaking", "Fading")
    /** Why a find was saved: a competitor's move, a market signal, or plain inspiration. */
    val findTypes = listOf("Competitor", "Market", "Inspiration")
    val confidence = listOf("Low", "Medium", "High")
    /**
     * Calendar types as stored in the Sheet (English); the app shows the Indonesian names from ui/I18n.kt
     * (Hari Libur Nasional, Cuti Bersama, Hari Kebangsaan, Promo Belanja…). Mirrors the list in backend/Code.gs.
     */
    val calendarTypes = listOf(
        "National Holiday", "Joint Leave", "National Day", "Shopping Promo", "Payday", "Season", "Global Holiday", "Global Day", "Client Date",
    )

    /** Types used before December 2026; the backend renames them once, and the app reads them the new way meanwhile. */
    private val oldCalendarTypes = mapOf(
        "Holiday" to "National Holiday", "Retail moment" to "National Day", "Twin date" to "Shopping Promo",
        "Shopping day" to "Shopping Promo", "Client date" to "Client Date",
    )

    fun calendarType(stored: String): String = oldCalendarTypes[stored.trim()] ?: stored.trim()
}
