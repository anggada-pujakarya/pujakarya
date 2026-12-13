package com.pujakarya.tracker.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
fun TrendsScreen(trends: TabData, onRefresh: () -> Unit, onNew: () -> Unit) {
    val context = LocalContext.current
    var day by rememberSaveable { mutableStateOf(Records.today()) }
    val date = Records.parseDate(day) ?: LocalDate.now()
    val ofDay = trends.rows.filter { Records.parseDate(it["Spotted Date"]) == date }
    val hot = hotTopics(trends.rows)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                ScreenHeader("Trends", "What the team is spotting, day by day.") {
                    IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Refresh") }
                }
                if (trends.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                trends.error?.let { ErrorBanner(it, onRefresh) }
            }
            if (hot.isNotEmpty()) {
                item {
                    SectionLabel("Hot this week", Modifier.padding(horizontal = 20.dp))
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            val max = hot.first().count.coerceAtLeast(1)
                            hot.forEachIndexed { i, t ->
                                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.width(24.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t.label, style = MaterialTheme.typography.titleSmall)
                                        LinearProgressIndicator(
                                            progress = { t.count.toFloat() / max },
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text("${t.count}×", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text("Counted from topics and tags logged in the last 7 days.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { day = date.minusDays(1).format(Records.dateFmt) }) { Icon(Icons.Outlined.ChevronLeft, "Previous day") }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (date == LocalDate.now()) "Today" else date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())), style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { day = date.plusDays(1).format(Records.dateFmt) }, enabled = date < LocalDate.now()) {
                        Icon(Icons.Outlined.ChevronRight, "Next day")
                    }
                }
            }
            if (trends.loaded && ofDay.isEmpty() && trends.error == null) {
                item { EmptyState("Quiet day", "No trends were logged for this date.", if (date == LocalDate.now()) "Log a trend" else null, onNew) }
            }
            items(ofDay, key = { it.id.ifBlank { "row${it.rowNumber}" } }) { t ->
                RecordCard(
                    title = t["Topic"],
                    meta = listOf(t["Platform"], t.by).filter { it.isNotBlank() }.joinToString(" · "),
                    body = listOf(t["Description"], t["Why It Matters"].takeIf { it.isNotBlank() }?.let { "Why: $it" }.orEmpty(),
                        t["Tags"].takeIf { it.isNotBlank() }?.let { "#" + it.replace(", ", " #") }.orEmpty())
                        .filter { it.isNotBlank() }.joinToString("\n"),
                    badge = t["Momentum"].ifBlank { null },
                    icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    onClick = t["Link"].takeIf { it.isNotBlank() }?.let { url -> { openUrl(context, url) } },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNew,
            icon = { Icon(Icons.Outlined.Add, null) },
            text = { Text("Log a trend") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

@Composable
fun TrendFormScreen(submit: SubmitState, shared: SharedPayload?, onBack: () -> Unit, onSubmit: (Map<String, Any?>) -> Unit) {
    var date by rememberSaveable { mutableStateOf(Records.today()) }
    var topic by rememberSaveable { mutableStateOf("") }
    var platform by rememberSaveable { mutableStateOf("") }
    var link by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var why by rememberSaveable { mutableStateOf("") }
    var momentum by rememberSaveable { mutableStateOf("Rising") }
    var tags by rememberSaveable { mutableStateOf("") }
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
        }
    }

    FormPage("Log a trend", onBack) {
        Hint("Something blowing up on your feed today? A sound, format, meme, topic or challenge.")
        Spacer(Modifier.height(6.dp))
        DateField("Spotted on", date, { date = it })
        Field("Trend / topic", topic, { topic = it }, isError = tried && topic.isBlank(), placeholder = "e.g. \"POV: anak kos\" audio")
        SectionLabel("Where")
        ChoiceChips(Choices.platforms, platform, { platform = it })
        Spacer(Modifier.height(6.dp))
        Field("Example link", link, { link = it }, keyboard = KeyboardType.Uri, placeholder = "https://")
        Field("What's happening", description, { description = it }, singleLine = false, minLines = 3)
        Field("Why it matters for us", why, { why = it }, singleLine = false, minLines = 2, placeholder = "How could PUJAKARYA ride it?")
        SectionLabel("Momentum")
        ChoiceChips(Choices.momentum, momentum, { momentum = it })
        Spacer(Modifier.height(6.dp))
        Field("Tags", tags, { tags = it }, placeholder = "comma separated, e.g. audio, meme, ramadan")
        if (tried && !valid) Text("Add the trend and where you saw it.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton("Save trend", submit.busy, submit.progress) {
            tried = true
            if (valid) onSubmit(
                mapOf(
                    "Spotted Date" to date, "Topic" to topic.trim(), "Platform" to platform, "Link" to link.trim(),
                    "Description" to description.trim(), "Why It Matters" to why.trim(), "Momentum" to momentum,
                    "Tags" to tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.joinToString(", "),
                    "Title" to topic.trim(),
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
