package com.pujakarya.tracker

import com.pujakarya.tracker.ui.t
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import android.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pujakarya.tracker.data.Access
import com.pujakarya.tracker.data.RecordTab
import com.pujakarya.tracker.data.UploadPurpose
import com.pujakarya.tracker.ui.AppViewModel
import com.pujakarya.tracker.ui.AuthState
import com.pujakarya.tracker.ui.SharedPayload
import com.pujakarya.tracker.ui.UpdateState
import com.pujakarya.tracker.ui.screens.ContentDetailScreen
import com.pujakarya.tracker.ui.screens.ContentFormScreen
import com.pujakarya.tracker.ui.screens.ContentListScreen
import com.pujakarya.tracker.ui.screens.HomeScreen
import com.pujakarya.tracker.ui.screens.ChangePasswordScreen
import com.pujakarya.tracker.ui.screens.ClientWelcomeScreen
import com.pujakarya.tracker.ui.screens.ConnectionScreen
import com.pujakarya.tracker.ui.screens.TeamScreen
import com.pujakarya.tracker.ui.screens.IdeaDetailScreen
import com.pujakarya.tracker.ui.screens.IdeaFormScreen
import com.pujakarya.tracker.ui.screens.IdeasScreen
import com.pujakarya.tracker.ui.screens.PerformanceFormScreen
import com.pujakarya.tracker.ui.screens.ReferenceFormScreen
import com.pujakarya.tracker.ui.screens.SettingsScreen
import com.pujakarya.tracker.ui.screens.SignInScreen
import com.pujakarya.tracker.ui.screens.TrendFormScreen
import com.pujakarya.tracker.ui.screens.ClientDetailScreen
import com.pujakarya.tracker.ui.screens.ClientFormScreen
import com.pujakarya.tracker.ui.screens.ClientsScreen
import com.pujakarya.tracker.ui.screens.InsightDetailScreen
import com.pujakarya.tracker.ui.screens.InsightFormScreen
import com.pujakarya.tracker.ui.screens.MomentFormScreen
import com.pujakarya.tracker.ui.screens.RadarScreen
import com.pujakarya.tracker.ui.screens.UpdateDialog
import com.pujakarya.tracker.ui.theme.PujakaryaTheme

class MainActivity : ComponentActivity() {

