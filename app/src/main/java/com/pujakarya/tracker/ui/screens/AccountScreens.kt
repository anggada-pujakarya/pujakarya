package com.pujakarya.tracker.ui.screens

import com.pujakarya.tracker.ui.components.Avatar
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import com.pujakarya.tracker.ui.I18n
import com.pujakarya.tracker.ui.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.pujakarya.tracker.data.Quota
import com.pujakarya.tracker.data.Records
import com.pujakarya.tracker.data.User
import com.pujakarya.tracker.ui.SubmitState
import com.pujakarya.tracker.ui.TeamState
import com.pujakarya.tracker.ui.components.ErrorBanner
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.GradientTitle
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.components.SubmitButton
import com.pujakarya.tracker.BuildConfig
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Shown right after signing in with an admin-set starting password, and from Settings. */
@Composable
fun ChangePasswordScreen(
    user: User,
    forced: Boolean,
    submit: SubmitState,
    onBack: (() -> Unit)?,
    onSignOut: () -> Unit,
    onSubmit: (old: String, new: String) -> Unit,
) {
    var old by rememberSaveable { mutableStateOf("") }
    var new by rememberSaveable { mutableStateOf("") }
    var again by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val problem = when {
        user.hasPassword && old.isBlank() -> "Enter your current password."
        new.length < 8 -> "Use at least 8 characters."
        new == old -> "Choose a password different from the starting one."
        new != again -> "The new passwords don't match."
        else -> null
    }
    val body: @Composable () -> Unit = {
        if (forced) {
            GradientTitle("Choose your password")
            Spacer(Modifier.height(6.dp))
            Text(
                t("Welcome, {0}. Your admin gave you a starting password. Please replace it with one only you know.", user.name),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
        }
        if (user.hasPassword) Field(if (forced) "Starting password" else "Current password", old, { old = it }, keyboard = KeyboardType.Password, password = true)
        Field("New Password", new, { new = it }, keyboard = KeyboardType.Password, password = true, supporting = "At least 8 characters")
        Field("Repeat New Password", again, { again = it }, keyboard = KeyboardType.Password, password = true)
        if (tried && problem != null) Text(problem, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        SubmitButton("Save password", submit.busy, submit.progress) {
            tried = true
            if (problem == null) onSubmit(old, new)
        }
        if (forced) TextButton(onClick = onSignOut) { Text(t("Sign out")) }
    }
    if (onBack != null) {
        FormPage(if (user.hasPassword) "Change password" else "Set a password", onBack) { body() }
    } else {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) { body() }
    }
}

/** "2026-12-18 19:00" → "Fri, 18 Dec 19:00" in the chosen language. */
fun deadlineLabel(stamp: String): String = runCatching {
    java.time.LocalDateTime.parse(stamp.replace(' ', 'T')).format(DateTimeFormatter.ofPattern("EEE, d MMM HH:mm", I18n.locale))
}.getOrDefault(stamp)

/** Today's idea progress for the signed-in person. */
@Composable
fun QuotaCard(quota: Quota?, modifier: Modifier = Modifier, onAdd: (() -> Unit)? = null) {
    if (quota == null || quota.exempt) return
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (quota.done) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("Today's ideas"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Text(t("{0} of {1}", quota.ideas, quota.required), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                LinearProgressIndicator(
                    progress = { (quota.ideas.toFloat() / quota.required.coerceAtLeast(1)).coerceAtMost(1f) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                )
                Text(
                    if (quota.done) t("Daily quota done. Extra ideas are always welcome.")
                    else t("{0} more to go today.", quota.required - quota.ideas),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (quota.weekRequired > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(t("This week: {0} of {1}", quota.weekIdeas, quota.weekRequired), style = MaterialTheme.typography.titleSmall)
                    LinearProgressIndicator(
                        progress = { (quota.weekIdeas.toFloat() / quota.weekRequired).coerceAtMost(1f) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        if (quota.weekDone) t("Weekly target done.") else t("Due {0} WIB", deadlineLabel(quota.weekDeadline)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!quota.done && onAdd != null) {
                Spacer(Modifier.width(12.dp))
                TextButton(onClick = onAdd) { Text(t("Add idea")) }
            }
        }
    }
}

/** Admin view: who has reached the daily idea quota. */
@Composable
fun TeamScreen(team: TeamState, onBack: () -> Unit, onLoad: (String) -> Unit) {
    val context = LocalContext.current
    var day by rememberSaveable { mutableStateOf(Records.today()) }
    val date = Records.parseDate(day) ?: LocalDate.now()
    LaunchedEffect(day) { onLoad(day) }
    FormPage("Team ideas", onBack) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { day = date.minusDays(1).format(Records.dateFmt) }) { Icon(Icons.Outlined.ChevronLeft, t("Previous day")) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (date == LocalDate.now()) t("Today") else date.format(DateTimeFormatter.ofPattern("EEEE", I18n.locale)), style = MaterialTheme.typography.titleLarge)
                Text(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", I18n.locale)), style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { day = date.plusDays(1).format(Records.dateFmt) }, enabled = date < LocalDate.now()) { Icon(Icons.Outlined.ChevronRight, t("Next day")) }
        }
        if (team.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        team.error?.let { ErrorBanner(it) { onLoad(day) } }
        team.data?.let { data ->
            val counted = data.people.filter { !it.exempt }
            SectionLabel(t("{0} of {1} reached the quota", counted.count { it.done }, counted.size))
            if (data.weekDeadline.isNotBlank()) Hint(t("Week until {0} WIB", deadlineLabel(data.weekDeadline)))
            data.people.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        Avatar(p.photo, p.name, size = 44.dp)
                        // Status on the photo's corner: star = exempt, tick = done today, empty ring = not yet.
                        Box(
                            Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp).size(20.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                when { p.exempt -> Icons.Outlined.Star; p.done -> Icons.Outlined.CheckCircle; else -> Icons.Outlined.RadioButtonUnchecked },
                                null,
                                tint = if (p.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                        Text(p.role + (if (p.exempt) " · " + t("exempt") else ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (p.exempt) "${p.ideas}" else "${p.ideas} / ${p.required}", style = MaterialTheme.typography.titleMedium)
                        if (!p.exempt) Text(
                            t("Week") + " ${p.weekIdeas} / ${p.weekRequired}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (p.weekDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (data.sheetUrl.isNotBlank()) TextButton(onClick = { openUrl(context, data.sheetUrl) }) { Text(t("Open the Google Sheet")) }
        }
        Spacer(Modifier.height(24.dp))
    }
}


/**
 * What a client sees after signing in to the team app. Their view of PUJAKARYA (published content, results,
 * shared ideas and insights, and the calendar for their brand) is the web portal; the app's records are for the team.
 */
@Composable
fun ClientWelcomeScreen(user: User, onSignOut: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        GradientTitle(t("Hi, {0}!", user.name))
        Spacer(Modifier.height(10.dp))
        val context = LocalContext.current
        Text(
            if (user.client.isBlank()) t("Your client view lives on the web: results, insights, ideas and dates in one page.")
            else t("Your PUJAKARYA view for {0} lives on the web: results, insights, ideas and dates in one page.", user.client),
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = { openUrl(context, BuildConfig.PORTAL_URL) }) { Text(t("Open Client Portal")) }
        Spacer(Modifier.height(8.dp))
        Text(
            t("This app is where the PUJAKARYA team works, so there's nothing to manage here."),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        TextButton(onClick = onSignOut) { Text(t("Sign out")) }
    }
}
