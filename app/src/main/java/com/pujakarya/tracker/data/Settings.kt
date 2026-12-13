package com.pujakarya.tracker.data

import android.content.Context
import com.pujakarya.tracker.BuildConfig

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("pujakarya", Context.MODE_PRIVATE)

    /** The Apps Script web app URL (…/exec). Set at build time; can be overridden on the device. */
    var backendUrl: String
        get() = prefs.getString(KEY_BACKEND, null)?.takeIf { it.isNotBlank() } ?: BuildConfig.DEFAULT_BACKEND_URL
        set(v) = prefs.edit().putString(KEY_BACKEND, v.trim()).apply()

    fun resetBackendUrl() = prefs.edit().remove(KEY_BACKEND).apply()

    var sessionToken: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(v) = prefs.edit().putString(KEY_TOKEN, v).apply()

    var userJson: String?
        get() = prefs.getString(KEY_USER, null)
        set(v) = prefs.edit().putString(KEY_USER, v).apply()

    var lastUpdateCheck: Long
        get() = prefs.getLong(KEY_UPDATE_CHECK, 0L)
        set(v) = prefs.edit().putLong(KEY_UPDATE_CHECK, v).apply()

    var skippedVersion: String?
        get() = prefs.getString(KEY_SKIPPED, null)
        set(v) = prefs.edit().putString(KEY_SKIPPED, v).apply()

    var askedNotifications: Boolean
        get() = prefs.getBoolean(KEY_ASKED_NOTIF, false)
        set(v) = prefs.edit().putBoolean(KEY_ASKED_NOTIF, v).apply()

    /** Server timestamp of the last approval check, so each approval is announced once. */
    var approvalsSince: String?
        get() = prefs.getString(KEY_APPROVALS, null)
        set(v) = prefs.edit().putString(KEY_APPROVALS, v).apply()

    /** IDs of approvals already shown as notifications. */
    var notifiedApprovals: Set<String>
        get() = prefs.getString(KEY_NOTIFIED, null)?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        set(v) = prefs.edit().putString(KEY_NOTIFIED, v.joinToString(",")).apply()

    /** Last topic list from the Sheet, as "English|Indonesian" lines. */
    var topics: List<Pair<String, String>>?
        get() = prefs.getString(KEY_TOPICS, null)?.lines()?.filter { '|' in it }?.map { it.substringBefore('|') to it.substringAfter('|') }
        set(v) = prefs.edit().putString(KEY_TOPICS, v?.joinToString("\n") { "${it.first}|${it.second}" }).apply()

    /** "light" (PUJAKARYA default), "dark" or "system". */
    var theme: String
        get() = prefs.getString(KEY_THEME, null) ?: "light"
        set(v) = prefs.edit().putString(KEY_THEME, v).apply()

    /** true = the phone's own font instead of Fraunces + Garuda. */
    var systemFont: Boolean
        get() = prefs.getBoolean(KEY_SYSFONT, false)
        set(v) = prefs.edit().putBoolean(KEY_SYSFONT, v).apply()

    var language: String
        get() = prefs.getString(KEY_LANG, null) ?: if (java.util.Locale.getDefault().language in setOf("in", "id")) "id" else "en"
        set(v) = prefs.edit().putString(KEY_LANG, v).apply()

    var textScale: Float
        get() = prefs.getFloat(KEY_SCALE, 1f)
        set(v) = prefs.edit().putFloat(KEY_SCALE, v).apply()

    fun clearSession() = prefs.edit().remove(KEY_TOKEN).remove(KEY_USER).remove(KEY_APPROVALS).remove(KEY_NOTIFIED).apply()

    companion object {
        private const val KEY_BACKEND = "backend_url"
        private const val KEY_TOKEN = "session_token"
        private const val KEY_USER = "user"
        private const val KEY_UPDATE_CHECK = "update_check"
        private const val KEY_SKIPPED = "skipped_version"
        private const val KEY_ASKED_NOTIF = "asked_notifications"
        private const val KEY_APPROVALS = "approvals_since"
        private const val KEY_LANG = "language"
        private const val KEY_THEME = "theme"
        private const val KEY_SYSFONT = "system_font"
        private const val KEY_TOPICS = "topics"
        private const val KEY_NOTIFIED = "notified_approvals"
        private const val KEY_SCALE = "text_scale"
    }
}
