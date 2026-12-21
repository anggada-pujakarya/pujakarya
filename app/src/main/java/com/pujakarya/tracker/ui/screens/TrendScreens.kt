package com.pujakarya.tracker.ui.screens

import com.pujakarya.tracker.data.InspirationItem
import com.pujakarya.tracker.ui.InspirationState
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.size
import com.pujakarya.tracker.ui.I18n
import com.pujakarya.tracker.ui.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.Choices
import com.pujakarya.tracker.data.Records
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.ui.SharedPayload
import com.pujakarya.tracker.ui.SubmitState
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.components.ChoiceChips
import com.pujakarya.tracker.ui.components.ClientPicker
import com.pujakarya.tracker.ui.components.EditAction
import com.pujakarya.tracker.ui.components.DateField
import com.pujakarya.tracker.ui.components.EmptyState
import com.pujakarya.tracker.ui.components.ErrorBanner
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.ScreenHeader
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HotTopic(val label: String, val count: Int, val people: Int)

/** Topics and tags that came up most often in the last [days] days, counted across everyone's findings. */
fun hotTopics(rows: List<SheetRow>, days: Long = 7): List<HotTopic> {
    val since = LocalDate.now().minusDays(days - 1)
    val recent = rows.filter { (Records.parseDate(it["Spotted Date"]) ?: LocalDate.MIN) >= since }
    val mentions = mutableMapOf<String, MutableList<SheetRow>>()
    val display = mutableMapOf<String, String>()
    recent.forEach { r ->
        val keys = (listOf(r["Topic"]) + r["Tags"].split(',')).map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }
        keys.map { it.lowercase() }.distinct().forEach { k ->
            mentions.getOrPut(k) { mutableListOf() }.add(r)
            display.putIfAbsent(k, keys.first { it.lowercase() == k })
        }
    }
    return mentions.map { (k, list) -> HotTopic(display.getValue(k), list.size, list.map { it["Submitted By"] }.distinct().size) }
        .sortedWith(compareByDescending<HotTopic> { it.count }.thenByDescending { it.people })
        .take(8)
}

