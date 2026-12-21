package com.pujakarya.tracker.ui.screens

import com.pujakarya.tracker.ui.t
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pujakarya.tracker.data.Choices
import com.pujakarya.tracker.data.LinkPreview
import androidx.compose.foundation.lazy.grid.LazyGridScope
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.ui.components.ClientPicker
import com.pujakarya.tracker.ui.components.EditAction
import com.pujakarya.tracker.ui.SharedPayload
import com.pujakarya.tracker.ui.SubmitState
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.components.ChoiceChips
import com.pujakarya.tracker.ui.components.MediaPicker
import com.pujakarya.tracker.ui.components.EmptyState
import com.pujakarya.tracker.ui.components.ErrorBanner
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.ScreenHeader
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton

/** Radar → Saved: links, images and videos the team kept (the References tab). */
internal fun LazyGridScope.savedItems(
    refs: TabData,
    rows: List<SheetRow>,
    type: String,
    onType: (String) -> Unit,
    findType: String,
    onFindType: (String) -> Unit,
    onNew: () -> Unit,
    onRefresh: () -> Unit,
    canEdit: (SheetRow) -> Boolean,
    onEdit: (String) -> Unit,
    onInsight: (SheetRow) -> Unit,
    context: android.content.Context,
) {
    val shown = rows.filter { (type.isBlank() || it["Type"] == type) && (findType.isBlank() || it["Find Type"] == findType) }
    fullItem {
        if (refs.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        refs.error?.let { ErrorBanner(it, onRefresh) }
        ChoiceChips(Choices.referenceTypes, type, onType, Modifier.padding(horizontal = 16.dp), allowNone = true)
        ChoiceChips(Choices.findTypes, findType, onFindType, Modifier.padding(horizontal = 16.dp), allowNone = true)
    }
    if (refs.loaded && shown.isEmpty() && refs.error == null) {
        fullItem { EmptyState("Nothing saved yet", "Saw something good? Share the link, or upload the image or video.", "Save a reference", onNew) }
    }
    items(shown, key = { "rf-" + it.id.ifBlank { "row${it.index}" } }) { row ->
        val files = row["Drive Files"].lines().filter { it.isNotBlank() }
        val link = row["Link"].ifBlank { files.firstOrNull().orEmpty() }
        RecordCard(
            title = row["Title"].ifBlank { row["Link"] },
            meta = listOf(t(row["Find Type"]), row["Category"], row.by, row["Submitted At"].take(10))
                .filter { it.isNotBlank() }.joinToString(" · "),
            body = listOf(row["Notes"], row["Tags"].takeIf { it.isNotBlank() }?.let { "#" + it.replace(", ", " #") }.orEmpty())
                .filter { it.isNotBlank() }.joinToString("\n"),
            badge = if (files.isNotEmpty()) t(if (files.size > 1) "{0} files" else "{0} file", files.size) else null,
            icon = when (row["Type"]) { "Image" -> Icons.Outlined.Image; "Video" -> Icons.Outlined.Videocam; else -> Icons.Outlined.Link },
            links = listOf(row["Link"]) + files,
            badge2 = row["Client"].ifBlank { null },
            footer = {
                Row {
                    TextButton(onClick = { onInsight(row) }) { Text(t("Turn into insight")) }
                    if (canEdit(row)) EditAction { onEdit(row.id) }
                }
            },
            onClick = if (link.isNotBlank()) ({ openUrl(context, link) }) else null,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun ReferenceFormScreen(
    submit: SubmitState,
    shared: SharedPayload?,
    onBack: () -> Unit,
    clients: List<String> = emptyList(),
    /** The reference being edited, or null to share a new one. Uploaded files can't be changed when editing. */
    initial: SheetRow? = null,
    onPreview: (String, (LinkPreview) -> Unit) -> Unit = { _, _ -> },
    onSubmit: (Map<String, Any?>, List<Uri>) -> Unit,
) {
    val context = LocalContext.current
    val editing = initial != null
    val hasFiles = initial?.get("Drive Files")?.isNotBlank() == true
    var type by rememberSaveable { mutableStateOf(initial?.get("Type")?.ifBlank { null } ?: "Link") }
    var title by rememberSaveable { mutableStateOf(initial?.get("Title").orEmpty()) }
    var link by rememberSaveable { mutableStateOf(initial?.get("Link").orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.get("Category").orEmpty()) }
    var tags by rememberSaveable { mutableStateOf(initial?.get("Tags").orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial?.get("Notes").orEmpty()) }
    var client by rememberSaveable { mutableStateOf(initial?.get("Client").orEmpty()) }
    var findType by rememberSaveable { mutableStateOf(initial?.get("Find Type").orEmpty()) }
    var thumb by rememberSaveable { mutableStateOf("") }
    var media by remember { mutableStateOf(listOf<Uri>()) }
    var tried by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(shared) {
        if (shared != null) {
            firstUrl(shared.text)?.let { link = it }
            val rest = shared.text?.let { t -> firstUrl(t)?.let { t.replace(it, "") } ?: t }?.trim().orEmpty()
            if (rest.isNotBlank() && title.isBlank()) title = rest.lines().first().take(120)
            if (shared.uris.isNotEmpty()) {
                media = shared.uris
                type = if (shared.uris.any { context.contentResolver.getType(it)?.startsWith("video/") == true }) "Video" else "Image"
            }
        }
    }

    val needsMedia = type != "Link"
    val valid = when {
        editing -> link.isNotBlank() || hasFiles
        needsMedia -> media.isNotEmpty() || link.isNotBlank()
        else -> link.isNotBlank()
    }

    LinkPreviewEffect(link, onPreview) { p ->
        if (title.isBlank()) title = p.title.take(120)
        thumb = p.thumbnail
    }

    FormPage(if (editing) "Edit reference" else "Save a reference", onBack) {
        ClientPicker(clients, client) { client = it }
        SectionLabel("Find Type")
        ChoiceChips(Choices.findTypes, findType, { findType = it }, allowNone = true)
        Spacer(Modifier.height(4.dp))
        SectionLabel("Type")
        ChoiceChips(Choices.referenceTypes, type, { type = it })
        Spacer(Modifier.height(8.dp))
        Field("Link", link, { link = it }, keyboard = KeyboardType.Uri, placeholder = "https://", isError = tried && !valid && !needsMedia,
            supporting = if (needsMedia) "Optional when you upload files" else null)
        LinkThumbnail(thumb)
        if (editing) {
            if (hasFiles) Hint("Uploaded files stay as they are.")
        } else if (needsMedia) {
            SectionLabel("Files")
            MediaPicker(media, { media = it }, kind = type, enabled = true)
        }
        Field("Title", title, { title = it }, placeholder = "What is it, in a few words")
        SectionLabel("Category")
        ChoiceChips(Choices.referenceCategories, category, { category = it }, allowNone = true)
        Spacer(Modifier.height(8.dp))
        Field("Tags", tags, { tags = it }, placeholder = "comma separated, e.g. ramadan, b-roll, hook")
        Field("What makes it interesting?", notes, { notes = it }, singleLine = false, minLines = 3)
        PrivacyHint()
        if (tried && !valid) Text(if (needsMedia) "Choose at least one file or add a link." else "Add the link.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (editing) "Save changes" else if (media.isNotEmpty() && needsMedia) "Upload & save" else "Save reference", submit.busy, submit.progress) {
            tried = true
            if (valid) onSubmit(
                mapOf(
                    "Type" to type, "Title" to title.trim(), "Link" to link.trim(), "Category" to category,
                    "Tags" to tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.joinToString(", "),
                    "Notes" to notes.trim(), "Client" to client, "Find Type" to findType,
                ),
                if (needsMedia && !editing) media else emptyList(),
            )
        }
    }
}
