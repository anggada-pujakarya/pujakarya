package com.pujakarya.tracker.ui.screens

import com.pujakarya.tracker.data.Person
import com.pujakarya.tracker.ui.components.Avatar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.ui.components.Badge
import com.pujakarya.tracker.ui.t
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import android.net.Uri
import com.pujakarya.tracker.ui.components.MediaPicker
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.Choices
import com.pujakarya.tracker.data.Quota
import com.pujakarya.tracker.ui.SubmitState
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.components.ChoiceChips
import com.pujakarya.tracker.ui.components.ClientPicker
import com.pujakarya.tracker.ui.components.EditAction
import com.pujakarya.tracker.ui.components.DateField
import com.pujakarya.tracker.ui.components.EmptyState
import com.pujakarya.tracker.ui.components.ErrorBanner
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.MultiChoiceChips
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.ScreenHeader
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton

/** Idea attachments are capped at 50 MB each. */
const val IDEA_MAX_BYTES = 50L * 1024 * 1024

fun ideaIcon(category: String): ImageVector = when (category) {
    "Long-form" -> Icons.Outlined.Movie
    "Short-form" -> Icons.Outlined.Smartphone
    "Program" -> Icons.Outlined.ViewTimeline
    "Offline event" -> Icons.Outlined.Celebration
    else -> Icons.Outlined.Lightbulb
}

/** Filters for the idea bank. Empty values mean "any". */
data class IdeaFilter(
    val query: String = "",
    val category: String = "",
    val status: String = "",
    val submitter: String = "",
    val from: String = "",
    val to: String = "",
) {
    val active get() = listOf(category, status, submitter, from, to).count { it.isNotBlank() }

    fun matches(row: SheetRow): Boolean {
        if (category.isNotBlank() && row["Category"] != category) return false
        if (status.isNotBlank() && ideaStatus(row) != status) return false
        if (submitter.isNotBlank() && row.by != submitter) return false
        val date = row["Submitted At"].take(10)
        if (from.isNotBlank() && date < from) return false
        if (to.isNotBlank() && date > to) return false
        if (query.isNotBlank()) {
            val hay = listOf("Title", "Description", "Topics", "Platforms", "Target Audience", "Location", "Category", "Submitter Name", "ID")
                .joinToString(" ") { row[it] }.lowercase()
            if (query.lowercase().split(Regex("\\s+")).any { it.isNotBlank() && it !in hay }) return false
        }
        return true
    }
}

fun ideaStatus(row: SheetRow): String = row["Status"].ifBlank { "New" }