    companion object {
        /** Route to open on launch, e.g. from the daily reminder notification. */
        const val EXTRA_OPEN = "open"
    }

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleShare(intent)
        setContent {
            val scale by vm.textScale.collectAsStateWithLifecycle()
            val theme by vm.theme.collectAsStateWithLifecycle()
            val systemFont by vm.systemFont.collectAsStateWithLifecycle()
            val dark = theme == "dark" || (theme == "system" && isSystemInDarkTheme())
            LaunchedEffect(dark) {
                // Status/navigation bar icons follow the app's theme, not just the phone's.
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val density = LocalDensity.current
            // In-app text size, on top of the phone's own font size setting.
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * scale)) {
                PujakaryaTheme(theme = theme, systemFont = systemFont) { App(vm) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    private fun handleShare(intent: Intent?) {
        if (intent == null) return
        intent.getStringExtra(EXTRA_OPEN)?.let { vm.openRoute = it; return }
        val uris = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return
        }
        val text = listOfNotNull(intent.getStringExtra(Intent.EXTRA_SUBJECT), intent.getStringExtra(Intent.EXTRA_TEXT))
            .joinToString("\n").ifBlank { null }
        if (text != null || uris.isNotEmpty()) vm.onShared(SharedPayload(text, uris))
    }
}

private data class TopDest(val route: String, val label: String, val icon: ImageVector)

/** The flow, left to right: Today, Spot (Radar), Propose (Ideas), Make (Content), and each client's view. */
private val topDestinations = listOf(
    TopDest("home", "Home", Icons.Outlined.Home),
    TopDest("radar", "Radar", Icons.Outlined.Radar),
    TopDest("ideas", "Ideas", Icons.Outlined.Lightbulb),
    TopDest("content", "Content", Icons.Outlined.PlayCircle),
    TopDest("clients", "Clients", Icons.Outlined.Storefront),
)

@Composable
private fun App(vm: AppViewModel) {
    val context = LocalContext.current
    val auth by vm.auth.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    var updateHidden by rememberSaveable { mutableStateOf(false) }

    val authLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        vm.onGoogleResult(result.data)
    }
    val backendUrl by vm.backendUrl.collectAsStateWithLifecycle()
    val submit by vm.submit.collectAsStateWithLifecycle()
    var showConnection by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        vm.pendingAuth.collect { pi -> authLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build()) }
    }

    if (!updateHidden) {
        UpdateDialog(
            state = update,
            currentVersion = vm.updates.currentVersion,
            onDownload = { vm.downloadUpdate(it) },
            onInstall = { file -> context.startActivity(vm.installIntent(file)) },
            onSkip = { vm.skipUpdate(it) },
            onDismiss = { updateHidden = true },
        )
    }
    val showUpdate = { updateHidden = false }

    when (val a = auth) {
        is AuthState.SignedIn -> if (a.user.mustChangePassword) {
            ChangePasswordScreen(a.user, forced = true, submit = submit, onBack = null, onSignOut = { vm.signOut() }) { old, new ->
                vm.changePassword(old, new) {}
            }
        } else if (Access.isClient(a.user)) {
            ClientWelcomeScreen(a.user, onSignOut = { vm.signOut() })
        } else {
            NotificationPermission(a.user.quotaExempt)
            MainShell(vm, a, update, showUpdate)
        }
        else -> if (showConnection) {
            ConnectionScreen(backendUrl, onBack = { showConnection = false }, onSave = vm::saveBackendUrl, onReset = vm::resetBackendUrl, onTest = { vm.testBackend() })
        } else {
            SignInScreen(a, onGoogle = { vm.signInWithGoogle() }, onPassword = { id, pw -> vm.signInWithPassword(id, pw) }, onOpenConnection = { showConnection = true }, onLanguage = vm::setLanguage)
        }
    }
}

