package com.pujakarya.tracker.ui

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pujakarya.tracker.PujakaryaApp
import com.pujakarya.tracker.data.Choices
import com.pujakarya.tracker.data.NeedsSignInException
import com.pujakarya.tracker.data.Quota
import com.pujakarya.tracker.data.RecordTab
import com.pujakarya.tracker.data.ClaudePack
import com.pujakarya.tracker.data.LinkPreview
import com.pujakarya.tracker.data.Session
import com.pujakarya.tracker.data.SessionExpiredException
import com.pujakarya.tracker.data.SheetRow
import com.pujakarya.tracker.data.TeamQuota
import com.pujakarya.tracker.data.UploadPurpose
import com.pujakarya.tracker.data.User
import com.pujakarya.tracker.data.Person
import com.pujakarya.tracker.data.InspirationFeed
import com.pujakarya.tracker.data.Photos
import com.pujakarya.tracker.reminders.ApprovalCheck
import com.pujakarya.tracker.reminders.QuotaReminder
import com.pujakarya.tracker.update.ReleaseInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

sealed interface AuthState {
    data object SignedOut : AuthState
    data class Working(val message: String) : AuthState
    data class Error(val message: String) : AuthState
    data class SignedIn(val user: User) : AuthState
}

data class TabData(
    val rows: List<SheetRow> = emptyList(),
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: ReleaseInfo) : UpdateState
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdateState
    data class Ready(val info: ReleaseInfo, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

data class SubmitState(val busy: Boolean = false, val progress: String? = null)

data class TeamState(val loading: Boolean = false, val data: TeamQuota? = null, val error: String? = null)

/** Something shared into the app from another app (a link, images or videos). */
data class SharedPayload(val text: String?, val uris: List<Uri>, val title: String? = null, val client: String = "")

data class InspirationState(val feed: InspirationFeed? = null, val loading: Boolean = false, val error: String? = null)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PujakaryaApp
    private val backend = app.backend
    val updates = app.updates

    private val _auth = MutableStateFlow<AuthState>(AuthState.SignedOut)
    val auth: StateFlow<AuthState> = _auth.asStateFlow()

    private val _pendingAuth = MutableSharedFlow<PendingIntent>(extraBufferCapacity = 1)
    val pendingAuth = _pendingAuth.asSharedFlow()

    private val _tabs = MutableStateFlow(RecordTab.entries.associateWith { TabData() })
    val tabs: StateFlow<Map<RecordTab, TabData>> = _tabs.asStateFlow()

    private val _quota = MutableStateFlow<Quota?>(null)
    val quota: StateFlow<Quota?> = _quota.asStateFlow()

    private val _team = MutableStateFlow(TeamState())
    val team: StateFlow<TeamState> = _team.asStateFlow()

    private val _backendUrl = MutableStateFlow(app.settings.backendUrl)
    val backendUrl: StateFlow<String> = _backendUrl.asStateFlow()

    private val _submit = MutableStateFlow(SubmitState())
    val submit: StateFlow<SubmitState> = _submit.asStateFlow()

    private val _update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val update: StateFlow<UpdateState> = _update.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _shared = MutableStateFlow<SharedPayload?>(null)
    val shared: StateFlow<SharedPayload?> = _shared.asStateFlow()

    /** A screen to open once signed in (set by the reminder notification). */
    var openRoute: String? = null

    private val _topics = MutableStateFlow(app.settings.topics ?: Choices.defaultTopics)
    val topics: StateFlow<List<Pair<String, String>>> = _topics.asStateFlow()

    private fun applyTopics(list: List<Pair<String, String>>) {
        _topics.value = list
        I18n.extra = I18n.extra + list.toMap()
    }

    fun loadTopics() = viewModelScope.launch {
        guarded { backend.topics() }.onSuccess { list ->
            if (list.isNotEmpty()) {
                app.settings.topics = list
                applyTopics(list)
            }
        }
    }

    val user: User? get() = (auth.value as? AuthState.SignedIn)?.user

    /** Teammates by their lower-case key (the Sheet's Submitted By value), for names and photos. */
    private val _people = MutableStateFlow<Map<String, Person>>(emptyMap())
    val people: StateFlow<Map<String, Person>> = _people.asStateFlow()

    private val _photoBusy = MutableStateFlow(false)
    val photoBusy: StateFlow<Boolean> = _photoBusy.asStateFlow()

    private val _inspiration = MutableStateFlow(InspirationState())
    val inspiration: StateFlow<InspirationState> = _inspiration.asStateFlow()

    fun loadInspiration(force: Boolean = false) = viewModelScope.launch {
        if (_inspiration.value.loading) return@launch
        _inspiration.update { it.copy(loading = true, error = null) }
        guarded { backend.inspiration(force) }
            .onSuccess { f -> _inspiration.value = InspirationState(feed = f) }
            .onFailure { e -> _inspiration.update { it.copy(loading = false, error = e.message ?: "Could not load") } }
    }

    fun loadPeople() = viewModelScope.launch {
        guarded { backend.people() }.onSuccess { list -> _people.value = list.associateBy { it.key.lowercase() } }
    }

    /** Sets the profile photo from a picked image, or removes it when [uri] is null. */
    fun setPhoto(uri: Uri?) = viewModelScope.launch {
        _photoBusy.value = true
        guarded {
            val jpeg = uri?.let { Photos.prepare(app.contentResolver, it) }
            backend.setPhoto(jpeg).also { id -> if (jpeg != null) Photos.remember(id, jpeg) }
        }.onSuccess { id ->
            user?.let { u ->
                val nu = u.copy(photo = id)
                app.settings.userJson = nu.toJson()
                _auth.value = AuthState.SignedIn(nu)
            }
            loadPeople()
            toast(if (uri == null) "Photo removed." else "Photo updated.")
        }.onFailure { e -> toast(e.message ?: "Could not save the photo.") }
        _photoBusy.value = false
    }

    init {
        applyTopics(_topics.value)
        val saved = app.settings.userJson?.let { runCatching { User.from(JSONObject(it)) }.getOrNull() }
        if (saved != null && app.settings.sessionToken != null) {
            _auth.value = AuthState.SignedIn(saved)
            refreshMe()
            if (saved.role != "Client") {
                refreshAll()
                loadTopics()
            }
        }
        autoCheckForUpdate()
    }

    fun toast(message: String, vararg args: Any?) {
        _messages.tryEmit(t(message, *args))
    }

    // ------------------------------------------------------------------ Sign-in

    fun signInWithGoogle() = viewModelScope.launch {
        _auth.value = AuthState.Working("Connecting to Google…")
        try {
            val result = app.auth.authorize()
            val pi = result.pendingIntent
            if (result.hasResolution() && pi != null) _pendingAuth.emit(pi) else finishGoogle(result.accessToken)
        } catch (e: Exception) {
            _auth.value = AuthState.Error(googleError(e))
        }
    }

    fun onGoogleResult(data: Intent?) = viewModelScope.launch {
        try {
            finishGoogle(app.auth.resultFromIntent(data).accessToken)
        } catch (e: Exception) {
            _auth.value = AuthState.Error(googleError(e))
        }
    }

    private suspend fun finishGoogle(accessToken: String?) {
        if (accessToken == null) {
            _auth.value = AuthState.Error("Sign-in was cancelled.")
            return
        }
        _auth.value = AuthState.Working("Checking your account…")
        try {
            startSession(backend.loginGoogle(accessToken))
        } catch (e: Exception) {
            _auth.value = AuthState.Error(e.message ?: "Sign-in failed.")
        }
    }

    fun signInWithPassword(employeeId: String, password: String) = viewModelScope.launch {
        if (employeeId.isBlank() || password.isBlank()) {
            _auth.value = AuthState.Error("Enter your employee ID and password.")
            return@launch
        }
        _auth.value = AuthState.Working("Signing in…")
        try {
            startSession(backend.loginPassword(employeeId.trim(), password))
        } catch (e: Exception) {
            _auth.value = AuthState.Error(e.message ?: "Sign-in failed.")
        }
    }

    private fun startSession(s: Session) {
        app.settings.sessionToken = s.token
        app.settings.userJson = s.user.toJson()
        _quota.value = s.quota
        _auth.value = AuthState.SignedIn(s.user)
        if (s.user.role == "Client") {
            // Clients get their view on the web; the team app has nothing for them to load.
            QuotaReminder.cancel(app)
            ApprovalCheck.cancel(app)
            return
        }
        if (s.user.quotaExempt) QuotaReminder.cancel(app) else QuotaReminder.schedule(app)
        ApprovalCheck.schedule(app)
        refreshAll()
        loadTopics()
        checkApprovals()
    }

    private fun googleError(e: Exception): String {
        val msg = e.message.orEmpty()
        return if ("10:" in msg || "DEVELOPER_ERROR" in msg) {
            "Google sign-in isn't set up for this app build yet (package name or SHA-1 mismatch). Use your employee ID for now, and tell the admin."
        } else msg.ifBlank { "Google sign-in failed." }
    }

    fun signOut() = viewModelScope.launch {
        backend.logout()
        expire(null)
    }

    private fun expire(message: String?) {
        app.settings.clearSession()
        QuotaReminder.cancel(app)
        ApprovalCheck.cancel(app)
        _tabs.value = RecordTab.entries.associateWith { TabData() }
        _quota.value = null
        _team.value = TeamState()
        _auth.value = if (message != null) AuthState.Error(message) else AuthState.SignedOut
    }

    fun changePassword(old: String, new: String, onDone: () -> Unit) = viewModelScope.launch {
        _submit.value = SubmitState(busy = true, progress = "Saving…")
        guarded { backend.changePassword(old, new) }
            .onSuccess { u ->
                app.settings.userJson = u.toJson()
                _auth.value = AuthState.SignedIn(u)
                toast("Password changed")
                onDone()
            }
            .onFailure { e -> toast(e.message ?: "Could not change the password") }
        _submit.value = SubmitState()
    }

    private suspend fun <T> guarded(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: SessionExpiredException) {
        expire(e.message)
        Result.failure(e)
    } catch (e: NeedsSignInException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ------------------------------------------------------------------ Records

    fun refreshMe() = viewModelScope.launch {
        guarded { backend.me() }.onSuccess { (u, q) ->
            app.settings.userJson = u.toJson()
            _auth.value = AuthState.SignedIn(u)
            _quota.value = q
            if (u.quotaExempt) QuotaReminder.cancel(app) else QuotaReminder.schedule(app)
            ApprovalCheck.schedule(app)
        }
        checkApprovals()
    }

    /** Shows any "Your idea is good!" notifications right away instead of waiting for the background check. */
    fun checkApprovals() = viewModelScope.launch {
        runCatching { ApprovalCheck.check(app, backend, app.settings) }
    }

    /** Super Admin: approve the selected ideas; their submitters get a notification. */
    fun approveIdeas(ids: List<String>, onDone: () -> Unit) = viewModelScope.launch {
        if (ids.isEmpty() || _submit.value.busy) return@launch
        _submit.value = SubmitState(busy = true, progress = "Saving…")
        guarded { backend.approveIdeas(ids) }
            .onSuccess { n ->
                toast("{0} idea(s) approved. Submitters will be notified.", n)
                refresh(RecordTab.IDEAS)
                onDone()
            }
            .onFailure { e -> if (e !is SessionExpiredException) toast(e.message ?: "Could not save") }
        _submit.value = SubmitState()
    }

    fun setIdeaStatus(ids: List<String>, status: String, note: String, onDone: () -> Unit) = viewModelScope.launch {
        if (ids.isEmpty() || _submit.value.busy) return@launch
        _submit.value = SubmitState(busy = true, progress = "Saving…")
        guarded { backend.setIdeaStatus(ids, status, note) }
            .onSuccess {
                toast("Status updated: {0}", t(status))
                refresh(RecordTab.IDEAS)
                onDone()
            }
            .onFailure { e -> if (e !is SessionExpiredException) toast(e.message ?: "Could not save") }
        _submit.value = SubmitState()
    }

    // ------------------------------------------------------------------ Language & text size

    private val _textScale = MutableStateFlow(app.settings.textScale)
    val textScale: StateFlow<Float> = _textScale.asStateFlow()

    fun setLanguage(lang: String) {
        app.settings.language = lang
        I18n.lang = lang
    }

    private val _theme = MutableStateFlow(app.settings.theme)
    val theme: StateFlow<String> = _theme.asStateFlow()
    private val _systemFont = MutableStateFlow(app.settings.systemFont)
    val systemFont: StateFlow<Boolean> = _systemFont.asStateFlow()

    fun setTheme(value: String) {
        app.settings.theme = value
        _theme.value = value
    }

    fun setSystemFont(value: Boolean) {
        app.settings.systemFont = value
        _systemFont.value = value
    }

    fun setTextScale(scale: Float) {
        app.settings.textScale = scale
        _textScale.value = scale
    }

    fun refreshAll() {
        RecordTab.entries.forEach { refresh(it) }
    }

    fun refresh(tab: RecordTab) = viewModelScope.launch {
        _tabs.update { it + (tab to it.getValue(tab).copy(loading = true, error = null)) }
        guarded { backend.list(tab) }
            .onSuccess { rows -> _tabs.update { it + (tab to TabData(rows = rows, loaded = true)) } }
            .onFailure { e -> _tabs.update { it + (tab to it.getValue(tab).copy(loading = false, loaded = true, error = e.message ?: "Could not load")) } }
        if (tab == RecordTab.IDEAS) { refreshMe(); loadPeople() }
    }

    /** Uploads any media to Drive, then saves the record with the Drive links in [linkColumn]. */
    fun submit(
        tab: RecordTab,
        values: Map<String, Any?>,
        uploads: List<Uri> = emptyList(),
        purpose: UploadPurpose = UploadPurpose.REFERENCE,
        linkColumn: String = "Drive Files",
        onDone: () -> Unit,
    ) = viewModelScope.launch {
        if (_submit.value.busy) return@launch
        _submit.value = SubmitState(busy = true, progress = "Saving…")
        guarded {
            val title = values["Title"]?.toString().orEmpty()
            val links = uploads.mapIndexed { i, uri ->
                val label = t("Uploading {0} of {1}", i + 1, uploads.size)
                backend.upload(uri, title, purpose) { sent, total ->
                    val pct = if (total > 0) " · ${sent * 100 / total}%" else ""
                    _submit.value = SubmitState(busy = true, progress = "$label$pct")
                }.webViewLink
            }
            _submit.value = SubmitState(busy = true, progress = "Saving record…")
            val full = values.toMutableMap()
            if (links.isNotEmpty()) full[linkColumn] = links.joinToString("\n")
            backend.append(tab, full)
        }.onSuccess { (_, q) ->
            _submit.value = SubmitState()
            if (q != null) {
                _quota.value = q
                toast(
                    when {
                        q.exempt -> "Idea saved"
                        q.done && q.ideas == q.required -> t("Idea saved. That's {0} of {1} today, quota done!", q.ideas, q.required)
                        q.done -> t("Idea saved. {0} today, beyond the quota.", q.ideas)
                        else -> t("Idea saved. {0} of {1} today.", q.ideas, q.required)
                    },
                )
            } else {
                toast("Saved to {0}", t(tab.title))
            }
            refresh(tab)
            onDone()
        }.onFailure { e ->
            _submit.value = SubmitState()
            if (e !is SessionExpiredException) toast(e.message ?: "Could not save")
        }
    }

    /** Saves changes to an existing record. The backend decides whether this person may edit it. */
    fun saveEdit(tab: RecordTab, id: String, values: Map<String, Any?>, onDone: () -> Unit) = viewModelScope.launch {
        if (_submit.value.busy) return@launch
        _submit.value = SubmitState(busy = true, progress = "Saving…")
        guarded { backend.update(tab, id, values) }
            .onSuccess { changed ->
                _submit.value = SubmitState()
                toast(if (changed == 0) "Nothing changed." else "Changes saved.")
                refresh(tab)
                onDone()
            }
            .onFailure { e ->
                _submit.value = SubmitState()
                if (e !is SessionExpiredException) toast(e.message ?: "Could not save")
            }
    }

    /** Super Admin: show ideas or insights to their client in the client view, or take them back. */
    fun share(tab: RecordTab, ids: List<String>, shared: Boolean) = viewModelScope.launch {
        if (ids.isEmpty() || _submit.value.busy) return@launch
        _submit.value = SubmitState(busy = true, progress = "Saving…")
        guarded { backend.share(tab, ids, shared) }
            .onSuccess {
                _submit.value = SubmitState()
                toast(if (shared) "Shared with the client." else "No longer shared.")
                refresh(tab)
            }
            .onFailure { e ->
                _submit.value = SubmitState()
                if (e !is SessionExpiredException) toast(e.message ?: "Could not save")
            }
    }

    /** Title and thumbnail for a YouTube or TikTok link, to fill in a form. Quietly nothing for other links. */
    fun linkPreview(url: String, onResult: (LinkPreview) -> Unit) = viewModelScope.launch {
        backend.linkPreview(url)?.let(onResult)
    }

    /** Copy for Claude: a client's evidence (or untagged market finds when [client] is null) as text. */
    fun claudePack(client: String?): String = ClaudePack.build(
        client,
        _tabs.value.mapValues { it.value.rows },
        _inspiration.value.feed?.items.orEmpty(),
        java.time.LocalDate.now(),
    )

    fun loadTeam(date: String? = null) = viewModelScope.launch {
        _team.value = _team.value.copy(loading = true, error = null)
        guarded { backend.teamQuota(date) }
            .onSuccess { _team.value = TeamState(data = it) }
            .onFailure { e -> _team.value = TeamState(error = e.message ?: "Could not load the team overview") }
    }

    // ------------------------------------------------------------------ Settings

    fun saveBackendUrl(url: String) {
        app.settings.backendUrl = url
        _backendUrl.value = app.settings.backendUrl
        testBackend()
    }

    fun resetBackendUrl() {
        app.settings.resetBackendUrl()
        _backendUrl.value = app.settings.backendUrl
        testBackend()
    }

    fun testBackend() = viewModelScope.launch {
        runCatching { backend.ping() }
            .onSuccess { toast("Connected to the PUJAKARYA backend") }
            .onFailure { e -> toast(e.message ?: "Could not reach the backend") }
    }

    // ------------------------------------------------------------------ Sharing into the app

    fun onShared(payload: SharedPayload?) {
        _shared.value = payload
    }

    fun consumeShared(): SharedPayload? = _shared.value.also { _shared.value = null }

    // ------------------------------------------------------------------ Updates

    private fun autoCheckForUpdate() {
        val sixHours = 6 * 60 * 60 * 1000L
        if (System.currentTimeMillis() - app.settings.lastUpdateCheck < sixHours) return
        checkForUpdate(manual = false)
    }

    fun checkForUpdate(manual: Boolean = true) = viewModelScope.launch {
        _update.value = UpdateState.Checking
        try {
            val latest = updates.latestRelease()
            app.settings.lastUpdateCheck = System.currentTimeMillis()
            _update.value = when {
                latest == null -> UpdateState.UpToDate
                !updates.isNewer(latest.version) -> UpdateState.UpToDate
                !manual && app.settings.skippedVersion == latest.version -> UpdateState.Idle
                else -> UpdateState.Available(latest)
            }
            if (manual && _update.value == UpdateState.UpToDate) toast("You're on the latest version ({0})", updates.currentVersion)
        } catch (e: Exception) {
            _update.value = if (manual) UpdateState.Failed(e.message ?: "Could not check for updates") else UpdateState.Idle
        }
    }

    fun skipUpdate(info: ReleaseInfo) {
        app.settings.skippedVersion = info.version
        _update.value = UpdateState.Idle
    }

    fun downloadUpdate(info: ReleaseInfo) = viewModelScope.launch {
        _update.value = UpdateState.Downloading(info, 0f)
        try {
            val file = updates.download(info) { p -> _update.value = UpdateState.Downloading(info, p) }
            _update.value = UpdateState.Ready(info, file)
        } catch (e: Exception) {
            _update.value = UpdateState.Failed(e.message ?: "Download failed")
        }
    }

    /** Either the installer, or the "allow installs from this app" settings page the first time. */
    fun installIntent(file: File): Intent =
        if (updates.canInstall()) updates.installIntent(file) else updates.unknownSourcesSettingsIntent()
}
