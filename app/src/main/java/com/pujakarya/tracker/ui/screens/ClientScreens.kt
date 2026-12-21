package com.pujakarya.tracker.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.Choices
import com.pujakarya.tracker.data.InspirationItem
import com.pujakarya.tracker.data.Moments
import com.pujakarya.tracker.data.RecordTab
import com.pujakarya.tracker.data.Results
import com.pujakarya.tracker.BuildConfig
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.data.isOn
import com.pujakarya.tracker.ui.SubmitState
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.components.Badge
import com.pujakarya.tracker.ui.components.EditAction
import com.pujakarya.tracker.ui.components.EmptyState
import com.pujakarya.tracker.ui.components.ErrorBanner
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.MultiChoiceChips
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.ScreenHeader
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton
import com.pujakarya.tracker.ui.t
import java.time.LocalDate

private fun forClient(rows: List<SheetRow>, name: String) = rows.filter { it["Client"].equals(name, ignoreCase = true) }

/** The brands we work for, with what the team has for each. */
@Composable
fun ClientsScreen(
    tabs: Map<RecordTab, TabData>,
    canManage: Boolean,
    onRefresh: () -> Unit,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
) {
    val clients = tabs.getValue(RecordTab.CLIENTS)
    val rows = clients.rows.filter { it["Name"].isNotBlank() }.sortedWith(compareBy<SheetRow>({ !isActive(it) }, { it["Name"].lowercase() }))
    Box(Modifier.fillMaxSize()) {
        AdaptiveList {
            fullItem {
                val context = LocalContext.current
                ScreenHeader("Clients", "Each brand's finds, ideas, results and dates in one place.") {
                    Row {
                        // Admins can open the portal and pick a client to see exactly what that client sees.
                        IconButton(onClick = { openUrl(context, BuildConfig.PORTAL_URL) }) { Icon(Icons.Outlined.Public, t("Open Client Portal")) }
                        IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, t("Refresh")) }
                    }
                }
                if (clients.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                clients.error?.let { ErrorBanner(it, onRefresh) }
            }
            if (clients.loaded && rows.isEmpty() && clients.error == null) {
                fullItem {
                    if (canManage) EmptyState("No clients yet", "Add the brands you work for. Records can then be tagged to a client.", "Add a client", onNew)
                    else EmptyState("No clients yet", "A Super Admin adds clients in the app or in the Sheet's Clients tab.")
                }
            }
            items(rows, key = { "cl-" + it["Name"] }) { c ->
                val name = c["Name"]
                val posts = forClient(tabs.getValue(RecordTab.CONTENT).rows, name).size
                val ideas = forClient(tabs.getValue(RecordTab.IDEAS).rows, name).size
                val insights = forClient(tabs.getValue(RecordTab.INSIGHTS).rows, name).size
                RecordCard(
                    title = name,
                    meta = listOf(c["Category"], c["Regions"]).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { t("No category yet") },
                    body = t("{0} posts · {1} ideas · {2} insights", posts, ideas, insights),
                    badge = if (isActive(c)) null else "Paused",
                    icon = Icons.Outlined.Storefront,
                    onClick = { onOpen(name) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }
        if (canManage) {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(t("Add a client")) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        }
    }
}

private fun isActive(c: SheetRow) = !Regex("^(false|no|n|0)$", RegexOption.IGNORE_CASE).matches(c["Active"])

@Composable
private fun ResultTile(label: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(t(label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One client: profile, results, coming dates, insights, ideas, finds, news, research links and Copy for Claude. */
@Composable
fun ClientDetailScreen(
    name: String,
    tabs: Map<RecordTab, TabData>,
    news: List<InspirationItem>?,
    isSuperAdmin: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onLoadNews: () -> Unit,
    onOpenContent: (String) -> Unit,
    onOpenIdea: (String) -> Unit,
    onOpenInsight: (String) -> Unit,
    onNewInsight: () -> Unit,
    onNewIdea: () -> Unit,
    claudePack: () -> String,
    onCopied: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val c = tabs.getValue(RecordTab.CLIENTS).rows.firstOrNull { it["Name"].equals(name, ignoreCase = true) }
    val today = LocalDate.now()
    LaunchedEffect(Unit) { if (news == null) onLoadNews() }
    FormPage(name, onBack) {
        if (c == null) {
            EmptyState("Not found", "This client may have been renamed or removed from the Clients tab.")
            return@FormPage
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isActive(c)) { Badge("Paused"); Spacer(Modifier.padding(4.dp)) }
            Text(listOf(c["Category"], c["Regions"]).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        listOf("Competitors", "Priority Channels").forEach { k ->
            if (c[k].isNotBlank()) Text("${t(k)}: ${c[k]}", style = MaterialTheme.typography.bodyMedium)
        }
        if (c["Notes"].isNotBlank()) Text(t("Note: {0}", c["Notes"]), style = MaterialTheme.typography.bodyMedium)
        if (isSuperAdmin && c["Contact Emails"].isNotBlank()) Hint(t("Can sign in to the client view: {0}", c["Contact Emails"]))
        EditedLine(c)
        if (isSuperAdmin) EditAction(onEdit)

        // Copy for Claude
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { clipboard.setText(AnnotatedString(claudePack())); onCopied() }) {
                Icon(Icons.Outlined.ContentCopy, null)
                Spacer(Modifier.padding(3.dp))
                Text(t("Copy for Claude"))
            }
            OutlinedButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, claudePack())
                runCatching { context.startActivity(Intent.createChooser(send, t("Send to Claude"))) }
            }) {
                Icon(Icons.Outlined.Share, null)
                Spacer(Modifier.padding(3.dp))
                Text(t("Send"))
            }
        }
        Hint("Packs this client's insights, finds, ideas, results and dates as text to paste into Claude.")

        // Results
        val res = Results.forClient(name, tabs.getValue(RecordTab.CONTENT).rows, tabs.getValue(RecordTab.PERFORMANCE).rows)
        SectionLabel("Results")
        if (res.posts == 0) Hint("No published content is tagged to this client yet.")
        else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultTile("Posts", res.posts.toString(), Modifier.weight(1f))
                ResultTile("Views", compact(res.views), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultTile("Reach", compact(res.reach), Modifier.weight(1f))
                ResultTile("Engagement rate", res.engagementRate?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "–", Modifier.weight(1f))
            }
            Hint(t("From the latest numbers of {0} of {1} posts. Engagement rate = likes, comments, shares and saves over reach.", res.measured, res.posts))
            if (res.top.isNotEmpty()) SectionLabel("Best posts")
            res.top.forEach { (post, p) ->
                RecordCard(
                    title = post["Title"],
                    meta = listOf(post["Platform"], post["Format"], post["Published Date"]).filter { it.isNotBlank() }.joinToString(" · "),
                    footer = { MetricsLine(p) },
                    onClick = { onOpenContent(post.id) },
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        // Coming up
        val moments = Moments.upcoming(tabs.getValue(RecordTab.CALENDAR).rows, today, name).take(4)
        if (moments.isNotEmpty()) {
            SectionLabel("Coming up")
            moments.forEach { MomentCard(it, today, Modifier.padding(vertical = 4.dp)) }
        }

        // Insights
        SectionLabel("Insights")
        val insights = forClient(tabs.getValue(RecordTab.INSIGHTS).rows, name)
        if (insights.isEmpty()) Hint("No insights for this client yet.")
        insights.take(5).forEach { InsightCard(it, Modifier.padding(vertical = 4.dp)) { onOpenInsight(it.id) } }
        OutlinedButton(onClick = onNewInsight, modifier = Modifier.padding(top = 4.dp)) { Text(t("Write an insight")) }

        // Ideas
        SectionLabel("Ideas")
        val ideas = forClient(tabs.getValue(RecordTab.IDEAS).rows, name)
        if (ideas.isEmpty()) Hint("No ideas for this client yet.")
        ideas.take(6).forEach { idea ->
            RecordCard(
                title = idea["Title"],
                meta = listOf(t(idea["Category"]), idea.by, if (isOn(idea["Shared With Client"])) t("Shared") else "").filter { it.isNotBlank() }.joinToString(" · "),
                badge = ideaStatus(idea),
                onClick = { onOpenIdea(idea.id) },
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        OutlinedButton(onClick = onNewIdea, modifier = Modifier.padding(top = 4.dp)) { Text(t("Pitch an idea")) }

        // Team finds and saved references
        val finds = (forClient(tabs.getValue(RecordTab.TRENDS).rows, name).map { it to it["Topic"] } +
            forClient(tabs.getValue(RecordTab.REFERENCES).rows, name).map { it to it["Title"].ifBlank { it["Link"] } })
            .sortedByDescending { it.first["Submitted At"] }.take(6)
        if (finds.isNotEmpty()) {
            SectionLabel("Latest finds")
            finds.forEach { (r, title) ->
                val link = r["Link"].ifBlank { r["Drive Files"].lines().firstOrNull().orEmpty() }
                RecordCard(
                    title = title,
                    meta = listOf(t(r["Find Type"]), r["Platform"].ifBlank { r["Category"] }, r["Submitted At"].take(10)).filter { it.isNotBlank() }.joinToString(" · "),
                    body = r["Description"].ifBlank { r["Notes"] }.ifBlank { null },
                    onClick = link.takeIf { it.isNotBlank() }?.let { { openUrl(context, it) } },
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        // News from the Inspiration feed's searches for this client
        val mine = news.orEmpty().filter { it.client.equals(name, ignoreCase = true) }.take(6)
        if (mine.isNotEmpty()) {
            SectionLabel("In the news")
            mine.forEach { n ->
                RecordCard(
                    title = n.title, meta = n.detail, icon = Icons.Outlined.Newspaper,
                    onClick = { openUrl(context, n.link) }, modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        SectionLabel("Research")
        clientTools(c).forEach { ToolCard(it, Modifier.padding(vertical = 4.dp)) }
        Spacer(Modifier.height(24.dp))
    }
}

/** Super Admins add or edit a client. The Name is the key records use, so it can't change once saved. */
@Composable
fun ClientFormScreen(
    submit: SubmitState,
    onBack: () -> Unit,
    initial: SheetRow? = null,
    taken: List<String> = emptyList(),
    onSubmit: (Map<String, Any?>) -> Unit,
) {
    val editing = initial != null
    var name by rememberSaveable { mutableStateOf(initial?.get("Name").orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.get("Category").orEmpty()) }
    var competitors by rememberSaveable { mutableStateOf(initial?.get("Competitors").orEmpty()) }
    var channels by rememberSaveable {
        mutableStateOf(initial?.get("Priority Channels")?.split(',')?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet().orEmpty())
    }
    var regions by rememberSaveable { mutableStateOf(initial?.get("Regions").orEmpty()) }
    var emails by rememberSaveable { mutableStateOf(initial?.get("Contact Emails").orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial?.get("Notes").orEmpty()) }
    var active by rememberSaveable { mutableStateOf(initial?.let { isActive(it) } ?: true) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val duplicate = !editing && taken.any { it.equals(name.trim(), ignoreCase = true) }
    val valid = name.isNotBlank() && !duplicate

    FormPage(if (editing) "Edit client" else "Add a client", onBack) {
        if (editing) {
            Text(name, style = MaterialTheme.typography.headlineSmall)
            Hint("The name is what records use, so it stays as it is. Rename it in the Sheet if you must, and update the records' Client column too.")
        } else {
            Field("Brand Name", name, { name = it }, isError = tried && !valid, supporting = if (duplicate) "A client with this name already exists." else null)
        }
        Field("Category", category, { category = it }, placeholder = "e.g. Coffee shop, Skincare")
        Field("Competitors", competitors, { competitors = it }, singleLine = false, minLines = 2, placeholder = "Brand names, comma separated")
        SectionLabel("Priority Channels")
        MultiChoiceChips(Choices.platforms, channels) { channels = it }
        Spacer(Modifier.height(6.dp))
        Field("Regions", regions, { regions = it }, placeholder = "e.g. Jabodetabek, Surabaya")
        Field("Contact Emails", emails, { emails = it }, singleLine = false, minLines = 2,
            supporting = "Google emails that may sign in to this client's view, comma separated")
        Field("Notes", notes, { notes = it }, singleLine = false, minLines = 2, supporting = "Internal: clients never see this")
        if (editing) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                Text(t("Active (can sign in, shows on forms)"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = active, onCheckedChange = { active = it })
            }
        }
        if (tried && name.isBlank()) Text(t("Give the client a name."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (editing) "Save changes" else "Add client", submit.busy, submit.progress) {
            tried = true
            if (valid) onSubmit(
                buildMap {
                    if (!editing) put("Name", name.trim())
                    put("Category", category.trim()); put("Competitors", competitors.trim())
                    put("Priority Channels", Choices.platforms.filter { it in channels }.joinToString(", "))
                    put("Regions", regions.trim()); put("Contact Emails", emails.trim()); put("Notes", notes.trim())
                    put("Active", if (active) "TRUE" else "FALSE")
                },
            )
        }
    }
}
