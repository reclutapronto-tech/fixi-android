package com.techfix.app.fixi

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiContractTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `login envelope maps existing account role shop and permissions`() {
        val value = json.decodeFromString<ApiEnvelope<LoginResponse>>(
            """{"data":{"accessToken":"jwt","user":{"id":"u1","shopId":"s1","email":"tech@example.test","displayName":"Técnico","role":"Tech","shopName":"Centro","organizationId":"o1","emailVerified":true},"accessTokenExpiresAtUtc":"2026-11-02T20:00:00Z","shops":[{"shopId":"s1","shopName":"Centro","role":"Tech","isHome":true}],"permissions":["orders.manage","orders.work"]}}""",
        )
        assertEquals("Tech", value.data?.user?.role)
        assertEquals("s1", value.data?.shops?.single()?.shopId)
        assertTrue("orders.work" in value.data?.permissions.orEmpty())
    }

    @Test
    fun `dashboard envelope accepts verified summary contract and extra server fields`() {
        val value = json.decodeFromString<ApiEnvelope<DashboardSummary>>(
            """{"data":{"shopId":"s1","totalOrders":14,"openOrders":5,"readyOrders":2,"overdueOrders":1,"myOpenOrders":3,"quotesPendingDecision":4,"lowStockItems":6,"today":{"byCurrency":[{"currency":"MXN","amount":850.50}],"converted":850.50,"currency":"MXN"},"statusCounts":{"Received":3}}}""",
        )
        assertEquals(5, value.data?.openOrders)
        assertEquals(3, value.data?.myOpenOrders)
        assertEquals(850.5, value.data?.today?.byCurrency?.single()?.amount ?: 0.0, 0.001)
    }

    @Test
    fun `order envelope maps server allowed transitions without inventing states`() {
        val value = json.decodeFromString<ApiEnvelope<RepairOrder>>(
            """{"data":{"id":"o1","shopId":"s1","orderNumber":42,"code":"OT-0042","status":"Diagnosing","statusLabel":"Diagnóstico","customerName":"Ana","customerPhone":"5551234567","deviceLabel":"Samsung A54","issueDescription":"No carga","priority":"Normal","assignedTechnicianId":"u2","assignedTechnicianName":"Luis","allowedNextStatuses":["WaitingParts","InProgress"]}}""",
        )
        assertEquals("OT-0042", value.data?.code)
        assertEquals("Diagnosing", value.data?.status)
        assertEquals(listOf("WaitingParts", "InProgress"), value.data?.allowedNextStatuses)
    }
}