@Composable
private fun MainShell(vm: AppViewModel, auth: AuthState.SignedIn, update: UpdateState, showUpdate: () -> Unit) {
    val nav = rememberNavController()
    val tabs by vm.tabs.collectAsStateWithLifecycle()
    val quota by vm.quota.collectAsStateWithLifecycle()
    val team by vm.team.collectAsStateWithLifecycle()
    val people by vm.people.collectAsStateWithLifecycle()
    val photoBusy by vm.photoBusy.collectAsStateWithLifecycle()
    val backendUrl by vm.backendUrl.collectAsStateWithLifecycle()
    val submit by vm.submit.collectAsStateWithLifecycle()
    val shared by vm.shared.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val textScale by vm.textScale.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val systemFont by vm.systemFont.collectAsStateWithLifecycle()
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    var sharedChoice by remember { mutableStateOf<SharedPayload?>(null) }
    val me = auth.user
    val clientNames = Access.clientNames(tabs.getValue(RecordTab.CLIENTS).rows)
    fun row(tab: RecordTab, id: String) = tabs.getValue(tab).rows.firstOrNull { it.id == id }
    fun clientRow(name: String) = tabs.getValue(RecordTab.CLIENTS).rows.firstOrNull { it["Name"].equals(name, ignoreCase = true) }
    val inspiration by vm.inspiration.collectAsStateWithLifecycle()
    var radarView by rememberSaveable { mutableStateOf("Team Finds") }
    fun openRadar(view: String) { radarView = view; nav.goTop("radar") }
    val editRoute = mapOf(
        RecordTab.TRENDS to "trends/edit", RecordTab.REFERENCES to "refs/edit", RecordTab.CALENDAR to "moments/edit", RecordTab.INSIGHTS to "insights/edit",
    )
    val copyForClaude: (String?) -> Unit = { client ->
        clipboard.setText(androidx.compose.ui.text.AnnotatedString(vm.claudePack(client)))
        vm.toast("Copied. Paste it into Claude.")
    }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(Unit) { vm.openRoute?.let { vm.openRoute = null; nav.navigate(it) } }
    LaunchedEffect(shared) { shared?.let { sharedChoice = vm.consumeShared() } }

    // Something was shared into the app: ask whether it's a reference or a trend finding.
    sharedChoice?.let { payload ->
        AlertDialog(
            onDismissRequest = { sharedChoice = null },
            title = { Text(t("Save to PUJAKARYA"), style = MaterialTheme.typography.headlineSmall) },
            text = { Text(if (payload.uris.isNotEmpty()) t("Save {0} file(s) as…", payload.uris.size) else t("Save this link as…")) },
            confirmButton = {
                TextButton(onClick = { pendingShare = payload; sharedChoice = null; nav.navigate("refs/new") }) { Text(t("Saved reference")) }
            },
            dismissButton = {
                if (payload.uris.isEmpty()) {
                    TextButton(onClick = { pendingShare = payload; sharedChoice = null; nav.navigate("trends/new") }) { Text(t("Team find (trend)")) }
                }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!wide && topDestinations.any { it.route == route }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    topDestinations.forEach { d ->
                        NavigationBarItem(
                            selected = route == d.route,
                            onClick = { nav.goTop(d.route) },
                            icon = { Icon(d.icon, null) },
                            label = { Text(t(d.label), style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer),
                        )
                    }
                }
            }
        },
    ) { pad ->
      Row(Modifier.padding(pad)) {
        // Unfolded foldables and tablets: a side rail instead of the bottom bar.
        if (wide) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Spacer(Modifier.height(12.dp))
                topDestinations.forEach { d ->
                    NavigationRailItem(
                        selected = route == d.route,
                        onClick = { nav.goTop(d.route) },
                        icon = { Icon(d.icon, null) },
                        label = { Text(t(d.label), style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationRailItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer),
                    )
                }
            }
        }
        NavHost(nav, startDestination = "home", modifier = Modifier.weight(1f)) {
            composable("home") {
                HomeScreen(
                    user = auth.user,
                    quota = quota,
                    tabs = tabs,
                    update = update,
                    onOpenTeam = { nav.navigate("team") },
                    onOpenSettings = { nav.navigate("settings") },
                    onNewContent = { nav.navigate("content/new") },
                    onNewReference = { nav.navigate("refs/new") },
                    onNewIdea = { nav.navigate("ideas/new") },
                    onNewTrend = { nav.navigate("trends/new") },
                    onOpenTrends = { openRadar("Team Finds") },
                    onShowUpdate = showUpdate,
                    photoBusy = photoBusy,
                    onPhoto = { vm.setPhoto(it) },
                    onNewInsight = { nav.navigate("insights/new") },
                    onOpenCalendar = { openRadar("Calendar") },
                    onOpenIdeas = { nav.goTop("ideas") },
                    onOpenTools = { openRadar("Tools") },
                    onOpenInsight = { nav.navigate("insights/view/$it") },
                )
            }
            composable("content") {
                ContentListScreen(
                    tabs.getValue(RecordTab.CONTENT), tabs.getValue(RecordTab.PERFORMANCE),
                    onRefresh = { vm.refresh(RecordTab.CONTENT); vm.refresh(RecordTab.PERFORMANCE) },
                    onNew = { nav.navigate("content/new") },
                    onOpen = { id -> nav.navigate("content/view/$id") },
                )
            }
            composable("content/new") {
                ContentFormScreen(submit, tabs.getValue(RecordTab.IDEAS), "", onBack = { nav.popBackStack() }, clients = clientNames) { values ->
                    vm.submit(RecordTab.CONTENT, values) { vm.refresh(RecordTab.IDEAS); nav.popBackStack() }
                }
            }
            composable("content/new/{idea}") { entry ->
                ContentFormScreen(submit, tabs.getValue(RecordTab.IDEAS), entry.arguments?.getString("idea").orEmpty(), onBack = { nav.popBackStack() }, clients = clientNames) { values ->
                    vm.submit(RecordTab.CONTENT, values) { vm.refresh(RecordTab.IDEAS); nav.popBackStack() }
                }
            }
            composable("content/edit/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val initial = row(RecordTab.CONTENT, id)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else ContentFormScreen(submit, tabs.getValue(RecordTab.IDEAS), "", onBack = { nav.popBackStack() }, clients = clientNames, initial = initial) { values ->
                    vm.saveEdit(RecordTab.CONTENT, id, values) { nav.popBackStack() }
                }
            }
            composable("content/view/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                ContentDetailScreen(
                    id, tabs.getValue(RecordTab.CONTENT), tabs.getValue(RecordTab.PERFORMANCE),
                    onBack = { nav.popBackStack() },
                    onAddPerformance = { nav.navigate("content/metrics/$id") },
                    onOpenIdea = { nav.navigate("ideas/view/$it") },
                    ideaTitle = { ideaId -> tabs.getValue(RecordTab.IDEAS).rows.firstOrNull { it.id == ideaId }?.get("Title") ?: ideaId },
                    canEdit = { r -> Access.canEdit(me, if (r["Content ID"].isNotBlank()) RecordTab.PERFORMANCE else RecordTab.CONTENT, r) },
                    onEdit = { nav.navigate("content/edit/$id") },
                    onEditPerformance = { nav.navigate("metrics/edit/$it") },
                )
            }
            composable("content/metrics/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                PerformanceFormScreen(id, tabs.getValue(RecordTab.CONTENT), submit, onBack = { nav.popBackStack() }) { values ->
                    vm.submit(RecordTab.PERFORMANCE, values) { nav.popBackStack() }
                }
            }
            composable("metrics/edit/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val initial = row(RecordTab.PERFORMANCE, id)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else PerformanceFormScreen(initial["Content ID"], tabs.getValue(RecordTab.CONTENT), submit, onBack = { nav.popBackStack() }, initial = initial) { values ->
                    vm.saveEdit(RecordTab.PERFORMANCE, id, values) { nav.popBackStack() }
                }
            }
            composable("ideas") {
                IdeasScreen(
                    tabs.getValue(RecordTab.IDEAS), quota,
                    canApprove = auth.user.role == "Super Admin",
                    submit = submit,
                    onRefresh = { vm.refresh(RecordTab.IDEAS) },
                    onNew = { nav.navigate("ideas/new") },
                    onOpen = { nav.navigate("ideas/view/$it") },
                    onApprove = { ids, done -> vm.approveIdeas(ids, done) },
                    people = people,
                )
            }
            composable("ideas/view/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                IdeaDetailScreen(
                    id = id,
                    ideas = tabs.getValue(RecordTab.IDEAS),
                    content = tabs.getValue(RecordTab.CONTENT),
                    performance = tabs.getValue(RecordTab.PERFORMANCE),
                    role = auth.user.role,
                    submit = submit,
                    onBack = { nav.popBackStack() },
                    onOpenContent = { nav.navigate("content/view/$it") },
                    onLogContent = { nav.navigate("content/new/$id") },
                    onSetStatus = { status, note -> vm.setIdeaStatus(listOf(id), status, note) {} },
                    canEdit = { r -> Access.canEdit(me, RecordTab.IDEAS, r) },
                    onEdit = { nav.navigate("ideas/edit/$id") },
                    onShare = { shared -> vm.share(RecordTab.IDEAS, listOf(id), shared) },
                    insights = tabs.getValue(RecordTab.INSIGHTS),
                    onOpenInsight = { nav.navigate("insights/view/$it") },
                )
            }
            composable("ideas/new") {
                val topicOptions by vm.topics.collectAsStateWithLifecycle()
                IdeaFormScreen(submit, topicOptions.map { it.first }, onBack = { nav.popBackStack() }, clients = clientNames,
                    insights = tabs.getValue(RecordTab.INSIGHTS).rows) { values, files ->
                    vm.submit(RecordTab.IDEAS, values, files, purpose = UploadPurpose.IDEA) { nav.popBackStack() }
                }
            }
            composable("ideas/new/insight/{id}") { entry ->
                val topicOptions by vm.topics.collectAsStateWithLifecycle()
                val from = row(RecordTab.INSIGHTS, entry.arguments?.getString("id").orEmpty())
                IdeaFormScreen(submit, topicOptions.map { it.first }, onBack = { nav.popBackStack() }, clients = clientNames,
                    insights = tabs.getValue(RecordTab.INSIGHTS).rows, fromInsight = from) { values, files ->
                    vm.submit(RecordTab.IDEAS, values, files, purpose = UploadPurpose.IDEA) { nav.popBackStack() }
                }
            }
            composable("ideas/new/client/{name}") { entry ->
                val topicOptions by vm.topics.collectAsStateWithLifecycle()
                val name = entry.arguments?.getString("name").orEmpty()
                IdeaFormScreen(submit, topicOptions.map { it.first }, onBack = { nav.popBackStack() }, clients = clientNames,
                    insights = tabs.getValue(RecordTab.INSIGHTS).rows, initialClient = name) { values, files ->
                    vm.submit(RecordTab.IDEAS, values, files, purpose = UploadPurpose.IDEA) { nav.popBackStack() }
                }
            }
            composable("ideas/edit/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val topicOptions by vm.topics.collectAsStateWithLifecycle()
                val initial = row(RecordTab.IDEAS, id)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else IdeaFormScreen(submit, topicOptions.map { it.first }, onBack = { nav.popBackStack() }, clients = clientNames, initial = initial,
                    insights = tabs.getValue(RecordTab.INSIGHTS).rows) { values, _ ->
                    vm.saveEdit(RecordTab.IDEAS, id, values) { nav.popBackStack() }
                }
            }
            composable("radar") {
                RadarScreen(
                    view = radarView, onView = { radarView = it },
                    tabs = tabs, inspiration = inspiration, clients = clientNames, isAdmin = Access.isAdmin(me),
                    onRefresh = { vm.refresh(it) },
                    onLoadInspiration = { vm.loadInspiration(it) },
                    onSaveInspiration = { item ->
                        pendingShare = SharedPayload(
                            text = listOf(item.link, listOf(item.detail, item.signal).filter { it.isNotBlank() }.joinToString(" · ")).filter { it.isNotBlank() }.joinToString("\n"),
                            uris = emptyList(),
                            title = item.title,
                            client = item.client,
                        )
                        nav.navigate("trends/new")
                    },
                    onNewTrend = { nav.navigate("trends/new") },
                    onNewReference = { nav.navigate("refs/new") },
                    onNewInsight = { nav.navigate("insights/new") },
                    onNewMoment = { nav.navigate("moments/new") },
                    onInsightFrom = { tab, r -> nav.navigate("insights/from/${tab.name}/${r.id}") },
                    onOpenInsight = { nav.navigate("insights/view/$it") },
                    canEdit = { tab, r -> Access.canEdit(me, tab, r) },
                    onEdit = { tab, id -> editRoute[tab]?.let { nav.navigate("$it/$id") } },
                    onCopyForClaude = copyForClaude,
                )
            }
            composable("refs/new") {
                val payload = remember { takePendingShare() }
                ReferenceFormScreen(submit, payload, onBack = { nav.popBackStack() }, clients = clientNames, onPreview = { u, cb -> vm.linkPreview(u, cb) }) { values, files ->
                    vm.submit(RecordTab.REFERENCES, values, files) { nav.popBackStack() }
                }
            }
            composable("refs/edit/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val initial = row(RecordTab.REFERENCES, id)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else ReferenceFormScreen(submit, null, onBack = { nav.popBackStack() }, clients = clientNames, initial = initial, onPreview = { u, cb -> vm.linkPreview(u, cb) }) { values, _ ->
                    vm.saveEdit(RecordTab.REFERENCES, id, values) { nav.popBackStack() }
                }
            }
            composable("trends/new") {
                val payload = remember { takePendingShare() }
                TrendFormScreen(submit, payload, onBack = { nav.popBackStack() }, clients = clientNames, onPreview = { u, cb -> vm.linkPreview(u, cb) }) { values ->
                    vm.submit(RecordTab.TRENDS, values) { nav.popBackStack() }
                }
            }
            composable("trends/edit/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val initial = row(RecordTab.TRENDS, id)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else TrendFormScreen(submit, null, onBack = { nav.popBackStack() }, clients = clientNames, initial = initial, onPreview = { u, cb -> vm.linkPreview(u, cb) }) { values ->
                    vm.saveEdit(RecordTab.TRENDS, id, values) { nav.popBackStack() }
                }
            }
            composable("insights/new") {
                InsightFormScreen(submit, clientNames, onBack = { nav.popBackStack() }) { values ->
                    vm.submit(RecordTab.INSIGHTS, values) { nav.popBackStack() }
                }
            }
            composable("insights/new/client/{name}") { entry ->
                val name = entry.arguments?.getString("name").orEmpty()
                InsightFormScreen(submit, clientNames, onBack = { nav.popBackStack() }, initialClient = name) { values ->
                    vm.submit(RecordTab.INSIGHTS, values) { nav.popBackStack() }
                }
            }
            composable("insights/from/{tab}/{id}") { entry ->
                val tab = runCatching { RecordTab.valueOf(entry.arguments?.getString("tab").orEmpty()) }.getOrNull()
                val from = tab?.let { row(it, entry.arguments?.getString("id").orEmpty()) }
                InsightFormScreen(submit, clientNames, onBack = { nav.popBackStack() }, from = from) { values ->
                    vm.submit(RecordTab.INSIGHTS, values) { nav.popBackStack() }
                }
            }
            composable("insights/view/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                InsightDetailScreen(
                    id = id, insights = tabs.getValue(RecordTab.INSIGHTS), ideas = tabs.getValue(RecordTab.IDEAS),
                    role = me.role, submit = submit,
                    onBack = { nav.popBackStack() },
                    onOpenIdea = { nav.navigate("ideas/view/$it") },
                    onPitchIdea = { nav.navigate("ideas/new/insight/$id") },
                    canEdit = { r -> Access.canEdit(me, RecordTab.INSIGHTS, r) },
                    onEdit = { nav.navigate("insights/edit/$id") },
                    onShare = { shared -> vm.share(RecordTab.INSIGHTS, listOf(id), shared) },
                )
            }
            composable("insights/edit/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val initial = row(RecordTab.INSIGHTS, id)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else InsightFormScreen(submit, clientNames, onBack = { nav.popBackStack() }, initial = initial) { values ->
                    vm.saveEdit(RecordTab.INSIGHTS, id, values) { nav.popBackStack() }
                }
            }
            composable("moments/new") {
                MomentFormScreen(submit, clientNames, onBack = { nav.popBackStack() }) { values ->
                    vm.submit(RecordTab.CALENDAR, values) { nav.popBackStack() }
                }
            }
            composable("moments/edit/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val initial = row(RecordTab.CALENDAR, id)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else MomentFormScreen(submit, clientNames, onBack = { nav.popBackStack() }, initial = initial) { values ->
                    vm.saveEdit(RecordTab.CALENDAR, id, values) { nav.popBackStack() }
                }
            }
            composable("clients") {
                ClientsScreen(
                    tabs, canManage = me.role == "Super Admin",
                    onRefresh = { vm.refresh(RecordTab.CLIENTS) },
                    onOpen = { nav.navigate("clients/view/${Uri.encode(it)}") },
                    onNew = { nav.navigate("clients/new") },
                )
            }
            composable("clients/view/{name}") { entry ->
                val name = entry.arguments?.getString("name").orEmpty()
                ClientDetailScreen(
                    name = name, tabs = tabs, news = inspiration.feed?.items, isSuperAdmin = me.role == "Super Admin",
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("clients/edit/${Uri.encode(name)}") },
                    onLoadNews = { vm.loadInspiration(false) },
                    onOpenContent = { nav.navigate("content/view/$it") },
                    onOpenIdea = { nav.navigate("ideas/view/$it") },
                    onOpenInsight = { nav.navigate("insights/view/$it") },
                    onNewInsight = { nav.navigate("insights/new/client/${Uri.encode(name)}") },
                    onNewIdea = { nav.navigate("ideas/new/client/${Uri.encode(name)}") },
                    claudePack = { vm.claudePack(name) },
                    onCopied = { vm.toast("Copied. Paste it into Claude.") },
                )
            }
            composable("clients/new") {
                ClientFormScreen(submit, onBack = { nav.popBackStack() }, taken = tabs.getValue(RecordTab.CLIENTS).rows.map { it["Name"] }) { values ->
                    vm.submit(RecordTab.CLIENTS, values) { nav.popBackStack() }
                }
            }
            composable("clients/edit/{name}") { entry ->
                val name = entry.arguments?.getString("name").orEmpty()
                val initial = clientRow(name)
                if (initial == null) LaunchedEffect(Unit) { nav.popBackStack() }
                else ClientFormScreen(submit, onBack = { nav.popBackStack() }, initial = initial) { values ->
                    vm.saveEdit(RecordTab.CLIENTS, initial["Name"], values) { nav.popBackStack() }
                }
            }
            composable("settings") {
                SettingsScreen(
                    user = auth.user,
                    backendUrl = backendUrl,
                    update = update,
                    textScale = textScale,
                    onLanguage = vm::setLanguage,
                    onTextScale = vm::setTextScale,
                    theme = theme,
                    systemFont = systemFont,
                    onTheme = vm::setTheme,
                    onSystemFont = vm::setSystemFont,
                    onBack = { nav.popBackStack() },
                    onChangePassword = { nav.navigate("password") },
                    onOpenTeam = { nav.navigate("team") },
                    onSaveBackend = vm::saveBackendUrl,
                    onResetBackend = vm::resetBackendUrl,
                    onTestBackend = { vm.testBackend() },
                    onCheckUpdate = { vm.checkForUpdate() },
                    onShowUpdate = showUpdate,
                    onSignOut = { vm.signOut() },
                    photoBusy = photoBusy,
                    onPhoto = { vm.setPhoto(it) },
                )
            }
            composable("password") {
                ChangePasswordScreen(auth.user, forced = false, submit = submit, onBack = { nav.popBackStack() }, onSignOut = { vm.signOut() }) { old, new ->
                    vm.changePassword(old, new) { nav.popBackStack() }
                }
            }
            composable("team") {
                TeamScreen(team, onBack = { nav.popBackStack() }, onLoad = { vm.loadTeam(it) })
            }
        }
      }
    }
}

/** Hand-off for a shared payload from the chooser dialog to the form that opens next. */
private var pendingShare: SharedPayload? = null
private fun takePendingShare(): SharedPayload? = pendingShare.also { pendingShare = null }

private fun NavHostController.goTop(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}


/** Android 13+ needs permission before the daily reminder can appear in the notification shade. Asked once. */
@Composable
private fun NotificationPermission(exempt: Boolean) {
    if (exempt || Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val app = context.applicationContext as PujakaryaApp
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted && !app.settings.askedNotifications) {
            app.settings.askedNotifications = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
