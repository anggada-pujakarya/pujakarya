package com.pujakarya.tracker.metrics

import kotlin.math.abs
import kotlin.math.roundToLong

/** One line of text read from a screenshot, with its box in image pixels. */
data class TextLine(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val cx get() = (left + right) / 2.0
    val cy get() = (top + bottom) / 2.0
    val height get() = (bottom - top).coerceAtLeast(1)
}

/**
 * Turns the text of an insights screenshot (Instagram, TikTok, YouTube, Facebook, X…, in English or
 * Indonesian) into the metric columns of the Performance tab.
 *
 * Each label ("Likes", "Suka", "Accounts reached"…) is paired with the number on the same line, or
 * else with the nearest number beside, above or below it. Numbers like 1,234 / 1.234 / 1.2K / 1,2 rb /
 * 3,4 jt are understood. Nothing is saved: the form is filled and the person checks it.
 */
object MetricParser {
    const val WATCH_TIME = "Watch Time"

    /** Checked in order, so the longer, more specific labels win. */
    private val LABELS: List<Pair<String, List<String>>> = listOf(
        WATCH_TIME to listOf(
            "watch time", "average watch time", "avg. view duration", "average view duration", "total play time",
            "waktu tonton", "rata-rata waktu tonton", "durasi tonton", "total waktu putar", "durasi rata-rata",
        ),
        "Reach" to listOf(
            "accounts reached", "reach", "unique viewers", "unique viewer", "people reached",
            "akun yang dijangkau", "akun dijangkau", "jangkauan", "penonton unik", "orang yang dijangkau",
        ),
        "Views" to listOf(
            "video views", "views", "plays", "impressions", "post views",
            "tayangan", "penayangan", "ditonton", "diputar", "kali dilihat", "impresi",
        ),
        "Likes" to listOf("likes", "like", "reactions", "suka", "reaksi", "disukai"),
        "Comments" to listOf("comments", "comment", "replies", "komentar", "balasan"),
        "Shares" to listOf("shares", "share", "reposts", "retweets", "dibagikan", "bagikan", "membagikan", "kiriman ulang"),
        "Saves" to listOf("saves", "saved", "bookmarks", "favorites", "disimpan", "simpan", "favorit", "markah"),
    )

    /** Lines that look like a metric label but are something else. */
    private val IGNORE = listOf("profile", "profil", "follow", "pengikut", "link", "tautan", "website", "situs", "%", "rate", "tingkat")

    private val NUMBER = Regex(
        """(?<![\w:])([+]?\d{1,3}(?:[.,\s]\d{3})+|[+]?\d+(?:[.,]\d+)?)\s*(k|rb|ribu|m|jt|juta|mn|b|mlr|miliar)?(?![\w:%])""",
        RegexOption.IGNORE_CASE,
    )
    private val NUMBER_ONLY = Regex("""^\s*${NUMBER.pattern}\s*$""", RegexOption.IGNORE_CASE)
    private val TIME_VALUE = Regex(
        """(\d+:\d{2}(?::\d{2})?|\d+(?:[.,]\d+)?\s*(?:h|j|jam|hr|hrs|hours|m|min|mnt|menit|s|sec|dtk|detik)\b(?:\s*\d+\s*(?:m|min|mnt|menit|s|sec|dtk|detik)\b)*)""",
        RegexOption.IGNORE_CASE,
    )

