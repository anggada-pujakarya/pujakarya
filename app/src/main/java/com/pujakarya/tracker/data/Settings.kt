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

    fun clearSession() = prefs.edit().remove(KEY_TOKEN).remove(KEY_USER).apply()

    companion object {
        private const val KEY_BACKEND = "backend_url"
        private const val KEY_TOKEN = "session_token"
        private const val KEY_USER = "user"
        private const val KEY_UPDATE_CHECK = "update_check"
        private const val KEY_SKIPPED = "skipped_version"
        private const val KEY_ASKED_NOTIF = "asked_notifications"
    }
}
