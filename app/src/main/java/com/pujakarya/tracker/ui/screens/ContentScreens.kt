package com.pujakarya.tracker.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.rememberCoroutineScope
import com.pujakarya.tracker.metrics.MetricParser
import com.pujakarya.tracker.metrics.ScreenshotReader
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.Card
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.pujakarya.tracker.ui.SubmitState
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.components.ChoiceChips
import com.pujakarya.tracker.ui.components.ClientPicker
import com.pujakarya.tracker.ui.components.DateField
import com.pujakarya.tracker.ui.components.EditAction
import com.pujakarya.tracker.ui.components.EmptyState
import com.pujakarya.tracker.ui.components.ErrorBanner
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.ScreenHeader
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton

/** Latest performance entry per content ID. */
fun latestPerformance(perf: List<SheetRow>): Map<String, SheetRow> =
    perf.groupBy { it["Content ID"] }.mapValues { (_, rows) ->
        rows.maxBy { it["Metric Date"].ifBlank { it["Submitted At"] } + it["Submitted At"] }
    }

@Composable
fun ContentListScreen(
    content: TabData,
    performance: TabData,
    onRefresh: () -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
) {
    var platform by rememberSaveable { mutableStateOf("") }
    val latest = latestPerformance(performance.rows)
    val rows = content.rows.filter { platform.isBlank() || it["Platform"] == platform }

    Box(Modifier.fillMaxSize()) {
        AdaptiveList {
            fullItem {
                ScreenHeader("Content", "Published content, logged as company records.") {
                    IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, t("Refresh")) }
                }
                if (content.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                content.error?.let { ErrorBanner(it, onRefresh) }
                ChoiceChips(Choices.platforms, platform, { platform = it }, Modifier.padding(horizontal = 16.dp), allowNone = true)
            }
            if (content.loaded && rows.isEmpty() && content.error == null) {
                fullItem { EmptyState("Nothing logged yet", "When a piece goes live, log it here so it becomes part of the company record.", "Log content", onNew) }
            }
            items(rows, key = { it.id.ifBlank { "row${it.index}" } }) { row ->
                val p = latest[row.id]
                RecordCard(
                    title = row["Title"],
                    meta = listOf(row["Platform"], row["Format"], row["Published Date"]).filter { it.isNotBlank() }.joinToString(" · "),
                    body = row["Program / Campaign"].ifBlank { null },
                    icon = Icons.Outlined.PlayCircle,
                    badge = if (p == null) "No metrics" else null,
                    links = listOf(row["URL"]),
                    footer = p?.let { { MetricsLine(it) } },
                    onClick = { onOpen(row.id) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNew,
            icon = { Icon(Icons.Outlined.Add, null) },
            text = { Text(t("Log content")) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

@Composable
internal fun MetricsLine(p: SheetRow) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        listOf("Views", "Likes", "Comments", "Shares").forEach { k ->
            Column {
                Text(compact(p.number(k)), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(t(k), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ContentDetailScreen(
    id: String,
    content: TabData,
    performance: TabData,
    onBack: () -> Unit,
    onAddPerformance: () -> Unit,
    onOpenIdea: (String) -> Unit = {},
    ideaTitle: (String) -> String = { it },
    canEdit: (SheetRow) -> Boolean = { false },
    onEdit: () -> Unit = {},
    onEditPerformance: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val row = content.rows.firstOrNull { it.id == id }
    val history = performance.rows.filter { it["Content ID"] == id }
    FormPage(row?.get("Title")?.ifBlank { null } ?: "Content", onBack) {
        if (row == null) {
            EmptyState("Not found", "This record may have been removed from the sheet.")
            return@FormPage
        }
        Text(
            listOf(row["Platform"], row["Format"], row["Published Date"]).filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (row["Idea ID"].isNotBlank()) TextButton(onClick = { onOpenIdea(row["Idea ID"]) }) { Text(t("Idea: {0}", ideaTitle(row["Idea ID"]))) }
        if (row["Client"].isNotBlank()) Text(t("Client: {0}", row["Client"]), style = MaterialTheme.typography.bodyMedium)
        if (row["Program / Campaign"].isNotBlank()) Text(t("Program: {0}", row["Program / Campaign"]), style = MaterialTheme.typography.bodyMedium)
        if (row["Notes"].isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(row["Notes"], style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(6.dp))
        Text(t("Logged by {0} on {1}", row.by, row["Submitted At"]), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        EditedLine(row)
        if (canEdit(row)) EditAction(onEdit)
        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (row["URL"].isNotBlank()) {
                OutlinedButton(onClick = { openUrl(context, row["URL"]) }) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, null); Spacer(Modifier.padding(4.dp)); Text(t("Open post"))
                }
            }
            OutlinedButton(onClick = onAddPerformance) {
                Icon(Icons.Outlined.Insights, null); Spacer(Modifier.padding(4.dp)); Text(t("Update metrics"))
            }
        }
        SectionLabel("Performance history")
        if (history.isEmpty()) Hint("No metrics yet. Tap Update metrics after checking the platform's insights.")
        history.forEach { p ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(t("As of {0}", p["Metric Date"].ifBlank { p["Submitted At"] }), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf("Views", "Reach", "Likes", "Comments", "Shares", "Saves").forEach { k ->
                            Column {
                                Text(compact(p.number(k)), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(t(k), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (p["Watch Time"].isNotBlank()) Text(t("Watch time: {0}", p["Watch Time"]), style = MaterialTheme.typography.bodySmall)
                    if (p["Notes"].isNotBlank()) Text(p["Notes"], style = MaterialTheme.typography.bodySmall)
                    Text(t("by {0}", p.by), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    EditedLine(p)
                    if (canEdit(p)) EditAction { onEditPerformance(p.id) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun ContentFormScreen(
    submit: SubmitState,
    ideas: TabData,
    initialIdeaId: String,
    onBack: () -> Unit,
    clients: List<String> = emptyList(),
    /** The record being edited, or null to log a new one. */
    initial: SheetRow? = null,
    onSubmit: (Map<String, Any?>) -> Unit,
) {
    val editing = initial != null
    var ideaId by rememberSaveable { mutableStateOf(initial?.get("Idea ID") ?: initialIdeaId) }
    var pickIdea by remember { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf(initial?.get("Title").orEmpty()) }
    var platform by rememberSaveable { mutableStateOf(initial?.get("Platform").orEmpty()) }
    var format by rememberSaveable { mutableStateOf(initial?.get("Format").orEmpty()) }
    var date by rememberSaveable { mutableStateOf(initial?.get("Published Date")?.take(10)?.ifBlank { null } ?: Records.today()) }
    var url by rememberSaveable { mutableStateOf(initial?.get("URL").orEmpty()) }
    var campaign by rememberSaveable { mutableStateOf(initial?.get("Program / Campaign").orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial?.get("Notes").orEmpty()) }
    var client by rememberSaveable { mutableStateOf(initial?.get("Client").orEmpty()) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val valid = title.isNotBlank() && platform.isNotBlank() && format.isNotBlank()

    val idea = ideas.rows.firstOrNull { it.id == ideaId }
    LaunchedEffect(idea) {
        if (idea != null && title.isBlank()) title = idea["Title"]
        if (idea != null && client.isBlank()) client = idea["Client"]
    }
    FormPage(if (editing) "Edit content" else "Log content", onBack) {
        Hint("Record a piece that has been published on one of our channels.")
        if (!editing) {
            SectionLabel("From idea")
            OutlinedButton(onClick = { pickIdea = true }, modifier = Modifier.fillMaxWidth()) {
                Text(idea?.let { t("Idea: {0}", it["Title"]) } ?: t("Link to an idea (optional)"), maxLines = 1)
            }
            if (pickIdea) IdeaPickerDialog(ideas, onDismiss = { pickIdea = false }) { ideaId = it; pickIdea = false }
        } else if (idea != null) {
            Text(t("Idea: {0}", idea["Title"]), style = MaterialTheme.typography.bodyMedium)
        }
        ClientPicker(clients, client) { client = it }
        Field("Title", title, { title = it }, isError = tried && title.isBlank())
        SectionLabel("Platform")
        ChoiceChips(Choices.platforms, platform, { platform = it })
        SectionLabel("Format")
        ChoiceChips(Choices.contentFormats, format, { format = it })
        Spacer(Modifier.height(8.dp))
        DateField("Publish Date", date, { date = it })
        Field("Link to a Post", url, { url = it }, keyboard = KeyboardType.Uri, placeholder = "https://")
        Field("Program/Campaign", campaign, { campaign = it }, placeholder = "Optional")
        Field("Notes", notes, { notes = it }, singleLine = false, minLines = 3)
        if (tried && !valid) Text(t("Add a title, platform and format."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (editing) "Save changes" else "Save record", submit.busy, submit.progress) {
            tried = true
            if (valid) onSubmit(
                mapOf(
                    "Title" to title.trim(), "Platform" to platform, "Format" to format, "Published Date" to date,
                    "URL" to url.trim(), "Program / Campaign" to campaign.trim(), "Notes" to notes.trim(), "Client" to client,
                ) + if (editing) emptyMap() else mapOf("Idea ID" to ideaId),
            )
        }
    }
}

/** Pick the idea a piece of content came from: approved and in-production ideas first, searchable. */
@Composable
fun IdeaPickerDialog(ideas: TabData, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    val order = mapOf("In production" to 0, "Approved" to 1, "New" to 2, "Published" to 3, "Rejected" to 4)
    val list = ideas.rows.filter { it.id.isNotBlank() && IdeaFilter(query = q).matches(it) }
        .sortedBy { order[ideaStatus(it)] ?: 5 }.take(60)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Pick the idea this content came from"), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                OutlinedTextField(q, { q = it }, placeholder = { Text(t("Search ideas")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 380.dp).padding(top = 8.dp)) {
                    item { TextButton(onClick = { onPick("") }) { Text(t("None")) } }
                    items(list, key = { it.id }) { row ->
                        Column(Modifier.fillMaxWidth().clickable { onPick(row.id) }.padding(vertical = 8.dp)) {
                            Text(row["Title"], style = MaterialTheme.typography.titleSmall)
                            Text(listOf(t(ideaStatus(row)), t(row["Category"]), row.by).joinToString(" · "), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t("Cancel")) } },
    )
}

@Composable
fun PerformanceFormScreen(
    contentId: String,
    content: TabData,
    submit: SubmitState,
    onBack: () -> Unit,
    /** The metrics entry being edited, or null to add a new one. */
    initial: SheetRow? = null,
    onSubmit: (Map<String, Any?>) -> Unit,
) {
    val editing = initial != null
    val row = content.rows.firstOrNull { it.id == contentId }
    var date by rememberSaveable { mutableStateOf(initial?.get("Metric Date")?.take(10)?.ifBlank { null } ?: Records.today()) }
    val fields = listOf("Views", "Reach", "Likes", "Comments", "Shares", "Saves")
    val values = fields.associateWith { rememberSaveable(it) { mutableStateOf(initial?.number(it)?.toString().orEmpty()) } }
    var watch by rememberSaveable { mutableStateOf(initial?.get("Watch Time").orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial?.get("Notes").orEmpty()) }
    var reading by remember { mutableStateOf(false) }
    var readResult by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        reading = true
        scope.launch {
            readResult = try {
                val found = ScreenshotReader.read(context, uris)
                found.forEach { (k, v) ->
                    if (k == MetricParser.WATCH_TIME) watch = v else values[k]?.value = v
                }
                if (found.isEmpty()) t("No numbers found. Try a screenshot of the insights page, or type them in.")
                else t("Filled {0} of 7 boxes from the screenshot. Check them before saving.", found.size)
            } catch (e: Exception) {
                t("Couldn't read that image: {0}", e.message ?: e.javaClass.simpleName)
            }
            reading = false
        }
    }

    FormPage(if (editing) "Edit metrics" else "Update metrics", onBack) {
        Text(row?.get("Title") ?: contentId, style = MaterialTheme.typography.titleLarge)
        Hint("Copy the numbers from the platform's insights. Each update is kept as history, so you can log the same post again next week.")
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            enabled = !reading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (reading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Icon(Icons.Outlined.DocumentScanner, null)
            Spacer(Modifier.width(8.dp))
            Text(t(if (reading) "Reading screenshot…" else "Fill from screenshot"))
        }
        readResult?.let { Hint(it) }
        Spacer(Modifier.height(4.dp))
        DateField("Numbers As Of", date, { date = it })
        fields.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { k ->
                    val state = values.getValue(k)
                    Field(k, state.value, { v -> state.value = v.filter { c -> c.isDigit() } }, Modifier.weight(1f), keyboard = KeyboardType.Number)
                }
            }
        }
        Field("Watch Time/Avg. View Duration", watch, { watch = it }, placeholder = "e.g. 1,240 h or 0:38 avg")
        Field("Notes", notes, { notes = it }, singleLine = false, minLines = 2)
        SubmitButton(if (editing) "Save changes" else "Save metrics", submit.busy, submit.progress, enabled = values.values.any { it.value.isNotBlank() }) {
            val m = mutableMapOf<String, Any?>(
                "Metric Date" to date, "Watch Time" to watch.trim(), "Notes" to notes.trim(),
            )
            if (!editing) {
                m["Content ID"] = contentId
                m["Content Title"] = row?.get("Title") ?: ""
            }
            // A box emptied while editing clears the number in the Sheet too.
            fields.forEach { k -> m[k] = values.getValue(k).value.toLongOrNull() ?: if (editing) "" else null }
            onSubmit(m)
        }
    }
}
