package com.pujakarya.tracker.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.Choices
import com.pujakarya.tracker.data.Moment
import com.pujakarya.tracker.data.Records
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.ui.I18n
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
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton
import com.pujakarya.tracker.ui.t
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** "Today", "Tomorrow", "In 5 Days" or "On Now": a badge, so every word starts with a capital. */
fun countdown(m: Moment, today: LocalDate): String = when {
    m.isOn(today) && m.end != m.start -> t("On Now")
    m.isOn(today) -> t("Today")
    m.daysUntil(today) == 1L -> t("Tomorrow")
    else -> t("In {0} Days", m.daysUntil(today))
}

fun momentDates(m: Moment): String {
    val f = DateTimeFormatter.ofPattern("d MMM", I18n.locale)
    return if (m.end != m.start) "${m.start.format(f)} – ${m.end.format(f)}" else m.start.format(DateTimeFormatter.ofPattern("EEE, d MMM", I18n.locale))
}

/** The moment's name in the app's language: the Indonesian column when the app is in Bahasa Indonesia. */
fun momentName(m: Moment): String = if (I18n.isIndonesian) m.row["Indonesian"].ifBlank { m.title } else m.title

@Composable
fun MomentCard(m: Moment, today: LocalDate, modifier: Modifier = Modifier, footer: @Composable (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
    RecordCard(
        title = momentName(m),
        meta = listOf(momentDates(m), t(Choices.calendarType(m.row["Type"]))).filter { it.isNotBlank() }.joinToString(" · "),
        body = m.row["Notes"].ifBlank { null },
        badge = countdown(m, today),
        badge2 = m.client.ifBlank { null },
        icon = Icons.Outlined.Event,
        footer = footer,
        onClick = onClick,
        modifier = modifier,
    )
}

/** Radar → Calendar: upcoming Indonesian moments, month by month. */
internal fun LazyGridScope.calendarItems(
    calendar: TabData,
    moments: List<Moment>,
    today: LocalDate,
    onRefresh: () -> Unit,
    canEdit: (SheetRow) -> Boolean,
    onEdit: (String) -> Unit,
) {
    fullItem {
        if (calendar.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        calendar.error?.let { ErrorBanner(it, onRefresh) }
        Text(
            t("National holidays, joint leave, paydays and shopping promos to plan around. Admins add a brand's own dates."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
    if (calendar.loaded && moments.isEmpty() && calendar.error == null) {
        fullItem { EmptyState("Nothing coming up", "Admins can add dates in the Sheet's Calendar tab, or here with Add a date.") }
    }
    moments.groupBy { it.start.withDayOfMonth(1) }.forEach { (month, list) ->
        fullItem(key = "month-$month") {
            SectionLabel(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", I18n.locale)), Modifier.padding(horizontal = 20.dp))
        }
        items(list, key = { "ca-" + it.row.id.ifBlank { "row${it.row.index}" } + it.start }) { m ->
            MomentCard(
                m, today, Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                footer = if (canEdit(m.row)) ({ EditAction { onEdit(m.row.id) } }) else null,
            )
        }
    }
}

@Composable
fun MomentFormScreen(
    submit: SubmitState,
    clients: List<String>,
    onBack: () -> Unit,
    initial: SheetRow? = null,
    onSubmit: (Map<String, Any?>) -> Unit,
) {
    val editing = initial != null
    var date by rememberSaveable { mutableStateOf(initial?.get("Date")?.take(10)?.ifBlank { null } ?: Records.today()) }
    var end by rememberSaveable { mutableStateOf(initial?.get("End Date")?.take(10).orEmpty()) }
    var name by rememberSaveable { mutableStateOf(initial?.get("Moment").orEmpty()) }
    var indonesian by rememberSaveable { mutableStateOf(initial?.get("Indonesian").orEmpty()) }
    var type by rememberSaveable { mutableStateOf(initial?.get("Type")?.ifBlank { null }?.let(Choices::calendarType) ?: "Client Date") }
    var client by rememberSaveable { mutableStateOf(initial?.get("Client").orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial?.get("Notes").orEmpty()) }
    var active by rememberSaveable { mutableStateOf(initial?.get("Active")?.let { !Regex("^(false|no|n|0)$", RegexOption.IGNORE_CASE).matches(it) } ?: true) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val endOk = end.isBlank() || (Records.parseDate(end)?.let { e -> Records.parseDate(date)?.let { !e.isBefore(it) } } ?: false)
    val valid = name.isNotBlank() && Records.parseDate(date) != null && endOk

    FormPage(if (editing) "Edit date" else "Add a date", onBack) {
        Hint("Leave Client empty for a moment the whole team plans around; pick a client for a brand's own date.")
        Spacer(Modifier.height(6.dp))
        ClientPicker(clients, client) { client = it }
        Field("Moment", name, { name = it }, isError = tried && name.isBlank(), placeholder = "e.g. Store opening, Ramadan campaign")
        Field("Indonesian Name", indonesian, { indonesian = it }, placeholder = "Optional")
        DateField("Date", date, { date = it })
        DateField("End Date (Optional)", end, { end = it })
        if (end.isNotBlank()) androidx.compose.material3.TextButton(onClick = { end = "" }) { Text(t("One day only")) }
        SectionLabel("Type")
        ChoiceChips(Choices.calendarTypes, type, { type = it })
        Spacer(Modifier.height(6.dp))
        Field("Notes", notes, { notes = it }, singleLine = false, minLines = 2)
        if (editing) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                Text(t("Show in the calendar"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = active, onCheckedChange = { active = it })
            }
        }
        if (tried && !valid) Text(t("Add the moment and a date (the end date can't be before it)."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton(if (editing) "Save changes" else "Add date", submit.busy, submit.progress) {
            tried = true
            if (valid) onSubmit(
                mapOf(
                    "Date" to date, "End Date" to end, "Moment" to name.trim(), "Indonesian" to indonesian.trim(), "Type" to type,
                    "Client" to client, "Notes" to notes.trim(), "Active" to if (active) "TRUE" else "FALSE",
                ),
            )
        }
    }
}
