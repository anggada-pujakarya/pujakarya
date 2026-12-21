package com.pujakarya.tracker.data

import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// The team flow: Spot (Radar) → Understand (Insights) → Propose (Ideas) → Make (Content) → Report (results per client).
// Plain logic here, so it can be unit tested without a phone.

private val OFF = Regex("^(false|no|n|0)$", RegexOption.IGNORE_CASE)
private val ON = Regex("^(true|yes|y|1)$", RegexOption.IGNORE_CASE)

fun isOn(value: String) = ON.matches(value.trim())

/** One row of the Calendar tab, read as dates. A moment without an end date lasts one day. */
data class Moment(val row: SheetRow, val start: LocalDate, val end: LocalDate) {
    val title get() = row["Moment"]
    val client get() = row["Client"]
    /** 0 while the moment is on. */
    fun daysUntil(today: LocalDate): Long = if (today.isBefore(start)) ChronoUnit.DAYS.between(today, start) else 0
    fun isOn(today: LocalDate) = !today.isBefore(start) && !today.isAfter(end)
}

object Moments {
    /**
     * Active Calendar moments that haven't ended by [today], soonest first.
     * With a [client], only shared moments (no Client) and that brand's own; with null, all of them.
     */
    fun upcoming(rows: List<SheetRow>, today: LocalDate, client: String? = null): List<Moment> =
        rows.asSequence()
            .filter { !OFF.matches(it["Active"]) }
            .filter { client == null || it["Client"].isBlank() || it["Client"].equals(client, ignoreCase = true) }
            .mapNotNull { r ->
                val start = Records.parseDate(r["Date"]) ?: return@mapNotNull null
                val end = Records.parseDate(r["End Date"])?.takeIf { !it.isBefore(start) } ?: start
                Moment(r, start, end)
            }
            .filter { !it.end.isBefore(today) }
            .sortedWith(compareBy<Moment>({ it.start }, { it.title.lowercase() }))
            .toList()
}

/** A client's published content and how it did, from each post's latest metrics. */
data class ClientResults(
    val posts: Int,
    val measured: Int,
    val views: Long,
    val reach: Long,
    val engagements: Long,
    /** Best posts by views, with their latest metrics. */
    val top: List<Pair<SheetRow, SheetRow>>,
) {
    /** Likes, comments, shares and saves over reach, in percent. Null when no reach was logged. */
    val engagementRate: Double? get() = if (reach > 0) engagements * 100.0 / reach else null
}

object Results {
    /** The latest Performance row for each Content ID. */
    fun latest(perf: List<SheetRow>): Map<String, SheetRow> =
        perf.filter { it["Content ID"].isNotBlank() }.groupBy { it["Content ID"] }.mapValues { (_, rows) ->
            rows.maxBy { it["Metric Date"].ifBlank { it["Submitted At"] } + it["Submitted At"] }
        }

    fun engagements(p: SheetRow): Long = listOf("Likes", "Comments", "Shares", "Saves").sumOf { p.number(it) ?: 0L }

    fun forClient(client: String, content: List<SheetRow>, perf: List<SheetRow>): ClientResults {
        val posts = content.filter { it["Client"].equals(client, ignoreCase = true) }
        val latest = latest(perf)
        val measured = posts.mapNotNull { c -> latest[c.id]?.let { c to it } }
        return ClientResults(
            posts = posts.size,
            measured = measured.size,
            views = measured.sumOf { it.second.number("Views") ?: 0L },
            reach = measured.sumOf { it.second.number("Reach") ?: 0L },
            engagements = measured.sumOf { engagements(it.second) },
            top = measured.sortedByDescending { it.second.number("Views") ?: 0L }.take(3),
        )
    }
}

/** One-tap links to free, official research tools, set to Indonesia. */
data class ResearchTool(val name: String, val purpose: String, val url: String)

object ResearchTools {
    private fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")
    private const val META = "https://www.facebook.com/ads/library/?active_status=active&ad_type=all&country=ID&media_type=all"