@Composable
fun TrendsScreen(
    trends: TabData,
    onRefresh: () -> Unit,
    onNew: () -> Unit,
    inspiration: InspirationState = InspirationState(),
    onLoadInspiration: (Boolean) -> Unit = {},
    onSaveInspiration: (InspirationItem) -> Unit = {},
    canEdit: (SheetRow) -> Boolean = { false },
    onEdit: (String) -> Unit = {},
) {
    var mode by rememberSaveable { mutableStateOf("Team Finds") }
    var region by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(mode) { if (mode == "Inspiration" && inspiration.feed == null) onLoadInspiration(false) }
    val context = LocalContext.current
    var day by rememberSaveable { mutableStateOf(Records.today()) }
    val date = Records.parseDate(day) ?: LocalDate.now()
    val ofDay = trends.rows.filter { Records.parseDate(it["Spotted Date"]) == date }
    val hot = hotTopics(trends.rows)

    Box(Modifier.fillMaxSize()) {
        AdaptiveList {
            fullItem {
                ScreenHeader("Trends", "What the team is spotting, day by day.") {
                    IconButton(onClick = { if (mode == "Inspiration") onLoadInspiration(true) else onRefresh() }) { Icon(Icons.Outlined.Refresh, t("Refresh")) }
                }
                ChoiceChips(listOf("Team Finds", "Inspiration"), mode, { if (it.isNotBlank()) mode = it }, Modifier.padding(horizontal = 16.dp))
                if (mode == "Team Finds") {
                    if (trends.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                    trends.error?.let { ErrorBanner(it, onRefresh) }
                }
            }
            if (mode == "Inspiration") {
                inspirationItems(inspiration, region, { region = it }, source, { source = it }, { onLoadInspiration(true) }, onSaveInspiration, context)
            } else {
            if (hot.isNotEmpty()) {
                fullItem {
                    SectionLabel("Hot this week", Modifier.padding(horizontal = 20.dp))
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            val max = hot.first().count.coerceAtLeast(1)
                            hot.forEachIndexed { i, topic ->
                                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.width(24.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(topic.label, style = MaterialTheme.typography.titleSmall)
                                        LinearProgressIndicator(
                                            progress = { topic.count.toFloat() / max },
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text("${topic.count}×", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(t("Counted from topics and tags logged in the last 7 days."), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            fullItem {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { day = date.minusDays(1).format(Records.dateFmt) }) { Icon(Icons.Outlined.ChevronLeft, t("Previous day")) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (date == LocalDate.now()) t("Today") else date.format(DateTimeFormatter.ofPattern("EEEE", I18n.locale)),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", I18n.locale)), style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { day = date.plusDays(1).format(Records.dateFmt) }, enabled = date < LocalDate.now()) {
                        Icon(Icons.Outlined.ChevronRight, t("Next day"))
                    }
                }
            }
            if (trends.loaded && ofDay.isEmpty() && trends.error == null) {
                fullItem { EmptyState("Quiet day", "No trends were logged for this date.", if (date == LocalDate.now()) "Log a trend" else null, onNew) }
            }
            items(ofDay, key = { it.id.ifBlank { "row${it.index}" } }) { tr ->
                RecordCard(
                    title = tr["Topic"],
                    meta = listOf(tr["Platform"], tr.by).filter { it.isNotBlank() }.joinToString(" · "),
                    body = listOf(tr["Description"], tr["Why It Matters"].takeIf { it.isNotBlank() }?.let { t("Our angle: {0}", it) }.orEmpty(),
                        tr["Tags"].takeIf { it.isNotBlank() }?.let { "#" + it.replace(", ", " #") }.orEmpty())
                        .filter { it.isNotBlank() }.joinToString("\n"),
                    badge = tr["Momentum"].ifBlank { null },
                    icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    links = listOf(tr["Link"]),
                    badge2 = tr["Client"].ifBlank { null },
                    footer = if (canEdit(tr)) ({ EditAction { onEdit(tr.id) } }) else null,
                    onClick = tr["Link"].takeIf { it.isNotBlank() }?.let { url -> { openUrl(context, url) } },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNew,
            icon = { Icon(Icons.Outlined.Add, null) },
            text = { Text(t("Log a trend")) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

@Composable
fun TrendFormScreen(
    submit: SubmitState,
    shared: SharedPayload?,
    onBack: () -> Unit,
    clients: List<String> = emptyList(),
    /** The trend being edited, or null to log a new one. */
    initial: SheetRow? = null,
    onSubmit: (Map<String, Any?>) -> Unit,
) {
    val editing = initial != null
    var date by rememberSaveable { mutableStateOf(initial?.get("Spotted Date")?.take(10)?.ifBlank { null } ?: Records.today()) }
    var topic by rememberSaveable { mutableStateOf(initial?.get("Topic").orEmpty()) }
    var platform by rememberSaveable { mutableStateOf(initial?.get("Platform").orEmpty()) }
    var link by rememberSaveable { mutableStateOf(initial?.get("Link").orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.get("Description").orEmpty()) }
    var why by rememberSaveable { mutableStateOf(initial?.get("Why It Matters").orEmpty()) }
    var momentum by rememberSaveable { mutableStateOf(initial?.get("Momentum")?.ifBlank { null } ?: "Rising") }
    var tags by rememberSaveable { mutableStateOf(initial?.get("Tags").orEmpty()) }
    var client by rememberSaveable { mutableStateOf(initial?.get("Client").orEmpty()) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val valid = topic.isNotBlank() && platform.isNotBlank()

    LaunchedEffect(shared) {
        if (shared != null) {
            firstUrl(shared.text)?.let { url ->
                link = url
                platform = guessPlatform(url) ?: platform
            }
            val rest = shared.text?.let { t -> firstUrl(t)?.let { t.replace(it, "") } ?: t }?.trim().orEmpty()
            if (rest.isNotBlank() && description.isBlank()) description = rest
            shared.title?.takeIf { it.isNotBlank() && topic.isBlank() }?.let { topic = it }
        }
    }

    FormPage(if (editing) "Edit trend" else "Log a trend", onBack) {
        Hint("Something blowing up on your feed today? A sound, format, meme, topic or challenge.")
        Spacer(Modifier.height(6.dp))
        ClientPicker(clients, client) { client = it }
        DateField("Spotted On", date, { date = it })
        Field("Trend/Topic", topic, { topic = it }, isError = tried && topic.isBlank(), placeholder = "e.g. \"POV: anak kos\" audio")
        SectionLabel("Where")
        ChoiceChips(Choices.platforms, platform, { platform = it })
        Spacer(Modifier.height(6.dp))
        Field("Example Link", link, { link = it }, keyboard = KeyboardType.Uri, placeholder = "https://")
        Field("What's Happening", description, { description = it }, singleLine = false, minLines = 3)
        Field("How could we ride this wave?", why, { why = it }, singleLine = false, minLines = 2, placeholder = "Your wildest take: a hook, a collab, a format twist…")
        SectionLabel("Momentum")
        ChoiceChips(Choices.momentum, momentum, { momentum = it })
        Spacer(Modifier.height(6.dp))
        Field("Tags", tags, { tags = it }, placeholder = "comma separated, e.g. audio, meme, ramadan")
        if (tried && !valid) Text(t("Add the trend and where you saw it."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (editing) "Save changes" else "Save trend", submit.busy, submit.progress) {
            tried = true
            if (valid) onSubmit(
                mapOf(
                    "Spotted Date" to date, "Topic" to topic.trim(), "Platform" to platform, "Link" to link.trim(),
                    "Description" to description.trim(), "Why It Matters" to why.trim(), "Momentum" to momentum,
                    "Tags" to tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.joinToString(", "),
                    "Title" to topic.trim(), "Client" to client,
                ),
            )
        }
    }
}

fun guessPlatform(url: String): String? {
    val u = url.lowercase()
    return when {
        "instagram.com" in u -> "Instagram"
        "tiktok.com" in u -> "TikTok"
        "youtube.com" in u || "youtu.be" in u -> "YouTube"
        "facebook.com" in u || "fb.watch" in u -> "Facebook"
        "x.com" in u || "twitter.com" in u -> "X"
        "linkedin.com" in u -> "LinkedIn"
        "threads.net" in u || "threads.com" in u -> "Threads"
        else -> null
    }
}

private val INSPIRATION_SOURCES = listOf("Google Trends", "Google News", "YouTube", "Wikipedia")

/** The Inspiration tab: what's trending in Indonesia and the world, ready to save as a team trend. */
private fun LazyGridScope.inspirationItems(
    state: InspirationState,
    region: String, onRegion: (String) -> Unit,
    source: String, onSource: (String) -> Unit,
    onRetry: () -> Unit,
    onSave: (InspirationItem) -> Unit,
    context: android.content.Context,
) {
    val all = state.feed?.items.orEmpty()
    val shown = all.filter { (region.isBlank() || it.region == region) && (source.isBlank() || it.source == source) }
    fullItem {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Hint(t("Fresh from Google Trends, Google News, YouTube and Wikipedia. Spot something we could ride? Save it as a trend."))
            Spacer(Modifier.height(6.dp))
            ChoiceChips(listOf("Indonesia", "World"), region, onRegion, allowNone = true)
            ChoiceChips(INSPIRATION_SOURCES.filter { s -> all.any { it.source == s } }, source, onSource, allowNone = true)
            state.feed?.fetchedAt?.takeIf { it.isNotBlank() }?.let { Hint(t("Updated {0} WIB", it)) }
        }
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp))
        state.error?.let { ErrorBanner(it, onRetry) }
    }
    if (!state.loading && state.feed != null && shown.isEmpty()) {
        fullItem { EmptyState("Nothing here yet", "The feed refreshes every few hours. Pull it again in a bit.", null) {} }
    }
    items(shown, key = { "${it.source}|${it.region}|${it.title}|${it.link}" }) { item ->
        RecordCard(
            title = item.title,
            meta = listOf(t(item.source), t(item.region), item.signal).filter { it.isNotBlank() }.joinToString(" · "),
            body = item.detail.ifBlank { null },
            icon = when (item.source) {
                "Google Trends" -> Icons.AutoMirrored.Outlined.TrendingUp
                "Google News" -> Icons.Outlined.Newspaper
                "YouTube" -> Icons.Outlined.SmartDisplay
                else -> Icons.AutoMirrored.Outlined.MenuBook
            },
            links = listOf(item.link),
            onClick = item.link.takeIf { it.isNotBlank() }?.let { url -> { openUrl(context, url) } },
            footer = {
                TextButton(onClick = { onSave(item) }) {
                    Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t("Save as trend"))
                }
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
        )
    }
}
