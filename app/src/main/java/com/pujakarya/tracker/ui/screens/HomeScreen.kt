package com.pujakarya.tracker.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Groups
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
import com.pujakarya.tracker.ui.theme.BrandGradient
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
) {
    val today = LocalDate.now()
    val trendsToday = tabs.getValue(RecordTab.TRENDS).rows.filter { Records.parseDate(it["Spotted Date"]) == today }
    val ideasWeek = tabs.getValue(RecordTab.IDEAS).rows.count { Records.parseDate(it["Submitted At"])?.isAfter(today.minusDays(7)) == true }
    val contentMonth = tabs.getValue(RecordTab.CONTENT).rows.count {
        val d = Records.parseDate(it["Published Date"]) ?: Records.parseDate(it["Submitted At"])
        d != null && d.year == today.year && d.month == today.month
    }
    val refsWeek = tabs.getValue(RecordTab.REFERENCES).rows.count { Records.parseDate(it["Submitted At"])?.isAfter(today.minusDays(7)) == true }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Box(
                Modifier.fillMaxWidth().padding(16.dp).clip(MaterialTheme.shapes.extraLarge).background(BrandGradient)
                    .padding(start = 22.dp, end = 8.dp, top = 18.dp, bottom = 22.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("PUJAKARYA", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                        IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, "Settings", tint = Color.White) }
                    }
                    Text(greeting() + ",", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.9f))
                    Text(user.name.substringBefore(' '), style = MaterialTheme.typography.displaySmall, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
        if (update is UpdateState.Available || update is UpdateState.Ready || update is UpdateState.Downloading) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = onShowUpdate),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SystemUpdate, null)
                        Text("A new version of the app is ready.", Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onShowUpdate) { Text("Update") }
                    }
                }
            }
        }
        item { QuotaCard(quota, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), onAdd = onNewIdea) }
        if (user.isAdmin) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onOpenTeam),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Groups, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text("Team ideas today", style = MaterialTheme.typography.titleSmall)
                            Text("See who has reached the daily quota", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(user.role, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Trends today", trendsToday.size, Modifier.weight(1f))
                Stat("Ideas · 7 days", ideasWeek, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Content this month", contentMonth, Modifier.weight(1f))
                Stat("References · 7 days", refsWeek, Modifier.weight(1f))
            }
        }
        item { SectionLabel("Quick add", Modifier.padding(horizontal = 20.dp)) }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Action("Log published content", Icons.Outlined.PostAdd, Modifier.weight(1f), onNewContent)
                    Action("Share a reference", Icons.Outlined.CollectionsBookmark, Modifier.weight(1f), onNewReference)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Action("Pitch an idea", Icons.Outlined.Lightbulb, Modifier.weight(1f), onNewIdea)
                    Action("Log today's trend", Icons.Outlined.Bolt, Modifier.weight(1f), onNewTrend)
                }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Spotted today", Modifier.weight(1f))
                TextButton(onClick = onOpenTrends) { Text("All trends") }
            }
        }
        if (trendsToday.isEmpty()) {
            item {
                Text(
                    "No trends logged yet today. Be the first to share what you found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        items(trendsToday.take(5).size) { i ->
            val t = trendsToday[i]
            RecordCard(
                title = t["Topic"],
                meta = listOf(t["Platform"], t.by).filter { it.isNotBlank() }.joinToString(" · "),
                body = t["Description"],
                badge = t["Momentum"].ifBlank { null },
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 11 -> "Selamat pagi"
        h < 15 -> "Selamat siang"
        h < 18 -> "Selamat sore"
        else -> "Selamat malam"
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
