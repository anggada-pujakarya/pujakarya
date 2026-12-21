package com.pujakarya.tracker.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.data.InspirationItem
import com.pujakarya.tracker.data.Moments
import com.pujakarya.tracker.data.RecordTab
import com.pujakarya.tracker.data.Records
import com.pujakarya.tracker.data.ResearchTool
import com.pujakarya.tracker.data.ResearchTools
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.ui.InspirationState
import com.pujakarya.tracker.ui.TabData
import com.pujakarya.tracker.ui.components.RecordCard
import com.pujakarya.tracker.ui.components.ScreenHeader
import com.pujakarya.tracker.ui.components.SectionLabel
import com.pujakarya.tracker.ui.t
import java.time.LocalDate

/** The Radar's views, in order. Team Finds is today's Trends tab and Saved is today's References tab. */
val RADAR_VIEWS = listOf("Team Finds", "Inspiration", "Saved", "Insights", "Calendar", "Tools")

/**
 * Links for one client: their ads and competitors' ads, search interest side by side and news, then the official checks
 * that fit their category (TKDN and Postel for tech, BPOM and halal for FMCG; halal when the category says neither).
 */
fun clientTools(client: SheetRow): List<ResearchTool> {
    val name = client["Name"]
    val rivals = ResearchTools.names(client["Competitors"])
    val tech = ResearchTools.isTech(client["Category"])
    val fmcg = ResearchTools.isFmcg(client["Category"])
    return buildList {
        add(ResearchTool(t("{0} Ads", name), t("What {0} runs on Facebook and Instagram", name), ResearchTools.metaAds(name)))
        if (tech) {
            add(ResearchTool("Cek TKDN", t("Search {0}'s products by brand or company name (Kemenperin)", name), ResearchTools.tool("Cek TKDN").url))
            add(ResearchTool("Cek Sertifikat Postel", t("Search {0}'s devices by brand; new models often show up before launch (SDPPI)", name),
                ResearchTools.tool("Cek Sertifikat Postel").url))
        }
        rivals.take(5).forEach { r -> add(ResearchTool(t("{0} Ads", r), t("Competitor ads in the Meta Ad Library"), ResearchTools.metaAds(r))) }
        if (rivals.isNotEmpty()) add(ResearchTool(t("Search Interest"), t("{0} against its competitors on Google Trends Indonesia", name), ResearchTools.compareTrends(listOf(name) + rivals)))
        add(ResearchTool(t("{0} News", name), t("Google News Indonesia"), ResearchTools.news(name)))
        if (fmcg) add(ResearchTools.tool("Cek BPOM"))
        if (fmcg || !tech) add(ResearchTool(t("Halal Check"), t("Halal certificates under {0} (BPJPH)", name), ResearchTools.halal(name)))
    }
}

@Composable
fun ToolCard(tool: ResearchTool, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    RecordCard(
        title = t(tool.name),
        meta = t(tool.purpose),
        icon = Icons.Outlined.TravelExplore,
        onClick = { openUrl(context, tool.url) },
        modifier = modifier,
    )
}

