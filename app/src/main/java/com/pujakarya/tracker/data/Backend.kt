package com.pujakarya.tracker.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

open class BackendException(val code: String, message: String) : Exception(message)
class SessionExpiredException(message: String) : BackendException("unauthenticated", message)

enum class UploadPurpose(val wire: String) { REFERENCE("reference"), IDEA("idea") }

data class User(
    val key: String,
    val employeeId: String,
    val name: String,
    val email: String,
    val role: String,
    val isAdmin: Boolean,
    val quotaExempt: Boolean,
    val hasPassword: Boolean,
    val mustChangePassword: Boolean,
    val dailyIdeaQuota: Int,
    val weeklyIdeaQuota: Int,
    /** Drive file ID of the profile photo, or blank. */
    val photo: String = "",
    /** For a Client-role person: the brand they belong to. */
    val client: String = "",
    /** How long an employee can edit their own entries. */
    val editWindowHours: Int = 48,
) {
    fun toJson(): String = JSONObject()
        .put("key", key).put("employeeId", employeeId).put("name", name).put("email", email).put("role", role)
        .put("isAdmin", isAdmin).put("quotaExempt", quotaExempt).put("hasPassword", hasPassword)
        .put("mustChangePassword", mustChangePassword)
        .put("dailyIdeaQuota", dailyIdeaQuota).put("weeklyIdeaQuota", weeklyIdeaQuota).put("photo", photo)
        .put("client", client).put("editWindowHours", editWindowHours).toString()

    companion object {
        fun from(o: JSONObject) = User(
            key = o.optString("key"),
            employeeId = o.optString("employeeId"),
            name = o.optString("name").ifBlank { o.optString("key") },
            email = o.optString("email"),
            role = o.optString("role", "Employee"),
            isAdmin = o.optBoolean("isAdmin"),
            quotaExempt = o.optBoolean("quotaExempt"),
            hasPassword = o.optBoolean("hasPassword"),
            mustChangePassword = o.optBoolean("mustChangePassword"),
            dailyIdeaQuota = o.optInt("dailyIdeaQuota", 5),
            weeklyIdeaQuota = o.optInt("weeklyIdeaQuota", 35),
            photo = o.optString("photo"),
            client = o.optString("client"),
            editWindowHours = o.optInt("editWindowHours", 48),
        )
    }
}

data class Quota(
    val date: String,
    val ideas: Int,
    val required: Int,
    val exempt: Boolean,
    val done: Boolean,
    val weekIdeas: Int,
    val weekRequired: Int,
    val weekDone: Boolean,
    /** "yyyy-MM-dd HH:mm" in Jakarta time. */
    val weekDeadline: String,
    /** The backend's call: true when this person is at or below the Friday-reminder threshold (25 by default). */
    val weekRemind: Boolean,
) {
    companion object {
        fun from(o: JSONObject?) = o?.let {
            Quota(
                it.optString("date"), it.optInt("ideas"), it.optInt("required"), it.optBoolean("exempt"), it.optBoolean("done"),
                it.optInt("weekIdeas"), it.optInt("weekRequired"), it.optBoolean("weekDone", true), it.optString("weekDeadline"),
                it.optBoolean("weekRemind", false),
            )
        }
    }
}

data class TeamMember(
    val key: String, val name: String, val role: String, val ideas: Int, val required: Int, val exempt: Boolean, val done: Boolean,
    val weekIdeas: Int, val weekRequired: Int, val weekDone: Boolean, val photo: String = "",
)
/** One item of the inspiration feed (Google Trends, Google News, YouTube or Wikipedia). */
data class InspirationItem(
    val source: String, val region: String, val title: String, val detail: String, val link: String, val signal: String, val published: String,
    /** The client a news search was made for (their category or competitors), or blank for the general feed. */
    val client: String = "",
)
data class InspirationFeed(val fetchedAt: String, val items: List<InspirationItem>)
/** A teammate as shown next to their records: [key] matches the Sheet's Submitted By column. */
data class Person(val key: String, val name: String, val photo: String)
data class TeamQuota(val date: String, val people: List<TeamMember>, val sheetUrl: String, val weekDeadline: String)
data class Session(val token: String, val user: User, val quota: Quota?)
data class Approval(val id: String, val title: String, val approvedAt: String, val approvedBy: String)
data class DriveFile(val id: String, val name: String, val webViewLink: String)

/**
 * Client for the PUJAKARYA Apps Script web app (backend/Code.gs).
 * Every call is a JSON POST; Apps Script answers through a redirect that OkHttp follows.
 */
