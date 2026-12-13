package com.pujakarya.tracker.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.ViewTimeline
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
    "Long form" -> Icons.Outlined.Movie
    "Short form" -> Icons.Outlined.Smartphone
    "Program" -> Icons.Outlined.ViewTimeline
    "Offline event" -> Icons.Outlined.Celebration
    else -> Icons.Outlined.Lightbulb
}

@Composable
fun IdeasScreen(ideas: TabData, quota: Quota?, onRefresh: () -> Unit, onNew: () -> Unit) {
    val context = LocalContext.current
    var category by rememberSaveable { mutableStateOf("") }
    val rows = ideas.rows.filter { category.isBlank() || it["Category"] == category }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                ScreenHeader("Ideas", "Long form, short form, programs and offline events.") {
                    IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Refresh") }
                }
                if (ideas.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                ideas.error?.let { ErrorBanner(it, onRefresh) }
                QuotaCard(quota, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                ChoiceChips(Choices.ideaCategories, category, { category = it }, Modifier.padding(horizontal = 16.dp), allowNone = true)
            }
            if (ideas.loaded && rows.isEmpty() && ideas.error == null) {
                item { EmptyState("No ideas yet", "Every program starts as a rough thought. Share yours.", "Pitch an idea", onNew) }
            }
            items(rows, key = { it.id.ifBlank { "row${it.rowNumber}" } }) { row ->
                val extra = listOf(row["Event Date"], row["Location"]).filter { it.isNotBlank() }.joinToString(" · ")
                RecordCard(
                    title = row["Title"],
                    meta = listOf(row["Category"], row["Platforms"], row.by, row["Submitted At"].take(10))
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    body = listOf(row["Description"], extra, row["Topics"].takeIf { it.isNotBlank() }?.let { "Topics: $it" }.orEmpty())
                        .filter { it.isNotBlank() }.joinToString("\n"),
                    badge = row["Status"].ifBlank { null },
                    icon = ideaIcon(row["Category"]),
                    badge2 = row["Drive Files"].lines().count { it.isNotBlank() }.takeIf { it > 0 }?.let { "$it file${if (it > 1) "s" else ""}" },
                    onClick = (firstUrl(row["Drive Files"]) ?: firstUrl(row["Reference Links"]))?.let { url -> { openUrl(context, url) } },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNew,
            icon = { Icon(Icons.Outlined.Add, null) },
            text = { Text("Pitch an idea") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

@Composable
fun IdeaFormScreen(
    submit: SubmitState,
    onBack: () -> Unit,
    onSubmit: (Map<String, Any?>, List<Uri>) -> Unit,
) {
    var category by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var topics by rememberSaveable { mutableStateOf(setOf<String>()) }
    var otherTopics by rememberSaveable { mutableStateOf("") }
    var media by remember { mutableStateOf(listOf<Uri>()) }
    var platforms by rememberSaveable { mutableStateOf(setOf<String>()) }
    var audience by rememberSaveable { mutableStateOf("") }
    var refs by rememberSaveable { mutableStateOf("") }
    var eventDate by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val valid = category.isNotBlank() && title.isNotBlank() && description.isNotBlank()
    val isEventLike = category == "Offline event" || category == "Program"

    FormPage("Pitch an idea", onBack) {
        SectionLabel("What kind of idea?")
        ChoiceChips(Choices.ideaCategories, category, { category = it })
        Spacer(Modifier.height(8.dp))
        Field("Working title", title, { title = it }, isError = tried && title.isBlank())
        Field(
            "The idea", description, { description = it }, singleLine = false, minLines = 4, isError = tried && description.isBlank(),
            placeholder = "Hook, format, why our audience will care",
        )
        SectionLabel("Topics (tick all that fit)")
        MultiChoiceChips(Choices.ideaTopics, topics) { topics = it }
        if ("Others" in topics) {
            Field("Other topics", otherTopics, { otherTopics = it }, placeholder = "Type your own, comma separated")
        }
        if (category != "Offline event") {
            SectionLabel("Platforms")
            MultiChoiceChips(Choices.platforms, platforms) { platforms = it }
        }
        Field("Target audience", audience, { audience = it }, placeholder = "Optional")
        SectionLabel("References")
        Field("Reference links", refs, { refs = it }, singleLine = false, minLines = 2, placeholder = "One link per line, optional", keyboard = KeyboardType.Uri)
        MediaPicker(media, { media = it }, kind = "Both", enabled = true, maxBytes = IDEA_MAX_BYTES)
        if (isEventLike) {
            SectionLabel(if (category == "Program") "Program details" else "Event details")
            DateField(if (category == "Program") "Target start date" else "Proposed date", eventDate, { eventDate = it })
            if (category == "Offline event") Field("Location / venue", location, { location = it })
            Field("Estimated budget (IDR)", budget, { budget = it.filter { c -> c.isDigit() } }, keyboard = KeyboardType.Number)
        }
        if (tried && !valid) Text("Pick a kind of idea and add a title and description.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (media.isEmpty()) "Submit idea" else "Upload & submit idea", submit.busy, submit.progress) {
            tried = true
            val topicList = (topics - "Others") + otherTopics.split(',').map { it.trim() }.filter { it.isNotBlank() } +
                (if ("Others" in topics && otherTopics.isBlank()) listOf("Others") else emptyList())
            if (valid) onSubmit(
                mapOf(
                    "Category" to category, "Title" to title.trim(), "Description" to description.trim(),
                    "Topics" to topicList.joinToString(", "),
                    "Platforms" to platforms.joinToString(", "), "Target Audience" to audience.trim(),
                    "Reference Links" to refs.trim(), "Event Date" to eventDate, "Location" to location.trim(),
                    "Estimated Budget" to budget.toLongOrNull(), "Status" to "New",
                ),
                media,
            )
        }
    }
}
