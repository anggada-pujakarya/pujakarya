package com.pujakarya.tracker.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** One tab per record type in the company Google Sheet (column names are defined in backend/Code.gs). */
enum class RecordTab(val title: String) {
    CONTENT("Content"),
    PERFORMANCE("Performance"),
    REFERENCES("References"),
    IDEAS("Ideas"),
    TRENDS("Trends"),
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

object Choices {
    val platforms = listOf("Instagram", "TikTok", "YouTube", "Facebook", "X", "LinkedIn", "Threads", "Website", "Podcast", "Other")
    val contentFormats = listOf("Long-form", "Short-form", "Carousel / Post", "Story", "Live", "Article")
    val ideaCategories = listOf("Long-form", "Short-form", "Program", "Offline event")
    val ideaStatuses = listOf("New", "Approved", "In production", "Published", "Rejected")
    /** Built-in topic tags (English, Indonesian); the Sheet's Topics tab overrides these once loaded. */
    val defaultTopics = listOf(
        "Tech" to "Teknologi", "Arts" to "Seni", "Lifestyle" to "Gaya hidup", "Comedy" to "Komedi", "Travel" to "Travel",
        "Food" to "Kuliner", "Sports" to "Olahraga", "Fashion & Beauty" to "Fashion & Kecantikan",
        "Health & Fitness" to "Kesehatan & Kebugaran", "Music" to "Musik", "Gaming" to "Gaming", "Education" to "Edukasi",
        "Business & Finance" to "Bisnis & Keuangan", "Entertainment & Pop Culture" to "Hiburan & Budaya Pop",
        "News & Current Affairs" to "Berita & Isu Terkini", "Parenting & Family" to "Parenting & Keluarga",
        "Pets & Animals" to "Hewan Peliharaan & Satwa", "Automotive" to "Otomotif", "Religion & Spirituality" to "Religi & Spiritualitas",
        "Culture & Heritage" to "Budaya & Warisan", "Environment" to "Lingkungan", "DIY & Crafts" to "DIY & Kerajinan",
        "Movies & TV" to "Film & TV", "Others" to "Lainnya",
    )
    val referenceTypes = listOf("Link", "Image", "Video")
    val referenceCategories = listOf("Visual", "Copywriting", "Format", "Editing", "Music / Audio", "Campaign", "Event", "Other")
    val momentum = listOf("Rising", "Peaking", "Fading")
}