class Backend(private val settings: SettingsStore, private val resolver: ContentResolver) {

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.MINUTES)
        .writeTimeout(30, TimeUnit.MINUTES)
        .followRedirects(true)
        .build()

    private val json = "application/json; charset=utf-8".toMediaType()

    private suspend fun call(action: String, params: JSONObject = JSONObject(), authed: Boolean = true): JSONObject =
        withContext(Dispatchers.IO) {
            val url = settings.backendUrl
            if (url.isBlank()) throw BackendException("not_configured", "The app isn't connected to the company backend yet. Ask the admin for the backend URL (Settings).")
            params.put("action", action)
            if (authed) params.put("token", settings.sessionToken ?: throw SessionExpiredException("Please sign in."))
            val req = Request.Builder().url(url).post(params.toString().toRequestBody(json)).build()
            http.newCall(req).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw BackendException("http", "The backend returned HTTP ${r.code}. Check the backend URL and that the script is deployed for \"Anyone\".")
                val o = runCatching { JSONObject(body) }.getOrElse {
                    throw BackendException("http", "The backend didn't answer with data. Check that the URL ends in /exec and the script is deployed for \"Anyone\".")
                }
                if (!o.optBoolean("ok")) {
                    val code = o.optString("code", "error")
                    val msg = o.optString("error", "Something went wrong")
                    if (code == "unauthenticated") throw SessionExpiredException(msg)
                    throw BackendException(code, msg)
                }
                o
            }
        }

    private fun session(o: JSONObject) = Session(o.getString("token"), User.from(o.getJSONObject("user")), Quota.from(o.optJSONObject("quota")))

    suspend fun ping() = call("ping", authed = false)

    suspend fun loginPassword(employeeId: String, password: String): Session =
        session(call("loginPassword", JSONObject().put("employeeId", employeeId).put("password", password), authed = false))

    suspend fun loginGoogle(accessToken: String): Session =
        session(call("loginGoogle", JSONObject().put("accessToken", accessToken), authed = false))

    suspend fun me(): Pair<User, Quota?> = call("me").let { User.from(it.getJSONObject("user")) to Quota.from(it.optJSONObject("quota")) }

    suspend fun logout() { runCatching { call("logout") } }

    suspend fun changePassword(old: String, new: String): User =
        User.from(call("changePassword", JSONObject().put("oldPassword", old).put("newPassword", new)).getJSONObject("user"))

    suspend fun list(tab: RecordTab, limit: Int = 400): List<SheetRow> {
        val rows = call("list", JSONObject().put("tab", tab.title).put("limit", limit)).optJSONArray("rows") ?: JSONArray()
        return (0 until rows.length()).map { i ->
            val o = rows.getJSONObject(i)
            SheetRow(o.keys().asSequence().associateWith { k -> o.optString(k) }, i)
        }
    }

    private fun valuesJson(values: Map<String, Any?>) = JSONObject().apply {
        values.forEach { (k, x) ->
            when (x) {
                null -> {}
                is Number, is Boolean -> put(k, x)
                else -> put(k, x.toString())
            }
        }
    }

    /** Appends a record; the backend fills in ID, date and who submitted it. Returns the new ID and, for ideas, today's quota. */
    suspend fun append(tab: RecordTab, values: Map<String, Any?>): Pair<String, Quota?> {
        val o = call("append", JSONObject().put("tab", tab.title).put("values", valuesJson(values)))
        return o.getString("id") to Quota.from(o.optJSONObject("quota"))
    }

    /** Changes the columns sent on the record with [id]; the backend checks who may. Returns how many cells changed. */
    suspend fun update(tab: RecordTab, id: String, values: Map<String, Any?>): Int =
        call("update", JSONObject().put("tab", tab.title).put("id", id).put("values", valuesJson(values))).optInt("changed")

    /** Super Admin only: shows ideas or insights to their client in the client view, or takes them back. */
    suspend fun share(tab: RecordTab, ids: List<String>, shared: Boolean): Int =
        call("share", JSONObject().put("tab", tab.title).put("ids", JSONArray(ids)).put("shared", shared)).optInt("updated")

    /**
     * Title and thumbnail of a YouTube or TikTok link from their free oEmbed endpoints (no key, straight from the phone).
     * Null for other links or when the platform doesn't answer.
     */
    suspend fun linkPreview(url: String): LinkPreview? = withContext(Dispatchers.IO) {
        val endpoint = LinkPreviews.endpoint(url) ?: return@withContext null
        runCatching {
            http.newCall(Request.Builder().url(endpoint).header("User-Agent", "Mozilla/5.0 (Android) PUJAKARYA").build()).execute().use { r ->
                if (r.isSuccessful) LinkPreviews.parse(r.body?.string().orEmpty()) else null
            }
        }.getOrNull()
    }

    suspend fun teamQuota(date: String? = null): TeamQuota {
        val o = call("teamQuota", JSONObject().apply { if (date != null) put("date", date) })
        val arr = o.optJSONArray("people") ?: JSONArray()
        val people = (0 until arr.length()).map { i ->
            val p = arr.getJSONObject(i)
            TeamMember(
                p.optString("key"), p.optString("name"), p.optString("role"), p.optInt("ideas"), p.optInt("required"), p.optBoolean("exempt"), p.optBoolean("done"),
                p.optInt("weekIdeas"), p.optInt("weekRequired"), p.optBoolean("weekDone", true), p.optString("photo"),
            )
        }
        return TeamQuota(o.optString("date"), people, o.optString("sheetUrl"), o.optString("weekDeadline"))
    }

    /** Sets the signed-in person's profile photo (a small JPEG), or removes it when [jpeg] is null. Returns the new photo ID. */
    suspend fun setPhoto(jpeg: ByteArray?): String =
        call("setPhoto", JSONObject().apply { if (jpeg != null) put("data", android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP)) })
            .optString("photo")

    /** The bytes of a profile photo by its ID. */
    suspend fun photo(id: String): ByteArray =
        android.util.Base64.decode(call("photo", JSONObject().put("id", id)).getString("data"), android.util.Base64.DEFAULT)

    /** Everyone's name and photo, to show faces next to their ideas. */
    suspend fun people(): List<Person> {
        val arr = call("people").optJSONArray("people") ?: JSONArray()
        return (0 until arr.length()).map { i -> arr.getJSONObject(i).let { Person(it.optString("key"), it.optString("name"), it.optString("photo")) } }
    }

    /** What's trending in Indonesia and the world, refreshed by the backend every few hours. */
    suspend fun inspiration(force: Boolean = false): InspirationFeed {
        val o = call("inspiration", JSONObject().apply { if (force) put("force", true) })
        val arr = o.optJSONArray("items") ?: JSONArray()
        return InspirationFeed(o.optString("fetchedAt"), (0 until arr.length()).map { i ->
            arr.getJSONObject(i).let {
                InspirationItem(it.optString("source"), it.optString("region"), it.optString("title"), it.optString("detail"),
                    it.optString("link"), it.optString("signal"), it.optString("published"), it.optString("client"))
            }
        })
    }

    /** Super Admin only: marks ideas as approved. Returns how many were newly approved. */
    suspend fun approveIdeas(ids: List<String>): Int =
        call("approveIdeas", JSONObject().put("ids", JSONArray(ids))).optInt("approved")

    /** Topic tags from the Sheet's Topics tab, as (English, Indonesian) pairs. */
    suspend fun topics(): List<Pair<String, String>> {
        val arr = call("topics").optJSONArray("topics") ?: JSONArray()
        return (0 until arr.length()).map { i -> arr.getJSONObject(i).let { it.optString("en") to it.optString("id") } }
    }

    /** Admins: move ideas through the pipeline (New, Approved, In production, Published, Rejected). */
    suspend fun setIdeaStatus(ids: List<String>, status: String, note: String): Int =
        call("setIdeaStatus", JSONObject().put("ids", JSONArray(ids)).put("status", status).put("note", note))
            .let { it.optInt("updated", it.optInt("approved")) }

    /** My ideas approved after [since]; returns them plus the server time to use as the next [since]. */
    suspend fun myApprovals(since: String?): Pair<List<Approval>, String> {
        val o = call("myApprovals", JSONObject().apply { if (!since.isNullOrBlank()) put("since", since) })
        val arr = o.optJSONArray("approvals") ?: JSONArray()
        val list = (0 until arr.length()).map { i ->
            val a = arr.getJSONObject(i)
            Approval(a.optString("id"), a.optString("title"), a.optString("approvedAt"), a.optString("approvedBy"))
        }
        return list to o.optString("now")
    }

    fun mimeOf(uri: Uri): String = resolver.getType(uri) ?: "application/octet-stream"

    fun describe(uri: Uri): Pair<String, Long> {
        var name = "upload"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { i -> c.getString(i)?.let { name = it } }
                c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !c.isNull(it) }?.let { size = c.getLong(it) }
            }
        }
        return name to size
    }

    /**
     * Uploads a file into the company Drive: the backend opens a resumable upload session in the owner's Drive,
     * then the bytes stream straight from the phone to Google (never through the script, so large videos work).
     */
    suspend fun upload(uri: Uri, title: String, purpose: UploadPurpose, onProgress: (Long, Long) -> Unit): DriveFile {
        val (fileName, size) = describe(uri)
        val mime = mimeOf(uri)
        val start = call(
            "startUpload",
            JSONObject().put("fileName", fileName).put("mimeType", mime).put("size", size).put("purpose", purpose.wire).put("title", title),
        )
        val uploadUrl = start.getString("uploadUrl")
        val body = object : RequestBody() {
            override fun contentType() = mime.toMediaTypeOrNull()
            override fun contentLength() = size
            override fun writeTo(sink: BufferedSink) {
                val input = resolver.openInputStream(uri) ?: throw BackendException("io", "Cannot read $fileName")
                input.use {
                    val buf = ByteArray(256 * 1024)
                    var sent = 0L
                    while (true) {
                        val n = it.read(buf)
                        if (n < 0) break
                        sink.write(buf, 0, n)
                        sent += n
                        onProgress(sent, size)
                    }
                }
            }
        }
        return withContext(Dispatchers.IO) {
            http.newCall(Request.Builder().url(uploadUrl).put(body).build()).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw BackendException("drive_error", "Upload of $fileName failed (HTTP ${r.code}).")
                val o = JSONObject(text)
                val id = o.getString("id")
                DriveFile(id, o.optString("name", fileName), o.optString("webViewLink").ifBlank { "https://drive.google.com/file/d/$id/view" })
            }
        }
    }
}
