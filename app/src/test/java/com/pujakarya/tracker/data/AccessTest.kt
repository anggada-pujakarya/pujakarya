package com.pujakarya.tracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class AccessTest {
    private fun user(role: String, key: String = "E1") = User(
        key = key, employeeId = key, name = key, email = "", role = role, isAdmin = role == "Admin" || role == "Super Admin",
        quotaExempt = false, hasPassword = true, mustChangePassword = false, dailyIdeaQuota = 5, weeklyIdeaQuota = 35,
    )

    private fun hoursAgo(h: Long): String =
        ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).minusHours(h).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

    private fun row(vararg pairs: Pair<String, String>) = SheetRow(mapOf(*pairs), 0)

    @Test fun employeeEditsOwnRecentEntry() {
        assertTrue(Access.canEdit(user("Employee"), RecordTab.CONTENT, row("Submitted By" to "e1", "Submitted At" to hoursAgo(2))))
    }

    @Test fun employeeCannotEditSomeoneElses() {
        assertFalse(Access.canEdit(user("Employee"), RecordTab.CONTENT, row("Submitted By" to "E2", "Submitted At" to hoursAgo(2))))
    }

    @Test fun employeeWindowCloses() {
        assertFalse(Access.canEdit(user("Employee"), RecordTab.TRENDS, row("Submitted By" to "E1", "Submitted At" to hoursAgo(49))))
    }

    @Test fun reviewedIdeaIsLocked() {
        val own = arrayOf("Submitted By" to "E1", "Submitted At" to hoursAgo(1))
        assertTrue(Access.canEdit(user("Employee"), RecordTab.IDEAS, row(*own, "Status" to "New")))
        assertFalse(Access.canEdit(user("Employee"), RecordTab.IDEAS, row(*own, "Status" to "Approved")))
    }

    @Test fun calendarIsForAdmins() {
        val own = row("Submitted By" to "E1", "Submitted At" to hoursAgo(1))
        assertFalse(Access.canEdit(user("Employee"), RecordTab.CALENDAR, own))
        assertTrue(Access.canEdit(user("Admin", "A1"), RecordTab.CALENDAR, own))
        assertTrue(Access.canEdit(user("Employee"), RecordTab.INSIGHTS, own))
    }

    @Test fun adminsAndClients() {
        val old = row("Submitted By" to "E2", "Submitted At" to "2025-01-01 10:00")
        assertTrue(Access.canEdit(user("Admin", "A1"), RecordTab.IDEAS, old))
        assertFalse(Access.canEdit(user("Admin", "A1"), RecordTab.CLIENTS, old))
        assertTrue(Access.canEdit(user("Super Admin", "S1"), RecordTab.CLIENTS, old))
        assertFalse(Access.canEdit(user("Client", "c@brand.id"), RecordTab.CONTENT, row("Submitted By" to "c@brand.id", "Submitted At" to hoursAgo(1))))
    }

    @Test fun clientNamesSkipInactive() {
        val rows = listOf(row("Name" to "Kopi Senja", "Active" to "TRUE"), row("Name" to "Glow Lab", "Active" to "FALSE"), row("Name" to "anak kos"))
        assertEquals(listOf("anak kos", "Kopi Senja"), Access.clientNames(rows))
    }
}
