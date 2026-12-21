package com.pujakarya.tracker.ui.screens

import androidx.compose.foundation.layout.width
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import com.pujakarya.tracker.ui.components.Avatar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import com.pujakarya.tracker.ui.I18n
import com.pujakarya.tracker.ui.t
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.TravelExplore
import com.pujakarya.tracker.data.Moments
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.RecordTab
import com.pujakarya.tracker.data.Records
import com.pujakarya.tracker.data.Quota
import com.pujakarya.tracker.data.User
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.UpdateState
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.theme.HeaderGradient
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    user: User,
    quota: Quota?,
    tabs: Map<RecordTab, TabData>,
    update: UpdateState,
    onOpenTeam: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewContent: () -> Unit,
    onNewReference: () -> Unit,
    onNewIdea: () -> Unit,
    onNewTrend: () -> Unit,
    onOpenTrends: () -> Unit,
    onShowUpdate: () -> Unit,
    photoBusy: Boolean = false,
    onPhoto: (android.net.Uri) -> Unit = {},
    onNewInsight: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenIdeas: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    onOpenInsight: (String) -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onPhoto(uri) }
    val today = LocalDate.now()
    val trendsToday = tabs.getValue(RecordTab.TRENDS).rows.filter { Records.parseDate(it["Spotted Date"]) == today }
    val ideasWeek = tabs.getValue(RecordTab.IDEAS).rows.count { Records.parseDate(it["Submitted At"])?.isAfter(today.minusDays(7)) == true }
    val contentMonth = tabs.getValue(RecordTab.CONTENT).rows.count {
        val d = Records.parseDate(it["Published Date"]) ?: Records.parseDate(it["Submitted At"])
        d != null && d.year == today.year && d.month == today.month
    }
    val insightsWeek = tabs.getValue(RecordTab.INSIGHTS).rows.count { Records.parseDate(it["Submitted At"])?.isAfter(today.minusDays(7)) == true }
    val nextMoments = Moments.upcoming(tabs.getValue(RecordTab.CALENDAR).rows, today).take(2)
    val waiting = if (user.role == "Super Admin") tabs.getValue(RecordTab.IDEAS).rows.count { ideaStatus(it) == "New" } else 0
    // New Radar items tagged to a client in the last 7 days: finds, saved references and insights.
    val forClients = listOf(RecordTab.TRENDS, RecordTab.REFERENCES, RecordTab.INSIGHTS).flatMap { tab ->
        tabs.getValue(tab).rows.filter { it["Client"].isNotBlank() && Records.parseDate(it["Submitted At"])?.isAfter(today.minusDays(7)) == true }.map { tab to it }
    }.sortedByDescending { it.second["Submitted At"] }.take(5)

    AdaptiveList {
        fullItem {
            Box(
                Modifier.fillMaxWidth().padding(16.dp).clip(MaterialTheme.shapes.extraLarge).background(HeaderGradient)
                    .padding(start = 22.dp, end = 8.dp, top = 18.dp, bottom = 22.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t("PUJAKARYA"), style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                        IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, t("Settings"), tint = Color.White) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            Avatar(
                                user.photo, user.name,
                                Modifier.border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape).clickable(enabled = !photoBusy) {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                size = 64.dp, background = Color.White.copy(alpha = 0.18f), contentColor = Color.White,
                            )
                            if (photoBusy) CircularProgressIndicator(Modifier.size(64.dp), color = Color.White, strokeWidth = 2.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(greeting() + ",", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.9f))
                            Text(user.name.substringBefore(' '), style = MaterialTheme.typography.displaySmall, color = Color.White, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", I18n.locale)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
        if (update is UpdateState.Available || update is UpdateState.Ready || update is UpdateState.Downloading) {
            fullItem {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = onShowUpdate),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SystemUpdate, null)
                        Text(t("A new version of the app is ready."), Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onShowUpdate) { Text(t("Update")) }
                    }
                }
            }
        }
        fullItem { QuotaCard(quota, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), onAdd = onNewIdea) }
        if (nextMoments.isNotEmpty()) {
            fullItem {
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Coming up", Modifier.weight(1f))
                    TextButton(onClick = onOpenCalendar) { Text(t("Calendar")) }
                }
            }
            items(nextMoments.size) { i ->
                MomentCard(nextMoments[i], today, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), onClick = onOpenCalendar)
            }
        }
        if (waiting > 0) {
            fullItem {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onOpenIdeas),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lightbulb, null)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(t(if (waiting == 1) "{0} idea is waiting for you" else "{0} ideas are waiting for you", waiting), style = MaterialTheme.typography.titleSmall)
                            Text(t("Tick the good ones in Ideas and tap Confirm"), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        if (user.isAdmin) {
            fullItem {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onOpenTeam),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Groups, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(t("Team Ideas Today"), style = MaterialTheme.typography.titleSmall)
                            Text(t("See who has reached the daily quota"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(user.role, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
        fullItem {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(t("Trends Today"), trendsToday.size, Modifier.weight(1f))
                Stat(t("Ideas · 7 Days"), ideasWeek, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(t("Content This Month"), contentMonth, Modifier.weight(1f))
                Stat(t("Insights · 7 Days"), insightsWeek, Modifier.weight(1f))
            }
        }
        fullItem { SectionLabel("Quick add", Modifier.padding(horizontal = 20.dp)) }
        fullItem {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Action(t("Log today's trend"), Icons.Outlined.Bolt, Modifier.weight(1f), onNewTrend)
                    Action(t("Save a reference"), Icons.Outlined.CollectionsBookmark, Modifier.weight(1f), onNewReference)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Action(t("Write an insight"), Icons.Outlined.Insights, Modifier.weight(1f), onNewInsight)
                    Action(t("Pitch an idea"), Icons.Outlined.Lightbulb, Modifier.weight(1f), onNewIdea)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Action(t("Log published content"), Icons.Outlined.PostAdd, Modifier.weight(1f), onNewContent)
                    Action(t("Research Tools"), Icons.Outlined.TravelExplore, Modifier.weight(1f), onOpenTools)
                }
            }
        }
        if (forClients.isNotEmpty()) {
            fullItem { SectionLabel("New for clients", Modifier.padding(horizontal = 20.dp)) }
            items(forClients.size) { i ->
                val (tab, r) = forClients[i]
                val link = r["Link"].ifBlank { r["Source Links"].lines().firstOrNull().orEmpty() }
                RecordCard(
                    title = r["Topic"].ifBlank { r["Title"] }.ifBlank { r["Link"] },
                    meta = listOf(t(if (tab == RecordTab.TRENDS) "Team Find" else if (tab == RecordTab.INSIGHTS) "Insight" else "Saved"), r.by, r["Submitted At"].take(10))
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    badge2 = r["Client"],
                    icon = when (tab) { RecordTab.TRENDS -> Icons.AutoMirrored.Outlined.TrendingUp; RecordTab.INSIGHTS -> Icons.Outlined.Insights; else -> Icons.Outlined.CollectionsBookmark },
                    onClick = if (tab == RecordTab.INSIGHTS) ({ onOpenInsight(r.id) }) else link.takeIf { it.isNotBlank() }?.let { url -> { openUrl(context, url) } },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }
        }
        fullItem {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Spotted today", Modifier.weight(1f))
                TextButton(onClick = onOpenTrends) { Text(t("All trends")) }
            }
        }
        if (trendsToday.isEmpty()) {
            fullItem {
                Text(
                    "No trends logged yet today. Be the first to share what you found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        items(trendsToday.take(5).size) { i ->
            val tr = trendsToday[i]
            RecordCard(
                title = tr["Topic"],
                meta = listOf(tr["Platform"], tr.by).filter { it.isNotBlank() }.joinToString(" · "),
                body = tr["Description"],
                badge = tr["Momentum"].ifBlank { null },
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
            )
        }
        fullItem { Spacer(Modifier.height(24.dp)) }
    }
}

private fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 11 -> t("Good morning")
        h < 15 -> t("Good afternoon")
        h < 18 -> t("Good evening")
        else -> t("Good night")
    }
}

@Composable
private fun Stat(label: String, value: Int, modifier: Modifier) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Action(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(10.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
