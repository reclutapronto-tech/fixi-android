package com.techfix.app.fixi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.techfix.app.core.designsystem.FixiBrand
import com.techfix.app.core.designsystem.FixiThemeMode

class SessionAndTenantSafetyTest {
    @Test
    fun `appearance migrates legacy brands to official identity and restores mode preferences`() {
        FixiBrand.entries.forEach { brand -> assertEquals(FixiBrand.PETROLEUM, FixiBrand.fromPreference(brand.name)) }
        FixiThemeMode.entries.forEach { mode -> assertEquals(mode, FixiThemeMode.fromPreference(mode.name)) }
        assertEquals(FixiBrand.PETROLEUM, FixiBrand.fromPreference("unknown"))
        assertEquals(FixiThemeMode.LIGHT, FixiThemeMode.fromPreference(null))
        assertEquals(FixiThemeMode.SYSTEM, FixiThemeMode.fromStoredPreference(null))
        assertEquals(FixiThemeMode.DARK, FixiThemeMode.fromStoredPreference("DARK"))
    }

    @Test
    fun `only definitive refresh rejection clears persisted session`() {
        assertTrue(shouldClearRefreshSession(401))
        listOf(0, 403, 408, 429, 500, 502, 503).forEach { status ->
            assertFalse("HTTP $status must preserve encrypted refresh cookie", shouldClearRefreshSession(status))
        }
    }

    @Test
    fun `changing shop advances request epoch and rejects older result`() {
        val requestEpoch = ShopRequestEpoch(4)
        val activeEpoch = ShopRequestEpoch(5)

        assertFalse(requestEpoch.isCurrent(activeEpoch))
        assertTrue(activeEpoch.isCurrent(activeEpoch))
    }

    @Test
    fun `shop change clears all tenant scoped screen data but keeps authenticated account until switch succeeds`() {
        val account = LoginResponse("token", ApiUser("u", "shop-a", "a@b.test", "User", "Admin"), "expiry")
        val original = FixiUiState(
            account = account,
            summary = DashboardSummary(openOrders = 2),
            orders = listOf(RepairOrder("o", "shop-a", 1, "OT-1", "Received", "Recibida", "C", "1", "M", "F", "Normal")),
            customers = listOf(Customer("c", "shop-a", "C", "123", createdAtUtc = "now")),
            inventory = listOf(InventoryItem("i", "shop-a", "SKU", "Part", 1, createdAtUtc = "now", updatedAtUtc = "now")),
            selectedOrder = RepairOrder("o", "shop-a", 1, "OT-1", "Received", "Recibida", "C", "1", "M", "F", "Normal"),
            history = listOf(OrderHistoryItem("h", "Received", "Diagnosing", "now")),
            orderNotes = listOf(RepairOrderNote("n", "secret", "u", "now")),
            orderEvidence = listOf(OrderEvidence("e", "photo.jpg")),
            currentSection = FixiSection.Orders,
            receptionStep = 2,
            receptionCustomerQuery = "private customer search",
            receptionCustomerEditor = true,
        )

        val cleared = original.clearWorkshopData()

        assertEquals(account, cleared.account)
        assertNull(cleared.summary)
        assertTrue(cleared.orders.isEmpty())
        assertTrue(cleared.customers.isEmpty())
        assertTrue(cleared.inventory.isEmpty())
        assertNull(cleared.selectedOrder)
        assertTrue(cleared.history.isEmpty())
        assertTrue(cleared.orderNotes.isEmpty())
        assertTrue(cleared.orderEvidence.isEmpty())
        assertEquals(FixiSection.Home, cleared.currentSection)
        assertEquals(0, cleared.receptionStep)
        assertEquals("", cleared.receptionCustomerQuery)
        assertFalse(cleared.receptionCustomerEditor)
    }

    @Test
    fun `ambiguous device creation is blocked while confirmed device and first attempt are safe states`() {
        assertEquals(DeviceRetryDecision.CREATE, deviceRetryDecision(deviceId = null, requestStarted = false))
        assertEquals(DeviceRetryDecision.BLOCK_AMBIGUOUS, deviceRetryDecision(deviceId = null, requestStarted = true))
        assertEquals(DeviceRetryDecision.REUSE_CONFIRMED, deviceRetryDecision(deviceId = "device-1", requestStarted = true))
    }

    @Test
    fun `order retry only remains safe inside backend idempotency lifetime`() {
        val start = 1_000_000L
        assertTrue(canRetryOrderWithStoredKey(requestStarted = false, startedAtMillis = null, nowMillis = start))
        assertTrue(canRetryOrderWithStoredKey(requestStarted = true, startedAtMillis = start, nowMillis = start + ORDER_IDEMPOTENCY_WINDOW_MILLIS - 1))
        assertFalse(canRetryOrderWithStoredKey(requestStarted = true, startedAtMillis = start, nowMillis = start + ORDER_IDEMPOTENCY_WINDOW_MILLIS))
        assertFalse(canRetryOrderWithStoredKey(requestStarted = true, startedAtMillis = null, nowMillis = start))
    }
}