    /** The Alat Riset shelf: tech and lifestyle checks first, then ads and search, then FMCG checks. */
    val shelf = listOf(
        ResearchTool("Cek TKDN", "Check a phone, laptop or other tech product's local content (TKDN) certificate at Kemenperin",
            "https://tkdn.kemenperin.go.id/"),
        ResearchTool("Cek Sertifikat Postel", "Check that a phone or device is certified by SDPPI (Komdigi); new models often show up here before launch",
            "https://sertifikasi.postel.go.id/"),
        ResearchTool("Google Trends Indonesia", "What Indonesia is searching for right now", "https://trends.google.com/trending?geo=ID"),
        ResearchTool("Meta Ad Library", "Ads running now on Facebook and Instagram in Indonesia", META),
        ResearchTool("TikTok Top Ads", "Best-performing TikTok ads in Indonesia (Creative Center)",
            "https://ads.tiktok.com/business/creativecenter/inspiration/topads/pc/en?region=ID&period=30"),
        ResearchTool("Cek BPOM", "Check that a food, drug or cosmetic is registered with BPOM", "https://cekbpom.pom.go.id/"),
        ResearchTool("Cek Sertifikat Halal", "Look up a producer's halal certificate (BPJPH)", "https://bpjph.halal.go.id/cari/sertifikat"),
    )

    /** Meta Ad Library search for a brand's ads in Indonesia. */
    fun metaAds(query: String) = "$META&q=${enc(query)}&search_type=keyword_unordered"

    /** Google Trends interest over time in Indonesia, up to five terms side by side. */
    fun compareTrends(terms: List<String>) =
        "https://trends.google.com/trends/explore?geo=ID&q=" + terms.filter { it.isNotBlank() }.take(5).joinToString(",") { enc(it) }

    private val TECH = Regex(
        "\\b(tech|teknologi|gadgets?|smartphones?|ponsel|hp|handphone|laptops?|pc|komputer|computers?|elektronik|electronics?|" +
            "telco|telekomunikasi|operator|seluler|internet|apps?|aplikasi|software|ai|cloud|devices?|perangkat|wearables?|" +
            "gaming|games?|tablets?|tv|audio|kamera|cameras?|e-?commerce|fintech|super ?app)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val FMCG = Regex(
        "\\b(fmcg|food|makanan|minuman|beverages?|drinks?|snacks?|kopi|coffee|teh|tea|susu|milk|skincare|kosmetik|cosmetics?|" +
            "beauty|kecantikan|personal care|perawatan|obat|herbal|suplemen|supplements?|frozen|bumbu|mie|noodles?|" +
            "restoran|restaurants?|kuliner|f&b|fnb)\\b",
        RegexOption.IGNORE_CASE,
    )

    /** A client whose Category reads like tech (phones, apps, telco, electronics): TKDN and Postel checks come first. */
    fun isTech(category: String) = TECH.containsMatchIn(category)

    /** A client whose Category reads like FMCG (food, drinks, skincare): BPOM and halal checks apply. */
    fun isFmcg(category: String) = FMCG.containsMatchIn(category)

    fun tool(name: String) = shelf.first { it.name == name }

    fun halal(producer: String) = "https://bpjph.halal.go.id/cari/sertifikat?produsen=${enc(producer)}"

    fun news(query: String) = "https://news.google.com/search?q=${enc(query)}&hl=id&gl=ID&ceid=ID:id"

    /** A Competitors or Category cell ("A, B; C" or one per line) as names. */
    fun names(cell: String): List<String> = cell.split(',', ';', '\n').map { it.trim() }.filter { it.isNotBlank() }
}

/** What a link's own platform says about it. */
data class LinkPreview(val title: String, val author: String, val thumbnail: String)

object LinkPreviews {
    private fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")

    /** The free oEmbed endpoint for YouTube and TikTok links; null for anything else (Instagram's needs a key). */
    fun endpoint(url: String): String? {
        val host = runCatching { URI(url.trim()).host.orEmpty() }.getOrDefault("").lowercase().removePrefix("www.").removePrefix("m.")
        return when {
            host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com") -> "https://www.youtube.com/oembed?format=json&url=${enc(url)}"
            host == "tiktok.com" || host.endsWith(".tiktok.com") -> "https://www.tiktok.com/oembed?url=${enc(url)}"
            else -> null
        }
    }