private fun LazyGridScope.toolItems(client: SheetRow?, onCopyForClaude: () -> Unit) {
    fullItem {
        Text(
            t("Free, official sources set to Indonesia. Tap to open in the browser or the app."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
    if (client != null) {
        fullItem { SectionLabel(t("For {0}", client["Name"]), Modifier.padding(horizontal = 20.dp)) }
        items(clientTools(client), key = { "ct-" + it.url }) { ToolCard(it, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) }
        fullItem { SectionLabel("Everyone", Modifier.padding(horizontal = 20.dp)) }
    }
    items(ResearchTools.shelf, key = { "tool-" + it.url }) { ToolCard(it, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) }
    fullItem {
        SectionLabel("Claude", Modifier.padding(horizontal = 20.dp))
        RecordCard(
            title = if (client != null) t("Copy {0} for Claude", client["Name"]) else t("Copy market finds for Claude"),
            meta = if (client != null) t("Insights, finds, ideas, results and dates for this client, ready to paste")
            else t("Untagged insights, finds and what's trending in Indonesia, ready to paste"),
            icon = Icons.Outlined.ContentCopy,
            onClick = onCopyForClaude,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
        )
    }
}

/** Spot: everything the team watches, in one place. */
@Composable
fun RadarScreen(
    view: String,
    onView: (String) -> Unit,
    tabs: Map<RecordTab, TabData>,
    inspiration: InspirationState,
    clients: List<String>,
    isAdmin: Boolean,
    onRefresh: (RecordTab) -> Unit,
    onLoadInspiration: (Boolean) -> Unit,
    onSaveInspiration: (InspirationItem) -> Unit,
    onNewTrend: () -> Unit,
    onNewReference: () -> Unit,
    onNewInsight: () -> Unit,
    onNewMoment: () -> Unit,
    onInsightFrom: (RecordTab, SheetRow) -> Unit,
    onOpenInsight: (String) -> Unit,
    canEdit: (RecordTab, SheetRow) -> Boolean,
    onEdit: (RecordTab, String) -> Unit,
    onCopyForClaude: (String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var client by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf(Records.today()) }
    var region by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf("") }
    var refType by rememberSaveable { mutableStateOf("") }
    var findType by rememberSaveable { mutableStateOf("") }
    val today = LocalDate.now()
    fun rows(tab: RecordTab) = tabs.getValue(tab).rows.filter { client.isBlank() || it["Client"].equals(client, ignoreCase = true) }
    val clientRow = client.takeIf { it.isNotBlank() }?.let { c -> tabs.getValue(RecordTab.CLIENTS).rows.firstOrNull { it["Name"].equals(c, ignoreCase = true) } }
    val tabOf = mapOf("Team Finds" to RecordTab.TRENDS, "Saved" to RecordTab.REFERENCES, "Insights" to RecordTab.INSIGHTS, "Calendar" to RecordTab.CALENDAR)

    // One page per view: swipe left or right to move between them, or tap a chip. Each view keeps its scroll position.
    val pager = rememberPagerState(initialPage = RADAR_VIEWS.indexOf(view).coerceAtLeast(0)) { RADAR_VIEWS.size }
    val lists = RADAR_VIEWS.map { rememberLazyGridState() }
    val chipRow = rememberLazyListState()
    val showing = RADAR_VIEWS[pager.currentPage]
    // A chip tap, or Home opening a view, moves the pages there…
    LaunchedEffect(view) {
        val i = RADAR_VIEWS.indexOf(view).coerceAtLeast(0)
        if (pager.currentPage != i) pager.animateScrollToPage(i)
    }
    // …and a swipe tells the app which view is showing.
    LaunchedEffect(pager.settledPage) { onView(RADAR_VIEWS[pager.settledPage]) }
    // Keep the chip of the view on screen visible (Tools sits off the edge on phones).
    LaunchedEffect(pager.currentPage) { chipRow.animateScrollToItem((pager.currentPage - 1).coerceAtLeast(0)) }
    LaunchedEffect(showing) { if (showing == "Inspiration" && inspiration.feed == null) onLoadInspiration(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Radar", "Spot it, save it, make sense of it.") {
                IconButton(onClick = { if (showing == "Inspiration") onLoadInspiration(true) else tabOf[showing]?.let(onRefresh) }) {
                    Icon(Icons.Outlined.Refresh, t("Refresh"))
                }
            }
            LazyRow(
                state = chipRow,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(RADAR_VIEWS, key = { _, v -> v }) { i, v ->
                    FilterChip(
                        selected = v == showing, onClick = { onView(v); if (view == v) scope.launch { pager.animateScrollToPage(i) } },
                        label = { Text(t(v)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            if (clients.isNotEmpty()) {
                // One scrolling line, so the client filter never pushes the pages down.
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(clients, key = { it }) { c ->
                        FilterChip(
                            selected = c == client, onClick = { client = if (c == client) "" else c }, label = { Text(c) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                    }
                }
            }
            HorizontalPager(state = pager, key = { RADAR_VIEWS[it] }, modifier = Modifier.fillMaxWidth().weight(1f)) { page ->
                AdaptiveList(state = lists[page]) {
                    when (RADAR_VIEWS[page]) {
                        "Inspiration" -> inspirationItems(inspiration, client, region, { region = it }, source, { source = it }, { onLoadInspiration(true) }, onSaveInspiration, context)
                        "Saved" -> savedItems(
                            tabs.getValue(RecordTab.REFERENCES), rows(RecordTab.REFERENCES), refType, { refType = it }, findType, { findType = it },
                            onNewReference, { onRefresh(RecordTab.REFERENCES) },
                            { canEdit(RecordTab.REFERENCES, it) }, { onEdit(RecordTab.REFERENCES, it) }, { onInsightFrom(RecordTab.REFERENCES, it) }, context,
                        )
                        "Insights" -> insightItems(tabs.getValue(RecordTab.INSIGHTS), rows(RecordTab.INSIGHTS), onNewInsight, { onRefresh(RecordTab.INSIGHTS) }, onOpenInsight)
                        "Calendar" -> calendarItems(
                            tabs.getValue(RecordTab.CALENDAR),
                            Moments.upcoming(tabs.getValue(RecordTab.CALENDAR).rows, today, client.ifBlank { null }),
                            today, { onRefresh(RecordTab.CALENDAR) },
                            { canEdit(RecordTab.CALENDAR, it) }, { onEdit(RecordTab.CALENDAR, it) },
                        )
                        "Tools" -> toolItems(clientRow) { onCopyForClaude(client.ifBlank { null }) }
                        else -> teamFindItems(
                            tabs.getValue(RecordTab.TRENDS), rows(RecordTab.TRENDS),
                            Records.parseDate(day) ?: today, { day = it.format(Records.dateFmt) },
                            onNewTrend, { onRefresh(RecordTab.TRENDS) },
                            { canEdit(RecordTab.TRENDS, it) }, { onEdit(RecordTab.TRENDS, it) }, { onInsightFrom(RecordTab.TRENDS, it) }, context,
                        )
                    }
                }
            }
        }
        val fab: Pair<String, () -> Unit>? = when (showing) {
            "Team Finds" -> "Log a trend" to onNewTrend
            "Inspiration" -> null
            "Saved" -> "Save a reference" to onNewReference
            "Insights" -> "Write an insight" to onNewInsight
            "Calendar" -> if (isAdmin) "Add a date" to onNewMoment else null
            else -> null
        }
        fab?.let { (label, action) ->
            ExtendedFloatingActionButton(
                onClick = action,
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(t(label)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            )
        }
    }
}
