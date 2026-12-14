package com.pujakarya.tracker

import android.app.Application
import com.pujakarya.tracker.data.Backend
import com.pujakarya.tracker.data.GoogleAuth
import com.pujakarya.tracker.data.SettingsStore
import com.pujakarya.tracker.reminders.ApprovalCheck
import com.pujakarya.tracker.reminders.QuotaReminder
import com.pujakarya.tracker.ui.I18n
import com.pujakarya.tracker.update.UpdateManager

class PujakaryaApp : Application() {
    lateinit var settings: SettingsStore
    lateinit var auth: GoogleAuth
    lateinit var backend: Backend
    lateinit var updates: UpdateManager

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        auth = GoogleAuth(this)
        backend = Backend(settings, contentResolver)
        com.pujakarya.tracker.data.Photos.init(backend, cacheDir)
        updates = UpdateManager(this)
        I18n.lang = settings.language
        QuotaReminder.createChannel(this)
        ApprovalCheck.createChannel(this)
    }
}
