package com.techfix.app.fixi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParityCatalogTest {
    @Test
    fun operationIdsAreUnique() {
        assertEquals(
            ParityCatalog.operations.size,
            ParityCatalog.operations.map { it.id }.distinct().size,
        )
    }

    @Test
    fun catalogContainsMassiveAdvancedCoverage() {
        assertTrue(ParityCatalog.operations.size >= 130)
        assertTrue(ParityCatalog.operations.any { it.path == "commercial-documents" })
        assertTrue(ParityCatalog.operations.any { it.path == "transfers" })
        assertTrue(ParityCatalog.operations.any { it.path == "settings/branches" })
        assertTrue(ParityCatalog.operations.any { it.path == "billing/subscription" })
        assertTrue(ParityCatalog.operations.any { it.path == "reports/{report}/export" })
        assertTrue(ParityCatalog.operations.any { it.path == "invoices/{id}/pdf" })
    }

    @Test
    fun cashierDoesNotReceiveAdminOperations() {
        val cashier = setOf("sales")
        assertTrue(ParityCatalog.allowed(ParityCatalog.byId("sales_list")!!, cashier))
        assertTrue(ParityCatalog.allowed(ParityCatalog.byId("commercial_list")!!, cashier))
        assertFalse(ParityCatalog.allowed(ParityCatalog.byId("users_list")!!, cashier))
        assertFalse(ParityCatalog.allowed(ParityCatalog.byId("settings_update")!!, cashier))
    }

    @Test
    fun techReceivesOrderWorkButNotSales() {
        val tech = setOf("orders.manage", "orders.work")
        assertTrue(ParityCatalog.allowed(ParityCatalog.byId("order_use_part")!!, tech))
        assertTrue(ParityCatalog.allowed(ParityCatalog.byId("order_signature")!!, tech))
        assertFalse(ParityCatalog.allowed(ParityCatalog.byId("sales_refund")!!, tech))
    }

    @Test
    fun adminReceivesAdministrativeOperations() {
        val admin = setOf("orders.manage", "orders.work", "sales", "inventory.manage", "reports", "admin")
        assertTrue(ParityCatalog.allowed(ParityCatalog.byId("users_list")!!, admin))
        assertTrue(ParityCatalog.allowed(ParityCatalog.byId("branches_create")!!, admin))
        assertTrue(ParityCatalog.allowed(ParityCatalog.byId("billing_checkout")!!, admin))
    }

    @Test
    fun sensitiveActionsMatchServerPermissions() {
        val admin = setOf("orders.manage", "orders.work", "sales", "inventory.manage", "reports", "admin")
        val tech = setOf("orders.manage", "orders.work")
        val reception = setOf("orders.manage", "orders.work", "sales")
        val cashier = setOf("sales")

        val deleteOrder = ParityCatalog.byId("order_delete")!!
        val createCreditNote = ParityCatalog.byId("fiscal_credit_note")!!
        val invoicePdf = ParityCatalog.byId("fiscal_invoice_pdf")!!
        val dashboardRevenue = ParityCatalog.byId("dashboard_revenue")!!

        assertTrue(ParityCatalog.allowed(deleteOrder, admin))
        assertFalse(ParityCatalog.allowed(deleteOrder, tech))
        assertFalse(ParityCatalog.allowed(deleteOrder, reception))
        assertFalse(ParityCatalog.allowed(deleteOrder, cashier))

        assertTrue(ParityCatalog.allowed(createCreditNote, admin))
        assertFalse(ParityCatalog.allowed(createCreditNote, cashier))
        assertTrue(ParityCatalog.allowed(invoicePdf, cashier))

        assertTrue(ParityCatalog.allowed(dashboardRevenue, admin))
        assertFalse(ParityCatalog.allowed(dashboardRevenue, tech))
        assertFalse(ParityCatalog.allowed(dashboardRevenue, reception))
        assertFalse(ParityCatalog.allowed(dashboardRevenue, cashier))
    }
}