    /** Parses one number as shown in an app: "1,234", "1.234", "1.2K", "1,2 rb", "3,4 jt", "12". */
    fun parseNumber(raw: String): Long? {
        val m = NUMBER_ONLY.matchEntire(raw.trim()) ?: return null
        val digits = m.groupValues[1].removePrefix("+")
        val suffix = m.groupValues[2].lowercase()
        val mult = when (suffix) {
            "k", "rb", "ribu" -> 1_000.0
            "m", "jt", "juta", "mn" -> 1_000_000.0
            "b", "mlr", "miliar" -> 1_000_000_000.0
            else -> 1.0
        }
        val grouped = Regex("""^\d{1,3}(?:[.,\s]\d{3})+$""")
        val value = if (suffix.isEmpty() && grouped.matches(digits)) {
            digits.filter { it.isDigit() }.toDouble()
        } else {
            digits.replace(" ", "").replace(',', '.').let { s ->
                // "1.234.5" can't happen after the grouped check; keep the last separator as the decimal point.
                val last = s.lastIndexOf('.')
                if (last < 0) s else s.substring(0, last).replace(".", "") + s.substring(last)
            }.toDoubleOrNull() ?: return null
        }
        return (value * mult).roundToLong()
    }

    private fun labelOf(text: String): Pair<String, String>? {
        val lower = text.lowercase()
        if (IGNORE.any { lower.contains(it) }) return null
        for ((field, words) in LABELS) {
            val hit = words.firstOrNull { w -> Regex("""(?<![\p{L}])${Regex.escape(w)}(?![\p{L}])""").containsMatchIn(lower) }
            if (hit != null) return field to hit
        }
        return null
    }

    /** The value written on the label's own line, if any ("1,234 likes", "Likes 1.2K", "Watch time 12h 3m"). */
    private fun inlineValue(field: String, text: String, label: String): String? {
        val rest = text.lowercase().replaceFirst(label, " ")
        return if (field == WATCH_TIME) {
            TIME_VALUE.find(rest)?.value?.trim()
        } else {
            NUMBER.findAll(rest).map { it.value.trim() }.firstOrNull { parseNumber(it) != null }
        }
    }

    private fun isValueLine(field: String, text: String): Boolean =
        if (field == WATCH_TIME) TIME_VALUE.matches(text.trim()) || parseNumber(text) != null
        else parseNumber(text) != null

    /** How far a value line is from a label line, or null if it isn't beside, above or below it. */
    private fun distance(label: TextLine, value: TextLine): Double? {
        val h = maxOf(label.height, value.height).toDouble()
        val sameRow = value.top < label.bottom && value.bottom > label.top
        val sameColumn = value.left < label.right + h && value.right > label.left - h
        val dx = abs(value.cx - label.cx)
        val dy = abs(value.cy - label.cy)
        return when {
            sameRow -> dx / 3 // values on the same row are usually right next to their label
            sameColumn && dy <= h * 3.5 -> dy
            else -> null
        }
    }

    /**
     * Reads the metrics out of the screenshot's lines. Returns field → value, where the counts are
     * plain digits ("1234") and Watch Time is the text as shown ("12h 3m", "0:38").
     */
    fun parse(lines: List<TextLine>): Map<String, String> {
        val found = linkedMapOf<String, String>()
        val labels = mutableListOf<Triple<String, TextLine, String>>()
        lines.forEach { line ->
            val (field, word) = labelOf(line.text) ?: return@forEach
            if (field in found || labels.any { it.first == field }) return@forEach
            val inline = inlineValue(field, line.text, word)
            if (inline != null) {
                found[field] = if (field == WATCH_TIME) inline else parseNumber(inline)?.toString() ?: return@forEach
            } else {
                labels += Triple(field, line, word)
            }
        }
        // Pair the remaining labels with free-standing numbers, closest pairs first, each number used once.
        val used = mutableSetOf<TextLine>()
        val pairs = labels.filter { it.first !in found }.flatMap { (field, label, _) ->
            lines.filter { it !== label && labelOf(it.text) == null && isValueLine(field, it.text) }
                .mapNotNull { v -> distance(label, v)?.let { d -> Triple(field, v, d) } }
        }.sortedBy { it.third }
        for ((field, v, _) in pairs) {
            if (field in found || v in used) continue
            val value = if (field == WATCH_TIME) v.text.trim() else parseNumber(v.text)?.toString() ?: continue
            found[field] = value
            used += v
        }
        return found
    }
}