@Composable
fun IdeasScreen(
    ideas: TabData,
    quota: Quota?,
    canApprove: Boolean,
    submit: SubmitState,
    onRefresh: () -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onApprove: (List<String>, () -> Unit) -> Unit,
    people: Map<String, Person> = emptyMap(),
) {
    var selected by rememberSaveable { mutableStateOf(setOf<String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("") }
    var submitter by rememberSaveable { mutableStateOf("") }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val filter = IdeaFilter(query, category, status, submitter, from, to)
    val rows = ideas.rows.filter { filter.matches(it) }
    val submitters = ideas.rows.map { it.by }.filter { it.isNotBlank() }.distinct().sorted()

    Box(Modifier.fillMaxSize()) {
        AdaptiveList {
            fullItem {
                ScreenHeader("Ideas", "Long-form, short-form, programs and offline events.") {
                    IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, t("Refresh")) }
                }
                if (ideas.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                ideas.error?.let { ErrorBanner(it, onRefresh) }
                QuotaCard(quota, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(t("Search ideas")) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, t("Clear")) } }) else null,
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = showFilters || filter.active > 0,
                        onClick = { showFilters = !showFilters },
                        leadingIcon = { Icon(Icons.Outlined.FilterList, null) },
                        label = { Text(if (filter.active > 0) t("Filters ({0})", filter.active) else t("Filters")) },
                    )
                }
                AnimatedVisibility(showFilters) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        SectionLabel("Category")
                        ChoiceChips(Choices.ideaCategories, category, { category = it }, allowNone = true)
                        SectionLabel("Status")
                        ChoiceChips(Choices.ideaStatuses, status, { status = it }, allowNone = true)
                        if (submitters.size > 1) {
                            SectionLabel("Submitted by")
                            ChoiceChips(submitters, submitter, { submitter = it }, allowNone = true)
                        }
                        SectionLabel("Submitted between")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DateField("From", from, { from = it }, Modifier.weight(1f))
                            DateField("To", to, { to = it }, Modifier.weight(1f))
                        }
                        TextButton(onClick = { category = ""; status = ""; submitter = ""; from = ""; to = "" }) { Text(t("Clear filters")) }
                    }
                }
                if (filter.active > 0 || query.isNotBlank()) {
                    Text(
                        t("{0} of {1} ideas", rows.size, ideas.rows.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                if (canApprove) Text(
                    t("Long-press or tick ideas, then Confirm to approve them."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            if (ideas.loaded && rows.isEmpty() && ideas.error == null) {
                fullItem {
                    if (ideas.rows.isEmpty()) EmptyState("No ideas yet", "Every program starts as a rough thought. Share yours.", "Pitch an idea", onNew)
                    else EmptyState("No matches", "Try other words or clear the filters.")
                }
            }
            items(rows, key = { it.id.ifBlank { "row${it.index}" } }) { row ->
                val extra = listOf(row["Event Date"], row["Location"]).filter { it.isNotBlank() }.joinToString(" · ")
                val st = ideaStatus(row)
                val selectable = canApprove && st == "New" && row.id.isNotBlank()
                val isSelected = row.id in selected
                val toggle = { selected = if (isSelected) selected - row.id else selected + row.id }
                RecordCard(
                    title = row["Title"],
                    meta = listOf(t(row["Category"]), row.by, row["Submitted At"]).filter { it.isNotBlank() }.joinToString(" · "),
                    body = listOf(
                        row["Description"], extra,
                        row["Topics"].takeIf { it.isNotBlank() }?.let { t("Topics: {0}", it) }.orEmpty(),
                        row["Status Note"].takeIf { it.isNotBlank() && st == "Rejected" }?.let { t("Note: {0}", it) }.orEmpty(),
                    ).filter { it.isNotBlank() }.joinToString("\n"),
                    badge = st,
                    icon = ideaIcon(row["Category"]),
                    leading = {
                        val who = people[row["Submitted By"].lowercase()]
                        Avatar(who?.photo.orEmpty(), who?.name ?: row.by)
                    },
                    badge2 = row["Drive Files"].lines().count { it.isNotBlank() }.takeIf { it > 0 }?.let { t(if (it > 1) "{0} files" else "{0} file", it) },
                    links = (row["Reference Links"].lines() + row["Drive Files"].lines()).filter { it.isNotBlank() },
                    selected = isSelected,
                    onLongClick = if (selectable) toggle else null,
                    onClick = if (selectable && selected.isNotEmpty()) toggle else ({ if (row.id.isNotBlank()) onOpen(row.id) }),
                    footer = if (selectable) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = isSelected, onCheckedChange = { toggle() })
                                Text(t("Select ideas"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else null,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }
        if (selected.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = MaterialTheme.shapes.large,
                shadowElevation = 6.dp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth().widthIn(max = 560.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("{0} selected", selected.size), color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.weight(1f))
                    TextButton(onClick = { selected = emptySet() }) { Text(t("Cancel"), color = MaterialTheme.colorScheme.onPrimary) }
                    Button(
                        onClick = { onApprove(selected.toList()) { selected = emptySet() } },
                        enabled = !submit.busy,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onPrimary, contentColor = MaterialTheme.colorScheme.primary),
                    ) { Text(t("Confirm ({0})", selected.size)) }
                }
            }
        } else ExtendedFloatingActionButton(
            onClick = onNew,
            icon = { Icon(Icons.Outlined.Add, null) },
            text = { Text(t("Pitch an idea")) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

/** One idea, its pipeline status, linked content and performance. Admins move it along the pipeline here. */
@Composable
fun IdeaDetailScreen(
    id: String,
    ideas: TabData,
    content: TabData,
    performance: TabData,
    role: String,
    submit: SubmitState,
    onBack: () -> Unit,
    onOpenContent: (String) -> Unit,
    onLogContent: () -> Unit,
    onSetStatus: (String, String) -> Unit,
    canEdit: (SheetRow) -> Boolean = { false },
    onEdit: () -> Unit = {},
    onShare: (Boolean) -> Unit = {},
    insights: TabData = TabData(),
    onOpenInsight: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val row = ideas.rows.firstOrNull { it.id == id }
    var pending by remember { mutableStateOf<String?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    FormPage(row?.get("Title")?.ifBlank { null } ?: "Ideas", onBack) {
        if (row == null) {
            EmptyState("Not found", "This record may have been removed from the sheet.")
            return@FormPage
        }
        val st = ideaStatus(row)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(st)
            Spacer(Modifier.width(8.dp))
            Text(listOf(t(row["Category"]), row.by, row["Submitted At"]).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (row["Status Updated By"].isNotBlank()) {
            Hint(t("{0} by {1} on {2}", t(st), row["Status Updated By"], row["Status Updated At"]))
        }
        if (row["Status Note"].isNotBlank()) Text(t("Note: {0}", row["Status Note"]), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        EditedLine(row)
        if (canEdit(row)) EditAction(onEdit)
        IdeaClientSection(row, canShare = role == "Super Admin", busy = submit.busy, onShare = onShare)
        if (row["Insight ID"].isNotBlank()) {
            val insight = insights.rows.firstOrNull { it.id == row["Insight ID"] }
            TextButton(onClick = { onOpenInsight(row["Insight ID"]) }) {
                Text(t("Insight behind it: {0}", insight?.get("Title")?.ifBlank { null } ?: row["Insight ID"]), maxLines = 2)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(row["Description"], style = MaterialTheme.typography.bodyLarge)
        listOf("Topics", "Platforms", "Target Audience", "Event Date", "Location", "Estimated Budget").forEach { k ->
            if (row[k].isNotBlank()) Text("${t(k)}: ${row[k]}", style = MaterialTheme.typography.bodyMedium)
        }
        val links = (row["Reference Links"].lines() + row["Drive Files"].lines()).mapNotNull { firstUrl(it) }
        if (links.isNotEmpty()) {
            SectionLabel("References")
            links.forEach { url -> TextButton(onClick = { openUrl(context, url) }) { Text(url, maxLines = 1) } }
        }

        SectionLabel("Published from this idea")
        val linked = content.rows.filter { it["Idea ID"] == id }
        val latest = latestPerformance(performance.rows)
        if (linked.isEmpty()) Hint("No content is linked yet. When it goes live, log it from here.")
        linked.forEach { c ->
            val p = latest[c.id]
            RecordCard(
                title = c["Title"],
                meta = listOf(c["Platform"], c["Format"], c["Published Date"]).filter { it.isNotBlank() }.joinToString(" · "),
                badge = if (p == null) "No metrics" else null,
                footer = p?.let { { MetricsLine(it) } },
                onClick = { onOpenContent(c.id) },
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        if (st == "Approved" || st == "In production" || st == "Published") {
            OutlinedButton(onClick = onLogContent, modifier = Modifier.padding(top = 6.dp)) { Text(t("Log content from this idea")) }
        }

        val canMove = role == "Super Admin" || role == "Admin"
        if (canMove) {
            SectionLabel("Move to")
            val allowed = if (role == "Super Admin") Choices.ideaStatuses else listOf("In production", "Published")
            ChoiceChips(allowed.filter { it != st }, pending, { pending = it.ifBlank { null } }, allowNone = true)
            if (pending == "Rejected") Field("Reason (Shown to the Submitter)", note, { note = it }, singleLine = false, minLines = 2)
            if (pending != null) {
                SubmitButton(t("Set status: {0}", t(pending!!)), submit.busy, submit.progress) {
                    onSetStatus(pending!!, if (pending == "Rejected") note.trim() else "")
                    pending = null
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Who the idea is for, and (for Super Admins) whether that client can see it in their client view. */
@Composable
private fun IdeaClientSection(row: SheetRow, canShare: Boolean, busy: Boolean, onShare: (Boolean) -> Unit) {
    val client = row["Client"]
    val shared = Regex("^(true|yes|y|1)$", RegexOption.IGNORE_CASE).matches(row["Shared With Client"])
    if (client.isBlank()) {
        if (canShare) Hint("Pick a client (Edit) to share this idea.")
        return
    }
    Text(t("Client: {0}", client), style = MaterialTheme.typography.bodyMedium)
    if (shared) Hint(t("Shared with {0} on {1}", client, row["Shared At"]))
    if (canShare) {
        OutlinedButton(onClick = { onShare(!shared) }, enabled = !busy, modifier = Modifier.padding(top = 4.dp)) {
            Text(if (shared) t("Stop sharing with {0}", client) else t("Share with {0}", client))
        }
    }
}

@Composable
fun IdeaFormScreen(
    submit: SubmitState,
    topicOptions: List<String>,
    onBack: () -> Unit,
    clients: List<String> = emptyList(),
    /** The idea being edited, or null to pitch a new one. Attachments can't be changed when editing. */
    initial: SheetRow? = null,
    /** Insights to link the idea to (newest first). */
    insights: List<SheetRow> = emptyList(),
    /** The insight a new idea starts from, when pitched from one. */
    fromInsight: SheetRow? = null,
    /** The client a new idea is for, when pitched from a client's page. */
    initialClient: String = "",
    onSubmit: (Map<String, Any?>, List<Uri>) -> Unit,
) {
    val editing = initial != null
    val initialTopics = remember(initial) { initial?.get("Topics")?.split(',')?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty() }
    val ownTopics = initialTopics.filter { it !in topicOptions }
    var category by rememberSaveable { mutableStateOf(initial?.get("Category").orEmpty()) }
    var title by rememberSaveable { mutableStateOf(initial?.get("Title").orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.get("Description").orEmpty()) }
    var topics by rememberSaveable { mutableStateOf(initialTopics.filter { it in topicOptions }.toSet() + if (ownTopics.isNotEmpty()) setOf("Others") else emptySet()) }
    var otherTopics by rememberSaveable { mutableStateOf(ownTopics.filter { it != "Others" }.joinToString(", ")) }
    var media by remember { mutableStateOf(listOf<Uri>()) }
    var platforms by rememberSaveable { mutableStateOf(initial?.get("Platforms")?.split(',')?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet().orEmpty()) }
    var audience by rememberSaveable { mutableStateOf(initial?.get("Target Audience").orEmpty()) }
    var refs by rememberSaveable { mutableStateOf(initial?.get("Reference Links").orEmpty()) }
    var eventDate by rememberSaveable { mutableStateOf(initial?.get("Event Date")?.take(10).orEmpty()) }
    var location by rememberSaveable { mutableStateOf(initial?.get("Location").orEmpty()) }
    var budget by rememberSaveable { mutableStateOf(initial?.number("Estimated Budget")?.toString().orEmpty()) }
    var client by rememberSaveable { mutableStateOf(initial?.get("Client") ?: fromInsight?.get("Client")?.ifBlank { null } ?: initialClient) }
    var insightId by rememberSaveable { mutableStateOf(initial?.get("Insight ID") ?: fromInsight?.id.orEmpty()) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val valid = category.isNotBlank() && title.isNotBlank() && description.isNotBlank()
    // The client's insights first (or all when no client is picked), plus the one already linked.
    val insightChoices = remember(insights, client, insightId) {
        val pool = insights.filter { client.isBlank() || it["Client"].isBlank() || it["Client"].equals(client, ignoreCase = true) }.take(8)
        (pool + insights.filter { it.id == insightId }).distinctBy { it.id }
    }
    val isEventLike = category == "Offline event" || category == "Program"

    FormPage(if (editing) "Edit idea" else "Pitch an idea", onBack) {
        ClientPicker(clients, client) { client = it }
        if (insightChoices.isNotEmpty()) {
            SectionLabel("Insight Behind It")
            val byTitle = insightChoices.associateBy { it["Title"].ifBlank { it.id } }
            ChoiceChips(byTitle.keys.toList(), byTitle.entries.firstOrNull { it.value.id == insightId }?.key, { k -> insightId = byTitle[k]?.id.orEmpty() }, allowNone = true)
            Spacer(Modifier.height(4.dp))
        }
        SectionLabel("What kind of idea?")
        ChoiceChips(Choices.ideaCategories, category, { category = it })
        Spacer(Modifier.height(8.dp))
        Field("Working Title", title, { title = it }, isError = tried && title.isBlank())
        Field(
            "The Idea", description, { description = it }, singleLine = false, minLines = 4, isError = tried && description.isBlank(),
            placeholder = "Hook, format, why our audience will care",
        )
        SectionLabel("Topics (tick all that fit)")
        MultiChoiceChips(topicOptions, topics) { topics = it }
        if ("Others" in topics) {
            Field("Other Topics", otherTopics, { otherTopics = it }, placeholder = "Type your own, comma separated")
        }
        if (category != "Offline event") {
            SectionLabel("Platforms")
            MultiChoiceChips(Choices.platforms, platforms) { platforms = it }
        }
        Field("Target Audience", audience, { audience = it }, placeholder = "Optional")
        SectionLabel("References")
        Field("Reference Links", refs, { refs = it }, singleLine = false, minLines = 2, placeholder = "One link per line, optional", keyboard = KeyboardType.Uri)
        if (editing) Hint("Attachments stay as they are.")
        else MediaPicker(media, { media = it }, kind = "Both", enabled = true, maxBytes = IDEA_MAX_BYTES)
        if (isEventLike) {
            SectionLabel(if (category == "Program") "Program details" else "Event details")
            DateField(if (category == "Program") "Target start date" else "Proposed date", eventDate, { eventDate = it })
            if (category == "Offline event") Field("Location/Venue", location, { location = it })
            Field("Estimated Budget (IDR)", budget, { budget = it.filter { c -> c.isDigit() } }, keyboard = KeyboardType.Number)
        }
        if (tried && !valid) Text(t("Pick a kind of idea and add a title and description."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (editing) "Save changes" else if (media.isEmpty()) "Submit idea" else "Upload & submit idea", submit.busy, submit.progress) {
            tried = true
            val topicList = (topics - "Others") + otherTopics.split(',').map { it.trim() }.filter { it.isNotBlank() } +
                (if ("Others" in topics && otherTopics.isBlank()) listOf("Others") else emptyList())
            if (valid) onSubmit(
                mapOf(
                    "Category" to category, "Title" to title.trim(), "Description" to description.trim(),
                    "Topics" to topicList.joinToString(", "),
                    "Platforms" to platforms.joinToString(", "), "Target Audience" to audience.trim(),
                    "Reference Links" to refs.trim(), "Event Date" to eventDate, "Location" to location.trim(),
                    "Estimated Budget" to (budget.toLongOrNull() ?: if (editing) "" else null), "Client" to client, "Insight ID" to insightId,
                ),
                if (editing) emptyList() else media,
            )
        }
    }
}
