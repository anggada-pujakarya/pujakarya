package com.pujakarya.tracker.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.Choices
import com.pujakarya.tracker.data.Records
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.data.isOn
import com.pujakarya.tracker.ui.SubmitState
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.components.Badge
import com.pujakarya.tracker.ui.components.ChoiceChips
import com.pujakarya.tracker.ui.components.ClientPicker
import com.pujakarya.tracker.ui.components.DateField
import com.pujakarya.tracker.ui.components.EditAction
import com.pujakarya.tracker.ui.components.EmptyState
import com.pujakarya.tracker.ui.components.ErrorBanner
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.LinkChips
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton
import com.pujakarya.tracker.ui.t

/** Radar → Insights: evidence-backed cards (what we saw, what it means, the test to run). */
internal fun LazyGridScope.insightItems(
    insights: TabData,
    rows: List<SheetRow>,
    onNew: () -> Unit,
    onRefresh: () -> Unit,
    onOpen: (String) -> Unit,
) {
    fullItem {
        if (insights.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        insights.error?.let { ErrorBanner(it, onRefresh) }
        Text(
            t("Turn what we spot into what it means. Every idea can point back to the insight behind it."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
    if (insights.loaded && rows.isEmpty() && insights.error == null) {
        fullItem { EmptyState("No insights yet", "Seen a pattern in the finds? Write down what it means and how to test it.", "Write an insight", onNew) }
    }
    items(rows, key = { "in-" + it.id.ifBlank { "row${it.index}" } }) { r -> InsightCard(r, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { onOpen(r.id) } }
}

@Composable
fun InsightCard(r: SheetRow, modifier: Modifier = Modifier, onClick: () -> Unit) {
    RecordCard(
        title = r["Title"],
        meta = listOf(r["Observed Date"].ifBlank { r["Submitted At"].take(10) }, r.by, if (isOn(r["Shared With Client"])) t("Shared") else "")
            .filter { it.isNotBlank() }.joinToString(" · "),
        body = r["What It Means"].ifBlank { r["What We Saw"] },
        badge = r["Confidence"].ifBlank { null },
        badge2 = r["Client"].ifBlank { null },
        icon = Icons.Outlined.Insights,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun InsightDetailScreen(
    id: String,
    insights: TabData,
    ideas: TabData,
    role: String,
    submit: SubmitState,
    onBack: () -> Unit,
    onOpenIdea: (String) -> Unit,
    onPitchIdea: () -> Unit,
    canEdit: (SheetRow) -> Boolean,
    onEdit: () -> Unit,
    onShare: (Boolean) -> Unit,
) {
    val row = insights.rows.firstOrNull { it.id == id }
    FormPage(row?.get("Title")?.ifBlank { null } ?: "Insight", onBack) {
        if (row == null) {
            EmptyState("Not found", "This record may have been removed from the sheet.")
            return@FormPage
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (row["Confidence"].isNotBlank()) { Badge(t("{0} Confidence", t(row["Confidence"]))); Spacer(Modifier.width(8.dp)) }
            Text(listOf(row["Observed Date"], row.by, row["Submitted At"]).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        EditedLine(row)
        if (canEdit(row)) EditAction(onEdit)
        ShareWithClient(row, "insight", canShare = role == "Super Admin", busy = submit.busy, onShare = onShare)
        listOf("What We Saw", "What It Means", "Test To Run", "How To Judge").forEach { k ->
            if (row[k].isNotBlank()) {
                SectionLabel(k)
                Text(row[k], style = MaterialTheme.typography.bodyLarge)
            }
        }
        val links = row["Source Links"].lines().mapNotNull { firstUrl(it) }
        if (links.isNotEmpty()) {
            SectionLabel("Sources")
            LinkChips(links, max = 8)
        }
        if (row["Tags"].isNotBlank()) Text("#" + row["Tags"].replace(", ", " #"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))

        SectionLabel("Ideas from this insight")
        val linked = ideas.rows.filter { it["Insight ID"] == id }
        if (linked.isEmpty()) Hint("No ideas point to this insight yet.")
        linked.forEach { idea ->
            RecordCard(
                title = idea["Title"],
                meta = listOf(t(idea["Category"]), idea.by).filter { it.isNotBlank() }.joinToString(" · "),
                badge = ideaStatus(idea),
                onClick = { onOpenIdea(idea.id) },
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        OutlinedButton(onClick = onPitchIdea, modifier = Modifier.padding(top = 8.dp)) { Text(t("Pitch an idea from this")) }
        Spacer(Modifier.height(24.dp))
    }
}

/** Who a record is for and, for Super Admins, whether that client can see it in their client view. */
@Composable
fun ShareWithClient(row: SheetRow, kind: String, canShare: Boolean, busy: Boolean, onShare: (Boolean) -> Unit) {
    val client = row["Client"]
    val shared = isOn(row["Shared With Client"])
    if (client.isBlank()) {
        if (canShare) Hint(t("Pick a client (Edit) to share this {0}.", t(kind)))
        return
    }
    Text(t("Client: {0}", client), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    if (shared) Hint(t("Shared with {0} on {1}", client, row["Shared At"]))
    if (canShare) {
        OutlinedButton(onClick = { onShare(!shared) }, enabled = !busy, modifier = Modifier.padding(top = 4.dp)) {
            Text(if (shared) t("Stop sharing with {0}", client) else t("Share with {0}", client))
        }
    }
}

@Composable
fun InsightFormScreen(
    submit: SubmitState,
    clients: List<String>,
    onBack: () -> Unit,
    /** The insight being edited, or null to write a new one. */
    initial: SheetRow? = null,
    /** A team find or saved reference to start from. */
    from: SheetRow? = null,
    /** The client a new insight is for, when written from a client's page. */
    initialClient: String = "",
    onSubmit: (Map<String, Any?>) -> Unit,
) {
    val editing = initial != null
    val fromLink = from?.let { it["Link"].ifBlank { it["Drive Files"].lines().firstOrNull().orEmpty() } }.orEmpty()
    var client by rememberSaveable { mutableStateOf(initial?.get("Client") ?: from?.get("Client")?.ifBlank { null } ?: initialClient) }
    var title by rememberSaveable { mutableStateOf(initial?.get("Title").orEmpty()) }
    var observed by rememberSaveable { mutableStateOf(initial?.get("Observed Date")?.take(10)?.ifBlank { null } ?: from?.get("Spotted Date")?.take(10)?.ifBlank { null } ?: Records.today()) }
    var sources by rememberSaveable { mutableStateOf(initial?.get("Source Links") ?: fromLink) }
    var saw by rememberSaveable {
        mutableStateOf(initial?.get("What We Saw") ?: from?.let { f ->
            listOf(f["Topic"].ifBlank { f["Title"] }, f["Description"].ifBlank { f["Notes"] }).filter { it.isNotBlank() }.joinToString(": ")
        }.orEmpty())
    }
    var means by rememberSaveable { mutableStateOf(initial?.get("What It Means") ?: from?.get("Why It Matters").orEmpty()) }
    var confidence by rememberSaveable { mutableStateOf(initial?.get("Confidence")?.ifBlank { null } ?: "Medium") }
    var test by rememberSaveable { mutableStateOf(initial?.get("Test To Run").orEmpty()) }
    var judge by rememberSaveable { mutableStateOf(initial?.get("How To Judge").orEmpty()) }
    var tags by rememberSaveable { mutableStateOf(initial?.get("Tags") ?: from?.get("Tags").orEmpty()) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val valid = title.isNotBlank() && saw.isNotBlank()

    FormPage(if (editing) "Edit insight" else "Write an insight", onBack) {
        Hint("One clear takeaway, backed by what we saw. Good insights tell us what to try next.")
        Spacer(Modifier.height(6.dp))
        ClientPicker(clients, client) { client = it }
        Field("The Insight in One Line", title, { title = it }, isError = tried && title.isBlank(), placeholder = "e.g. Gen Z buys matcha for the aesthetic, not the taste")
        DateField("Observed On", observed, { observed = it })
        Field("What We Saw", saw, { saw = it }, singleLine = false, minLines = 3, isError = tried && saw.isBlank(), placeholder = "The evidence: posts, numbers, comments, news")
        Field("Source Links", sources, { sources = it }, singleLine = false, minLines = 2, keyboard = KeyboardType.Uri, placeholder = "One link per line")
        Field("What It Means", means, { means = it }, singleLine = false, minLines = 2, placeholder = "Why it matters for the brand or the audience")
        SectionLabel("Confidence")
        ChoiceChips(Choices.confidence, confidence, { confidence = it })
        Spacer(Modifier.height(6.dp))
        Field("Test To Run", test, { test = it }, singleLine = false, minLines = 2, placeholder = "A small, quick way to check it")
        Field("How To Judge", judge, { judge = it }, singleLine = false, minLines = 2, placeholder = "e.g. Saves above 3% of reach in a week")
        Field("Tags", tags, { tags = it }, placeholder = "comma separated, e.g. matcha, gen z")
        PrivacyHint()
        if (tried && !valid) Text(t("Add the insight and what we saw."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (editing) "Save changes" else "Save insight", submit.busy, submit.progress) {
            tried = true
            if (valid) onSubmit(
                mapOf(
                    "Client" to client, "Title" to title.trim(), "Observed Date" to observed, "Source Links" to sources.trim(),
                    "What We Saw" to saw.trim(), "What It Means" to means.trim(), "Confidence" to confidence,
                    "Test To Run" to test.trim(), "How To Judge" to judge.trim(),
                    "Tags" to tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.joinToString(", "),
                ),
            )
        }
    }
}