    fun parse(json: String): LinkPreview? = runCatching {
        val o = JSONObject(json)
        LinkPreview(o.optString("title").trim(), o.optString("author_name").trim(), o.optString("thumbnail_url").trim())
    }.getOrNull()?.takeIf { it.title.isNotBlank() }
}

/**
 * "Copy for Claude": a client's evidence as clean text to paste into Claude, which drafts briefs and ideas outside the app.
 * Leaves out contact emails and who on the team logged what.
 */
object ClaudePack {
    private const val MAX = 280

    private fun clip(s: String) = s.replace(Regex("\\s+"), " ").trim().let { if (it.length > MAX) it.take(MAX - 1).trimEnd() + "…" else it }
    private fun join(vararg parts: String) = parts.map { clip(it) }.filter { it.isNotBlank() }.joinToString(" · ")

    /**
     * [client] is the brand's name, or null for general market finds that aren't tagged to any client.
     * [tabs] holds the rows of each tab as the app has them (newest first).
     */
    fun build(
        client: String?,
        tabs: Map<RecordTab, List<SheetRow>>,
        inspiration: List<InspirationItem>,
        today: LocalDate,
    ): String {
        fun rows(tab: RecordTab) = tabs[tab].orEmpty().filter { r ->
            if (client == null) r["Client"].isBlank() else r["Client"].equals(client, ignoreCase = true)
        }
        val name = client ?: "the Indonesian market"
        val out = StringBuilder()
        out.appendLine("# PUJAKARYA evidence pack: $name (${today})")
        out.appendLine()
        out.appendLine("PUJAKARYA is a creative agency in Indonesia. Below is what our team has collected about $name. " +
            "Work only from this evidence, cite the item you rely on, and say clearly when something is your guess. " +
            "Answer in the language I write to you in.")
        out.appendLine()
        out.appendLine("Start by asking what I need, or pick one:")
        out.appendLine("- Spot three opportunities for the next 30 days, each tied to evidence below.")
        out.appendLine("- Draft five content ideas, each with a hook, format, platform and the insight behind it.")
        out.appendLine("- Turn the insights into a one-page brief we can send the client.")

        if (client != null) {
            val c = tabs[RecordTab.CLIENTS].orEmpty().firstOrNull { it["Name"].equals(client, ignoreCase = true) }
            out.appendLine()
            out.appendLine("## Client")
            out.appendLine("- Name: $client")
            if (c != null) {
                listOf("Category", "Competitors", "Priority Channels", "Regions", "Notes").forEach { k ->
                    if (c[k].isNotBlank()) out.appendLine("- $k: ${clip(c[k])}")
                }
            }
        }

        val moments = Moments.upcoming(tabs[RecordTab.CALENDAR].orEmpty(), today, client).filter { it.start <= today.plusDays(60) }
        if (moments.isNotEmpty()) {
            out.appendLine()
            out.appendLine("## Coming up (next 60 days)")
            moments.take(12).forEach { m ->
                val dates = if (m.end != m.start) "${m.start} to ${m.end}" else "${m.start}"
                out.appendLine("- $dates: ${join(m.title, m.row["Indonesian"].takeIf { it != m.title }.orEmpty(), m.row["Type"], m.row["Notes"])}")
            }
        }

        val insights = rows(RecordTab.INSIGHTS).take(10)
        if (insights.isNotEmpty()) {
            out.appendLine()
            out.appendLine("## Insights")
            insights.forEach { r ->
                out.appendLine("- ${clip(r["Title"])} (${join(r["Observed Date"].ifBlank { r["Submitted At"].take(10) }, r["Confidence"].takeIf { it.isNotBlank() }?.let { "$it confidence" }.orEmpty())})")
                if (r["What We Saw"].isNotBlank()) out.appendLine("  - Saw: ${clip(r["What We Saw"])}")
                if (r["What It Means"].isNotBlank()) out.appendLine("  - Means: ${clip(r["What It Means"])}")
                if (r["Test To Run"].isNotBlank()) out.appendLine("  - Test: ${clip(r["Test To Run"])}")
                if (r["How To Judge"].isNotBlank()) out.appendLine("  - Judge by: ${clip(r["How To Judge"])}")
                val links = r["Source Links"].lines().mapNotNull { l -> l.trim().takeIf { it.startsWith("http") } }
                if (links.isNotEmpty()) out.appendLine("  - Sources: ${links.take(3).joinToString(" ")}")
            }
        }

        val finds = rows(RecordTab.TRENDS).take(15)
        if (finds.isNotEmpty()) {
            out.appendLine()
            out.appendLine("## Team finds (trends the team spotted)")
            finds.forEach { r ->
                out.appendLine("- ${join(r["Spotted Date"], r["Topic"], r["Platform"], r["Find Type"], r["Momentum"])}")
                if (r["Description"].isNotBlank()) out.appendLine("  - What's happening: ${clip(r["Description"])}")
                if (r["Why It Matters"].isNotBlank()) out.appendLine("  - Our angle: ${clip(r["Why It Matters"])}")
                if (r["Link"].isNotBlank()) out.appendLine("  - ${r["Link"].trim()}")
            }
        }

        val saved = rows(RecordTab.REFERENCES).take(10)
        if (saved.isNotEmpty()) {
            out.appendLine()
            out.appendLine("## Saved references")
            saved.forEach { r ->
                out.appendLine("- ${join(r["Title"].ifBlank { r["Link"] }, r["Category"], r["Find Type"])}")
                if (r["Notes"].isNotBlank()) out.appendLine("  - Why: ${clip(r["Notes"])}")
                if (r["Link"].isNotBlank()) out.appendLine("  - ${r["Link"].trim()}")
            }
        }

        val news = inspiration.filter { if (client == null) it.client.isBlank() && it.region == "Indonesia" else it.client.equals(client, ignoreCase = true) }.take(10)
        if (news.isNotEmpty()) {
            out.appendLine()
            out.appendLine(if (client == null) "## Trending in Indonesia" else "## In the news")
            news.forEach { n -> out.appendLine("- ${join(n.title, n.detail, n.signal)} ${n.link}".trimEnd()) }
        }

        val ideas = rows(RecordTab.IDEAS).take(15)
        if (ideas.isNotEmpty()) {
            out.appendLine()
            out.appendLine("## Ideas so far")
            ideas.forEach { r ->
                out.appendLine("- [${r["Status"].ifBlank { "New" }}] ${join(r["Title"], r["Category"], r["Platforms"])}")
                if (r["Description"].isNotBlank()) out.appendLine("  - ${clip(r["Description"])}")
            }
        }

        if (client != null) {
            val content = tabs[RecordTab.CONTENT].orEmpty()
            val perf = tabs[RecordTab.PERFORMANCE].orEmpty()
            val res = Results.forClient(client, content, perf)
            if (res.posts > 0) {
                val latest = Results.latest(perf)
                out.appendLine()
                out.appendLine("## Published content and results")
                val rate = res.engagementRate?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "n/a"
                out.appendLine("- ${res.posts} posts, ${res.measured} with metrics: ${res.views} views, ${res.reach} reach, engagement rate $rate (likes, comments, shares and saves over reach)")
                rows(RecordTab.CONTENT).take(10).forEach { c ->
                    val p = latest[c.id]
                    val numbers = p?.let { join("${it["Views"].ifBlank { "0" }} views", "${it["Reach"].ifBlank { "0" }} reach", "${Results.engagements(it)} engagements") } ?: "no metrics yet"
                    out.appendLine("- ${join(c["Published Date"], c["Title"], c["Platform"], c["Format"])}: $numbers")
                }
            }
        }

        out.appendLine()
        out.appendLine("(Records describe what people say, never who said it. Keep it that way in anything you write.)")
        return out.toString().trimEnd() + "\n"
    }
}
